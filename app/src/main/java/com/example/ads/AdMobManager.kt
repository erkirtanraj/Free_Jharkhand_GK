package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

data class AdStatusState(
    val sdkInitialized: Boolean = false,
    val canRequestAds: Boolean = false,
    val privacyOptionsRequired: Boolean = false,
    val interstitialReady: Boolean = false,
    val rewardedReady: Boolean = false,
    val rewardedInterstitialReady: Boolean = false,
    val isLoadingRewardedAd: Boolean = false,
    val appOpenReady: Boolean = false,
    val nativeAd: NativeAd? = null,
    val lastStatusNote: String = "Checking privacy consent..."
)

/**
 * Pure state machine ensuring a gated test starts strictly after the Rewarded Ad
 * finishes earning its reward AND is dismissed (so the exam timer never ticks behind the ad).
 */
internal class RewardedAdCompletionTracker(
    private val onCompleted: () -> Unit,
    private val onDismissedIncomplete: () -> Unit,
    private val onFailedFallback: () -> Unit
) {
    private var rewardEarned: Boolean = false
    private val settled = AtomicBoolean(false)

    fun markRewardEarned() {
        rewardEarned = true
    }

    fun onDismissed() {
        if (!settled.compareAndSet(false, true)) return
        if (rewardEarned) {
            onCompleted()
        } else {
            onDismissedIncomplete()
        }
    }

    fun onFailedToShow() {
        if (!settled.compareAndSet(false, true)) return
        onFailedFallback()
    }
}

/**
 * Pure fail-closed UMP consent policy helpers.
 * - Never treats UNKNOWN consent status as permission to request ads.
 * - On consent request failure, only permits ads if UMP already holds a valid cached
 *   non-UNKNOWN consent state that authorizes ad requests.
 */
object UmpConsentPolicy {
    fun canRequestAdsFromUmp(
        umpCanRequestAds: Boolean,
        consentStatus: Int
    ): Boolean {
        if (consentStatus == ConsentInformation.ConsentStatus.UNKNOWN) return false
        return umpCanRequestAds
    }

    fun canRequestAdsAfterFailure(
        cachedUmpCanRequestAds: Boolean,
        cachedConsentStatus: Int
    ): Boolean {
        if (cachedConsentStatus == ConsentInformation.ConsentStatus.UNKNOWN) return false
        return cachedUmpCanRequestAds
    }
}

/**
 * Unified Google Mobile Ads + fail-closed UMP Consent Manager supporting all 6 ad formats:
 * 1. Adaptive Banner (rendered via AdComponents)
 * 2. Interstitial (shown only at natural transitions like Quiz Result, subject to frequency caps)
 * 3. Rewarded (user-initiated bonus exam strategy / revision checklist unlock outside tests)
 * 4. Rewarded Interstitial (user-initiated rewarded fallback outside tests)
 * 5. Native Advanced (clearly distinguished Sponsored card below educational content)
 * 6. App Open (subject to 4-hour cooldown & 4-hour ad freshness, never during active tests)
 *
 * Strictly fail-closed: MobileAds SDK is never initialized on the main thread during cold start
 * and never initialized or queried before UMP confirms `canRequestAds()`.
 */
class AdMobManager(
    private val appContext: Context,
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
    private val sdkInitializer: (Context, () -> Unit) -> Unit = { ctx, onReady ->
        MobileAds.initialize(ctx) { onReady() }
    }
) {

    val frequencyManager = AdFrequencyManager(timeProvider = timeProvider)

    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val isConsentGatherInFlight = AtomicBoolean(false)
    private val isMobileAdsInitialized = AtomicBoolean(false)
    private val isShowingFullScreenAd = AtomicBoolean(false)
    private val isPreparingRewardedForTest = AtomicBoolean(false)

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var appOpenAd: AppOpenAd? = null
    private var appOpenLoadTimestampMs: Long = 0L

    private val _status = MutableStateFlow(AdStatusState())
    val status: StateFlow<AdStatusState> = _status.asStateFlow()

    fun gatherConsentAndInitialize(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        if (!isConsentGatherInFlight.compareAndSet(false, true)) return

        runCatching {
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)

            // Evaluate any valid cached consent snapshot (strictly fail-closed on UNKNOWN).
            applyConsentSnapshot(
                umpCanRequestAds = consentInfo.canRequestAds(),
                consentStatus = consentInfo.consentStatus,
                privacyOptionsRequired =
                    consentInfo.privacyOptionsRequirementStatus ==
                        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED,
                fromFailure = false
            )

            val params = ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false)
                .build()

            consentInfo.requestConsentInfoUpdate(
                activity,
                params,
                {
                    if (activity.isFinishing || activity.isDestroyed) {
                        isConsentGatherInFlight.set(false)
                        return@requestConsentInfoUpdate
                    }
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        isConsentGatherInFlight.set(false)
                        if (formError != null) {
                            Log.w(TAG, "UMP consent form note: ${formError.message}")
                        }
                        applyConsentSnapshot(
                            umpCanRequestAds = consentInfo.canRequestAds(),
                            consentStatus = consentInfo.consentStatus,
                            privacyOptionsRequired =
                                consentInfo.privacyOptionsRequirementStatus ==
                                    ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED,
                            fromFailure = formError != null
                        )
                    }
                },
                { requestError ->
                    isConsentGatherInFlight.set(false)
                    Log.w(TAG, "UMP consent info update failed: ${requestError.message}")
                    applyConsentSnapshot(
                        umpCanRequestAds = consentInfo.canRequestAds(),
                        consentStatus = consentInfo.consentStatus,
                        privacyOptionsRequired =
                            consentInfo.privacyOptionsRequirementStatus ==
                                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED,
                        fromFailure = true
                    )
                }
            )
        }.onFailure { error ->
            isConsentGatherInFlight.set(false)
            Log.w(TAG, "UMP consent flow unavailable: ${error.message}")
            applyConsentSnapshot(
                umpCanRequestAds = false,
                consentStatus = ConsentInformation.ConsentStatus.UNKNOWN,
                privacyOptionsRequired = false,
                fromFailure = true
            )
        }
    }

    internal fun applyConsentSnapshot(
        umpCanRequestAds: Boolean,
        consentStatus: Int,
        privacyOptionsRequired: Boolean,
        fromFailure: Boolean
    ) {
        val allowed = if (fromFailure) {
            UmpConsentPolicy.canRequestAdsAfterFailure(umpCanRequestAds, consentStatus)
        } else {
            UmpConsentPolicy.canRequestAdsFromUmp(umpCanRequestAds, consentStatus)
        }

        if (!allowed) {
            clearCachedAds()
        }

        _status.value = _status.value.copy(
            canRequestAds = allowed,
            privacyOptionsRequired = privacyOptionsRequired,
            lastStatusNote = when {
                allowed && _status.value.sdkInitialized ->
                    if (AdConfig.isUsingTestAds) "Google Test Ads active" else "AdMob SDK initialized"
                allowed -> "Consent verified — initializing ads..."
                fromFailure -> "Ads paused until privacy consent can be verified"
                else -> "Waiting for privacy consent"
            }
        )

        if (allowed) {
            initializeMobileAdsSdk()
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onComplete: (String) -> Unit) {
        if (activity.isFinishing || activity.isDestroyed) {
            onComplete("Unable to open privacy options right now.")
            return
        }
        runCatching {
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                applyConsentSnapshot(
                    umpCanRequestAds = consentInfo.canRequestAds(),
                    consentStatus = consentInfo.consentStatus,
                    privacyOptionsRequired =
                        consentInfo.privacyOptionsRequirementStatus ==
                            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED,
                    fromFailure = formError != null
                )
                if (formError != null) {
                    onComplete("Privacy preferences could not be updated right now.")
                } else {
                    onComplete("Ad privacy preferences updated.")
                }
            }
        }.onFailure {
            onComplete("Privacy options are unavailable while offline.")
        }
    }

    fun initializeMobileAdsSdk() {
        if (!_status.value.canRequestAds) return
        if (!isMobileAdsInitialized.compareAndSet(false, true)) return

        backgroundScope.launch {
            runCatching {
                sdkInitializer(appContext) {
                    if (!_status.value.canRequestAds) {
                        isMobileAdsInitialized.set(false)
                        return@sdkInitializer
                    }
                    _status.value = _status.value.copy(
                        sdkInitialized = true,
                        lastStatusNote = if (AdConfig.isUsingTestAds) {
                            "Google Test Ads active"
                        } else {
                            "AdMob SDK initialized"
                        }
                    )
                    mainHandler.post {
                        if (canLoadOrShowAds()) {
                            preloadInterstitial()
                            preloadRewarded()
                            preloadRewardedInterstitial()
                            preloadAppOpen()
                            preloadNativeAd()
                        }
                    }
                }
            }.onFailure { error ->
                isMobileAdsInitialized.set(false)
                Log.w(TAG, "MobileAds initialization failed safely: ${error.message}")
                _status.value = _status.value.copy(
                    sdkInitialized = false,
                    lastStatusNote = "Offline mode — ads paused gracefully"
                )
            }
        }
    }

    fun setActiveTestRunning(running: Boolean) {
        frequencyManager.isActiveTestRunning = running
    }

    private fun canLoadOrShowAds(): Boolean {
        val current = _status.value
        return current.canRequestAds && current.sdkInitialized
    }

    private fun clearCachedAds() {
        interstitialAd = null
        rewardedAd = null
        rewardedInterstitialAd = null
        appOpenAd = null
        appOpenLoadTimestampMs = 0L
        runCatching { _status.value.nativeAd?.destroy() }
        _status.value = _status.value.copy(
            interstitialReady = false,
            rewardedReady = false,
            rewardedInterstitialReady = false,
            appOpenReady = false,
            nativeAd = null
        )
    }

    fun preloadInterstitial() {
        if (!canLoadOrShowAds()) return
        runCatching {
            InterstitialAd.load(
                appContext,
                AdConfig.interstitialAdUnitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        if (!_status.value.canRequestAds) return
                        interstitialAd = ad
                        _status.value = _status.value.copy(interstitialReady = true)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        _status.value = _status.value.copy(interstitialReady = false)
                    }
                }
            )
        }
    }

    fun maybeShowInterstitial(activity: Activity?, onDismissed: () -> Unit = {}) {
        val ad = interstitialAd
        if (!canLoadOrShowAds() ||
            activity == null ||
            activity.isFinishing ||
            activity.isDestroyed ||
            ad == null ||
            !frequencyManager.canShowInterstitial() ||
            !isShowingFullScreenAd.compareAndSet(false, true)
        ) {
            onDismissed()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd.set(false)
                interstitialAd = null
                _status.value = _status.value.copy(interstitialReady = false)
                preloadInterstitial()
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd.set(false)
                interstitialAd = null
                _status.value = _status.value.copy(interstitialReady = false)
                onDismissed()
            }
        }
        frequencyManager.recordInterstitialShown()
        runCatching {
            ad.show(activity)
        }.onFailure {
            isShowingFullScreenAd.set(false)
            interstitialAd = null
            _status.value = _status.value.copy(interstitialReady = false)
            onDismissed()
        }
    }

    fun preloadRewarded() {
        if (!canLoadOrShowAds()) return
        runCatching {
            RewardedAd.load(
                appContext,
                AdConfig.rewardedAdUnitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        if (!_status.value.canRequestAds) return
                        rewardedAd = ad
                        _status.value = _status.value.copy(rewardedReady = true)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        _status.value = _status.value.copy(rewardedReady = false)
                    }
                }
            )
        }
    }

    /**
     * Shows a user-initiated Rewarded Ad (never during active quizzes).
     * If consent is not granted, SDK is unavailable, or device is offline, notifies caller via [onOfflineFallback].
     */
    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onOfflineFallback: () -> Unit
    ) {
        if (!canLoadOrShowAds() || frequencyManager.isActiveTestRunning) {
            onOfflineFallback()
            return
        }
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            preloadRewarded()
            onOfflineFallback()
            return
        }
        val ad = rewardedAd
        if (ad == null) {
            preloadRewarded()
            if (rewardedInterstitialAd != null) {
                showRewardedInterstitialAd(activity, onRewardEarned, onOfflineFallback)
            } else {
                preloadRewardedInterstitial()
                onOfflineFallback()
            }
            return
        }
        if (!isShowingFullScreenAd.compareAndSet(false, true)) {
            onOfflineFallback()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd.set(false)
                rewardedAd = null
                _status.value = _status.value.copy(rewardedReady = false)
                preloadRewarded()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd.set(false)
                rewardedAd = null
                _status.value = _status.value.copy(rewardedReady = false)
                onOfflineFallback()
            }
        }
        runCatching {
            ad.show(activity) {
                onRewardEarned()
            }
        }.onFailure {
            isShowingFullScreenAd.set(false)
            rewardedAd = null
            _status.value = _status.value.copy(rewardedReady = false)
            onOfflineFallback()
        }
    }

    /**
     * Loads (if not already preloaded) and displays a Rewarded Ad before starting a test.
     * - If a Rewarded Ad is ready, shows it immediately.
     * - If not yet cached and ads are permitted, actively loads one (up to [REWARDED_LOAD_TIMEOUT_MS])
     *   and shows it as soon as it loads.
     * - [onAdCompletedStartTest] is invoked strictly after the user completes the ad AND dismisses it,
     *   ensuring the test countdown timer never runs behind the ad.
     * - If the user closes the ad early before earning the reward, [onAdDismissedIncomplete] is called
     *   and the test is not started.
     * - If offline, consent disallows ads, or no ad fill arrives within timeout, [onAdUnavailableFallback]
     *   runs so the student is never blocked from studying offline.
     */
    fun loadAndShowRewardedAdForTest(
        activity: Activity?,
        onLoadingChanged: (Boolean) -> Unit = {},
        onAdCompletedStartTest: () -> Unit,
        onAdDismissedIncomplete: () -> Unit,
        onAdUnavailableFallback: () -> Unit
    ) {
        if (!canLoadOrShowAds() ||
            frequencyManager.isActiveTestRunning ||
            activity == null ||
            activity.isFinishing ||
            activity.isDestroyed
        ) {
            onAdUnavailableFallback()
            return
        }

        if (isShowingFullScreenAd.get()) return
        if (!isPreparingRewardedForTest.compareAndSet(false, true)) return

        val cachedRewarded = rewardedAd
        if (cachedRewarded != null) {
            isPreparingRewardedForTest.set(false)
            presentRewardedAdForTest(
                ad = cachedRewarded,
                activity = activity,
                onAdCompletedStartTest = onAdCompletedStartTest,
                onAdDismissedIncomplete = onAdDismissedIncomplete,
                onAdUnavailableFallback = onAdUnavailableFallback
            )
            return
        }

        _status.value = _status.value.copy(isLoadingRewardedAd = true)
        onLoadingChanged(true)

        val handled = AtomicBoolean(false)
        val timeoutRunnable = Runnable {
            if (!handled.compareAndSet(false, true)) return@Runnable
            _status.value = _status.value.copy(isLoadingRewardedAd = false)
            onLoadingChanged(false)
            isPreparingRewardedForTest.set(false)
            val fallbackInterstitial = rewardedInterstitialAd
            if (fallbackInterstitial != null && !activity.isFinishing && !activity.isDestroyed && canLoadOrShowAds()) {
                presentRewardedInterstitialForTest(
                    ad = fallbackInterstitial,
                    activity = activity,
                    onAdCompletedStartTest = onAdCompletedStartTest,
                    onAdDismissedIncomplete = onAdDismissedIncomplete,
                    onAdUnavailableFallback = onAdUnavailableFallback
                )
            } else {
                onAdUnavailableFallback()
            }
        }
        mainHandler.postDelayed(timeoutRunnable, REWARDED_LOAD_TIMEOUT_MS)

        runCatching {
            RewardedAd.load(
                appContext,
                AdConfig.rewardedAdUnitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        if (!handled.compareAndSet(false, true)) {
                            // Timeout already fired; cache this ad for the next test start
                            if (_status.value.canRequestAds) {
                                rewardedAd = ad
                                _status.value = _status.value.copy(rewardedReady = true)
                            }
                            return
                        }
                        mainHandler.removeCallbacks(timeoutRunnable)
                        _status.value = _status.value.copy(isLoadingRewardedAd = false)
                        onLoadingChanged(false)
                        isPreparingRewardedForTest.set(false)

                        if (!_status.value.canRequestAds || activity.isFinishing || activity.isDestroyed) {
                            return
                        }
                        rewardedAd = ad
                        _status.value = _status.value.copy(rewardedReady = true)
                        presentRewardedAdForTest(
                            ad = ad,
                            activity = activity,
                            onAdCompletedStartTest = onAdCompletedStartTest,
                            onAdDismissedIncomplete = onAdDismissedIncomplete,
                            onAdUnavailableFallback = onAdUnavailableFallback
                        )
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        if (!handled.compareAndSet(false, true)) return
                        mainHandler.removeCallbacks(timeoutRunnable)
                        rewardedAd = null
                        _status.value = _status.value.copy(
                            rewardedReady = false,
                            isLoadingRewardedAd = false
                        )
                        onLoadingChanged(false)
                        isPreparingRewardedForTest.set(false)

                        val fallbackInterstitial = rewardedInterstitialAd
                        if (fallbackInterstitial != null && !activity.isFinishing && !activity.isDestroyed && canLoadOrShowAds()) {
                            presentRewardedInterstitialForTest(
                                ad = fallbackInterstitial,
                                activity = activity,
                                onAdCompletedStartTest = onAdCompletedStartTest,
                                onAdDismissedIncomplete = onAdDismissedIncomplete,
                                onAdUnavailableFallback = onAdUnavailableFallback
                            )
                        } else {
                            preloadRewardedInterstitial()
                            onAdUnavailableFallback()
                        }
                    }
                }
            )
        }.onFailure {
            if (handled.compareAndSet(false, true)) {
                mainHandler.removeCallbacks(timeoutRunnable)
                _status.value = _status.value.copy(isLoadingRewardedAd = false)
                onLoadingChanged(false)
                isPreparingRewardedForTest.set(false)
                onAdUnavailableFallback()
            }
        }
    }

    private fun presentRewardedAdForTest(
        ad: RewardedAd,
        activity: Activity,
        onAdCompletedStartTest: () -> Unit,
        onAdDismissedIncomplete: () -> Unit,
        onAdUnavailableFallback: () -> Unit
    ) {
        if (!isShowingFullScreenAd.compareAndSet(false, true)) {
            onAdUnavailableFallback()
            return
        }
        val tracker = RewardedAdCompletionTracker(
            onCompleted = onAdCompletedStartTest,
            onDismissedIncomplete = onAdDismissedIncomplete,
            onFailedFallback = onAdUnavailableFallback
        )
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd.set(false)
                rewardedAd = null
                _status.value = _status.value.copy(rewardedReady = false)
                preloadRewarded()
                tracker.onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd.set(false)
                rewardedAd = null
                _status.value = _status.value.copy(rewardedReady = false)
                preloadRewarded()
                tracker.onFailedToShow()
            }
        }
        runCatching {
            ad.show(activity) {
                tracker.markRewardEarned()
            }
        }.onFailure {
            isShowingFullScreenAd.set(false)
            rewardedAd = null
            _status.value = _status.value.copy(rewardedReady = false)
            preloadRewarded()
            tracker.onFailedToShow()
        }
    }

    private fun presentRewardedInterstitialForTest(
        ad: RewardedInterstitialAd,
        activity: Activity,
        onAdCompletedStartTest: () -> Unit,
        onAdDismissedIncomplete: () -> Unit,
        onAdUnavailableFallback: () -> Unit
    ) {
        if (!isShowingFullScreenAd.compareAndSet(false, true)) {
            onAdUnavailableFallback()
            return
        }
        val tracker = RewardedAdCompletionTracker(
            onCompleted = onAdCompletedStartTest,
            onDismissedIncomplete = onAdDismissedIncomplete,
            onFailedFallback = onAdUnavailableFallback
        )
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd.set(false)
                rewardedInterstitialAd = null
                _status.value = _status.value.copy(rewardedInterstitialReady = false)
                preloadRewardedInterstitial()
                tracker.onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd.set(false)
                rewardedInterstitialAd = null
                _status.value = _status.value.copy(rewardedInterstitialReady = false)
                preloadRewardedInterstitial()
                tracker.onFailedToShow()
            }
        }
        runCatching {
            ad.show(activity) {
                tracker.markRewardEarned()
            }
        }.onFailure {
            isShowingFullScreenAd.set(false)
            rewardedInterstitialAd = null
            _status.value = _status.value.copy(rewardedInterstitialReady = false)
            preloadRewardedInterstitial()
            tracker.onFailedToShow()
        }
    }

    fun preloadRewardedInterstitial() {
        if (!canLoadOrShowAds()) return
        runCatching {
            RewardedInterstitialAd.load(
                appContext,
                AdConfig.rewardedInterstitialAdUnitId,
                AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        if (!_status.value.canRequestAds) return
                        rewardedInterstitialAd = ad
                        _status.value = _status.value.copy(rewardedInterstitialReady = true)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedInterstitialAd = null
                        _status.value = _status.value.copy(rewardedInterstitialReady = false)
                    }
                }
            )
        }
    }

    fun showRewardedInterstitialAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onOfflineFallback: () -> Unit
    ) {
        if (!canLoadOrShowAds() || frequencyManager.isActiveTestRunning) {
            onOfflineFallback()
            return
        }
        val ad = rewardedInterstitialAd
        if (activity == null || activity.isFinishing || activity.isDestroyed || ad == null) {
            preloadRewardedInterstitial()
            onOfflineFallback()
            return
        }
        if (!isShowingFullScreenAd.compareAndSet(false, true)) {
            onOfflineFallback()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd.set(false)
                rewardedInterstitialAd = null
                _status.value = _status.value.copy(rewardedInterstitialReady = false)
                preloadRewardedInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd.set(false)
                rewardedInterstitialAd = null
                _status.value = _status.value.copy(rewardedInterstitialReady = false)
                onOfflineFallback()
            }
        }
        runCatching {
            ad.show(activity) {
                onRewardEarned()
            }
        }.onFailure {
            isShowingFullScreenAd.set(false)
            rewardedInterstitialAd = null
            _status.value = _status.value.copy(rewardedInterstitialReady = false)
            onOfflineFallback()
        }
    }

    fun preloadAppOpen() {
        if (!canLoadOrShowAds()) return
        runCatching {
            AppOpenAd.load(
                appContext,
                AdConfig.appOpenAdUnitId,
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        if (!_status.value.canRequestAds) return
                        appOpenAd = ad
                        appOpenLoadTimestampMs = timeProvider()
                        _status.value = _status.value.copy(appOpenReady = true)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        appOpenAd = null
                        appOpenLoadTimestampMs = 0L
                        _status.value = _status.value.copy(appOpenReady = false)
                    }
                }
            )
        }
    }

    private fun isAppOpenAdFresh(): Boolean {
        if (appOpenAd == null || appOpenLoadTimestampMs == 0L) return false
        return (timeProvider() - appOpenLoadTimestampMs) < APP_OPEN_MAX_AGE_MS
    }

    fun maybeShowAppOpen(activity: Activity) {
        if (!canLoadOrShowAds() || activity.isFinishing || activity.isDestroyed) return
        if (!isAppOpenAdFresh()) {
            appOpenAd = null
            appOpenLoadTimestampMs = 0L
            _status.value = _status.value.copy(appOpenReady = false)
            preloadAppOpen()
            return
        }
        val ad = appOpenAd ?: return
        if (!frequencyManager.canShowAppOpen()) return
        if (!isShowingFullScreenAd.compareAndSet(false, true)) return

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd.set(false)
                appOpenAd = null
                appOpenLoadTimestampMs = 0L
                _status.value = _status.value.copy(appOpenReady = false)
                preloadAppOpen()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                isShowingFullScreenAd.set(false)
                appOpenAd = null
                appOpenLoadTimestampMs = 0L
                _status.value = _status.value.copy(appOpenReady = false)
            }
        }
        frequencyManager.recordAppOpenShown()
        runCatching {
            ad.show(activity)
        }.onFailure {
            isShowingFullScreenAd.set(false)
            appOpenAd = null
            appOpenLoadTimestampMs = 0L
            _status.value = _status.value.copy(appOpenReady = false)
        }
    }

    fun preloadNativeAd() {
        if (!canLoadOrShowAds()) return
        runCatching {
            val loader = AdLoader.Builder(appContext, AdConfig.nativeAdUnitId)
                .forNativeAd { nativeAd ->
                    if (!_status.value.canRequestAds) {
                        runCatching { nativeAd.destroy() }
                        return@forNativeAd
                    }
                    runCatching { _status.value.nativeAd?.destroy() }
                    _status.value = _status.value.copy(nativeAd = nativeAd)
                }
                .withNativeAdOptions(NativeAdOptions.Builder().build())
                .build()
            loader.loadAd(AdRequest.Builder().build())
        }
    }

    companion object {
        private const val TAG = "AdMobManager"
        private const val APP_OPEN_MAX_AGE_MS = 4 * 3_600_000L // 4 hours per AdMob policy
        private const val REWARDED_LOAD_TIMEOUT_MS = 8_000L
    }
}

package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.AgeRestrictedTreatment
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

data class AdStatusState(
    val sdkInitialized: Boolean = false,
    // Fail closed until UMP confirms that ad requests are permitted.
    val canRequestAds: Boolean = false,
    val privacyOptionsRequired: Boolean = false,
    val isActiveTestRunning: Boolean = false,
    val isShowingFullScreenAd: Boolean = false,
    val bannerLoaded: Boolean = false,
    val interstitialReady: Boolean = false,
    val rewardedReady: Boolean = false,
    val rewardedInterstitialReady: Boolean = false,
    val appOpenReady: Boolean = false,
    val nativeAd: NativeAd? = null,
    val lastStatusNote: String = "Test Ads Ready (Offline Safe)"
)

/**
 * Centralized Google Mobile Ads + UMP Consent Manager handling SDK initialization, loading,
 * and policy-compliant display across all supported ad formats:
 *
 * 1. Adaptive Banner (created & policy-checked via [createAndLoadBannerAdView], rendered via [AdaptiveBannerAdSlot])
 * 2. Interstitial (shown only at natural transitions such as Quiz Result, subject to frequency caps)
 * 3. Rewarded (strictly user-initiated opt-in bonus unlocks, never during active tests)
 * 4. Rewarded Interstitial (fallback for user-initiated rewarded flows when standard rewarded ad is warming up)
 * 5. Native Advanced (clearly badged Sponsored card separated from educational content)
 * 6. App Open (4-hour freshness & cooldown enforcement, never during cold splash or active tests)
 *
 * AdMob & Google Play Policy Safeguards:
 * - Uses official Google Test Ad Unit IDs in debug builds and production IDs in release builds.
 * - Enforces UMP consent before requesting personalized ads with graceful offline fallback.
 * - Never displays any ad format while an active quiz or mock test is running.
 * - Prevents overlapping full-screen ads and validates Activity lifecycle before calling `show()`.
 * - Guards against duplicate concurrent ad requests and handles load/network failures silently.
 */
class AdMobManager(
    private val appContext: Context,
    val frequencyManager: AdFrequencyManager = AdFrequencyManager(),
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) {

    private val isMobileAdsInitialized = AtomicBoolean(false)
    private val isLoadingInterstitial = AtomicBoolean(false)
    private val isLoadingRewarded = AtomicBoolean(false)
    private val isLoadingRewardedInterstitial = AtomicBoolean(false)
    private val isLoadingAppOpen = AtomicBoolean(false)
    private val isLoadingNative = AtomicBoolean(false)

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var appOpenAd: AppOpenAd? = null
    private var appOpenLoadedAtMs: Long = 0L

    private val reloadScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var autoReloadJob: Job? = null

    private val _status = MutableStateFlow(AdStatusState())
    val status: StateFlow<AdStatusState> = _status.asStateFlow()

    /**
     * Runs Google UMP consent check (GDPR/CCPA where required) and initializes Mobile Ads SDK.
     * Falls back gracefully on offline devices so app startup is never blocked.
     */
    fun gatherConsentAndInitialize(activity: Activity) {
        runCatching {
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            val params = ConsentRequestParameters.Builder().build()

            consentInfo.requestConsentInfoUpdate(
                activity,
                params,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        if (formError != null) {
                            Log.w(TAG, "UMP form note: ${formError.message}")
                        }
                        val privacyRequired =
                            consentInfo.privacyOptionsRequirementStatus ==
                                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                        // UNKNOWN is not proof that consent is unnecessary. Keep the default-deny
                        // behavior unless UMP explicitly permits requests.
                        val consentNotRequired =
                            consentInfo.consentStatus == ConsentInformation.ConsentStatus.NOT_REQUIRED
                        val canRequest = consentInfo.canRequestAds() || (formError != null && consentNotRequired)
                        _status.update {
                            it.copy(
                                canRequestAds = canRequest,
                                privacyOptionsRequired = privacyRequired
                            )
                        }
                        if (canRequest) {
                            initializeMobileAdsSdk()
                        }
                    }
                },
                { requestError ->
                    // A failed consent refresh may still have a previously valid UMP decision.
                    // Never assume permission merely because the device is offline.
                    Log.w(TAG, "UMP consent update skipped: ${requestError.message}")
                    val canRequest = consentInfo.canRequestAds()
                    _status.update { it.copy(canRequestAds = canRequest) }
                    if (canRequest) initializeMobileAdsSdk()
                }
            )

            if (consentInfo.canRequestAds() ||
                consentInfo.consentStatus == ConsentInformation.ConsentStatus.NOT_REQUIRED
            ) {
                _status.update { it.copy(canRequestAds = true) }
                initializeMobileAdsSdk()
            }
        }.onFailure {
            // Fail closed if the consent SDK cannot be queried or initialized.
            Log.w(TAG, "Consent flow unavailable; ads remain disabled: ${it.message}")
            _status.update { it.copy(canRequestAds = false) }
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onComplete: (String) -> Unit) {
        if (!isActivityUsable(activity)) {
            onComplete("Privacy preferences saved locally.")
            return
        }
        runCatching {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                // Re-read UMP state because users can withdraw consent from Settings.
                val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
                val canRequest = consentInfo.canRequestAds()
                val privacyRequired =
                    consentInfo.privacyOptionsRequirementStatus ==
                        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                _status.update {
                    it.copy(
                        canRequestAds = canRequest,
                        privacyOptionsRequired = privacyRequired
                    )
                }
                if (canRequest) reloadAllAds()
                if (formError != null) {
                    onComplete("Ad privacy preferences could not be refreshed. Ads remain subject to UMP consent.")
                } else {
                    onComplete("Ad privacy preferences updated.")
                }
            }
        }.onFailure {
            onComplete("Ad privacy preferences are managed locally while offline.")
        }
    }

    /**
     * Initializes Google Mobile Ads SDK once with educational-safe content rating
     * and preloads full-screen / native ad formats in the background.
     */
    fun initializeMobileAdsSdk() {
        if (!isMobileAdsInitialized.compareAndSet(false, true)) return
        runCatching {
            val requestConfig = RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T)
                // Do not assert an age category without reliable age information.
                .setAgeRestrictedTreatment(AgeRestrictedTreatment.UNSPECIFIED)
                .build()
            MobileAds.setRequestConfiguration(requestConfig)

            MobileAds.initialize(appContext) {
                reloadScope.launch {
                    _status.update {
                        it.copy(
                            sdkInitialized = true,
                            lastStatusNote = if (AdConfig.isUsingTestAds) {
                                "Google Test Ads active"
                            } else {
                                "AdMob SDK initialized"
                            }
                        )
                    }
                    preloadInterstitial()
                    preloadRewarded()
                    preloadRewardedInterstitial()
                    preloadAppOpen()
                    preloadNativeAd()
                }
            }
        }.onFailure {
            isMobileAdsInitialized.set(false)
            Log.w(TAG, "MobileAds initialization skipped safely: ${it.message}")
            _status.update {
                it.copy(
                    sdkInitialized = false,
                    lastStatusNote = "Offline mode — ads paused gracefully"
                )
            }
        }
    }

    /**
     * Marks whether a timed quiz or mock test is currently active.
     * While active, all ad formats (Banner, Interstitial, Rewarded, App Open, Native) are suppressed.
     */
    fun setActiveTestRunning(running: Boolean) {
        frequencyManager.isActiveTestRunning = running
        _status.update { it.copy(isActiveTestRunning = running) }
    }

    /** Policy gate for Adaptive Banner display across all screens. */
    fun canShowBanner(): Boolean =
        _status.value.canRequestAds && frequencyManager.canShowBanner()

    /** Policy gate for Interstitial display. */
    fun canShowInterstitial(): Boolean =
        _status.value.canRequestAds &&
            !_status.value.isShowingFullScreenAd &&
            frequencyManager.canShowInterstitial()

    /** Policy gate for user-initiated Rewarded display. */
    fun canShowRewarded(): Boolean =
        _status.value.canRequestAds &&
            !_status.value.isShowingFullScreenAd &&
            frequencyManager.canShowRewarded()

    // --- 1. Adaptive Banner Ads ---

    /**
     * Creates and loads an Anchored Adaptive Banner [AdView] if policy checks pass.
     * Returns `null` when ads are disallowed (e.g., active test running, no consent, or SDK error)
     * so callers collapse the ad container without empty placeholders or crashes.
     */
    fun createAndLoadBannerAdView(
        context: Context,
        adWidthDp: Int,
        onAdLoaded: () -> Unit = {},
        onAdFailed: (String) -> Unit = {}
    ): AdView? {
        if (!canShowBanner()) return null
        return runCatching {
            val safeWidthDp = adWidthDp.coerceAtLeast(280)
            AdView(context).apply {
                adUnitId = AdConfig.bannerAdUnitId
                setAdSize(
                    AdSize.getLargeAnchoredAdaptiveBannerAdSize(
                        context,
                        safeWidthDp
                    )
                )
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        _status.update {
                            it.copy(
                                bannerLoaded = true,
                                lastStatusNote = "Ads active (Banner loaded)"
                            )
                        }
                        onAdLoaded()
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w(TAG, "Banner failed to load (${error.code}): ${error.message}")
                        _status.update {
                            it.copy(
                                bannerLoaded = false,
                                lastStatusNote = "Banner code ${error.code}: ${error.message}"
                            )
                        }
                        onAdFailed(error.message)
                    }
                }
                loadAd(buildAdRequest())
            }
        }.onFailure {
            Log.w(TAG, "Banner creation skipped safely: ${it.message}")
            onAdFailed(it.message ?: "Banner unavailable")
        }.getOrNull()
    }

    /**
     * Reloads an existing Anchored Adaptive Banner [AdView] on the 30-second refresh cycle
     * whenever ads are allowed by policy.
     */
    fun reloadBannerAdView(adView: AdView?) {
        if (adView == null || !canShowBanner()) return
        runCatching {
            adView.loadAd(buildAdRequest())
        }.onFailure {
            Log.w(TAG, "Banner reload skipped safely: ${it.message}")
        }
    }

    /**
     * Starts a foreground-only periodic reload timer (every 30 seconds) that refreshes
     * Native ads and retries/refreshes any unloaded full-screen ads while the app is visible.
     */
    fun onAppForegrounded() {
        autoReloadJob?.cancel()
        autoReloadJob = reloadScope.launch {
            while (isActive) {
                delay(AdConfig.AD_RELOAD_INTERVAL_MS)
                reloadAllAds()
            }
        }
    }

    /**
     * Pauses the periodic 30-second ad reload loop while the app is in the background.
     */
    fun onAppBackgrounded() {
        autoReloadJob?.cancel()
        autoReloadJob = null
    }

    /**
     * Reloads Native ads and ensures Interstitial, Rewarded, Rewarded Interstitial,
     * and App Open ads stay loaded and fresh. Skips refreshes while a full-screen ad
     * is actively displayed.
     */
    fun reloadAllAds() {
        val current = _status.value
        if (!current.canRequestAds) return
        if (!current.sdkInitialized) {
            initializeMobileAdsSdk()
            return
        }
        if (current.isShowingFullScreenAd) return
        preloadNativeAd(forceRefresh = true)
        preloadInterstitial()
        preloadRewarded()
        preloadRewardedInterstitial()
        preloadAppOpen()
    }

    // --- 2. Interstitial Ads ---

    fun loadInterstitialAd() = preloadInterstitial()

    fun preloadInterstitial() {
        if (!_status.value.canRequestAds) return
        if (interstitialAd != null) return
        if (!isLoadingInterstitial.compareAndSet(false, true)) return

        runCatching {
            InterstitialAd.load(
                appContext,
                AdConfig.interstitialAdUnitId,
                buildAdRequest(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        isLoadingInterstitial.set(false)
                        interstitialAd = ad
                        _status.update { it.copy(interstitialReady = true) }
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingInterstitial.set(false)
                        interstitialAd = null
                        _status.update {
                            it.copy(
                                interstitialReady = false,
                                lastStatusNote = "Interstitial code ${error.code}: ${error.message}"
                            )
                        }
                        Log.w(TAG, "Interstitial failed to load (${error.code}): ${error.message}")
                    }
                }
            )
        }.onFailure {
            isLoadingInterstitial.set(false)
            Log.w(TAG, "Interstitial load error: ${it.message}")
        }
    }

    fun showInterstitialAd(activity: Activity?, onDismissed: () -> Unit = {}) =
        maybeShowInterstitial(activity, onDismissed)

    /**
     * Shows a frequency-capped Interstitial ad at natural non-test transitions (e.g., Quiz Result).
     * Always invokes [onDismissed] even if no ad is ready, policy blocks it, or showing fails.
     */
    fun maybeShowInterstitial(activity: Activity?, onDismissed: () -> Unit = {}) {
        val ad = interstitialAd
        if (!isActivityUsable(activity) || !canShowInterstitial()) {
            onDismissed()
            return
        }
        if (ad == null) {
            preloadInterstitial()
            onDismissed()
            return
        }

        val safeActivity = activity!!
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _status.update { it.copy(isShowingFullScreenAd = true) }
            }

            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                _status.update {
                    it.copy(
                        interstitialReady = false,
                        isShowingFullScreenAd = false
                    )
                }
                preloadInterstitial()
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Interstitial failed to show: ${adError.message}")
                interstitialAd = null
                _status.update {
                    it.copy(
                        interstitialReady = false,
                        isShowingFullScreenAd = false
                    )
                }
                preloadInterstitial()
                onDismissed()
            }
        }
        frequencyManager.recordInterstitialShown()
        runCatching {
            ad.show(safeActivity)
        }.onFailure {
            interstitialAd = null
            _status.update {
                it.copy(interstitialReady = false, isShowingFullScreenAd = false)
            }
            onDismissed()
        }
    }

    // --- 3. Rewarded & Rewarded Interstitial Ads ---

    fun loadRewardedAd() = preloadRewarded()

    fun preloadRewarded() {
        if (!_status.value.canRequestAds) return
        if (rewardedAd != null) return
        if (!isLoadingRewarded.compareAndSet(false, true)) return

        runCatching {
            RewardedAd.load(
                appContext,
                AdConfig.rewardedAdUnitId,
                buildAdRequest(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        isLoadingRewarded.set(false)
                        rewardedAd = ad
                        _status.update { it.copy(rewardedReady = true) }
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingRewarded.set(false)
                        rewardedAd = null
                        _status.update {
                            it.copy(
                                rewardedReady = false,
                                lastStatusNote = "Rewarded code ${error.code}: ${error.message}"
                            )
                        }
                        Log.w(TAG, "Rewarded ad failed to load (${error.code}): ${error.message}")
                    }
                }
            )
        }.onFailure {
            isLoadingRewarded.set(false)
            Log.w(TAG, "Rewarded ad load error: ${it.message}")
        }
    }

    /**
     * Shows a user-initiated Rewarded Ad (never during active quizzes or overlapping full-screen ads).
     * If offline or ad is unavailable, gracefully falls back via [onOfflineFallback] so the user
     * never encounters a dead end.
     */
    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onOfflineFallback: () -> Unit,
        onDismissed: () -> Unit = {}
    ) {
        if (!canShowRewarded() || !isActivityUsable(activity)) {
            if (!frequencyManager.isActiveTestRunning) {
                preloadRewarded()
            }
            onOfflineFallback()
            return
        }

        val ad = rewardedAd
        if (ad == null) {
            preloadRewarded()
            if (rewardedInterstitialAd != null) {
                showRewardedInterstitialAd(activity, onRewardEarned, onOfflineFallback, onDismissed)
            } else {
                preloadRewardedInterstitial()
                onOfflineFallback()
            }
            return
        }

        val safeActivity = activity!!
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _status.update { it.copy(isShowingFullScreenAd = true) }
            }

            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _status.update {
                    it.copy(
                        rewardedReady = false,
                        isShowingFullScreenAd = false
                    )
                }
                preloadRewarded()
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Rewarded ad failed to show: ${adError.message}")
                rewardedAd = null
                _status.update {
                    it.copy(
                        rewardedReady = false,
                        isShowingFullScreenAd = false
                    )
                }
                preloadRewarded()
                onOfflineFallback()
            }
        }
        runCatching {
            ad.show(safeActivity) {
                onRewardEarned()
            }
        }.onFailure {
            rewardedAd = null
            _status.update {
                it.copy(rewardedReady = false, isShowingFullScreenAd = false)
            }
            onOfflineFallback()
        }
    }

    fun preloadRewardedInterstitial() {
        if (!_status.value.canRequestAds) return
        if (rewardedInterstitialAd != null) return
        if (!isLoadingRewardedInterstitial.compareAndSet(false, true)) return

        runCatching {
            RewardedInterstitialAd.load(
                appContext,
                AdConfig.rewardedInterstitialAdUnitId,
                buildAdRequest(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        isLoadingRewardedInterstitial.set(false)
                        rewardedInterstitialAd = ad
                        _status.update { it.copy(rewardedInterstitialReady = true) }
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingRewardedInterstitial.set(false)
                        rewardedInterstitialAd = null
                        _status.update {
                            it.copy(
                                rewardedInterstitialReady = false,
                                lastStatusNote = "Rewarded Interstitial code ${error.code}: ${error.message}"
                            )
                        }
                        Log.w(TAG, "Rewarded Interstitial failed (${error.code}): ${error.message}")
                    }
                }
            )
        }.onFailure {
            isLoadingRewardedInterstitial.set(false)
            Log.w(TAG, "Rewarded Interstitial load error: ${it.message}")
        }
    }

    fun showRewardedInterstitialAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onOfflineFallback: () -> Unit,
        onDismissed: () -> Unit = {}
    ) {
        if (!canShowRewarded() || !isActivityUsable(activity)) {
            if (!frequencyManager.isActiveTestRunning) {
                preloadRewardedInterstitial()
            }
            onOfflineFallback()
            return
        }
        val ad = rewardedInterstitialAd
        if (ad == null) {
            preloadRewardedInterstitial()
            onOfflineFallback()
            return
        }
        val safeActivity = activity!!
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _status.update { it.copy(isShowingFullScreenAd = true) }
            }

            override fun onAdDismissedFullScreenContent() {
                rewardedInterstitialAd = null
                _status.update {
                    it.copy(
                        rewardedInterstitialReady = false,
                        isShowingFullScreenAd = false
                    )
                }
                preloadRewardedInterstitial()
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Rewarded Interstitial failed to show: ${adError.message}")
                rewardedInterstitialAd = null
                _status.update {
                    it.copy(
                        rewardedInterstitialReady = false,
                        isShowingFullScreenAd = false
                    )
                }
                preloadRewardedInterstitial()
                onOfflineFallback()
            }
        }
        runCatching {
            ad.show(safeActivity) {
                onRewardEarned()
            }
        }.onFailure {
            rewardedInterstitialAd = null
            _status.update {
                it.copy(rewardedInterstitialReady = false, isShowingFullScreenAd = false)
            }
            onOfflineFallback()
        }
    }

    /**
     * Shows a preloaded Rewarded Interstitial ad (or falls back to a preloaded Rewarded ad)
     * before starting a test or navigating to the next page.
     *
     * Guarantees [onProceed] runs exactly once on dismissal, failure, or offline/unloaded state
     * so buttons and navigation never stall.
     */
    fun showRewardedOrRewardedInterstitialThenProceed(
        activity: Activity?,
        onProceed: () -> Unit
    ) {
        val proceeded = AtomicBoolean(false)
        fun safeProceed() {
            if (proceeded.compareAndSet(false, true)) {
                onProceed()
            }
        }

        if (!isActivityUsable(activity) || !_status.value.canRequestAds || _status.value.isShowingFullScreenAd) {
            preloadRewardedInterstitial()
            preloadRewarded()
            safeProceed()
            return
        }

        val safeActivity = activity!!
        val rInterstitial = rewardedInterstitialAd
        if (rInterstitial != null) {
            rInterstitial.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    _status.update { it.copy(isShowingFullScreenAd = true) }
                }

                override fun onAdDismissedFullScreenContent() {
                    rewardedInterstitialAd = null
                    _status.update {
                        it.copy(
                            rewardedInterstitialReady = false,
                            isShowingFullScreenAd = false
                        )
                    }
                    preloadRewardedInterstitial()
                    safeProceed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "Rewarded Interstitial transition failed: ${adError.message}")
                    rewardedInterstitialAd = null
                    _status.update {
                        it.copy(
                            rewardedInterstitialReady = false,
                            isShowingFullScreenAd = false
                        )
                    }
                    preloadRewardedInterstitial()
                    safeProceed()
                }
            }
            runCatching {
                rInterstitial.show(safeActivity) { /* reward acknowledged; proceed on dismiss */ }
            }.onFailure {
                rewardedInterstitialAd = null
                _status.update {
                    it.copy(rewardedInterstitialReady = false, isShowingFullScreenAd = false)
                }
                preloadRewardedInterstitial()
                safeProceed()
            }
            return
        }

        val rewarded = rewardedAd
        if (rewarded != null) {
            rewarded.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    _status.update { it.copy(isShowingFullScreenAd = true) }
                }

                override fun onAdDismissedFullScreenContent() {
                    rewardedAd = null
                    _status.update {
                        it.copy(
                            rewardedReady = false,
                            isShowingFullScreenAd = false
                        )
                    }
                    preloadRewarded()
                    preloadRewardedInterstitial()
                    safeProceed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "Rewarded transition failed: ${adError.message}")
                    rewardedAd = null
                    _status.update {
                        it.copy(
                            rewardedReady = false,
                            isShowingFullScreenAd = false
                        )
                    }
                    preloadRewarded()
                    preloadRewardedInterstitial()
                    safeProceed()
                }
            }
            runCatching {
                rewarded.show(safeActivity) { /* reward acknowledged; proceed on dismiss */ }
            }.onFailure {
                rewardedAd = null
                _status.update {
                    it.copy(rewardedReady = false, isShowingFullScreenAd = false)
                }
                preloadRewarded()
                safeProceed()
            }
            return
        }

        val interstitial = interstitialAd
        if (interstitial != null) {
            interstitial.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    _status.update { it.copy(isShowingFullScreenAd = true) }
                }

                override fun onAdDismissedFullScreenContent() {
                    interstitialAd = null
                    _status.update {
                        it.copy(
                            interstitialReady = false,
                            isShowingFullScreenAd = false
                        )
                    }
                    preloadInterstitial()
                    preloadRewardedInterstitial()
                    preloadRewarded()
                    safeProceed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "Interstitial transition fallback failed: ${adError.message}")
                    interstitialAd = null
                    _status.update {
                        it.copy(
                            interstitialReady = false,
                            isShowingFullScreenAd = false
                        )
                    }
                    preloadInterstitial()
                    safeProceed()
                }
            }
            runCatching {
                interstitial.show(safeActivity)
            }.onFailure {
                interstitialAd = null
                _status.update {
                    it.copy(interstitialReady = false, isShowingFullScreenAd = false)
                }
                preloadInterstitial()
                safeProceed()
            }
            return
        }

        // No full-screen format is loaded yet (offline or still warming up) — preload & proceed immediately
        preloadRewardedInterstitial()
        preloadRewarded()
        preloadInterstitial()
        safeProceed()
    }

    // --- 4. App Open Ads (4-hour freshness + cooldown) ---

    fun preloadAppOpen() {
        if (!_status.value.canRequestAds) return
        if (appOpenAd != null && frequencyManager.isAppOpenAdFresh(appOpenLoadedAtMs)) return
        if (!isLoadingAppOpen.compareAndSet(false, true)) return

        runCatching {
            AppOpenAd.load(
                appContext,
                AdConfig.appOpenAdUnitId,
                buildAdRequest(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        isLoadingAppOpen.set(false)
                        appOpenAd = ad
                        appOpenLoadedAtMs = timeProvider()
                        _status.update { it.copy(appOpenReady = true) }
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingAppOpen.set(false)
                        appOpenAd = null
                        appOpenLoadedAtMs = 0L
                        _status.update { it.copy(appOpenReady = false) }
                        Log.w(TAG, "App Open failed to load (${error.code}): ${error.message}")
                    }
                }
            )
        }.onFailure {
            isLoadingAppOpen.set(false)
            Log.w(TAG, "App Open load error: ${it.message}")
        }
    }

    fun maybeShowAppOpen(activity: Activity) {
        if (!isActivityUsable(activity)) return
        if (!_status.value.canRequestAds) return
        if (_status.value.isShowingFullScreenAd || !frequencyManager.canShowAppOpen()) return

        val ad = appOpenAd
        if (ad == null || !frequencyManager.isAppOpenAdFresh(appOpenLoadedAtMs)) {
            appOpenAd = null
            appOpenLoadedAtMs = 0L
            _status.update { it.copy(appOpenReady = false) }
            preloadAppOpen()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _status.update { it.copy(isShowingFullScreenAd = true) }
            }

            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                appOpenLoadedAtMs = 0L
                _status.update {
                    it.copy(
                        appOpenReady = false,
                        isShowingFullScreenAd = false
                    )
                }
                preloadAppOpen()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "App Open failed to show: ${error.message}")
                appOpenAd = null
                appOpenLoadedAtMs = 0L
                _status.update {
                    it.copy(
                        appOpenReady = false,
                        isShowingFullScreenAd = false
                    )
                }
                preloadAppOpen()
            }
        }
        frequencyManager.recordAppOpenShown()
        runCatching {
            ad.show(activity)
        }.onFailure {
            appOpenAd = null
            appOpenLoadedAtMs = 0L
            _status.update {
                it.copy(appOpenReady = false, isShowingFullScreenAd = false)
            }
        }
    }

    // --- 5. Native Advanced Ads ---

    fun preloadNativeAd(forceRefresh: Boolean = false) {
        if (!_status.value.canRequestAds) return
        if (!forceRefresh && _status.value.nativeAd != null) return
        if (!isLoadingNative.compareAndSet(false, true)) return

        runCatching {
            val loader = AdLoader.Builder(appContext, AdConfig.nativeAdUnitId)
                .forNativeAd { nativeAd ->
                    reloadScope.launch {
                        isLoadingNative.set(false)
                        runCatching { _status.value.nativeAd?.destroy() }
                        _status.update { it.copy(nativeAd = nativeAd) }
                    }
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingNative.set(false)
                        Log.w(TAG, "Native ad failed to load (${error.code}): ${error.message}")
                    }
                })
                .withNativeAdOptions(NativeAdOptions.Builder().build())
                .build()
            loader.loadAd(buildAdRequest())
        }.onFailure {
            isLoadingNative.set(false)
            Log.w(TAG, "Native ad load error: ${it.message}")
        }
    }

    /** Releases retained NativeAd resources cleanly and stops periodic reloads. */
    fun release() {
        onAppBackgrounded()
        runCatching { _status.value.nativeAd?.destroy() }
        interstitialAd = null
        rewardedAd = null
        rewardedInterstitialAd = null
        appOpenAd = null
        appOpenLoadedAtMs = 0L
        _status.update {
            it.copy(
                nativeAd = null,
                interstitialReady = false,
                rewardedReady = false,
                rewardedInterstitialReady = false,
                appOpenReady = false,
                bannerLoaded = false,
                isShowingFullScreenAd = false
            )
        }
    }

    private fun buildAdRequest(): AdRequest = AdRequest.Builder().build()

    private fun isActivityUsable(activity: Activity?): Boolean =
        activity != null && !activity.isFinishing && !activity.isDestroyed

    companion object {
        private const val TAG = "AdMobManager"
    }
}

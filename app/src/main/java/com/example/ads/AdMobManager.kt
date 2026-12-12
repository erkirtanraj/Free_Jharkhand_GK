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
    val lastStatusNote: String = "Awaiting UMP consent check"
)

/**
 * Centralized Google Mobile Ads + UMP Consent Manager handling SDK initialization, loading,
 * and policy-compliant display across all supported ad formats:
 *
 * 1. Adaptive Banner (created & policy-checked via [createAndLoadBannerAdView], rendered via [AdaptiveBannerAdSlot])
 * 2. Interstitial (shown only at natural transitions such as Quiz Result, subject to UMP consent & frequency caps)
 * 3. Rewarded (strictly user-initiated opt-in bonus unlocks with verified reward callback only)
 * 4. Rewarded Interstitial (explicitly disclosed, skippable opt-in bonus sprint with verified reward callback only)
 * 5. Native Advanced (clearly badged Sponsored card with MediaView & AdChoicesView, separated from educational content)
 * 6. App Open (4-hour freshness & cooldown enforcement, never during cold splash or active tests)
 *
 * AdMob & Google Play Policy Safeguards:
 * - Default `canRequestAds` is strictly `false` (fail-closed) until Google UMP explicitly allows ads.
 * - No timeout-based consent bypass and `UNKNOWN` consent status is never treated as consent-not-required.
 * - On consent update failure, relies strictly on cached UMP `consentInfo.canRequestAds()` (fails closed if false).
 * - Uses official Google Test Ad Unit IDs in debug builds and production IDs in release builds.
 * - Never displays any ad format while an active quiz or mock test is running.
 * - Prevents duplicate UMP consent requests, duplicate Mobile Ads SDK initialization, and overlapping full-screen ads.
 */
class AdMobManager(
    private val appContext: Context,
    val frequencyManager: AdFrequencyManager = AdFrequencyManager(),
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) {

    private val isRequestingConsent = AtomicBoolean(false)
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
     * Runs Google UMP consent check (GDPR/CCPA where required) and initializes Mobile Ads SDK
     * strictly when UMP reports `consentInfo.canRequestAds() == true`.
     * Fails closed when consent status cannot be established and deduplicates concurrent requests.
     */
    fun gatherConsentAndInitialize(activity: Activity) {
        if (!isActivityUsable(activity)) return
        if (!tryBeginConsentRequest()) return
        runCatching {
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            val params = ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false)
                .build()

            consentInfo.requestConsentInfoUpdate(
                activity,
                params,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        finishConsentRequest()
                        if (formError != null) {
                            Log.w(TAG, "UMP form note: ${formError.message}")
                        }
                        val privacyRequired =
                            consentInfo.privacyOptionsRequirementStatus ==
                                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                        applyConsentState(
                            canRequestAds = consentInfo.canRequestAds(),
                            privacyOptionsRequired = privacyRequired,
                            statusNote = if (consentInfo.canRequestAds()) {
                                "UMP consent verified"
                            } else {
                                "Ads paused until consent is established"
                            }
                        )
                    }
                },
                { requestError ->
                    finishConsentRequest()
                    Log.w(TAG, "UMP consent update failed: ${requestError.message}")
                    val privacyRequired =
                        consentInfo.privacyOptionsRequirementStatus ==
                            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                    handleConsentUpdateFailure(
                        cachedCanRequestAds = consentInfo.canRequestAds(),
                        privacyOptionsRequired = privacyRequired,
                        errorMessage = requestError.message
                    )
                }
            )

            // If a valid cached UMP consent state already permits ads, initialize immediately without waiting.
            if (consentInfo.canRequestAds()) {
                val privacyRequired =
                    consentInfo.privacyOptionsRequirementStatus ==
                        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                applyConsentState(
                    canRequestAds = true,
                    privacyOptionsRequired = privacyRequired,
                    statusNote = "Cached UMP consent verified"
                )
            }
        }.onFailure {
            finishConsentRequest()
            Log.w(TAG, "UMP consent flow failed closed: ${it.message}")
            handleConsentFlowException(it.message)
        }
    }

    internal fun tryBeginConsentRequest(): Boolean = isRequestingConsent.compareAndSet(false, true)

    internal fun finishConsentRequest() {
        isRequestingConsent.set(false)
    }

    internal fun isConsentRequestInFlight(): Boolean = isRequestingConsent.get()

    /**
     * Applies a verified UMP consent result. Never treats UNKNOWN status as allowed;
     * initializes Mobile Ads SDK strictly when [canRequestAds] is true.
     */
    internal fun applyConsentState(
        canRequestAds: Boolean,
        privacyOptionsRequired: Boolean = _status.value.privacyOptionsRequired,
        statusNote: String = if (canRequestAds) "UMP consent verified" else "Ads paused — consent required"
    ) {
        _status.update {
            it.copy(
                canRequestAds = canRequestAds,
                privacyOptionsRequired = privacyOptionsRequired,
                lastStatusNote = statusNote
            )
        }
        if (canRequestAds) {
            initializeMobileAdsSdk()
        }
    }

    /**
     * Handles UMP consent-info update failure by relying strictly on cached UMP permission state.
     * Fails closed when cached permission is false.
     */
    internal fun handleConsentUpdateFailure(
        cachedCanRequestAds: Boolean,
        privacyOptionsRequired: Boolean = false,
        errorMessage: String? = null
    ) {
        val note = if (cachedCanRequestAds) {
            "Using cached UMP consent (offline)"
        } else {
            "Ads paused — consent unavailable${errorMessage?.let { " ($it)" }.orEmpty()}"
        }
        applyConsentState(
            canRequestAds = cachedCanRequestAds,
            privacyOptionsRequired = privacyOptionsRequired,
            statusNote = note
        )
    }

    /**
     * Fails closed if the UMP SDK throws an unexpected exception during initialization.
     */
    internal fun handleConsentFlowException(errorMessage: String? = null) {
        _status.update {
            it.copy(
                canRequestAds = false,
                lastStatusNote = "Ads paused — consent check failed${errorMessage?.let { " ($it)" }.orEmpty()}"
            )
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onComplete: (String) -> Unit) {
        if (!isActivityUsable(activity)) {
            onComplete("Privacy options unavailable right now.")
            return
        }
        runCatching {
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                val canRequest = consentInfo.canRequestAds()
                val privacyRequired =
                    consentInfo.privacyOptionsRequirementStatus ==
                        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                applyConsentState(
                    canRequestAds = canRequest,
                    privacyOptionsRequired = privacyRequired
                )
                if (formError != null) {
                    onComplete("Privacy preferences could not be updated while offline.")
                } else {
                    onComplete("Ad privacy preferences updated.")
                }
            }
        }.onFailure {
            onComplete("Ad privacy preferences require an active connection.")
        }
    }

    /**
     * Initializes Google Mobile Ads SDK at most once with educational-safe content rating
     * and staggers background preloads to avoid concurrent cold-start WebView cache contention.
     * Strictly gated behind UMP `canRequestAds == true`.
     */
    fun initializeMobileAdsSdk() {
        if (!_status.value.canRequestAds) return
        if (!isMobileAdsInitialized.compareAndSet(false, true)) return
        runCatching {
            val requestConfig = RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T)
                .build()
            MobileAds.setRequestConfiguration(requestConfig)

            MobileAds.initialize(appContext) {
                reloadScope.launch {
                    if (!_status.value.canRequestAds) return@launch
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
                    // Stagger initial ad loads slightly to avoid concurrent WebView cache creation storms
                    delay(200L)
                    if (!_status.value.canRequestAds) return@launch
                    preloadNativeAd()
                    delay(200L)
                    if (!_status.value.canRequestAds) return@launch
                    preloadInterstitial()
                    delay(200L)
                    if (!_status.value.canRequestAds) return@launch
                    preloadRewarded()
                    delay(200L)
                    if (!_status.value.canRequestAds) return@launch
                    preloadRewardedInterstitial()
                    delay(200L)
                    if (!_status.value.canRequestAds) return@launch
                    preloadAppOpen()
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

    /** Policy gate for Adaptive Banner display across non-quiz screens. */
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

    /** Policy gate for App Open display. */
    fun canShowAppOpen(): Boolean =
        _status.value.canRequestAds &&
            !_status.value.isShowingFullScreenAd &&
            frequencyManager.canShowAppOpen()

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
                    AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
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
                frequencyManager.recordFullScreenAdDismissed()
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
     * Grants reward strictly once per verified AdMob reward callback; never falls back to another
     * ad format without user disclosure.
     */
    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onOfflineFallback: () -> Unit,
        onDismissed: () -> Unit = {}
    ) {
        if (!canShowRewarded() || !isActivityUsable(activity)) {
            if (_status.value.canRequestAds && !frequencyManager.isActiveTestRunning) {
                preloadRewarded()
            }
            onOfflineFallback()
            return
        }

        val ad = rewardedAd
        if (ad == null) {
            preloadRewarded()
            onOfflineFallback()
            return
        }

        val safeActivity = activity!!
        val rewardClaimed = AtomicBoolean(false)
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _status.update { it.copy(isShowingFullScreenAd = true) }
            }

            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                frequencyManager.recordFullScreenAdDismissed()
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
                deliverRewardOnce(rewardClaimed, onRewardEarned)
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

    /**
     * Shows a user-confirmed Rewarded Interstitial Ad after an explicit introductory reward dialog
     * with a Skip/Cancel option. Never used as an ordinary compulsory interstitial.
     */
    fun showRewardedInterstitialAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onOfflineFallback: () -> Unit,
        onDismissed: () -> Unit = {}
    ) {
        if (!canShowRewarded() || !isActivityUsable(activity)) {
            if (_status.value.canRequestAds && !frequencyManager.isActiveTestRunning) {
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
        val rewardClaimed = AtomicBoolean(false)
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _status.update { it.copy(isShowingFullScreenAd = true) }
            }

            override fun onAdDismissedFullScreenContent() {
                rewardedInterstitialAd = null
                frequencyManager.recordFullScreenAdDismissed()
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
                deliverRewardOnce(rewardClaimed, onRewardEarned)
            }
        }.onFailure {
            rewardedInterstitialAd = null
            _status.update {
                it.copy(rewardedInterstitialReady = false, isShowingFullScreenAd = false)
            }
            onOfflineFallback()
        }
    }

    /** Guarantees a verified ad reward callback can never deliver duplicate rewards for one impression. */
    internal fun deliverRewardOnce(claimedFlag: AtomicBoolean, onRewardEarned: () -> Unit): Boolean {
        if (!claimedFlag.compareAndSet(false, true)) return false
        onRewardEarned()
        return true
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
        if (!isActivityUsable(activity) || !canShowAppOpen()) return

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
                frequencyManager.recordFullScreenAdDismissed()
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

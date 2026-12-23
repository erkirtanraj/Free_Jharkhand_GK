package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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
 * Orchestrates Google Mobile Ads + fail-closed UMP Consent across all ad formats:
 * - [InterstitialAdManager] (app-level singleton with N-1 lookahead prefetching & dual-gate control)
 * - [AppOpenAdManager] (4h freshness + 4h cooldown)
 * - [RewardedAdManager] (Rewarded + Rewarded Interstitial fallback)
 * - [NativeAdManager] (Native Advanced ads)
 * - [BannerAdManager] (Anchored Adaptive Banner ads)
 * - [ClickTrackingManager], [AdPreloadManager], [AdLifecycleManager]
 *
 * Strictly fail-closed: MobileAds SDK is never initialized on the main thread during cold start
 * and never initialized or queried before UMP confirms `canRequestAds()`.
 * Interstitial ads are NEVER preloaded on application launch.
 */
class AdMobManager(
    private val appContext: Context,
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
    private val sdkInitializer: (Context, () -> Unit) -> Unit = { ctx, onReady ->
        MobileAds.initialize(ctx) { onReady() }
    },
    preloadConfig: AdPreloadConfig = AdPreloadConfig(),
    val analyticsLogger: AdAnalyticsLogger = LogcatAdAnalyticsLogger()
) {
    val frequencyManager = AdFrequencyManager(timeProvider = timeProvider)
    val clickTrackingManager = ClickTrackingManager(
        initialConfig = preloadConfig,
        timeProvider = timeProvider,
        logger = analyticsLogger
    )
    val preloadManager = AdPreloadManager(
        appContext = appContext,
        config = preloadConfig,
        logger = analyticsLogger
    )
    val lifecycleManager = AdLifecycleManager(frequencyManager = frequencyManager)

    private val isShowingFullScreenAd = AtomicBoolean(false)
    private val isConsentGatherInFlight = AtomicBoolean(false)
    private val isMobileAdsInitialized = AtomicBoolean(false)
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _status = MutableStateFlow(AdStatusState())
    val status: StateFlow<AdStatusState> = _status.asStateFlow()

    /**
     * App-level singleton Interstitial manager — holds zero Activity or Context references.
     */
    val interstitialAdManager: InterstitialAdManager = InterstitialAdManager.getInstance()

    val appOpenAdManager = AppOpenAdManager(
        appContext = appContext,
        preloadManager = preloadManager,
        frequencyManager = frequencyManager,
        clickTrackingManager = clickTrackingManager,
        isShowingFullScreenAd = isShowingFullScreenAd,
        config = preloadConfig,
        timeProvider = timeProvider,
        logger = analyticsLogger
    )

    val rewardedAdManager = RewardedAdManager(
        appContext = appContext,
        preloadManager = preloadManager,
        frequencyManager = frequencyManager,
        clickTrackingManager = clickTrackingManager,
        isShowingFullScreenAd = isShowingFullScreenAd,
        config = preloadConfig,
        timeProvider = timeProvider,
        logger = analyticsLogger,
        canLoadAdsProvider = ::canLoadOrShowAds
    )

    val nativeAdManager = NativeAdManager(
        appContext = appContext,
        preloadManager = preloadManager,
        clickTrackingManager = clickTrackingManager,
        config = preloadConfig,
        timeProvider = timeProvider,
        logger = analyticsLogger,
        canLoadAdsProvider = ::canLoadOrShowAds
    )

    val bannerAdManager = BannerAdManager(
        preloadManager = preloadManager,
        lifecycleManager = lifecycleManager,
        timeProvider = timeProvider,
        logger = analyticsLogger
    )

    init {
        preloadManager.setCanRequestAdsProvider(::canLoadOrShowAds)
        interstitialAdManager.initialize(
            sharedShowingFullScreenAd = isShowingFullScreenAd,
            canRequestAdsProvider = ::canLoadOrShowAds,
            isAppActiveProvider = { lifecycleManager.isAppInForeground },
            isNetworkAvailableProvider = { preloadManager.isNetworkAvailable() },
            isScreenEligibleProvider = { route ->
                !frequencyManager.isActiveTestRunning &&
                    (route == null || route !in InterstitialAdManager.DEFAULT_INELIGIBLE_ROUTES)
            }
        )
        clickTrackingManager.setOnPreloadRequestedListener { placement ->
            // Interstitial prefetching is strictly owned by InterstitialAdManager.handleNavigationClick()
            if (placement != AdPlacement.INTERSTITIAL_RESULT) {
                preloadManager.requestPreload(placement, reason = "n_minus_1_click")
            }
        }
        lifecycleManager.addListener(object : AdLifecycleManager.LifecycleListener {
            override fun onAppForegrounded(activity: Activity?, currentRoute: String?) {
                if (!lifecycleManager.isRouteBlockedForAppOpen(currentRoute) && activity != null) {
                    appOpenAdManager.showIfAvailable(activity)
                }
            }
        })
        observeManagerStates()
    }

    private fun observeManagerStates() {
        stateScope.launch {
            interstitialAdManager.isReady.collect { ready ->
                _status.value = _status.value.copy(interstitialReady = ready)
            }
        }
        stateScope.launch {
            appOpenAdManager.isReady.collect { ready ->
                _status.value = _status.value.copy(appOpenReady = ready)
            }
        }
        stateScope.launch {
            rewardedAdManager.isRewardedReady.collect { ready ->
                _status.value = _status.value.copy(rewardedReady = ready)
            }
        }
        stateScope.launch {
            rewardedAdManager.isFallbackReady.collect { ready ->
                _status.value = _status.value.copy(rewardedInterstitialReady = ready)
            }
        }
        stateScope.launch {
            rewardedAdManager.isLoadingRewarded.collect { loading ->
                _status.value = _status.value.copy(isLoadingRewardedAd = loading)
            }
        }
        stateScope.launch {
            nativeAdManager.nativeAd.collect { ad ->
                _status.value = _status.value.copy(nativeAd = ad)
            }
        }
    }

    fun updatePreloadConfig(newConfig: AdPreloadConfig) {
        clickTrackingManager.updateConfig(newConfig)
    }

    fun isPlacementAdReady(placement: AdPlacement): Boolean = when (placement) {
        AdPlacement.INTERSTITIAL_RESULT -> interstitialAdManager.isAdReadyAndFresh()
        AdPlacement.APP_OPEN -> appOpenAdManager.isAdReadyAndFresh()
        AdPlacement.REWARDED_TEST_START, AdPlacement.REWARDED_BONUS ->
            rewardedAdManager.isRewardedReadyAndFresh()
        AdPlacement.REWARDED_INTERSTITIAL_FALLBACK ->
            rewardedAdManager.isFallbackReadyAndFresh()
        AdPlacement.NATIVE_FEED -> nativeAdManager.isAdReadyAndFresh()
        AdPlacement.BANNER_ANCHORED -> false
    }

    /**
     * Single public navigation entry point for the singleton [InterstitialAdManager].
     * Non-blocking: displays if all dual gates pass, otherwise navigates immediately.
     */
    fun handleInterstitialNavigationClick(
        activity: Activity?,
        currentRoute: String? = lifecycleManager.currentRoute,
        onNavigate: () -> Unit
    ) {
        interstitialAdManager.handleNavigationClick(
            activity = activity,
            currentRoute = currentRoute,
            onNavigate = onNavigate
        )
    }

    fun recordEligibleClick(placement: AdPlacement): ClickEvaluation {
        return clickTrackingManager.recordEligibleClick(
            placement = placement,
            isAdReady = isPlacementAdReady(placement)
        )
    }

    fun recordEligibleNavigationClick(
        placements: Collection<AdPlacement>
    ): Map<AdPlacement, ClickEvaluation> {
        return clickTrackingManager.recordEligibleNavigationClick(
            placements = placements,
            readinessProvider = ::isPlacementAdReady
        )
    }

    fun gatherConsentAndInitialize(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        if (!isConsentGatherInFlight.compareAndSet(false, true)) return

        runCatching {
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)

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
            preloadManager.stopNetworkMonitoring()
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
                    preloadManager.startNetworkMonitoring()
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
                            // Never preload Interstitial on app launch — only N-1 navigation triggers load it.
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
        lifecycleManager.setActiveTestRunning(running)
        clickTrackingManager.setCriticalInteractionActive(running)
    }

    private fun canLoadOrShowAds(): Boolean {
        val current = _status.value
        return current.canRequestAds && current.sdkInitialized
    }

    private fun clearCachedAds() {
        interstitialAdManager.clear()
        appOpenAdManager.clear()
        rewardedAdManager.clear()
        nativeAdManager.clear()
        bannerAdManager.destroyAll()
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
        interstitialAdManager.loadAd(appContext)
    }

    fun maybeShowInterstitial(activity: Activity?, onDismissed: () -> Unit = {}) {
        if (!canLoadOrShowAds()) {
            onDismissed()
            return
        }
        interstitialAdManager.showIfReady(
            activity = activity,
            currentRoute = lifecycleManager.currentRoute,
            onDismissed = onDismissed
        )
    }

    fun preloadRewarded() {
        if (!canLoadOrShowAds()) return
        rewardedAdManager.preloadRewarded()
    }

    fun preloadRewardedInterstitial() {
        if (!canLoadOrShowAds()) return
        rewardedAdManager.preloadRewardedInterstitial()
    }

    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onOfflineFallback: () -> Unit
    ) {
        rewardedAdManager.showRewardedBonusAd(activity, onRewardEarned, onOfflineFallback)
    }

    fun showRewardedInterstitialAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onOfflineFallback: () -> Unit
    ) {
        rewardedAdManager.showRewardedInterstitialBonusAd(activity, onRewardEarned, onOfflineFallback)
    }

    fun loadAndShowRewardedAdForTest(
        activity: Activity?,
        onLoadingChanged: (Boolean) -> Unit = {},
        onAdCompletedStartTest: () -> Unit,
        onAdDismissedIncomplete: () -> Unit,
        onAdUnavailableFallback: () -> Unit
    ) {
        rewardedAdManager.loadAndShowRewardedAdForTest(
            activity = activity,
            onLoadingChanged = onLoadingChanged,
            onAdCompletedStartTest = onAdCompletedStartTest,
            onAdDismissedIncomplete = onAdDismissedIncomplete,
            onAdUnavailableFallback = onAdUnavailableFallback
        )
    }

    fun preloadAppOpen() {
        if (!canLoadOrShowAds()) return
        appOpenAdManager.preload()
    }

    fun maybeShowAppOpen(activity: Activity) {
        if (!canLoadOrShowAds()) return
        appOpenAdManager.showIfAvailable(activity)
    }

    fun preloadNativeAd() {
        if (!canLoadOrShowAds()) return
        nativeAdManager.preload()
    }

    fun release() {
        clearCachedAds()
        bannerAdManager.release()
        preloadManager.release()
        backgroundScope.cancel()
        stateScope.cancel()
    }

    companion object {
        private const val TAG = "AdMobManager"
    }
}

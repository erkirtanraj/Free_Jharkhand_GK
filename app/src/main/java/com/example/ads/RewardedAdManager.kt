package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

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
 * Manages Google AdMob Rewarded Ads and Rewarded Interstitial fallback ads with:
 * - Single-flight loading & exponential backoff retries via [AdPreloadManager]
 * - Cache TTL expiration handling (default 1 hour)
 * - Strict reward-earned + dismissed gating via [RewardedAdCompletionTracker]
 * - Automatic reload after dismissal & N-1 click counter reset
 */
class RewardedAdManager(
    private val appContext: Context,
    private val preloadManager: AdPreloadManager,
    private val frequencyManager: AdFrequencyManager,
    private val clickTrackingManager: ClickTrackingManager,
    private val isShowingFullScreenAd: AtomicBoolean,
    private val config: AdPreloadConfig = AdPreloadConfig(),
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
    private val logger: AdAnalyticsLogger = LogcatAdAnalyticsLogger(),
    private val rewardedAdUnitIdProvider: () -> String = { AdConfig.rewardedAdUnitId },
    private val rewardedInterstitialAdUnitIdProvider: () -> String = { AdConfig.rewardedInterstitialAdUnitId },
    private val canLoadAdsProvider: () -> Boolean = { false }
) {
    private val rewardedPlacement = AdPlacement.REWARDED_TEST_START
    private val fallbackPlacement = AdPlacement.REWARDED_INTERSTITIAL_FALLBACK
    private val mainHandler = Handler(Looper.getMainLooper())
    private val isPreparingForTest = AtomicBoolean(false)

    @Volatile
    private var rewardedAd: RewardedAd? = null

    @Volatile
    private var rewardedLoadTimestampMs: Long = 0L

    @Volatile
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null

    @Volatile
    private var fallbackLoadTimestampMs: Long = 0L

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    private val _isFallbackReady = MutableStateFlow(false)
    val isFallbackReady: StateFlow<Boolean> = _isFallbackReady.asStateFlow()

    private val _isLoadingRewarded = MutableStateFlow(false)
    val isLoadingRewarded: StateFlow<Boolean> = _isLoadingRewarded.asStateFlow()

    init {
        preloadManager.registerLoader(rewardedPlacement) { preloadRewarded() }
        preloadManager.registerLoader(AdPlacement.REWARDED_BONUS) { preloadRewarded() }
        preloadManager.registerLoader(fallbackPlacement) { preloadRewardedInterstitial() }
    }

    fun isRewardedReadyAndFresh(): Boolean {
        val ad = rewardedAd ?: return false
        if (rewardedLoadTimestampMs == 0L) return false
        val isFresh = (timeProvider() - rewardedLoadTimestampMs) < config.rewardedMaxAgeMs
        if (!isFresh) {
            logger.onAdExpired(rewardedPlacement)
            rewardedAd = null
            rewardedLoadTimestampMs = 0L
            _isRewardedReady.value = false
            clickTrackingManager.resetPreloadTrigger(rewardedPlacement)
            preloadManager.requestPreload(rewardedPlacement, reason = "expired_refresh")
            return false
        }
        return ad != null
    }

    fun isFallbackReadyAndFresh(): Boolean {
        val ad = rewardedInterstitialAd ?: return false
        if (fallbackLoadTimestampMs == 0L) return false
        val isFresh = (timeProvider() - fallbackLoadTimestampMs) < config.rewardedMaxAgeMs
        if (!isFresh) {
            logger.onAdExpired(fallbackPlacement)
            rewardedInterstitialAd = null
            fallbackLoadTimestampMs = 0L
            _isFallbackReady.value = false
            return false
        }
        return ad != null
    }

    fun preloadRewarded() {
        if (isRewardedReadyAndFresh()) {
            _isRewardedReady.value = true
            return
        }
        if (!preloadManager.tryBeginLoad(rewardedPlacement)) return

        val startedAt = timeProvider()
        runCatching {
            RewardedAd.load(
                appContext,
                rewardedAdUnitIdProvider(),
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        if (!canLoadAdsProvider()) {
                            preloadManager.resetPlacement(rewardedPlacement)
                            return
                        }
                        rewardedAd = ad
                        rewardedLoadTimestampMs = timeProvider()
                        _isRewardedReady.value = true
                        preloadManager.markLoadSuccess(rewardedPlacement, timeProvider() - startedAt)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        rewardedLoadTimestampMs = 0L
                        _isRewardedReady.value = false
                        clickTrackingManager.resetPreloadTrigger(rewardedPlacement)
                        preloadManager.markLoadFailure(
                            placement = rewardedPlacement,
                            errorCode = error.code,
                            errorMessage = error.message
                        ) { preloadRewarded() }
                    }
                }
            )
        }.onFailure { throwable ->
            rewardedAd = null
            rewardedLoadTimestampMs = 0L
            _isRewardedReady.value = false
            clickTrackingManager.resetPreloadTrigger(rewardedPlacement)
            preloadManager.markLoadFailure(
                placement = rewardedPlacement,
                errorCode = -1,
                errorMessage = throwable.message ?: "rewarded_load_exception"
            ) { preloadRewarded() }
        }
    }

    fun preloadRewardedInterstitial() {
        if (isFallbackReadyAndFresh()) {
            _isFallbackReady.value = true
            return
        }
        if (!preloadManager.tryBeginLoad(fallbackPlacement)) return

        val startedAt = timeProvider()
        runCatching {
            RewardedInterstitialAd.load(
                appContext,
                rewardedInterstitialAdUnitIdProvider(),
                AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        if (!canLoadAdsProvider()) {
                            preloadManager.resetPlacement(fallbackPlacement)
                            return
                        }
                        rewardedInterstitialAd = ad
                        fallbackLoadTimestampMs = timeProvider()
                        _isFallbackReady.value = true
                        preloadManager.markLoadSuccess(fallbackPlacement, timeProvider() - startedAt)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedInterstitialAd = null
                        fallbackLoadTimestampMs = 0L
                        _isFallbackReady.value = false
                        preloadManager.markLoadFailure(
                            placement = fallbackPlacement,
                            errorCode = error.code,
                            errorMessage = error.message
                        ) { preloadRewardedInterstitial() }
                    }
                }
            )
        }.onFailure { throwable ->
            rewardedInterstitialAd = null
            fallbackLoadTimestampMs = 0L
            _isFallbackReady.value = false
            preloadManager.markLoadFailure(
                placement = fallbackPlacement,
                errorCode = -1,
                errorMessage = throwable.message ?: "rewarded_interstitial_load_exception"
            ) { preloadRewardedInterstitial() }
        }
    }

    fun showRewardedBonusAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onOfflineFallback: () -> Unit
    ) {
        if (!canLoadAdsProvider() || frequencyManager.isActiveTestRunning) {
            onOfflineFallback()
            return
        }
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            preloadRewarded()
            onOfflineFallback()
            return
        }
        if (!isRewardedReadyAndFresh()) {
            preloadRewarded()
            if (isFallbackReadyAndFresh()) {
                showRewardedInterstitialBonusAd(activity, onRewardEarned, onOfflineFallback)
            } else {
                preloadRewardedInterstitial()
                onOfflineFallback()
            }
            return
        }
        val ad = rewardedAd ?: run {
            onOfflineFallback()
            return
        }
        if (!isShowingFullScreenAd.compareAndSet(false, true)) {
            onOfflineFallback()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdImpression() {
                logger.onAdImpression(AdPlacement.REWARDED_BONUS)
            }

            override fun onAdClicked() {
                logger.onAdClicked(AdPlacement.REWARDED_BONUS)
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd.set(false)
                rewardedAd = null
                rewardedLoadTimestampMs = 0L
                _isRewardedReady.value = false
                clickTrackingManager.resetAfterAdDisplay(rewardedPlacement)
                logger.onAdDismissed(AdPlacement.REWARDED_BONUS)
                logger.onAdReloadInitiated(rewardedPlacement, "post_dismiss_bonus")
                preloadRewarded()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd.set(false)
                rewardedAd = null
                rewardedLoadTimestampMs = 0L
                _isRewardedReady.value = false
                logger.onAdFailedToLoad(rewardedPlacement, adError.code, adError.message, false, 0L)
                onOfflineFallback()
            }
        }
        runCatching {
            ad.show(activity) { onRewardEarned() }
        }.onFailure {
            isShowingFullScreenAd.set(false)
            rewardedAd = null
            rewardedLoadTimestampMs = 0L
            _isRewardedReady.value = false
            onOfflineFallback()
        }
    }

    fun showRewardedInterstitialBonusAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onOfflineFallback: () -> Unit
    ) {
        if (!canLoadAdsProvider() || frequencyManager.isActiveTestRunning) {
            onOfflineFallback()
            return
        }
        if (activity == null || activity.isFinishing || activity.isDestroyed || !isFallbackReadyAndFresh()) {
            preloadRewardedInterstitial()
            onOfflineFallback()
            return
        }
        val ad = rewardedInterstitialAd ?: run {
            onOfflineFallback()
            return
        }
        if (!isShowingFullScreenAd.compareAndSet(false, true)) {
            onOfflineFallback()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdImpression() {
                logger.onAdImpression(fallbackPlacement)
            }

            override fun onAdClicked() {
                logger.onAdClicked(fallbackPlacement)
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd.set(false)
                rewardedInterstitialAd = null
                fallbackLoadTimestampMs = 0L
                _isFallbackReady.value = false
                logger.onAdDismissed(fallbackPlacement)
                logger.onAdReloadInitiated(fallbackPlacement, "post_dismiss_bonus")
                preloadRewardedInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd.set(false)
                rewardedInterstitialAd = null
                fallbackLoadTimestampMs = 0L
                _isFallbackReady.value = false
                onOfflineFallback()
            }
        }
        runCatching {
            ad.show(activity) { onRewardEarned() }
        }.onFailure {
            isShowingFullScreenAd.set(false)
            rewardedInterstitialAd = null
            fallbackLoadTimestampMs = 0L
            _isFallbackReady.value = false
            onOfflineFallback()
        }
    }

    fun loadAndShowRewardedAdForTest(
        activity: Activity?,
        onLoadingChanged: (Boolean) -> Unit = {},
        onAdCompletedStartTest: () -> Unit,
        onAdDismissedIncomplete: () -> Unit,
        onAdUnavailableFallback: () -> Unit
    ) {
        if (!canLoadAdsProvider() ||
            frequencyManager.isActiveTestRunning ||
            activity == null ||
            activity.isFinishing ||
            activity.isDestroyed
        ) {
            onAdUnavailableFallback()
            return
        }

        if (isShowingFullScreenAd.get()) return
        if (!isPreparingForTest.compareAndSet(false, true)) return

        if (isRewardedReadyAndFresh()) {
            val cached = rewardedAd
            if (cached != null) {
                isPreparingForTest.set(false)
                presentRewardedForTest(
                    ad = cached,
                    activity = activity,
                    onAdCompletedStartTest = onAdCompletedStartTest,
                    onAdDismissedIncomplete = onAdDismissedIncomplete,
                    onAdUnavailableFallback = onAdUnavailableFallback
                )
                return
            }
        }

        if (!preloadManager.isNetworkAvailable()) {
            isPreparingForTest.set(false)
            logger.onAdSkipped(rewardedPlacement, "offline_fallback_start_test")
            onAdUnavailableFallback()
            return
        }

        _isLoadingRewarded.value = true
        onLoadingChanged(true)
        val startedAt = timeProvider()
        logger.onAdRequestInitiated(rewardedPlacement, attempt = 1)

        val handled = AtomicBoolean(false)
        val timeoutRunnable = Runnable {
            if (!handled.compareAndSet(false, true)) return@Runnable
            _isLoadingRewarded.value = false
            onLoadingChanged(false)
            isPreparingForTest.set(false)
            if (isFallbackReadyAndFresh() && !activity.isFinishing && !activity.isDestroyed && canLoadAdsProvider()) {
                rewardedInterstitialAd?.let { fallback ->
                    presentFallbackForTest(
                        ad = fallback,
                        activity = activity,
                        onAdCompletedStartTest = onAdCompletedStartTest,
                        onAdDismissedIncomplete = onAdDismissedIncomplete,
                        onAdUnavailableFallback = onAdUnavailableFallback
                    )
                    return@Runnable
                }
            }
            onAdUnavailableFallback()
        }
        mainHandler.postDelayed(timeoutRunnable, config.rewardedLoadTimeoutMs)

        runCatching {
            RewardedAd.load(
                appContext,
                rewardedAdUnitIdProvider(),
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        if (!handled.compareAndSet(false, true)) {
                            if (canLoadAdsProvider()) {
                                rewardedAd = ad
                                rewardedLoadTimestampMs = timeProvider()
                                _isRewardedReady.value = true
                                preloadManager.markLoadSuccess(rewardedPlacement, timeProvider() - startedAt)
                            }
                            return
                        }
                        mainHandler.removeCallbacks(timeoutRunnable)
                        _isLoadingRewarded.value = false
                        onLoadingChanged(false)
                        isPreparingForTest.set(false)

                        if (!canLoadAdsProvider() || activity.isFinishing || activity.isDestroyed) {
                            return
                        }
                        rewardedAd = ad
                        rewardedLoadTimestampMs = timeProvider()
                        _isRewardedReady.value = true
                        preloadManager.markLoadSuccess(rewardedPlacement, timeProvider() - startedAt)
                        presentRewardedForTest(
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
                        rewardedLoadTimestampMs = 0L
                        _isRewardedReady.value = false
                        _isLoadingRewarded.value = false
                        onLoadingChanged(false)
                        isPreparingForTest.set(false)
                        preloadManager.markLoadFailure(
                            placement = rewardedPlacement,
                            errorCode = error.code,
                            errorMessage = error.message
                        ) { preloadRewarded() }

                        if (isFallbackReadyAndFresh() && !activity.isFinishing && !activity.isDestroyed && canLoadAdsProvider()) {
                            rewardedInterstitialAd?.let { fallback ->
                                presentFallbackForTest(
                                    ad = fallback,
                                    activity = activity,
                                    onAdCompletedStartTest = onAdCompletedStartTest,
                                    onAdDismissedIncomplete = onAdDismissedIncomplete,
                                    onAdUnavailableFallback = onAdUnavailableFallback
                                )
                                return
                            }
                        }
                        preloadRewardedInterstitial()
                        onAdUnavailableFallback()
                    }
                }
            )
        }.onFailure { throwable ->
            if (handled.compareAndSet(false, true)) {
                mainHandler.removeCallbacks(timeoutRunnable)
                _isLoadingRewarded.value = false
                onLoadingChanged(false)
                isPreparingForTest.set(false)
                preloadManager.markLoadFailure(
                    placement = rewardedPlacement,
                    errorCode = -1,
                    errorMessage = throwable.message ?: "rewarded_on_demand_exception"
                ) { preloadRewarded() }
                onAdUnavailableFallback()
            }
        }
    }

    private fun presentRewardedForTest(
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
            override fun onAdImpression() {
                logger.onAdImpression(rewardedPlacement)
            }

            override fun onAdClicked() {
                logger.onAdClicked(rewardedPlacement)
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd.set(false)
                rewardedAd = null
                rewardedLoadTimestampMs = 0L
                _isRewardedReady.value = false
                clickTrackingManager.resetAfterAdDisplay(rewardedPlacement)
                logger.onAdDismissed(rewardedPlacement)
                logger.onAdReloadInitiated(rewardedPlacement, "post_dismiss_test_gate")
                preloadRewarded()
                tracker.onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd.set(false)
                rewardedAd = null
                rewardedLoadTimestampMs = 0L
                _isRewardedReady.value = false
                clickTrackingManager.resetAfterAdDisplay(rewardedPlacement)
                preloadManager.markLoadFailure(
                    placement = rewardedPlacement,
                    errorCode = adError.code,
                    errorMessage = adError.message
                ) { preloadRewarded() }
                tracker.onFailedToShow()
            }
        }
        runCatching {
            ad.show(activity) { tracker.markRewardEarned() }
        }.onFailure {
            isShowingFullScreenAd.set(false)
            rewardedAd = null
            rewardedLoadTimestampMs = 0L
            _isRewardedReady.value = false
            clickTrackingManager.resetAfterAdDisplay(rewardedPlacement)
            preloadRewarded()
            tracker.onFailedToShow()
        }
    }

    private fun presentFallbackForTest(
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
            override fun onAdImpression() {
                logger.onAdImpression(fallbackPlacement)
            }

            override fun onAdClicked() {
                logger.onAdClicked(fallbackPlacement)
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd.set(false)
                rewardedInterstitialAd = null
                fallbackLoadTimestampMs = 0L
                _isFallbackReady.value = false
                clickTrackingManager.resetAfterAdDisplay(rewardedPlacement)
                logger.onAdDismissed(fallbackPlacement)
                logger.onAdReloadInitiated(fallbackPlacement, "post_dismiss_fallback_test_gate")
                preloadRewardedInterstitial()
                tracker.onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd.set(false)
                rewardedInterstitialAd = null
                fallbackLoadTimestampMs = 0L
                _isFallbackReady.value = false
                clickTrackingManager.resetAfterAdDisplay(rewardedPlacement)
                preloadRewardedInterstitial()
                tracker.onFailedToShow()
            }
        }
        runCatching {
            ad.show(activity) { tracker.markRewardEarned() }
        }.onFailure {
            isShowingFullScreenAd.set(false)
            rewardedInterstitialAd = null
            fallbackLoadTimestampMs = 0L
            _isFallbackReady.value = false
            clickTrackingManager.resetAfterAdDisplay(rewardedPlacement)
            preloadRewardedInterstitial()
            tracker.onFailedToShow()
        }
    }

    fun clear() {
        mainHandler.removeCallbacksAndMessages(null)
        rewardedAd = null
        rewardedLoadTimestampMs = 0L
        rewardedInterstitialAd = null
        fallbackLoadTimestampMs = 0L
        _isRewardedReady.value = false
        _isFallbackReady.value = false
        _isLoadingRewarded.value = false
    }
}

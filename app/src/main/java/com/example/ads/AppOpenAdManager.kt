package com.example.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Manages Google AdMob App Open Ads with:
 * - Strict 4-hour freshness expiry per official AdMob policy
 * - 4-hour cooldown & active-test/splash/onboarding guards
 * - Single-flight preloading via [AdPreloadManager]
 * - Automatic reload after dismissal or expiry
 */
class AppOpenAdManager(
    private val appContext: Context,
    private val preloadManager: AdPreloadManager,
    private val frequencyManager: AdFrequencyManager,
    private val clickTrackingManager: ClickTrackingManager,
    private val isShowingFullScreenAd: AtomicBoolean,
    private val config: AdPreloadConfig = AdPreloadConfig(),
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
    private val logger: AdAnalyticsLogger = LogcatAdAnalyticsLogger(),
    private val adUnitIdProvider: () -> String = { AdConfig.appOpenAdUnitId }
) {
    private val placement = AdPlacement.APP_OPEN

    @Volatile
    private var cachedAd: AppOpenAd? = null

    @Volatile
    private var loadTimestampMs: Long = 0L

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    init {
        preloadManager.registerLoader(placement) { preload() }
    }

    fun isAdReadyAndFresh(): Boolean {
        val ad = cachedAd ?: return false
        if (loadTimestampMs == 0L) return false
        val isFresh = (timeProvider() - loadTimestampMs) < config.appOpenMaxAgeMs
        if (!isFresh) {
            logger.onAdExpired(placement)
            clear()
            clickTrackingManager.resetPreloadTrigger(placement)
            preloadManager.requestPreload(placement, reason = "expired_refresh")
            return false
        }
        return ad != null
    }

    fun preload() {
        if (isAdReadyAndFresh()) {
            _isReady.value = true
            return
        }
        if (!preloadManager.tryBeginLoad(placement)) return

        val startedAt = timeProvider()
        runCatching {
            AppOpenAd.load(
                appContext,
                adUnitIdProvider(),
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        cachedAd = ad
                        loadTimestampMs = timeProvider()
                        _isReady.value = true
                        preloadManager.markLoadSuccess(placement, timeProvider() - startedAt)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        clear()
                        clickTrackingManager.resetPreloadTrigger(placement)
                        preloadManager.markLoadFailure(
                            placement = placement,
                            errorCode = error.code,
                            errorMessage = error.message
                        ) { preload() }
                    }
                }
            )
        }.onFailure { throwable ->
            clear()
            clickTrackingManager.resetPreloadTrigger(placement)
            preloadManager.markLoadFailure(
                placement = placement,
                errorCode = -1,
                errorMessage = throwable.message ?: "app_open_load_exception"
            ) { preload() }
        }
    }

    fun showIfAvailable(activity: Activity?): Boolean {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            logger.onAdSkipped(placement, "invalid_activity")
            return false
        }
        if (!frequencyManager.canShowAppOpen()) {
            logger.onAdSkipped(placement, "cooldown_or_active_test")
            return false
        }
        if (!isAdReadyAndFresh()) {
            logger.onAdSkipped(placement, "ad_not_ready_or_expired")
            preloadManager.requestPreload(placement, reason = "miss_on_foreground")
            return false
        }
        val ad = cachedAd ?: return false
        if (!isShowingFullScreenAd.compareAndSet(false, true)) {
            logger.onAdSkipped(placement, "another_fullscreen_ad_active")
            return false
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdImpression() {
                logger.onAdImpression(placement)
            }

            override fun onAdClicked() {
                logger.onAdClicked(placement)
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd.set(false)
                clear()
                clickTrackingManager.resetAfterAdDisplay(placement)
                logger.onAdDismissed(placement)
                logger.onAdReloadInitiated(placement, "post_dismiss")
                preload()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd.set(false)
                clear()
                clickTrackingManager.resetAfterAdDisplay(placement)
                preloadManager.markLoadFailure(
                    placement = placement,
                    errorCode = adError.code,
                    errorMessage = adError.message
                ) { preload() }
            }
        }

        frequencyManager.recordAppOpenShown()
        return runCatching {
            ad.show(activity)
            true
        }.getOrElse { throwable ->
            isShowingFullScreenAd.set(false)
            clear()
            clickTrackingManager.resetAfterAdDisplay(placement)
            preloadManager.markLoadFailure(
                placement = placement,
                errorCode = -1,
                errorMessage = throwable.message ?: "app_open_show_exception"
            ) { preload() }
            false
        }
    }

    fun clear() {
        cachedAd = null
        loadTimestampMs = 0L
        _isReady.value = false
    }
}

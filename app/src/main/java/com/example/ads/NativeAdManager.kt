package com.example.ads

import android.content.Context
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages Google AdMob Native Advanced Ads with:
 * - Single-flight preloading & exponential backoff retry via [AdPreloadManager]
 * - Cache TTL expiration handling (default 1 hour)
 * - Automatic `destroy()` cleanup on replacement, expiration, consent revocation, or teardown
 * - Impression, click, load, fail, and reload logging
 */
class NativeAdManager(
    private val appContext: Context,
    private val preloadManager: AdPreloadManager,
    private val clickTrackingManager: ClickTrackingManager,
    private val config: AdPreloadConfig = AdPreloadConfig(),
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
    private val logger: AdAnalyticsLogger = LogcatAdAnalyticsLogger(),
    private val adUnitIdProvider: () -> String = { AdConfig.nativeAdUnitId },
    private val canLoadAdsProvider: () -> Boolean = { false }
) {
    private val placement = AdPlacement.NATIVE_FEED

    @Volatile
    private var loadTimestampMs: Long = 0L

    private val _nativeAd = MutableStateFlow<NativeAd?>(null)
    val nativeAd: StateFlow<NativeAd?> = _nativeAd.asStateFlow()

    init {
        preloadManager.registerLoader(placement) { preload() }
    }

    fun isAdReadyAndFresh(): Boolean {
        val current = _nativeAd.value ?: return false
        if (loadTimestampMs == 0L) return false
        val isFresh = (timeProvider() - loadTimestampMs) < config.nativeMaxAgeMs
        if (!isFresh) {
            logger.onAdExpired(placement)
            clear()
            clickTrackingManager.resetPreloadTrigger(placement)
            preloadManager.requestPreload(placement, reason = "expired_refresh")
            return false
        }
        return current != null
    }

    fun preload() {
        if (isAdReadyAndFresh()) return
        if (!preloadManager.tryBeginLoad(placement)) return

        val startedAt = timeProvider()
        runCatching {
            val loader = AdLoader.Builder(appContext, adUnitIdProvider())
                .forNativeAd { ad ->
                    if (!canLoadAdsProvider()) {
                        runCatching { ad.destroy() }
                        preloadManager.resetPlacement(placement)
                        return@forNativeAd
                    }
                    val previous = _nativeAd.value
                    _nativeAd.value = ad
                    loadTimestampMs = timeProvider()
                    if (previous !== ad) {
                        runCatching { previous?.destroy() }
                    }
                    preloadManager.markLoadSuccess(placement, timeProvider() - startedAt)
                }
                .withAdListener(object : AdListener() {
                    override fun onAdImpression() {
                        logger.onAdImpression(placement)
                    }

                    override fun onAdClicked() {
                        logger.onAdClicked(placement)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        clickTrackingManager.resetPreloadTrigger(placement)
                        preloadManager.markLoadFailure(
                            placement = placement,
                            errorCode = error.code,
                            errorMessage = error.message
                        ) { preload() }
                    }
                })
                .withNativeAdOptions(NativeAdOptions.Builder().build())
                .build()
            loader.loadAd(AdRequest.Builder().build())
        }.onFailure { throwable ->
            clickTrackingManager.resetPreloadTrigger(placement)
            preloadManager.markLoadFailure(
                placement = placement,
                errorCode = -1,
                errorMessage = throwable.message ?: "native_load_exception"
            ) { preload() }
        }
    }

    fun clear() {
        val previous = _nativeAd.value
        _nativeAd.value = null
        loadTimestampMs = 0L
        runCatching { previous?.destroy() }
    }
}

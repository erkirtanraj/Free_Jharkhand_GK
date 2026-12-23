package com.example.ads

import android.content.Context
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap

/**
 * Manages Google AdMob Anchored Adaptive Banner [AdView] instances with:
 * - Proper Activity lifecycle forwarding (`pause()`, `resume()`, `destroy()`)
 * - Network-aware loading & exponential backoff retry via [AdPreloadManager]
 * - Structured logging for request, load, fail, impression, click, and reload
 * - Leak-safe tracking using weak references
 */
class BannerAdManager(
    private val preloadManager: AdPreloadManager,
    private val lifecycleManager: AdLifecycleManager,
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
    private val logger: AdAnalyticsLogger = LogcatAdAnalyticsLogger(),
    private val adUnitIdProvider: () -> String = { AdConfig.bannerAdUnitId }
) {
    private val placement = AdPlacement.BANNER_ANCHORED
    private val activeViews = Collections.newSetFromMap(WeakHashMap<AdView, Boolean>())
    private val lifecycleListener = object : AdLifecycleManager.LifecycleListener {
        override fun onActivityPaused() {
            pauseAll()
        }

        override fun onActivityResumed() {
            resumeAll()
        }

        override fun onActivityDestroyed() {
            destroyAll()
        }
    }

    @Volatile
    private var latestRetryViewRef: WeakReference<AdView>? = null

    init {
        lifecycleManager.addListener(lifecycleListener)
        preloadManager.registerLoader(placement) {
            latestRetryViewRef?.get()?.let { view ->
                requestLoad(view)
            }
        }
    }

    /**
     * Creates and registers an anchored adaptive [AdView] sized to [widthDp].
     * Returns `null` if WebView/AdView creation fails on a constrained device.
     */
    fun createAdaptiveBanner(
        context: Context,
        widthDp: Int,
        onLoaded: () -> Unit,
        onFailed: (LoadAdError) -> Unit
    ): AdView? {
        return runCatching {
            val safeWidth = widthDp.coerceAtLeast(320)
            AdView(context).apply {
                adUnitId = adUnitIdProvider()
                setAdSize(
                    AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                        context,
                        safeWidth
                    )
                )
                var loadStartMs = timeProvider()
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        preloadManager.markLoadSuccess(placement, timeProvider() - loadStartMs)
                        onLoaded()
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        latestRetryViewRef = WeakReference(this@apply)
                        preloadManager.markLoadFailure(
                            placement = placement,
                            errorCode = error.code,
                            errorMessage = error.message
                        ) {
                            loadStartMs = timeProvider()
                            requestLoad(this@apply)
                        }
                        onFailed(error)
                    }

                    override fun onAdImpression() {
                        logger.onAdImpression(placement)
                    }

                    override fun onAdClicked() {
                        logger.onAdClicked(placement)
                    }
                }
                register(this)
                loadStartMs = timeProvider()
                requestLoad(this)
            }
        }.getOrNull()
    }

    fun requestLoad(adView: AdView) {
        latestRetryViewRef = WeakReference(adView)
        if (!preloadManager.isNetworkAvailable()) {
            preloadManager.deferUntilReconnect(placement)
            logger.onAdSkipped(placement, "offline_banner_deferred")
            return
        }
        if (!preloadManager.tryBeginLoad(placement)) return
        runCatching {
            adView.loadAd(AdRequest.Builder().build())
        }.onFailure { throwable ->
            preloadManager.markLoadFailure(
                placement = placement,
                errorCode = -1,
                errorMessage = throwable.message ?: "banner_load_exception"
            ) { requestLoad(adView) }
        }
    }

    @Synchronized
    fun register(adView: AdView) {
        activeViews.add(adView)
    }

    @Synchronized
    fun destroyBanner(adView: AdView?) {
        if (adView == null) return
        activeViews.remove(adView)
        if (latestRetryViewRef?.get() === adView) {
            latestRetryViewRef = null
        }
        runCatching { adView.destroy() }
    }

    @Synchronized
    fun pauseAll() {
        activeViews.forEach { view ->
            runCatching { view.pause() }
        }
    }

    @Synchronized
    fun resumeAll() {
        activeViews.forEach { view ->
            runCatching { view.resume() }
        }
    }

    @Synchronized
    fun destroyAll() {
        val snapshot = activeViews.toList()
        activeViews.clear()
        latestRetryViewRef = null
        snapshot.forEach { view ->
            runCatching { view.destroy() }
        }
    }

    fun release() {
        lifecycleManager.removeListener(lifecycleListener)
        destroyAll()
    }
}

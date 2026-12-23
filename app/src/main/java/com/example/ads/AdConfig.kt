package com.example.ads

import android.util.Log
import com.example.BuildConfig

/**
 * Logical ad placements used across ClickTrackingManager, AdPreloadManager,
 * and AdAnalyticsLogger to enforce single-flight loading, independent click thresholds,
 * and structured observability.
 */
enum class AdPlacement(val key: String) {
    INTERSTITIAL_RESULT("interstitial_result"),
    APP_OPEN("app_open"),
    REWARDED_TEST_START("rewarded_test_start"),
    REWARDED_BONUS("rewarded_bonus"),
    REWARDED_INTERSTITIAL_FALLBACK("rewarded_interstitial_fallback"),
    NATIVE_FEED("native_feed"),
    BANNER_ANCHORED("banner_anchored")
}

/**
 * Centralized, configurable N-1 Click Preload thresholds, cache TTLs, debounce window,
 * and exponential backoff retry policy.
 *
 * For a placement with `showOnClickCount = N`:
 * - Click `N - 1` (minimum 1) triggers background preloading via [ClickTrackingManager].
 * - Click `N` is the designated display point (if the ad is valid, fresh, and policy rules allow).
 * - Immediately after displaying (or skipping due to expiry/failure), the counter resets to 0.
 */
data class AdPreloadConfig(
    val clickThresholds: Map<AdPlacement, Int> = mapOf(
        AdPlacement.INTERSTITIAL_RESULT to DEFAULT_INTERSTITIAL_CLICK_THRESHOLD,
        AdPlacement.REWARDED_TEST_START to DEFAULT_REWARDED_CLICK_THRESHOLD,
        AdPlacement.NATIVE_FEED to DEFAULT_NATIVE_CLICK_THRESHOLD,
        AdPlacement.APP_OPEN to DEFAULT_APP_OPEN_CLICK_THRESHOLD
    ),
    val clickDebounceMs: Long = DEFAULT_CLICK_DEBOUNCE_MS,
    val initialBackoffMs: Long = DEFAULT_INITIAL_BACKOFF_MS,
    val maxBackoffMs: Long = DEFAULT_MAX_BACKOFF_MS,
    val maxRetryAttempts: Int = DEFAULT_MAX_RETRY_ATTEMPTS,
    val interstitialMaxAgeMs: Long = DEFAULT_INTERSTITIAL_MAX_AGE_MS,
    val rewardedMaxAgeMs: Long = DEFAULT_REWARDED_MAX_AGE_MS,
    val appOpenMaxAgeMs: Long = DEFAULT_APP_OPEN_MAX_AGE_MS,
    val nativeMaxAgeMs: Long = DEFAULT_NATIVE_MAX_AGE_MS,
    val rewardedLoadTimeoutMs: Long = DEFAULT_REWARDED_LOAD_TIMEOUT_MS
) {
    /**
     * Returns the display click threshold `N` (clamped to >= 2 so `N - 1 >= 1` always preloads ahead).
     */
    fun thresholdFor(placement: AdPlacement): Int {
        return (clickThresholds[placement] ?: DEFAULT_INTERSTITIAL_CLICK_THRESHOLD).coerceAtLeast(2)
    }

    /**
     * Returns the N-1 preload trigger index (`threshold - 1`, always >= 1).
     */
    fun preloadTriggerFor(placement: AdPlacement): Int {
        return (thresholdFor(placement) - 1).coerceAtLeast(1)
    }

    companion object {
        const val DEFAULT_INTERSTITIAL_CLICK_THRESHOLD = 2
        const val DEFAULT_REWARDED_CLICK_THRESHOLD = 2
        const val DEFAULT_NATIVE_CLICK_THRESHOLD = 2
        const val DEFAULT_APP_OPEN_CLICK_THRESHOLD = 2

        const val DEFAULT_CLICK_DEBOUNCE_MS = 650L
        const val DEFAULT_INITIAL_BACKOFF_MS = 2_000L
        const val DEFAULT_MAX_BACKOFF_MS = 60_000L
        const val DEFAULT_MAX_RETRY_ATTEMPTS = 4

        // Official Google AdMob recommends expiring cached fullscreen ads after 1 hour
        // (App Open ads expire strictly after 4 hours per AdMob policy).
        const val DEFAULT_INTERSTITIAL_MAX_AGE_MS = 60 * 60_000L
        const val DEFAULT_REWARDED_MAX_AGE_MS = 60 * 60_000L
        const val DEFAULT_APP_OPEN_MAX_AGE_MS = 4 * 60 * 60_000L
        const val DEFAULT_NATIVE_MAX_AGE_MS = 60 * 60_000L
        const val DEFAULT_REWARDED_LOAD_TIMEOUT_MS = 8_000L
    }
}

/**
 * Structured analytics logger for all ad lifecycle and N-1 preload events.
 * Uses Android Logcat safely (never throws in local JVM unit tests) and exposes
 * an optional hook for forwarding events to Firebase/custom analytics later.
 */
interface AdAnalyticsLogger {
    fun onAdRequestInitiated(placement: AdPlacement, attempt: Int = 1)
    fun onAdLoaded(placement: AdPlacement, loadDurationMs: Long = 0L)
    fun onAdFailedToLoad(placement: AdPlacement, errorCode: Int, errorMessage: String, willRetry: Boolean, retryDelayMs: Long)
    fun onNMinusOnePreloadTriggered(placement: AdPlacement, clickCount: Int, threshold: Int)
    fun onAdImpression(placement: AdPlacement)
    fun onAdClicked(placement: AdPlacement)
    fun onAdDismissed(placement: AdPlacement)
    fun onAdReloadInitiated(placement: AdPlacement, reason: String)
    fun onAdExpired(placement: AdPlacement) {}
    fun onAdSkipped(placement: AdPlacement, reason: String) {}
}

/**
 * Default Logcat-backed implementation of [AdAnalyticsLogger].
 */
class LogcatAdAnalyticsLogger(
    private val tag: String = "AdMobSystem"
) : AdAnalyticsLogger {

    private fun info(msg: String) {
        runCatching { Log.i(tag, msg) }
    }

    private fun warn(msg: String) {
        runCatching { Log.w(tag, msg) }
    }

    override fun onAdRequestInitiated(placement: AdPlacement, attempt: Int) {
        info("AD_REQUEST_INITIATED placement=${placement.key} attempt=$attempt")
    }

    override fun onAdLoaded(placement: AdPlacement, loadDurationMs: Long) {
        info("AD_LOADED placement=${placement.key} durationMs=$loadDurationMs")
    }

    override fun onAdFailedToLoad(
        placement: AdPlacement,
        errorCode: Int,
        errorMessage: String,
        willRetry: Boolean,
        retryDelayMs: Long
    ) {
        warn(
            "AD_FAILED_TO_LOAD placement=${placement.key} code=$errorCode msg=$errorMessage " +
                "willRetry=$willRetry retryDelayMs=$retryDelayMs"
        )
    }

    override fun onNMinusOnePreloadTriggered(placement: AdPlacement, clickCount: Int, threshold: Int) {
        info("N_MINUS_1_PRELOAD_TRIGGERED placement=${placement.key} click=$clickCount threshold=$threshold")
    }

    override fun onAdImpression(placement: AdPlacement) {
        info("AD_IMPRESSION placement=${placement.key}")
    }

    override fun onAdClicked(placement: AdPlacement) {
        info("AD_CLICKED placement=${placement.key}")
    }

    override fun onAdDismissed(placement: AdPlacement) {
        info("AD_DISMISSED placement=${placement.key}")
    }

    override fun onAdReloadInitiated(placement: AdPlacement, reason: String) {
        info("AD_RELOAD_INITIATED placement=${placement.key} reason=$reason")
    }

    override fun onAdExpired(placement: AdPlacement) {
        info("AD_EXPIRED placement=${placement.key}")
    }

    override fun onAdSkipped(placement: AdPlacement, reason: String) {
        info("AD_SKIPPED placement=${placement.key} reason=$reason")
    }
}

/**
 * Separates official Google Mobile Ads Test Unit IDs (used in DEBUG builds to prevent invalid traffic)
 * from Production AdMob Unit IDs (used automatically in RELEASE APK/AAB builds).
 */
object AdConfig {
    const val ADMOB_APP_ID = "ca-app-pub-1497999769346566~3795284391"

    // Official Google AdMob Android Test Ad Unit IDs (active in debug builds)
    const val TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"
    const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/9214589741"
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_NATIVE_ID = "ca-app-pub-3940256099942544/2247696110"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    const val TEST_REWARDED_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/5354046379"

    // Production AdMob Ad Unit IDs (active in release builds for com.freejharkhand.gk)
    const val PROD_APP_OPEN_ID = "ca-app-pub-1497999769346566/3766977192"
    const val PROD_BANNER_ID = "ca-app-pub-1497999769346566/3500605072"
    const val PROD_INTERSTITIAL_ID = "ca-app-pub-1497999769346566/3309033383"
    const val PROD_NATIVE_ID = "ca-app-pub-1497999769346566/4866812586"
    const val PROD_REWARDED_ID = "ca-app-pub-1497999769346566/3251971878"
    const val PROD_REWARDED_INTERSTITIAL_ID = "ca-app-pub-1497999769346566/1310710956"

    val isUsingTestAds: Boolean = BuildConfig.DEBUG

    val appOpenAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_APP_OPEN_ID else PROD_APP_OPEN_ID

    val bannerAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_BANNER_ID else PROD_BANNER_ID

    val interstitialAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_INTERSTITIAL_ID else PROD_INTERSTITIAL_ID

    val nativeAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_NATIVE_ID else PROD_NATIVE_ID

    val rewardedAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_REWARDED_ID else PROD_REWARDED_ID

    val rewardedInterstitialAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_REWARDED_INTERSTITIAL_ID else PROD_REWARDED_INTERSTITIAL_ID
}

/**
 * Enforces AdMob UX and Google Play family/educational frequency caps:
 * - Never displays ads while an active quiz or mock test is running.
 * - Minimum 120 seconds cooldown between Interstitial impressions.
 * - Maximum 4 Interstitial impressions per rolling hour.
 * - Minimum 4 hours cooldown between App Open ads.
 */
class AdFrequencyManager(
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val interstitialTimestamps = mutableListOf<Long>()
    private var lastAppOpenTimestamp: Long = 0L

    @Volatile
    var isActiveTestRunning: Boolean = false

    @Synchronized
    fun canShowInterstitial(): Boolean {
        if (isActiveTestRunning) return false
        val now = timeProvider()
        interstitialTimestamps.removeAll { now - it > ONE_HOUR_MS }
        if (interstitialTimestamps.size >= MAX_INTERSTITIALS_PER_HOUR) return false
        val last = interstitialTimestamps.lastOrNull() ?: return true
        return (now - last) >= INTERSTITIAL_COOLDOWN_MS
    }

    @Synchronized
    fun recordInterstitialShown() {
        interstitialTimestamps.add(timeProvider())
    }

    @Synchronized
    fun canShowAppOpen(): Boolean {
        if (isActiveTestRunning) return false
        val now = timeProvider()
        return (now - lastAppOpenTimestamp) >= APP_OPEN_COOLDOWN_MS
    }

    @Synchronized
    fun recordAppOpenShown() {
        lastAppOpenTimestamp = timeProvider()
    }

    companion object {
        const val INTERSTITIAL_COOLDOWN_MS = 120_000L // 2 minutes
        const val MAX_INTERSTITIALS_PER_HOUR = 4
        const val ONE_HOUR_MS = 3_600_000L
        const val APP_OPEN_COOLDOWN_MS = 4 * ONE_HOUR_MS
    }
}

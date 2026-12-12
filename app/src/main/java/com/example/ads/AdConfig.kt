package com.example.ads

import com.example.BuildConfig

/**
 * Separates official Google Mobile Ads Test Unit IDs (used in DEBUG builds to prevent invalid traffic)
 * from Production AdMob Unit IDs (used automatically in RELEASE APK/AAB builds).
 */
object AdConfig {
    const val ADMOB_APP_ID = "ca-app-pub-1497999769346566~3795284391"

    // Official Google AdMob Android Test Ad Unit IDs (active in debug builds)
    private const val TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"
    private const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/9214589741"
    private const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    private const val TEST_NATIVE_ID = "ca-app-pub-3940256099942544/2247696110"
    private const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    private const val TEST_REWARDED_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/5354046379"

    // Production AdMob Ad Unit IDs (active in release builds for com.freejharkhand.gk)
    const val PROD_APP_OPEN_ID = "ca-app-pub-1497999769346566/3766977192"
    const val PROD_BANNER_ID = "ca-app-pub-1497999769346566/3500605072"
    const val PROD_INTERSTITIAL_ID = "ca-app-pub-1497999769346566/3309033383"
    const val PROD_NATIVE_ID = "ca-app-pub-1497999769346566/4866812586"
    const val PROD_REWARDED_ID = "ca-app-pub-1497999769346566/3251971878"
    const val PROD_REWARDED_INTERSTITIAL_ID = "ca-app-pub-1497999769346566/1310710956"

    // Conservative 60-second replenishment check for unloaded/expired ad slots (never force-refreshes loaded banners/native ads)
    const val AD_RELOAD_INTERVAL_MS = 60_000L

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
    private var lastFullScreenAdDismissedAtMs: Long = 0L

    @Volatile
    var isActiveTestRunning: Boolean = false

    fun canShowBanner(): Boolean = !isActiveTestRunning

    fun canShowRewarded(): Boolean = !isActiveTestRunning

    fun canShowInterstitial(): Boolean {
        if (isActiveTestRunning) return false
        val now = timeProvider()
        interstitialTimestamps.removeAll { now - it > ONE_HOUR_MS }
        if (interstitialTimestamps.size >= MAX_INTERSTITIALS_PER_HOUR) return false
        val last = interstitialTimestamps.lastOrNull() ?: return true
        return (now - last) >= INTERSTITIAL_COOLDOWN_MS
    }

    fun recordInterstitialShown() {
        interstitialTimestamps.add(timeProvider())
    }

    fun recordFullScreenAdDismissed() {
        lastFullScreenAdDismissedAtMs = timeProvider()
    }

    fun canShowAppOpen(): Boolean {
        if (isActiveTestRunning) return false
        val now = timeProvider()
        if (lastFullScreenAdDismissedAtMs > 0L &&
            (now - lastFullScreenAdDismissedAtMs) < FULL_SCREEN_DISMISS_GRACE_MS
        ) {
            return false
        }
        return (now - lastAppOpenTimestamp) >= APP_OPEN_COOLDOWN_MS
    }

    fun recordAppOpenShown() {
        lastAppOpenTimestamp = timeProvider()
    }

    fun isAppOpenAdFresh(loadedAtTimestampMs: Long): Boolean {
        if (loadedAtTimestampMs <= 0L) return false
        return (timeProvider() - loadedAtTimestampMs) < APP_OPEN_EXPIRY_MS
    }

    companion object {
        const val INTERSTITIAL_COOLDOWN_MS = 120_000L // 2 minutes
        const val MAX_INTERSTITIALS_PER_HOUR = 4
        const val ONE_HOUR_MS = 3_600_000L
        const val APP_OPEN_COOLDOWN_MS = 4 * ONE_HOUR_MS
        const val APP_OPEN_EXPIRY_MS = 4 * ONE_HOUR_MS // AdMob 4-hour cache freshness policy
        const val FULL_SCREEN_DISMISS_GRACE_MS = 15_000L // Never chain App Open right after another full-screen ad
    }
}

package com.example

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdConfig
import com.example.ads.AdFrequencyManager
import com.example.ads.AdLifecycleObserver
import com.example.ads.AdMobManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdMobManagerTest {

    @Test
    fun `default canRequestAds is false and ads cannot initialize or show before UMP consent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AdMobManager(context)

        assertFalse("Default canRequestAds must be false (fail-closed)", manager.status.value.canRequestAds)
        assertFalse(manager.status.value.sdkInitialized)
        assertFalse(manager.canShowBanner())
        assertFalse(manager.canShowInterstitial())
        assertFalse(manager.canShowRewarded())
        assertFalse(manager.canShowAppOpen())

        // Calling initializeMobileAdsSdk before UMP allows ads must remain blocked
        manager.initializeMobileAdsSdk()
        assertFalse(manager.status.value.canRequestAds)
        assertFalse(manager.status.value.sdkInitialized)

        // Banner creation must return null before consent is granted
        assertNull(manager.createAndLoadBannerAdView(context, 360))
    }

    @Test
    fun `consent update failure relies strictly on cached UMP permission and fails closed when false`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AdMobManager(context)

        // Failure with cached permission false -> fail closed
        manager.handleConsentUpdateFailure(cachedCanRequestAds = false, errorMessage = "Offline")
        assertFalse(manager.status.value.canRequestAds)
        assertFalse(manager.canShowBanner())
        assertFalse(manager.canShowInterstitial())
        assertFalse(manager.canShowRewarded())
        assertFalse(manager.canShowAppOpen())

        // Exception in UMP flow -> fail closed even if previously allowed
        manager.applyConsentState(canRequestAds = true)
        assertTrue(manager.status.value.canRequestAds)
        manager.handleConsentFlowException("Unexpected UMP error")
        assertFalse(manager.status.value.canRequestAds)
        assertFalse(manager.canShowInterstitial())

        // Failure with cached permission true -> relies on cached UMP permission
        manager.handleConsentUpdateFailure(cachedCanRequestAds = true, errorMessage = "Offline")
        assertTrue(manager.status.value.canRequestAds)
        assertTrue(manager.canShowBanner())
    }

    @Test
    fun `quiz completion cannot bypass UMP consent gating`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AdMobManager(context)

        // Start and finish a quiz without UMP consent granted
        manager.setActiveTestRunning(true)
        assertFalse(manager.canShowInterstitial())
        manager.setActiveTestRunning(false)

        // Even after quiz completion, canRequestAds remains false and interstitial stays blocked
        assertFalse(manager.status.value.canRequestAds)
        assertFalse(manager.canShowInterstitial())

        var dismissedCalled = false
        manager.maybeShowInterstitial(activity = null) { dismissedCalled = true }
        assertTrue(dismissedCalled)
        assertFalse(manager.status.value.canRequestAds)
    }

    @Test
    fun `active test suppresses all ad formats including banners, interstitial, rewarded, and app open`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AdMobManager(context)
        manager.applyConsentState(canRequestAds = true)

        assertTrue(manager.canShowBanner())
        assertTrue(manager.canShowInterstitial())
        assertTrue(manager.canShowRewarded())
        assertTrue(manager.canShowAppOpen())
        assertFalse(manager.status.value.isActiveTestRunning)

        // Start timed quiz/mock test — ALL ad formats must be suppressed during active questions
        manager.setActiveTestRunning(true)
        assertTrue(manager.status.value.isActiveTestRunning)
        assertFalse("Banner ads must NEVER show during active quiz", manager.canShowBanner())
        assertFalse(manager.canShowInterstitial())
        assertFalse(manager.canShowRewarded())
        assertFalse(manager.canShowAppOpen())
        assertNull(manager.createAndLoadBannerAdView(context, 360))

        // End active test — consent-gated ad eligibility restored
        manager.setActiveTestRunning(false)
        assertFalse(manager.status.value.isActiveTestRunning)
        assertTrue(manager.canShowBanner())
        assertTrue(manager.canShowInterstitial())
        assertTrue(manager.canShowRewarded())
        assertTrue(manager.canShowAppOpen())
    }

    @Test
    fun `interstitial frequency manager enforces 120s cooldown and 4 per hour rolling cap`() {
        var now = 10_000_000L
        val freq = AdFrequencyManager(timeProvider = { now })

        repeat(AdFrequencyManager.MAX_INTERSTITIALS_PER_HOUR) {
            assertTrue("Expected impression #$it allowed", freq.canShowInterstitial())
            freq.recordInterstitialShown()
            assertFalse("Expected cooldown immediately after impression #$it", freq.canShowInterstitial())
            now += AdFrequencyManager.INTERSTITIAL_COOLDOWN_MS + 1_000L
        }

        // 5th impression within the same rolling hour must be blocked even past 120s cooldown
        assertFalse(freq.canShowInterstitial())

        // Once the oldest impression ages past 1 hour, impressions resume
        now += AdFrequencyManager.ONE_HOUR_MS
        assertTrue(freq.canShowInterstitial())
    }

    @Test
    fun `app open ad enforces 4 hour cooldown and 4 hour cache freshness`() {
        var now = 50_000_000L
        val freq = AdFrequencyManager(timeProvider = { now })

        val loadedAt = now
        assertTrue(freq.isAppOpenAdFresh(loadedAt))
        now += AdFrequencyManager.APP_OPEN_EXPIRY_MS - 1_000L
        assertTrue(freq.isAppOpenAdFresh(loadedAt))
        now += 2_000L
        assertFalse("App Open ad older than 4 hours must be treated as expired", freq.isAppOpenAdFresh(loadedAt))

        assertTrue(freq.canShowAppOpen())
        freq.recordAppOpenShown()
        assertFalse(freq.canShowAppOpen())

        now += AdFrequencyManager.APP_OPEN_COOLDOWN_MS
        assertTrue(freq.canShowAppOpen())
    }

    @Test
    fun `app open ad is suppressed immediately after dismissing another full-screen ad`() {
        var now = 80_000_000L
        val freq = AdFrequencyManager(timeProvider = { now })

        assertTrue(freq.canShowAppOpen())
        freq.recordFullScreenAdDismissed()
        assertFalse(
            "App Open must not appear immediately after dismissing another full-screen ad",
            freq.canShowAppOpen()
        )

        now += AdFrequencyManager.FULL_SCREEN_DISMISS_GRACE_MS - 1_000L
        assertFalse(freq.canShowAppOpen())

        now += 1_000L
        assertTrue(freq.canShowAppOpen())
    }

    @Test
    fun `duplicate concurrent UMP consent requests are prevented until current request completes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AdMobManager(context)

        assertFalse(manager.isConsentRequestInFlight())
        assertTrue(manager.tryBeginConsentRequest())
        assertTrue(manager.isConsentRequestInFlight())
        assertFalse("Concurrent consent request must be ignored while in flight", manager.tryBeginConsentRequest())

        manager.finishConsentRequest()
        assertFalse(manager.isConsentRequestInFlight())
        assertTrue(manager.tryBeginConsentRequest())
        manager.finishConsentRequest()
    }

    @Test
    fun `interstitial, rewarded, and rewarded interstitial never grant unverified or duplicate rewards`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AdMobManager(context)
        manager.applyConsentState(canRequestAds = true)

        var interstitialDismissed = false
        manager.showInterstitialAd(activity = null) {
            interstitialDismissed = true
        }
        assertTrue("Interstitial must invoke onDismissed when unavailable", interstitialDismissed)

        var rewardEarned = false
        var offlineFallbackTriggered = false
        manager.showRewardedAd(
            activity = null,
            onRewardEarned = { rewardEarned = true },
            onOfflineFallback = { offlineFallbackTriggered = true }
        )
        assertFalse("Reward must NEVER be granted without verified reward callback", rewardEarned)
        assertTrue("Rewarded ad must gracefully invoke onOfflineFallback when unavailable", offlineFallbackTriggered)

        var rewardedInterstitialEarned = false
        var rewardedInterstitialFallback = false
        manager.showRewardedInterstitialAd(
            activity = null,
            onRewardEarned = { rewardedInterstitialEarned = true },
            onOfflineFallback = { rewardedInterstitialFallback = true }
        )
        assertFalse("Rewarded Interstitial must NEVER grant unverified rewards", rewardedInterstitialEarned)
        assertTrue("Rewarded Interstitial must invoke onOfflineFallback when unavailable", rewardedInterstitialFallback)

        // Single-delivery guard prevents duplicate rewards per impression
        val claimed = AtomicBoolean(false)
        var rewardDeliveries = 0
        assertTrue(manager.deliverRewardOnce(claimed) { rewardDeliveries += 1 })
        assertFalse(manager.deliverRewardOnce(claimed) { rewardDeliveries += 1 })
        assertEquals("Reward must be delivered strictly once per ad impression", 1, rewardDeliveries)
    }

    @Test
    fun `ad lifecycle observer ignores cold launch and rotation and triggers app open only on background return`() {
        var foregroundCount = 0
        var backgroundCount = 0
        var appOpenEligibleCount = 0

        val observer = AdLifecycleObserver(
            onForegrounded = { foregroundCount += 1 },
            onBackgrounded = { backgroundCount += 1 },
            onReturnFromBackground = { appOpenEligibleCount += 1 }
        )

        val normalActivity = object : Activity() {
            override fun isChangingConfigurations(): Boolean = false
        }
        val rotatingActivity = object : Activity() {
            override fun isChangingConfigurations(): Boolean = true
        }

        // 1. Cold start: foregrounds once, NEVER triggers App Open
        observer.onActivityStarted(normalActivity)
        assertEquals(1, foregroundCount)
        assertEquals(0, backgroundCount)
        assertEquals(0, appOpenEligibleCount)

        // 2. Configuration change (rotation): neither backgrounds nor triggers App Open
        observer.onActivityStopped(rotatingActivity)
        observer.onActivityStarted(normalActivity)
        assertEquals(1, foregroundCount)
        assertEquals(0, backgroundCount)
        assertEquals(0, appOpenEligibleCount)

        // 3. True backgrounding and returning to foreground: triggers App Open eligibility once
        observer.onActivityStopped(normalActivity)
        assertEquals(1, backgroundCount)
        observer.onActivityStarted(normalActivity)
        assertEquals(2, foregroundCount)
        assertEquals(1, appOpenEligibleCount)
    }

    @Test
    fun `debug builds use official Google test IDs while manifest and config retain exact production IDs`() {
        assertTrue("Unit tests run in debug variant and must use Google test ad IDs", AdConfig.isUsingTestAds)
        assertTrue(AdConfig.appOpenAdUnitId.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(AdConfig.bannerAdUnitId.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(AdConfig.interstitialAdUnitId.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(AdConfig.nativeAdUnitId.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(AdConfig.rewardedAdUnitId.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(AdConfig.rewardedInterstitialAdUnitId.startsWith("ca-app-pub-3940256099942544/"))

        assertEquals("ca-app-pub-1497999769346566~3795284391", AdConfig.ADMOB_APP_ID)
        assertEquals("ca-app-pub-1497999769346566/3766977192", AdConfig.PROD_APP_OPEN_ID)
        assertEquals("ca-app-pub-1497999769346566/3500605072", AdConfig.PROD_BANNER_ID)
        assertEquals("ca-app-pub-1497999769346566/3309033383", AdConfig.PROD_INTERSTITIAL_ID)
        assertEquals("ca-app-pub-1497999769346566/4866812586", AdConfig.PROD_NATIVE_ID)
        assertEquals("ca-app-pub-1497999769346566/3251971878", AdConfig.PROD_REWARDED_ID)
        assertEquals("ca-app-pub-1497999769346566/1310710956", AdConfig.PROD_REWARDED_INTERSTITIAL_ID)

        // Verify AndroidManifest metadata resolves to the exact official AdMob App ID
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appInfo = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        )
        assertEquals(
            "ca-app-pub-1497999769346566~3795284391",
            appInfo.metaData.getString("com.google.android.gms.ads.APPLICATION_ID")
        )
    }

    @Test
    fun `ad replenishment uses conservative 60 second interval and handles foreground background transitions safely`() {
        assertEquals(60_000L, AdConfig.AD_RELOAD_INTERVAL_MS)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AdMobManager(context)

        manager.onAppForegrounded()
        manager.reloadAllAds()
        manager.reloadBannerAdView(null)
        manager.onAppBackgrounded()
        manager.release()

        assertNull(manager.status.value.nativeAd)
        assertFalse(manager.status.value.isShowingFullScreenAd)
    }

    @Test
    fun `application startup prepares writable WebView simple cache directories including wasm`() {
        val app = ApplicationProvider.getApplicationContext<JharkhandGkApplication>()
        app.ensureWebViewCacheDirectories()

        val wasmDir = File(app.cacheDir, "WebView/Default/HTTP Cache/Code Cache/wasm")
        val jsDir = File(app.cacheDir, "WebView/Default/HTTP Cache/Code Cache/js")
        val cacheDataDir = File(app.cacheDir, "WebView/Default/HTTP Cache/Cache_Data")

        assertTrue("WebView wasm cache directory must exist", wasmDir.exists() && wasmDir.isDirectory)
        assertTrue("WebView wasm cache directory must be writable", wasmDir.canWrite())
        assertTrue("WebView js cache directory must exist", jsDir.exists() && jsDir.isDirectory)
        assertTrue("WebView Cache_Data directory must exist", cacheDataDir.exists() && cacheDataDir.isDirectory)
    }
}

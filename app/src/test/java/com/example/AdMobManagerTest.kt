package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdConfig
import com.example.ads.AdFrequencyManager
import com.example.ads.AdMobManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdMobManagerTest {

    @Test
    fun `active test allows bottom banner while suppressing mid-test interstitial and app open popups`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AdMobManager(context)

        assertTrue(manager.canShowBanner())
        assertTrue(manager.canShowInterstitial())
        assertTrue(manager.canShowRewarded())
        assertFalse(manager.status.value.isActiveTestRunning)

        // Start timed quiz/mock test — bottom banners stay eligible while surprise full-screen popups stay paused
        manager.setActiveTestRunning(true)
        assertTrue(manager.status.value.isActiveTestRunning)
        assertTrue(manager.canShowBanner())
        assertFalse(manager.canShowInterstitial())
        assertFalse(manager.canShowRewarded())
        assertFalse(manager.frequencyManager.canShowAppOpen())

        // End active test — full-screen ad eligibility restored
        manager.setActiveTestRunning(false)
        assertFalse(manager.status.value.isActiveTestRunning)
        assertTrue(manager.canShowBanner())
        assertTrue(manager.canShowInterstitial())
        assertTrue(manager.canShowRewarded())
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
    fun `interstitial and rewarded show calls gracefully handle unloaded offline state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AdMobManager(context)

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
        assertFalse(rewardEarned)
        assertTrue("Rewarded ad must gracefully invoke onOfflineFallback when unavailable", offlineFallbackTriggered)

        var transitionProceedCount = 0
        manager.showRewardedOrRewardedInterstitialThenProceed(activity = null) {
            transitionProceedCount++
        }
        assertEquals(
            "Rewarded/Rewarded-Interstitial transition must invoke onProceed exactly once when unloaded",
            1,
            transitionProceedCount
        )
    }

    @Test
    fun `debug builds use official Google test IDs while retaining exact production IDs`() {
        assertTrue("Unit tests run in debug variant and must use Google test ad IDs", AdConfig.isUsingTestAds)
        assertTrue(AdConfig.bannerAdUnitId.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(AdConfig.interstitialAdUnitId.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(AdConfig.rewardedAdUnitId.startsWith("ca-app-pub-3940256099942544/"))

        assertEquals("ca-app-pub-1497999769346566~5037716904", AdConfig.ADMOB_APP_ID)
        assertEquals("ca-app-pub-1497999769346566/3766977192", AdConfig.PROD_APP_OPEN_ID)
        assertEquals("ca-app-pub-1497999769346566/3500605072", AdConfig.PROD_BANNER_ID)
        assertEquals("ca-app-pub-1497999769346566/3309033383", AdConfig.PROD_INTERSTITIAL_ID)
        assertEquals("ca-app-pub-1497999769346566/4866812586", AdConfig.PROD_NATIVE_ID)
        assertEquals("ca-app-pub-1497999769346566/3251971878", AdConfig.PROD_REWARDED_ID)
        assertEquals("ca-app-pub-1497999769346566/1310710956", AdConfig.PROD_REWARDED_INTERSTITIAL_ID)
    }

    @Test
    fun `auto reload uses 30 second interval and handles foreground background transitions safely`() {
        assertEquals(30_000L, AdConfig.AD_RELOAD_INTERVAL_MS)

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
}

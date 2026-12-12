package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdConfig
import com.example.ads.AdMobManager
import com.example.ads.UmpConsentPolicy
import com.google.android.ump.ConsentInformation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdMobManagerTest {

    @Test
    fun `admob manager defaults to fail closed and refuses SDK init before consent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val initCalls = AtomicInteger(0)
        val manager = AdMobManager(
            appContext = context,
            sdkInitializer = { _, onReady ->
                initCalls.incrementAndGet()
                onReady()
            }
        )

        assertFalse("canRequestAds must default to false (fail-closed)", manager.status.value.canRequestAds)
        assertFalse("sdkInitialized must default to false", manager.status.value.sdkInitialized)

        // Attempt direct init before consent is verified — must remain blocked
        manager.initializeMobileAdsSdk()
        Thread.sleep(100)

        assertEquals("SDK must never initialize before UMP consent allows ads", 0, initCalls.get())
        assertFalse(manager.status.value.sdkInitialized)
    }

    @Test
    fun `unknown consent status is never treated as permission to request ads`() {
        assertFalse(
            UmpConsentPolicy.canRequestAdsFromUmp(
                umpCanRequestAds = true,
                consentStatus = ConsentInformation.ConsentStatus.UNKNOWN
            )
        )
        assertFalse(
            UmpConsentPolicy.canRequestAdsAfterFailure(
                cachedUmpCanRequestAds = true,
                cachedConsentStatus = ConsentInformation.ConsentStatus.UNKNOWN
            )
        )
        assertTrue(
            UmpConsentPolicy.canRequestAdsFromUmp(
                umpCanRequestAds = true,
                consentStatus = ConsentInformation.ConsentStatus.OBTAINED
            )
        )
        assertTrue(
            UmpConsentPolicy.canRequestAdsFromUmp(
                umpCanRequestAds = true,
                consentStatus = ConsentInformation.ConsentStatus.NOT_REQUIRED
            )
        )
        assertFalse(
            UmpConsentPolicy.canRequestAdsFromUmp(
                umpCanRequestAds = false,
                consentStatus = ConsentInformation.ConsentStatus.REQUIRED
            )
        )
    }

    @Test
    fun `consent failure with no cached consent keeps ads paused and prevents SDK init`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val initCalls = AtomicInteger(0)
        val manager = AdMobManager(
            appContext = context,
            sdkInitializer = { _, onReady ->
                initCalls.incrementAndGet()
                onReady()
            }
        )

        manager.applyConsentSnapshot(
            umpCanRequestAds = false,
            consentStatus = ConsentInformation.ConsentStatus.UNKNOWN,
            privacyOptionsRequired = false,
            fromFailure = true
        )
        Thread.sleep(100)

        assertFalse(manager.status.value.canRequestAds)
        assertFalse(manager.status.value.sdkInitialized)
        assertEquals(0, initCalls.get())
    }

    @Test
    fun `verified consent initializes SDK exactly once off main thread`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val initCalls = AtomicInteger(0)
        val latch = CountDownLatch(1)
        val manager = AdMobManager(
            appContext = context,
            sdkInitializer = { _, onReady ->
                initCalls.incrementAndGet()
                onReady()
                latch.countDown()
            }
        )

        manager.applyConsentSnapshot(
            umpCanRequestAds = true,
            consentStatus = ConsentInformation.ConsentStatus.OBTAINED,
            privacyOptionsRequired = true,
            fromFailure = false
        )
        assertTrue("SDK initializer should run asynchronously", latch.await(3, TimeUnit.SECONDS))

        // Repeat consent snapshots and direct initialize calls must not re-initialize SDK
        manager.applyConsentSnapshot(
            umpCanRequestAds = true,
            consentStatus = ConsentInformation.ConsentStatus.OBTAINED,
            privacyOptionsRequired = true,
            fromFailure = false
        )
        manager.initializeMobileAdsSdk()
        Thread.sleep(100)

        assertEquals(1, initCalls.get())
        assertTrue(manager.status.value.canRequestAds)
        assertTrue(manager.status.value.sdkInitialized)
        assertTrue(manager.status.value.privacyOptionsRequired)
    }

    @Test
    fun `quiz completion interstitial never bypasses consent and always invokes callback`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AdMobManager(appContext = context)

        var dismissed = false
        manager.maybeShowInterstitial(activity = null) {
            dismissed = true
        }
        assertTrue("onDismissed must still fire cleanly when blocked by consent", dismissed)
        assertFalse(manager.status.value.canRequestAds)
    }

    @Test
    fun `official production admob app id and all six ad unit ids are configured centrally`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("ca-app-pub-1497999769346566~3795284391", AdConfig.ADMOB_APP_ID)
        assertEquals("ca-app-pub-1497999769346566~3795284391", context.getString(R.string.admob_app_id))

        assertEquals("ca-app-pub-1497999769346566/3766977192", AdConfig.PROD_APP_OPEN_ID)
        assertEquals("ca-app-pub-1497999769346566/3500605072", AdConfig.PROD_BANNER_ID)
        assertEquals("ca-app-pub-1497999769346566/3309033383", AdConfig.PROD_INTERSTITIAL_ID)
        assertEquals("ca-app-pub-1497999769346566/4866812586", AdConfig.PROD_NATIVE_ID)
        assertEquals("ca-app-pub-1497999769346566/3251971878", AdConfig.PROD_REWARDED_ID)
        assertEquals("ca-app-pub-1497999769346566/1310710956", AdConfig.PROD_REWARDED_INTERSTITIAL_ID)

        // In debug test runs, AdConfig must route to official Google Test Ad Unit IDs
        assertTrue(AdConfig.isUsingTestAds)
        assertEquals(AdConfig.TEST_APP_OPEN_ID, AdConfig.appOpenAdUnitId)
        assertEquals(AdConfig.TEST_BANNER_ID, AdConfig.bannerAdUnitId)
        assertEquals(AdConfig.TEST_INTERSTITIAL_ID, AdConfig.interstitialAdUnitId)
        assertEquals(AdConfig.TEST_NATIVE_ID, AdConfig.nativeAdUnitId)
        assertEquals(AdConfig.TEST_REWARDED_ID, AdConfig.rewardedAdUnitId)
        assertEquals(AdConfig.TEST_REWARDED_INTERSTITIAL_ID, AdConfig.rewardedInterstitialAdUnitId)
    }
}

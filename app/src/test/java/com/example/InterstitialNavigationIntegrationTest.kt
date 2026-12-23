package com.example

import android.app.Activity
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdMobManager
import com.example.ads.InterstitialAdHandle
import com.example.ads.InterstitialAdManager
import com.example.ads.InterstitialAdProvider
import com.example.ads.InterstitialConfig
import com.example.ads.InterstitialFullScreenCallbacks
import com.example.ads.InterstitialLoadCallbacks
import com.google.android.ump.ConsentInformation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InterstitialNavigationIntegrationTest {

    @Test
    fun `admob manager reuses app-level singleton and blocks interstitial display on sensitive routes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        var now = 2_000_000L
        var loads = 0
        var shows = 0

        val provider = object : InterstitialAdProvider {
            override fun loadAd(
                appContext: Context,
                adUnitId: String,
                callbacks: InterstitialLoadCallbacks
            ) {
                loads++
                callbacks.onLoaded(object : InterstitialAdHandle {
                    override fun show(activity: Activity, callbacks: InterstitialFullScreenCallbacks) {
                        shows++
                        callbacks.onAdShowedFullScreenContent()
                        callbacks.onAdImpression()
                        callbacks.onAdDismissedFullScreenContent()
                    }

                    override fun dispose() {}
                })
            }
        }

        val singleton = InterstitialAdManager.getInstance()
        singleton.resetForTesting(
            firstSessionTimestamp = now - 200_000L,
            config = InterstitialConfig(),
            adProvider = provider,
            timeProvider = { now },
            isNetworkAvailableProvider = { true }
        )

        val admobManager = AdMobManager(
            appContext = context,
            timeProvider = { now },
            sdkInitializer = { _, onReady -> onReady() }
        )
        assertSame(singleton, admobManager.interstitialAdManager)

        // Before consent is obtained, navigation works and never triggers an ad load
        var navigated = 0
        repeat(4) {
            admobManager.handleInterstitialNavigationClick(activity, "home") { navigated++ }
        }
        assertEquals(4, navigated)
        assertEquals(0, loads)
        assertEquals(0, shows)

        // After consent, simulate eligible screen gating & active quiz suppression
        singleton.resetForTesting(
            firstSessionTimestamp = now - 200_000L,
            config = InterstitialConfig(),
            adProvider = provider,
            timeProvider = { now },
            canRequestAdsProvider = { true },
            isAppActiveProvider = { true },
            isNetworkAvailableProvider = { true },
            isScreenEligibleProvider = { route ->
                !admobManager.frequencyManager.isActiveTestRunning &&
                    (route == null || route !in InterstitialAdManager.DEFAULT_INELIGIBLE_ROUTES)
            }
        )

        admobManager.applyConsentSnapshot(
            umpCanRequestAds = true,
            consentStatus = ConsentInformation.ConsentStatus.OBTAINED,
            privacyOptionsRequired = false,
            fromFailure = false
        )

        // Clicks 1, 2, 3 (click 3 prefetches)
        repeat(3) {
            admobManager.handleInterstitialNavigationClick(activity, "home") { navigated++ }
        }
        assertEquals(1, loads)
        assertEquals(0, shows)

        // While on active quiz screen, display must be suppressed even at click 4
        admobManager.setActiveTestRunning(true)
        admobManager.handleInterstitialNavigationClick(activity, "quiz") { navigated++ }
        assertEquals(0, shows)
        assertEquals(8, navigated)

        // Once quiz finishes and user navigates to eligible screen, interstitial shows once
        admobManager.setActiveTestRunning(false)
        admobManager.handleInterstitialNavigationClick(activity, "result") { navigated++ }
        assertEquals(1, shows)
        assertEquals(9, navigated)
        assertFalse(singleton.isAdReadyAndFresh())
        assertTrue(singleton.getLastAdDismissedTime() == now)
    }
}

package com.example

import android.app.Activity
import android.content.Context
import com.example.ads.AdMediaLifecycleCallbacks
import com.example.ads.InterstitialAdHandle
import com.example.ads.InterstitialAdManager
import com.example.ads.InterstitialAdProvider
import com.example.ads.InterstitialConfig
import com.example.ads.InterstitialFullScreenCallbacks
import com.example.ads.InterstitialLoadCallbacks
import com.example.ads.InterstitialLogger
import com.example.ads.LocalInterstitialRemoteConfigAdapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.lang.reflect.Modifier
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InterstitialAdManagerTest {

    private var fakeNow = 1_000_000L
    private lateinit var activity: Activity
    private lateinit var manager: InterstitialAdManager
    private lateinit var mockProvider: FakeInterstitialProvider
    private lateinit var recordingLogger: RecordingLogger
    private var pauseCount = 0
    private var resumeCount = 0
    private var online = true
    private var consentAllowed = true
    private var appActive = true

    private class RecordingLogger : InterstitialLogger {
        val events = mutableListOf<String>()
        override fun logEvent(event: String, details: String) {
            events.add(event)
        }
    }

    private class FakeAdHandle(
        private val onShow: (InterstitialFullScreenCallbacks) -> Unit = { cbs ->
            cbs.onAdShowedFullScreenContent()
            cbs.onAdImpression()
            cbs.onAdDismissedFullScreenContent()
        }
    ) : InterstitialAdHandle {
        var showCalls = 0
        var disposed = false
        override fun show(activity: Activity, callbacks: InterstitialFullScreenCallbacks) {
            showCalls++
            onShow(callbacks)
        }

        override fun dispose() {
            disposed = true
        }
    }

    private class FakeInterstitialProvider : InterstitialAdProvider {
        var loadCalls = 0
        var pendingCallbacks: InterstitialLoadCallbacks? = null
        var autoCompleteAd: FakeAdHandle? = null
        var autoFailCode: Int? = null

        override fun loadAd(
            appContext: Context,
            adUnitId: String,
            callbacks: InterstitialLoadCallbacks
        ) {
            loadCalls++
            pendingCallbacks = callbacks
            val fail = autoFailCode
            val ad = autoCompleteAd
            when {
                fail != null -> callbacks.onFailedToLoad(fail, "simulated_failure")
                ad != null -> callbacks.onLoaded(ad)
            }
        }
    }

    @Before
    fun setUp() {
        fakeNow = 1_000_000L
        pauseCount = 0
        resumeCount = 0
        online = true
        consentAllowed = true
        appActive = true
        activity = Robolectric.buildActivity(Activity::class.java).create().get()
        mockProvider = FakeInterstitialProvider()
        recordingLogger = RecordingLogger()
        manager = InterstitialAdManager.getInstance()
        manager.resetForTesting(
            // Start past grace period by default unless a test explicitly tests grace period
            firstSessionTimestamp = fakeNow - InterstitialConfig.DEFAULT_NEW_USER_GRACE_PERIOD_MS - 1_000L,
            config = InterstitialConfig(),
            adProvider = mockProvider,
            timeProvider = { fakeNow },
            logger = recordingLogger,
            mediaCallbacks = object : AdMediaLifecycleCallbacks {
                override fun onPauseForAd() { pauseCount++ }
                override fun onResumeAfterAd() { resumeCount++ }
            },
            sharedShowingFullScreenAd = AtomicBoolean(false),
            canRequestAdsProvider = { consentAllowed },
            isAppActiveProvider = { appActive },
            isNetworkAvailableProvider = { online }
        )
    }

    @Test
    fun `1 no ad loading occurs on initialization or launch`() {
        assertEquals(0, mockProvider.loadCalls)
        assertFalse(manager.isAdLoading())
        assertFalse(manager.isAdReadyAndFresh())
    }

    @Test
    fun `2 and 3 no preload on clicks 1 and 2 then prefetch starts on click 3`() {
        var navCount = 0
        manager.handleNavigationClick(activity, "home") { navCount++ }
        assertEquals(0, mockProvider.loadCalls)
        assertEquals(1, manager.getClickCount())

        manager.handleNavigationClick(activity, "subjects") { navCount++ }
        assertEquals(0, mockProvider.loadCalls)
        assertEquals(2, manager.getClickCount())

        manager.handleNavigationClick(activity, "mocks") { navCount++ }
        assertEquals(1, mockProvider.loadCalls)
        assertTrue(manager.isAdLoading())
        assertEquals(3, manager.getClickCount())
        assertEquals(3, navCount)
        assertTrue(recordingLogger.events.contains("PREFETCH_TRIGGERED"))
    }

    @Test
    fun `4 duplicate load requests are blocked while loading lock is held`() {
        assertTrue(manager.loadAd(activity.applicationContext))
        assertFalse("Second simultaneous load must be blocked", manager.loadAd(activity.applicationContext))
        assertEquals(1, mockProvider.loadCalls)
        assertTrue(recordingLogger.events.contains("LOAD_SKIPPED_ALREADY_LOADING"))
    }

    @Test
    fun `5 failed load activates retry backoff and clears loading lock`() {
        mockProvider.autoFailCode = 3
        assertTrue(manager.loadAd(activity.applicationContext))
        assertFalse(manager.isAdLoading())
        assertEquals(fakeNow, manager.getLastLoadFailureTime())

        // Attempt before 20s backoff expires
        fakeNow += 5_000L
        assertFalse(manager.loadAd(activity.applicationContext))
        assertEquals(1, mockProvider.loadCalls)
        assertTrue(recordingLogger.events.contains("RETRY_BACKOFF_ACTIVE"))

        // Attempt after backoff expires succeeds
        fakeNow += 20_000L
        mockProvider.autoFailCode = null
        mockProvider.autoCompleteAd = FakeAdHandle()
        assertTrue(manager.loadAd(activity.applicationContext))
        assertEquals(2, mockProvider.loadCalls)
        assertTrue(manager.isAdReadyAndFresh())
    }

    @Test
    fun `6 navigation continues immediately when no ad is available`() {
        var navigated = false
        manager.handleNavigationClick(activity, "home") { navigated = true }
        assertTrue(navigated)
        assertTrue(recordingLogger.events.contains("NAV_FALLBACK"))
    }

    @Test
    fun `7 expired cached ad is disposed cleared and treated as empty`() {
        val handle = FakeAdHandle()
        mockProvider.autoCompleteAd = handle
        assertTrue(manager.loadAd(activity.applicationContext))
        assertTrue(manager.isAdReadyAndFresh())

        fakeNow += InterstitialConfig.DEFAULT_AD_EXPIRY_MS + 1L
        assertFalse(manager.isAdReadyAndFresh())
        assertTrue("Expired ad must be disposed", handle.disposed)
        assertTrue(recordingLogger.events.contains("AD_CACHE_EXPIRED"))
    }

    @Test
    fun `8 and 11 click threshold 4 displays ad resets count pauses and resumes audio and navigates once`() {
        val handle = FakeAdHandle { cbs ->
            cbs.onAdShowedFullScreenContent()
            cbs.onAdImpression()
            cbs.onAdDismissedFullScreenContent()
            // Simulate accidental duplicate dismiss callback
            cbs.onAdDismissedFullScreenContent()
        }
        mockProvider.autoCompleteAd = handle

        var navCalls = 0
        manager.handleNavigationClick(activity, "home") { navCalls++ } // 1
        manager.handleNavigationClick(activity, "home") { navCalls++ } // 2
        manager.handleNavigationClick(activity, "home") { navCalls++ } // 3 -> preload + loaded
        assertEquals(1, mockProvider.loadCalls)
        assertEquals(0, handle.showCalls)

        manager.handleNavigationClick(activity, "home") { navCalls++ } // 4 -> show -> dismiss -> nav once
        assertEquals(1, handle.showCalls)
        assertEquals(4, navCalls)
        assertEquals(0, manager.getClickCount())
        assertEquals(1, pauseCount)
        assertEquals(1, resumeCount)
        assertEquals(fakeNow, manager.getLastAdDismissedTime())
        // Must NOT immediately preload after dismissal (waits for next N-1 click)
        assertEquals(1, mockProvider.loadCalls)
    }

    @Test
    fun `9 cooldown blocks subsequent impressions until COOLDOWN_MS elapses`() {
        val firstAd = FakeAdHandle()
        mockProvider.autoCompleteAd = firstAd

        // Trigger first impression (clicks 1..4)
        repeat(4) { manager.handleNavigationClick(activity, "home") {} }
        assertEquals(1, firstAd.showCalls)

        // Advance only 30s (< 60s cooldown) and load next cycle's ad
        fakeNow += 30_000L
        val secondAd = FakeAdHandle()
        mockProvider.autoCompleteAd = secondAd
        repeat(4) { manager.handleNavigationClick(activity, "home") {} }
        assertEquals("Cooldown must block display before 60s", 0, secondAd.showCalls)
        assertTrue(recordingLogger.events.contains("COOLDOWN_ACTIVE"))

        // Advance past cooldown -> next eligible click displays
        fakeNow += 31_000L
        manager.handleNavigationClick(activity, "home") {}
        assertEquals(1, secondAd.showCalls)
    }

    @Test
    fun `10 new user grace period suppresses impressions until elapsed`() {
        manager.resetForTesting(
            firstSessionTimestamp = fakeNow,
            config = InterstitialConfig(enableNewUserGrace = true, newUserGracePeriodMs = 120_000L),
            adProvider = mockProvider,
            timeProvider = { fakeNow },
            logger = recordingLogger,
            canRequestAdsProvider = { true },
            isAppActiveProvider = { true },
            isNetworkAvailableProvider = { true }
        )
        val handle = FakeAdHandle()
        mockProvider.autoCompleteAd = handle

        repeat(4) { manager.handleNavigationClick(activity, "home") {} }
        assertEquals(0, handle.showCalls)
        assertTrue(recordingLogger.events.contains("GRACE_PERIOD_ACTIVE"))

        fakeNow += 121_000L
        manager.handleNavigationClick(activity, "home") {}
        assertEquals(1, handle.showCalls)
    }

    @Test
    fun `12 and 13 failed ad display resumes audio navigates once and does not start cooldown`() {
        val failingAd = FakeAdHandle { cbs ->
            cbs.onAdFailedToShowFullScreenContent(2, "display_failed")
            // Duplicate callback ignored
            cbs.onAdFailedToShowFullScreenContent(2, "display_failed")
        }
        mockProvider.autoCompleteAd = failingAd

        var navCalls = 0
        repeat(3) { manager.handleNavigationClick(activity, "home") { navCalls++ } }
        manager.handleNavigationClick(activity, "home") { navCalls++ }

        assertEquals(4, navCalls)
        assertEquals(1, pauseCount)
        assertEquals(1, resumeCount)
        assertEquals("Failed display must not count as dismissal cooldown", 0L, manager.getLastAdDismissedTime())
        assertTrue(recordingLogger.events.contains("AD_DISPLAY_FAILED"))
    }

    @Test
    fun `14 singleton holds zero Activity or Context or View fields`() {
        val fields = InterstitialAdManager::class.java.declaredFields.filterNot {
            Modifier.isStatic(it.modifiers)
        }
        fields.forEach { field ->
            val typeName = field.type.name
            assertFalse(
                "Singleton must not store Activity: ${field.name}",
                Activity::class.java.isAssignableFrom(field.type)
            )
            assertFalse(
                "Singleton must not store Context: ${field.name}",
                Context::class.java.isAssignableFrom(field.type)
            )
            assertFalse(
                "Singleton must not store View: ${field.name}",
                typeName.contains("android.view.View")
            )
        }
    }

    @Test
    fun `15 remote config validation enforces safe fallback bounds`() {
        val adapter = LocalInterstitialRemoteConfigAdapter()
        val validated = adapter.applyRawValues(
            mapOf(
                InterstitialConfig.KEY_CLICK_THRESHOLD to 1, // invalid (< 3)
                InterstitialConfig.KEY_COOLDOWN_MS to -500L, // invalid (<= 0)
                InterstitialConfig.KEY_AD_EXPIRY_MS to 0L, // invalid (<= 0)
                InterstitialConfig.KEY_RETRY_BACKOFF_MS to -10L, // invalid (<= 0)
                InterstitialConfig.KEY_NEW_USER_GRACE_PERIOD_MS to -100L, // invalid (< 0)
                InterstitialConfig.KEY_ENABLE_NEW_USER_GRACE to "false",
                InterstitialConfig.KEY_ENABLE_INTERSTITIAL to "true"
            )
        )
        assertEquals(InterstitialConfig.DEFAULT_CLICK_THRESHOLD, validated.clickThreshold)
        assertEquals(InterstitialConfig.DEFAULT_COOLDOWN_MS, validated.cooldownMs)
        assertEquals(InterstitialConfig.DEFAULT_AD_EXPIRY_MS, validated.adExpiryMs)
        assertEquals(InterstitialConfig.DEFAULT_RETRY_BACKOFF_MS, validated.retryBackoffMs)
        assertEquals(InterstitialConfig.DEFAULT_NEW_USER_GRACE_PERIOD_MS, validated.newUserGracePeriodMs)
        assertFalse(validated.enableNewUserGrace)
        assertTrue(validated.enableInterstitial)
    }

    @Test
    fun `16 offline navigation remains completely non-blocking`() {
        online = false
        var navCount = 0
        repeat(5) {
            manager.handleNavigationClick(activity, "home") { navCount++ }
        }
        assertEquals(5, navCount)
        assertEquals(0, mockProvider.loadCalls)
        assertTrue(recordingLogger.events.contains("LOAD_SKIPPED_OFFLINE"))
    }
}

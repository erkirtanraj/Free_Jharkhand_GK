package com.example

import android.app.Activity
import android.content.Context
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdAnalyticsLogger
import com.example.ads.AdFrequencyManager
import com.example.ads.AdLifecycleManager
import com.example.ads.AdPlacement
import com.example.ads.AdPreloadConfig
import com.example.ads.AdPreloadManager
import com.example.ads.ClickTrackingManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdPreloadSystemTest {

    private class RecordingLogger : AdAnalyticsLogger {
        val events = mutableListOf<String>()
        override fun onAdRequestInitiated(placement: AdPlacement, attempt: Int) {
            events.add("REQUEST:${placement.key}:$attempt")
        }
        override fun onAdLoaded(placement: AdPlacement, loadDurationMs: Long) {
            events.add("LOADED:${placement.key}")
        }
        override fun onAdFailedToLoad(
            placement: AdPlacement,
            errorCode: Int,
            errorMessage: String,
            willRetry: Boolean,
            retryDelayMs: Long
        ) {
            events.add("FAILED:${placement.key}:$willRetry:$retryDelayMs")
        }
        override fun onNMinusOnePreloadTriggered(placement: AdPlacement, clickCount: Int, threshold: Int) {
            events.add("N_MINUS_1:${placement.key}:$clickCount/$threshold")
        }
        override fun onAdImpression(placement: AdPlacement) {
            events.add("IMPRESSION:${placement.key}")
        }
        override fun onAdClicked(placement: AdPlacement) {
            events.add("CLICKED:${placement.key}")
        }
        override fun onAdDismissed(placement: AdPlacement) {
            events.add("DISMISSED:${placement.key}")
        }
        override fun onAdReloadInitiated(placement: AdPlacement, reason: String) {
            events.add("RELOAD:${placement.key}:$reason")
        }
    }

    @Test
    fun `default N=2 click strategy preloads on click 1 shows on click 2 and resets cleanly`() {
        var now = 10_000L
        val logger = RecordingLogger()
        val preloads = mutableListOf<AdPlacement>()
        val tracker = ClickTrackingManager(
            initialConfig = AdPreloadConfig(
                clickThresholds = mapOf(AdPlacement.INTERSTITIAL_RESULT to 2),
                clickDebounceMs = 500L
            ),
            timeProvider = { now },
            logger = logger
        )
        tracker.setOnPreloadRequestedListener { preloads.add(it) }

        // Click 1 -> N-1 triggers preload, does not show
        val click1 = tracker.recordEligibleClick(AdPlacement.INTERSTITIAL_RESULT, isAdReady = false)
        assertTrue(click1.shouldPreloadNow)
        assertFalse(click1.shouldShowNow)
        assertEquals(1, click1.clickCount)
        assertEquals(listOf(AdPlacement.INTERSTITIAL_RESULT), preloads)
        assertTrue(logger.events.contains("N_MINUS_1:interstitial_result:1/2"))

        // Click 2 (after debounce) -> show eligible, no duplicate preload
        now += 1_000L
        val click2 = tracker.recordEligibleClick(AdPlacement.INTERSTITIAL_RESULT, isAdReady = true)
        assertFalse(click2.shouldPreloadNow)
        assertTrue(click2.shouldShowNow)
        assertEquals(2, click2.clickCount)
        assertEquals(1, preloads.size)

        // Reset after ad display starts a fresh cycle
        tracker.resetAfterAdDisplay(AdPlacement.INTERSTITIAL_RESULT)
        assertEquals(0, tracker.getClickCount(AdPlacement.INTERSTITIAL_RESULT))

        now += 1_000L
        val nextCycleClick1 = tracker.recordEligibleClick(AdPlacement.INTERSTITIAL_RESULT, isAdReady = false)
        assertTrue(nextCycleClick1.shouldPreloadNow)
        assertFalse(nextCycleClick1.shouldShowNow)
        assertEquals(2, preloads.size)
    }

    @Test
    fun `custom N=4 threshold preloads strictly at click 3 and shows at click 4`() {
        var now = 1_000L
        val preloads = mutableListOf<AdPlacement>()
        val tracker = ClickTrackingManager(
            initialConfig = AdPreloadConfig(
                clickThresholds = mapOf(AdPlacement.REWARDED_TEST_START to 4),
                clickDebounceMs = 300L
            ),
            timeProvider = { now }
        )
        tracker.setOnPreloadRequestedListener { preloads.add(it) }

        val c1 = tracker.recordEligibleClick(AdPlacement.REWARDED_TEST_START)
        now += 500L
        val c2 = tracker.recordEligibleClick(AdPlacement.REWARDED_TEST_START)
        now += 500L
        val c3 = tracker.recordEligibleClick(AdPlacement.REWARDED_TEST_START)
        now += 500L
        val c4 = tracker.recordEligibleClick(AdPlacement.REWARDED_TEST_START, isAdReady = true)

        assertFalse(c1.shouldPreloadNow)
        assertFalse(c2.shouldPreloadNow)
        assertTrue("Click 3 must trigger N-1 preload for threshold 4", c3.shouldPreloadNow)
        assertFalse(c3.shouldShowNow)
        assertFalse(c4.shouldPreloadNow)
        assertTrue("Click 4 must signal show eligibility for threshold 4", c4.shouldShowNow)
        assertEquals(1, preloads.size)
    }

    @Test
    fun `rapid taps are debounced and active critical interaction suppresses counting`() {
        var now = 5_000L
        val tracker = ClickTrackingManager(
            initialConfig = AdPreloadConfig(clickDebounceMs = 650L),
            timeProvider = { now }
        )

        val first = tracker.recordEligibleClick(AdPlacement.NATIVE_FEED)
        assertEquals(1, first.clickCount)

        // Tap 200ms later is debounced
        now += 200L
        val rapidTap = tracker.recordEligibleClick(AdPlacement.NATIVE_FEED)
        assertEquals("debounced_rapid_tap", rapidTap.ignoredReason)
        assertEquals(1, rapidTap.clickCount)

        // Active test suppresses eligible click tracking
        now += 2_000L
        tracker.setCriticalInteractionActive(true)
        val duringQuiz = tracker.recordEligibleClick(AdPlacement.NATIVE_FEED)
        assertEquals("critical_interaction_active", duringQuiz.ignoredReason)
        assertEquals(1, duringQuiz.clickCount)
    }

    @Test
    fun `preload manager deduplicates in-flight loads computes exponential backoff and replays on reconnect`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val logger = RecordingLogger()
        var online = true
        var consentReady = true
        val dispatcher = UnconfinedTestDispatcher()
        val manager = AdPreloadManager(
            appContext = context,
            config = AdPreloadConfig(
                initialBackoffMs = 2_000L,
                maxBackoffMs = 16_000L,
                maxRetryAttempts = 3
            ),
            logger = logger,
            networkChecker = { online },
            ioDispatcher = dispatcher,
            mainDispatcher = dispatcher
        )
        manager.setCanRequestAdsProvider { consentReady }

        var replayed = 0
        manager.registerLoader(AdPlacement.INTERSTITIAL_RESULT) { replayed++ }

        // Single-flight deduplication
        assertTrue(manager.tryBeginLoad(AdPlacement.INTERSTITIAL_RESULT))
        assertFalse("Duplicate in-flight load must be rejected", manager.tryBeginLoad(AdPlacement.INTERSTITIAL_RESULT))
        manager.markLoadSuccess(AdPlacement.INTERSTITIAL_RESULT, loadDurationMs = 120L)
        assertTrue(logger.events.contains("LOADED:interstitial_result"))

        // Exponential backoff capped at maxBackoffMs
        assertEquals(2_000L, manager.computeBackoffDelayMs(1))
        assertEquals(4_000L, manager.computeBackoffDelayMs(2))
        assertEquals(8_000L, manager.computeBackoffDelayMs(3))
        assertEquals(16_000L, manager.computeBackoffDelayMs(4))
        assertEquals(16_000L, manager.computeBackoffDelayMs(8))

        // Offline defers preload and replays automatically on reconnect
        online = false
        assertFalse(manager.tryBeginLoad(AdPlacement.INTERSTITIAL_RESULT))
        online = true
        manager.flushPendingOnReconnect()
        assertEquals(1, replayed)
        assertTrue(logger.events.contains("RELOAD:interstitial_result:network_reconnected"))

        // Consent revoked blocks load completely
        consentReady = false
        assertFalse(manager.tryBeginLoad(AdPlacement.INTERSTITIAL_RESULT))
        manager.release()
    }

    @Test
    fun `lifecycle manager ignores cold start and blocked routes and forwards pause resume destroy`() {
        val frequency = AdFrequencyManager()
        val lifecycleManager = AdLifecycleManager(frequency)
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val owner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this)
            override val lifecycle: Lifecycle get() = registry
        }

        var foregroundCount = 0
        var pausedCount = 0
        var resumedCount = 0
        var destroyedCount = 0
        lifecycleManager.addListener(object : AdLifecycleManager.LifecycleListener {
            override fun onAppForegrounded(activity: Activity?, currentRoute: String?) {
                foregroundCount++
            }
            override fun onActivityPaused() {
                pausedCount++
            }
            override fun onActivityResumed() {
                resumedCount++
            }
            override fun onActivityDestroyed() {
                destroyedCount++
            }
        })

        lifecycleManager.attach(owner, activity)
        lifecycleManager.currentRoute = "home"

        // Cold start does NOT trigger foreground App Open
        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        assertEquals(0, foregroundCount)

        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        assertEquals(1, resumedCount)

        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        assertEquals(1, pausedCount)

        // Genuine return from background triggers onAppForegrounded
        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        assertEquals(1, foregroundCount)

        // Blocked routes and active quiz suppress App Open
        assertTrue(lifecycleManager.isRouteBlockedForAppOpen("splash"))
        assertTrue(lifecycleManager.isRouteBlockedForAppOpen("onboarding"))
        assertTrue(lifecycleManager.isRouteBlockedForAppOpen("quiz"))
        assertFalse(lifecycleManager.isRouteBlockedForAppOpen("home"))
        lifecycleManager.setActiveTestRunning(true)
        assertTrue(lifecycleManager.isRouteBlockedForAppOpen("home"))

        // Destroy cleans up listener & weak activity reference
        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        assertEquals(1, destroyedCount)
        assertEquals(null, lifecycleManager.currentActivity())
    }
}

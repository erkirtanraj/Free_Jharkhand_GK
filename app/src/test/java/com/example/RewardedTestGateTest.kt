package com.example

import com.example.ads.RewardedAdCompletionTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardedTestGateTest {

    @Test
    fun `test starts strictly after reward is earned AND ad is dismissed`() {
        var testStarted = 0
        var dismissedIncomplete = 0
        var fallbackCalled = 0

        val tracker = RewardedAdCompletionTracker(
            onCompleted = { testStarted++ },
            onDismissedIncomplete = { dismissedIncomplete++ },
            onFailedFallback = { fallbackCalled++ }
        )

        // Earning reward while ad is still on screen must NOT start the test yet
        tracker.markRewardEarned()
        assertEquals(0, testStarted)
        assertEquals(0, dismissedIncomplete)
        assertEquals(0, fallbackCalled)

        // Dismissing after reward earned starts the test exactly once
        tracker.onDismissed()
        assertEquals(1, testStarted)
        assertEquals(0, dismissedIncomplete)
        assertEquals(0, fallbackCalled)

        // Duplicate dismiss callbacks are ignored
        tracker.onDismissed()
        assertEquals(1, testStarted)
    }

    @Test
    fun `dismissing rewarded ad before completion does NOT start the test`() {
        var testStarted = false
        var dismissedIncomplete = false
        var fallbackCalled = false

        val tracker = RewardedAdCompletionTracker(
            onCompleted = { testStarted = true },
            onDismissedIncomplete = { dismissedIncomplete = true },
            onFailedFallback = { fallbackCalled = true }
        )

        tracker.onDismissed()

        assertFalse(testStarted)
        assertTrue(dismissedIncomplete)
        assertFalse(fallbackCalled)
    }

    @Test
    fun `failed to show ad falls back safely so student is not blocked`() {
        var testStarted = false
        var dismissedIncomplete = false
        var fallbackCalled = false

        val tracker = RewardedAdCompletionTracker(
            onCompleted = { testStarted = true },
            onDismissedIncomplete = { dismissedIncomplete = true },
            onFailedFallback = { fallbackCalled = true }
        )

        tracker.onFailedToShow()

        assertFalse(testStarted)
        assertFalse(dismissedIncomplete)
        assertTrue(fallbackCalled)
    }
}

package com.example.ads

import java.util.concurrent.ConcurrentHashMap

/**
 * Outcome returned after recording an eligible user interaction for a placement.
 */
data class ClickEvaluation(
    val placement: AdPlacement,
    val clickCount: Int,
    val threshold: Int,
    val preloadTriggerCount: Int,
    val shouldPreloadNow: Boolean,
    val shouldShowNow: Boolean,
    val ignoredReason: String? = null
)

/**
 * Thread-safe N-1 Click Tracking Manager.
 *
 * Tracks eligible navigation clicks per [AdPlacement], prevents counting accidental
 * rapid taps via debouncing, suppresses tracking during critical interactions
 * (e.g., active quiz/mock test), and triggers preloading strictly at `N - 1`.
 */
class ClickTrackingManager(
    initialConfig: AdPreloadConfig = AdPreloadConfig(),
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
    private val logger: AdAnalyticsLogger = LogcatAdAnalyticsLogger()
) {
    @Volatile
    private var config: AdPreloadConfig = initialConfig

    @Volatile
    private var isCriticalInteractionActive: Boolean = false

    private val clickCounters = ConcurrentHashMap<AdPlacement, Int>()
    private val preloadTriggeredForCycle = ConcurrentHashMap<AdPlacement, Boolean>()
    private val lastClickTimestampMs = ConcurrentHashMap<AdPlacement, Long>()

    @Volatile
    private var onPreloadRequested: ((AdPlacement) -> Unit)? = null

    fun setOnPreloadRequestedListener(listener: (AdPlacement) -> Unit) {
        onPreloadRequested = listener
    }

    fun updateConfig(newConfig: AdPreloadConfig) {
        config = newConfig
    }

    fun currentConfig(): AdPreloadConfig = config

    fun setCriticalInteractionActive(active: Boolean) {
        isCriticalInteractionActive = active
    }

    /**
     * Records a single eligible user click for [placement].
     *
     * Example (threshold N = 2):
     * - Click 1 -> `shouldPreloadNow = true`, `shouldShowNow = false` (fires preload listener once).
     * - Click 2 -> `shouldPreloadNow = false`, `shouldShowNow = true`.
     * - Subsequent clicks before reset keep `shouldShowNow = true` without re-triggering preload.
     */
    @Synchronized
    fun recordEligibleClick(
        placement: AdPlacement,
        isAdReady: Boolean = false
    ): ClickEvaluation {
        val threshold = config.thresholdFor(placement)
        val preloadTrigger = config.preloadTriggerFor(placement)

        if (isCriticalInteractionActive) {
            return ClickEvaluation(
                placement = placement,
                clickCount = clickCounters[placement] ?: 0,
                threshold = threshold,
                preloadTriggerCount = preloadTrigger,
                shouldPreloadNow = false,
                shouldShowNow = false,
                ignoredReason = "critical_interaction_active"
            )
        }

        val now = timeProvider()
        val lastClick = lastClickTimestampMs[placement] ?: 0L
        if (lastClick > 0L && (now - lastClick) < config.clickDebounceMs) {
            return ClickEvaluation(
                placement = placement,
                clickCount = clickCounters[placement] ?: 0,
                threshold = threshold,
                preloadTriggerCount = preloadTrigger,
                shouldPreloadNow = false,
                shouldShowNow = false,
                ignoredReason = "debounced_rapid_tap"
            )
        }

        lastClickTimestampMs[placement] = now
        val nextCount = (clickCounters[placement] ?: 0) + 1
        clickCounters[placement] = nextCount

        val alreadyTriggered = preloadTriggeredForCycle[placement] == true
        val shouldPreload = !alreadyTriggered && !isAdReady && nextCount >= preloadTrigger
        if (shouldPreload) {
            preloadTriggeredForCycle[placement] = true
            logger.onNMinusOnePreloadTriggered(placement, nextCount, threshold)
            onPreloadRequested?.invoke(placement)
        }

        return ClickEvaluation(
            placement = placement,
            clickCount = nextCount,
            threshold = threshold,
            preloadTriggerCount = preloadTrigger,
            shouldPreloadNow = shouldPreload,
            shouldShowNow = nextCount >= threshold
        )
    }

    /**
     * Convenience helper when a single navigation tap counts toward multiple eligible placements.
     */
    fun recordEligibleNavigationClick(
        placements: Collection<AdPlacement>,
        readinessProvider: (AdPlacement) -> Boolean = { false }
    ): Map<AdPlacement, ClickEvaluation> {
        return placements.associateWith { placement ->
            recordEligibleClick(placement, isAdReady = readinessProvider(placement))
        }
    }

    @Synchronized
    fun getClickCount(placement: AdPlacement): Int = clickCounters[placement] ?: 0

    @Synchronized
    fun isReadyToShowByCount(placement: AdPlacement): Boolean {
        return (clickCounters[placement] ?: 0) >= config.thresholdFor(placement)
    }

    /**
     * Resets the counter and preload trigger flag after an ad impression/display completes.
     */
    @Synchronized
    fun resetAfterAdDisplay(placement: AdPlacement) {
        clickCounters[placement] = 0
        preloadTriggeredForCycle[placement] = false
    }

    /**
     * Allows a new N-1 preload trigger on the next eligible click (e.g., if a cached ad expired
     * or failed to load earlier and the user continues navigating).
     */
    @Synchronized
    fun resetPreloadTrigger(placement: AdPlacement) {
        preloadTriggeredForCycle[placement] = false
    }

    @Synchronized
    fun clearAll() {
        clickCounters.clear()
        preloadTriggeredForCycle.clear()
        lastClickTimestampMs.clear()
    }
}

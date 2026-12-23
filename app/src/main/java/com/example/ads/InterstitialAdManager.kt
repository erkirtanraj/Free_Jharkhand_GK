package com.example.ads

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Production-ready, app-level singleton managing Google AdMob Interstitial Ads with:
 * - Single-slot in-memory cache (at most ONE cached interstitial ad)
 * - N-1 smart lookahead prefetching (`PRELOAD_AT = CLICK_THRESHOLD - 1`; never loads on launch)
 * - Dual-gate impression control (click threshold + cooldown + new-user grace + validity + app state)
 * - Non-blocking Path A (ready -> show -> navigate exactly once) & Path B (not ready -> navigate immediately)
 * - Zero stored Activity, Context, Widget, BuildContext, or screen references (zero memory leaks)
 * - Injectable clock, ad provider, Remote Config adapter, and logger for deterministic unit testing
 */
class InterstitialAdManager private constructor() {

    private val lock = Any()

    // Single-slot in-memory cache & state (NO Activity or Context stored anywhere in this singleton)
    @Volatile
    private var cachedAd: InterstitialAdHandle? = null

    @Volatile
    private var adLoadedTimestamp: Long = 0L

    @Volatile
    private var isLoading: Boolean = false

    @Volatile
    private var clickCount: Int = 0

    @Volatile
    private var lastAdDismissedTime: Long = 0L

    @Volatile
    private var lastLoadFailureTime: Long = 0L

    @Volatile
    private var firstSessionTimestamp: Long = 0L

    // Injectable dependencies & policies
    @Volatile
    private var configProvider: InterstitialRemoteConfigProvider = LocalInterstitialRemoteConfigAdapter()

    @Volatile
    private var activeConfig: InterstitialConfig = configProvider.getConfig().validated()

    @Volatile
    private var adProvider: InterstitialAdProvider = GoogleMobileAdsInterstitialProvider

    @Volatile
    private var adUnitIdProvider: () -> String = { AdConfig.interstitialAdUnitId }

    @Volatile
    private var timeProvider: () -> Long = { System.currentTimeMillis() }

    @Volatile
    private var logger: InterstitialLogger = DefaultInterstitialLogger()

    @Volatile
    private var mediaCallbacks: AdMediaLifecycleCallbacks? = null

    @Volatile
    private var canRequestAdsProvider: () -> Boolean = { true }

    @Volatile
    private var isAppActiveProvider: () -> Boolean = { true }

    @Volatile
    private var isNetworkAvailableProvider: () -> Boolean = { true }

    @Volatile
    private var isScreenEligibleProvider: (String?) -> Boolean = { route ->
        route == null || route !in DEFAULT_INELIGIBLE_ROUTES
    }

    @Volatile
    private var sharedShowingFullScreenAd: AtomicBoolean = AtomicBoolean(false)

    @Volatile
    private var isShowingOwnAd: Boolean = false

    @Volatile
    private var pendingConfigUpdate: InterstitialConfig? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    /**
     * One-time setup called from Application or [AdMobManager] (does NOT preload any ad on launch).
     */
    fun initialize(
        firstSessionTimestamp: Long = timeProvider(),
        configProvider: InterstitialRemoteConfigProvider? = null,
        adProvider: InterstitialAdProvider? = null,
        adUnitIdProvider: (() -> String)? = null,
        timeProvider: (() -> Long)? = null,
        logger: InterstitialLogger? = null,
        mediaCallbacks: AdMediaLifecycleCallbacks? = null,
        sharedShowingFullScreenAd: AtomicBoolean? = null,
        canRequestAdsProvider: (() -> Boolean)? = null,
        isAppActiveProvider: (() -> Boolean)? = null,
        isNetworkAvailableProvider: (() -> Boolean)? = null,
        isScreenEligibleProvider: ((String?) -> Boolean)? = null
    ) {
        synchronized(lock) {
            if (timeProvider != null) this.timeProvider = timeProvider
            if (logger != null) this.logger = logger
            if (configProvider != null) {
                this.configProvider = configProvider
                applyConfigSafelyLocked(configProvider.getConfig())
            }
            if (adProvider != null) this.adProvider = adProvider
            if (adUnitIdProvider != null) this.adUnitIdProvider = adUnitIdProvider
            if (mediaCallbacks != null) this.mediaCallbacks = mediaCallbacks
            if (sharedShowingFullScreenAd != null) this.sharedShowingFullScreenAd = sharedShowingFullScreenAd
            if (canRequestAdsProvider != null) this.canRequestAdsProvider = canRequestAdsProvider
            if (isAppActiveProvider != null) this.isAppActiveProvider = isAppActiveProvider
            if (isNetworkAvailableProvider != null) this.isNetworkAvailableProvider = isNetworkAvailableProvider
            if (isScreenEligibleProvider != null) this.isScreenEligibleProvider = isScreenEligibleProvider
            if (this.firstSessionTimestamp == 0L) {
                this.firstSessionTimestamp = firstSessionTimestamp.coerceAtLeast(0L)
            }
        }
    }

    /**
     * Refreshes config from the configured [InterstitialRemoteConfigProvider] without fetching
     * on every click and without disrupting any currently displayed ad.
     */
    fun refreshConfigFromProvider(): InterstitialConfig {
        synchronized(lock) {
            return applyConfigSafelyLocked(configProvider.getConfig())
        }
    }

    /**
     * Applies a validated configuration update immediately if idle, or defers it until the
     * active full-screen ad closes so ongoing impressions are never disrupted.
     */
    fun updateConfig(newConfig: InterstitialConfig): InterstitialConfig {
        synchronized(lock) {
            return applyConfigSafelyLocked(newConfig)
        }
    }

    private fun applyConfigSafelyLocked(rawConfig: InterstitialConfig): InterstitialConfig {
        val sanitized = rawConfig.validated()
        if (isShowingOwnAd) {
            pendingConfigUpdate = sanitized
            logger.logEvent("CONFIG_DEFERRED_ACTIVE_AD", "threshold=${sanitized.clickThreshold}")
            return activeConfig
        }
        activeConfig = sanitized
        pendingConfigUpdate = null
        logger.logEvent(
            "CONFIG_UPDATED",
            "enabled=${sanitized.enableInterstitial} threshold=${sanitized.clickThreshold} " +
                "cooldownMs=${sanitized.cooldownMs} expiryMs=${sanitized.adExpiryMs} " +
                "backoffMs=${sanitized.retryBackoffMs} graceEnabled=${sanitized.enableNewUserGrace} " +
                "graceMs=${sanitized.newUserGracePeriodMs}"
        )
        return sanitized
    }

    fun setMediaLifecycleCallbacks(callbacks: AdMediaLifecycleCallbacks?) {
        mediaCallbacks = callbacks
    }

    fun currentConfig(): InterstitialConfig = activeConfig
    fun getClickCount(): Int = clickCount
    fun isAdLoading(): Boolean = isLoading
    fun getLastAdDismissedTime(): Long = lastAdDismissedTime
    fun getLastLoadFailureTime(): Long = lastLoadFailureTime
    fun getFirstSessionTimestamp(): Long = firstSessionTimestamp

    /**
     * Validates cache freshness strictly via `now - adLoadedTimestamp < AD_EXPIRY_MS`.
     * Disposes and clears any expired cached ad immediately.
     */
    fun isAdReadyAndFresh(): Boolean {
        synchronized(lock) {
            return hasValidCachedAdLocked(timeProvider())
        }
    }

    private fun hasValidCachedAdLocked(now: Long): Boolean {
        val ad = cachedAd ?: run {
            _isReady.value = false
            return false
        }
        val expired = adLoadedTimestamp <= 0L || (now - adLoadedTimestamp) >= activeConfig.adExpiryMs
        if (expired) {
            logger.logEvent(
                "AD_CACHE_EXPIRED",
                "ageMs=${(now - adLoadedTimestamp).coerceAtLeast(0L)} expiryMs=${activeConfig.adExpiryMs}"
            )
            disposeCachedAdLocked()
            return false
        }
        return ad != null
    }

    private fun disposeCachedAdLocked() {
        val old = cachedAd
        cachedAd = null
        adLoadedTimestamp = 0L
        _isReady.value = false
        runCatching { old?.dispose() }
    }

    /**
     * Explicit single-flight preload. Respects monetization flag, consent, network,
     * valid cache check, loading lock, and retry backoff.
     */
    fun loadAd(appContext: Context, forceCheckOnly: Boolean = false): Boolean {
        val safeContext = appContext.applicationContext ?: appContext
        val now = timeProvider()
        val adUnitId: String

        synchronized(lock) {
            if (!activeConfig.enableInterstitial) {
                logger.logEvent("LOAD_SKIPPED_DISABLED")
                return false
            }
            if (!canRequestAdsProvider()) {
                logger.logEvent("LOAD_SKIPPED_CONSENT")
                return false
            }
            if (!isNetworkAvailableProvider()) {
                logger.logEvent("LOAD_SKIPPED_OFFLINE")
                return false
            }
            if (hasValidCachedAdLocked(now)) {
                logger.logEvent("LOAD_SKIPPED_ALREADY_CACHED")
                return false
            }
            if (isLoading) {
                logger.logEvent("LOAD_SKIPPED_ALREADY_LOADING")
                return false
            }
            if (lastLoadFailureTime > 0L && (now - lastLoadFailureTime) < activeConfig.retryBackoffMs) {
                val remaining = activeConfig.retryBackoffMs - (now - lastLoadFailureTime)
                logger.logEvent("RETRY_BACKOFF_ACTIVE", "remainingMs=$remaining")
                return false
            }
            if (forceCheckOnly) return true

            isLoading = true
            adUnitId = adUnitIdProvider()
        }

        logger.logEvent("AD_REQUEST_STARTED", "clickCount=$clickCount threshold=${activeConfig.clickThreshold}")
        adProvider.loadAd(
            appContext = safeContext,
            adUnitId = adUnitId,
            callbacks = object : InterstitialLoadCallbacks {
                override fun onLoaded(ad: InterstitialAdHandle) {
                    val loadedAt = timeProvider()
                    synchronized(lock) {
                        isLoading = false
                        // Ensure single-slot cache: dispose any unexpected prior instance
                        disposeCachedAdLocked()
                        cachedAd = ad
                        adLoadedTimestamp = loadedAt
                        lastLoadFailureTime = 0L
                        _isReady.value = true
                    }
                    logger.logEvent("AD_LOADED_SUCCESS")
                }

                override fun onFailedToLoad(errorCode: Int, errorMessage: String) {
                    val failedAt = timeProvider()
                    synchronized(lock) {
                        isLoading = false
                        lastLoadFailureTime = failedAt
                        _isReady.value = false
                    }
                    logger.logEvent("AD_LOAD_FAILED", "code=$errorCode msg=$errorMessage")
                }
            }
        )
        return true
    }

    /**
     * Primary public navigation entry point implementing:
     * - N-1 smart lookahead prefetching (`clickCount == CLICK_THRESHOLD - 1`)
     * - Dual-gate impression control (Gates A through E)
     * - Non-blocking Path A (ready -> show -> navigate once) & Path B (not ready -> navigate immediately)
     *
     * Never stores [activity].
     */
    fun handleNavigationClick(
        activity: Activity?,
        currentRoute: String? = null,
        onNavigate: () -> Unit
    ) {
        val navigateOnce = AtomicBoolean(false)
        fun executeNavigationOnce() {
            if (navigateOnce.compareAndSet(false, true)) {
                onNavigate()
            }
        }

        val now = timeProvider()
        val adToDisplay: InterstitialAdHandle?
        var shouldPrefetchContext: Context? = null

        synchronized(lock) {
            val cfg = activeConfig
            clickCount += 1
            logger.logEvent("NAV_CLICK_COUNT", "count=$clickCount threshold=${cfg.clickThreshold}")

            val preloadAt = cfg.preloadAtClickCount
            val hasValidAd = hasValidCachedAdLocked(now)

            // Gate checks for display (Path A)
            val gateA = clickCount >= cfg.clickThreshold
            val gateB = lastAdDismissedTime == 0L || (now - lastAdDismissedTime) >= cfg.cooldownMs
            val gateC = !cfg.enableNewUserGrace ||
                firstSessionTimestamp <= 0L ||
                (now - firstSessionTimestamp) >= cfg.newUserGracePeriodMs
            val gateD = hasValidAd
            val gateE = cfg.enableInterstitial &&
                canRequestAdsProvider() &&
                isAppActiveProvider() &&
                isScreenEligibleProvider(currentRoute) &&
                activity != null &&
                !activity.isFinishing &&
                !activity.isDestroyed &&
                !sharedShowingFullScreenAd.get() &&
                !isShowingOwnAd

            if (gateA && !gateB) {
                val remaining = cfg.cooldownMs - (now - lastAdDismissedTime)
                logger.logEvent("COOLDOWN_ACTIVE", "remainingMs=$remaining")
            }
            if (gateA && !gateC) {
                val remaining = cfg.newUserGracePeriodMs - (now - firstSessionTimestamp)
                logger.logEvent("GRACE_PERIOD_ACTIVE", "remainingMs=$remaining")
            }

            if (gateA && gateB && gateC && gateD && gateE) {
                // Path A: Ad is ready & all gates pass
                adToDisplay = cachedAd
                cachedAd = null
                adLoadedTimestamp = 0L
                _isReady.value = false
                clickCount = 0
                isShowingOwnAd = true
            } else {
                adToDisplay = null
                // Trigger N-1 lookahead prefetch at threshold - 1 (and allow Path B recovery
                // after backoff expires if a prior prefetch failed/expired before display).
                val eligibleForPrefetch = cfg.enableInterstitial &&
                    !hasValidAd &&
                    !isLoading &&
                    (clickCount == preloadAt || clickCount >= cfg.clickThreshold)
                if (eligibleForPrefetch) {
                    val backoffElapsed = lastLoadFailureTime == 0L ||
                        (now - lastLoadFailureTime) >= cfg.retryBackoffMs
                    if (backoffElapsed) {
                        logger.logEvent(
                            "PREFETCH_TRIGGERED",
                            "clickCount=$clickCount preloadAt=$preloadAt"
                        )
                        shouldPrefetchContext = activity?.applicationContext
                    } else {
                        val remaining = cfg.retryBackoffMs - (now - lastLoadFailureTime)
                        logger.logEvent("RETRY_BACKOFF_ACTIVE", "remainingMs=$remaining")
                    }
                }
            }
        }

        if (adToDisplay != null && activity != null) {
            if (!sharedShowingFullScreenAd.compareAndSet(false, true)) {
                synchronized(lock) {
                    isShowingOwnAd = false
                    adToDisplay.dispose()
                    applyPendingConfigLocked()
                }
                logger.logEvent("NAV_FALLBACK", "reason=another_fullscreen_ad_active")
                executeNavigationOnce()
                return
            }

            val callbacksSettled = AtomicBoolean(false)
            fun finishDisplayAndNavigate(isDismissal: Boolean, errorDetail: String? = null) {
                if (!callbacksSettled.compareAndSet(false, true)) return
                synchronized(lock) {
                    isShowingOwnAd = false
                    if (isDismissal) {
                        lastAdDismissedTime = timeProvider()
                    }
                    applyPendingConfigLocked()
                }
                sharedShowingFullScreenAd.set(false)
                runCatching { mediaCallbacks?.onResumeAfterAd() }
                if (isDismissal) {
                    logger.logEvent("AD_DISMISSED", "cooldownStartedAt=$lastAdDismissedTime")
                } else {
                    logger.logEvent("AD_DISPLAY_FAILED", errorDetail.orEmpty())
                }
                executeNavigationOnce()
            }

            logger.logEvent("AD_DISPLAY_STARTED", "route=${currentRoute.orEmpty()}")
            runCatching { mediaCallbacks?.onPauseForAd() }

            runCatching {
                adToDisplay.show(
                    activity = activity,
                    callbacks = object : InterstitialFullScreenCallbacks {
                        override fun onAdShowedFullScreenContent() {
                            logger.logEvent("AD_SHOWED_FULLSCREEN")
                        }

                        override fun onAdImpression() {
                            logger.logEvent("AD_IMPRESSION")
                        }

                        override fun onAdClicked() {
                            logger.logEvent("AD_CLICKED")
                        }

                        override fun onAdDismissedFullScreenContent() {
                            finishDisplayAndNavigate(isDismissal = true)
                        }

                        override fun onAdFailedToShowFullScreenContent(
                            errorCode: Int,
                            errorMessage: String
                        ) {
                            finishDisplayAndNavigate(
                                isDismissal = false,
                                errorDetail = "code=$errorCode msg=$errorMessage"
                            )
                        }
                    }
                )
            }.onFailure { throwable ->
                runCatching { adToDisplay.dispose() }
                finishDisplayAndNavigate(
                    isDismissal = false,
                    errorDetail = throwable.message ?: "show_exception"
                )
            }
            return
        }

        // Path B: Ad not ready or gate blocked -> never delay navigation
        logger.logEvent("NAV_FALLBACK", "reason=ad_unavailable_or_gated")
        executeNavigationOnce()
        shouldPrefetchContext?.let { appCtx ->
            loadAd(appCtx)
        }
    }

    /**
     * Convenience helper for natural transition points (e.g., Quiz Completion -> Result)
     * that delegates to [showIfReady] when already at a transition point.
     */
    fun showIfReady(
        activity: Activity?,
        currentRoute: String? = null,
        onDismissed: () -> Unit = {}
    ): Boolean {
        val now = timeProvider()
        val adToDisplay: InterstitialAdHandle?
        synchronized(lock) {
            val cfg = activeConfig
            val hasValidAd = hasValidCachedAdLocked(now)
            val cooldownOk = lastAdDismissedTime == 0L || (now - lastAdDismissedTime) >= cfg.cooldownMs
            val graceOk = !cfg.enableNewUserGrace ||
                firstSessionTimestamp <= 0L ||
                (now - firstSessionTimestamp) >= cfg.newUserGracePeriodMs
            val stateOk = cfg.enableInterstitial &&
                canRequestAdsProvider() &&
                isAppActiveProvider() &&
                isScreenEligibleProvider(currentRoute) &&
                activity != null &&
                !activity.isFinishing &&
                !activity.isDestroyed &&
                !sharedShowingFullScreenAd.get() &&
                !isShowingOwnAd

            if (hasValidAd && cooldownOk && graceOk && stateOk) {
                adToDisplay = cachedAd
                cachedAd = null
                adLoadedTimestamp = 0L
                _isReady.value = false
                clickCount = 0
                isShowingOwnAd = true
            } else {
                adToDisplay = null
            }
        }

        if (adToDisplay == null || activity == null) {
            onDismissed()
            return false
        }
        if (!sharedShowingFullScreenAd.compareAndSet(false, true)) {
            synchronized(lock) {
                isShowingOwnAd = false
                adToDisplay.dispose()
                applyPendingConfigLocked()
            }
            onDismissed()
            return false
        }

        val settled = AtomicBoolean(false)
        fun complete(isDismissal: Boolean, detail: String = "") {
            if (!settled.compareAndSet(false, true)) return
            synchronized(lock) {
                isShowingOwnAd = false
                if (isDismissal) {
                    lastAdDismissedTime = timeProvider()
                }
                applyPendingConfigLocked()
            }
            sharedShowingFullScreenAd.set(false)
            runCatching { mediaCallbacks?.onResumeAfterAd() }
            logger.logEvent(if (isDismissal) "AD_DISMISSED" else "AD_DISPLAY_FAILED", detail)
            onDismissed()
        }

        logger.logEvent("AD_DISPLAY_STARTED", "route=${currentRoute.orEmpty()}")
        runCatching { mediaCallbacks?.onPauseForAd() }
        runCatching {
            adToDisplay.show(
                activity = activity,
                callbacks = object : InterstitialFullScreenCallbacks {
                    override fun onAdShowedFullScreenContent() {
                        logger.logEvent("AD_SHOWED_FULLSCREEN")
                    }

                    override fun onAdImpression() {
                        logger.logEvent("AD_IMPRESSION")
                    }

                    override fun onAdClicked() {
                        logger.logEvent("AD_CLICKED")
                    }

                    override fun onAdDismissedFullScreenContent() {
                        complete(isDismissal = true)
                    }

                    override fun onAdFailedToShowFullScreenContent(errorCode: Int, errorMessage: String) {
                        complete(isDismissal = false, detail = "code=$errorCode msg=$errorMessage")
                    }
                }
            )
        }.onFailure { throwable ->
            runCatching { adToDisplay.dispose() }
            complete(isDismissal = false, detail = throwable.message ?: "show_exception")
        }
        return true
    }

    private fun applyPendingConfigLocked() {
        val pending = pendingConfigUpdate ?: return
        pendingConfigUpdate = null
        activeConfig = pending
        logger.logEvent("DEFERRED_CONFIG_APPLIED", "threshold=${pending.clickThreshold}")
    }

    /**
     * Disposes any cached ad and clears the cache reference. Safe on consent revocation or teardown.
     */
    fun clear() {
        synchronized(lock) {
            disposeCachedAdLocked()
            isLoading = false
        }
    }

    /**
     * Full state reset strictly for unit tests using injectable clocks/mock providers.
     */
    internal fun resetForTesting(
        firstSessionTimestamp: Long = 0L,
        config: InterstitialConfig = InterstitialConfig(),
        adProvider: InterstitialAdProvider = GoogleMobileAdsInterstitialProvider,
        timeProvider: () -> Long = { System.currentTimeMillis() },
        logger: InterstitialLogger = DefaultInterstitialLogger(debugEnabled = false),
        mediaCallbacks: AdMediaLifecycleCallbacks? = null,
        sharedShowingFullScreenAd: AtomicBoolean = AtomicBoolean(false),
        canRequestAdsProvider: () -> Boolean = { true },
        isAppActiveProvider: () -> Boolean = { true },
        isNetworkAvailableProvider: () -> Boolean = { true },
        isScreenEligibleProvider: (String?) -> Boolean = { route ->
            route == null || route !in DEFAULT_INELIGIBLE_ROUTES
        }
    ) {
        synchronized(lock) {
            disposeCachedAdLocked()
            this.isLoading = false
            this.clickCount = 0
            this.lastAdDismissedTime = 0L
            this.lastLoadFailureTime = 0L
            this.firstSessionTimestamp = firstSessionTimestamp
            this.isShowingOwnAd = false
            this.pendingConfigUpdate = null
            val adapter = LocalInterstitialRemoteConfigAdapter(config)
            this.configProvider = adapter
            this.activeConfig = adapter.getConfig()
            this.adProvider = adProvider
            this.timeProvider = timeProvider
            this.logger = logger
            this.mediaCallbacks = mediaCallbacks
            this.sharedShowingFullScreenAd = sharedShowingFullScreenAd
            this.canRequestAdsProvider = canRequestAdsProvider
            this.isAppActiveProvider = isAppActiveProvider
            this.isNetworkAvailableProvider = isNetworkAvailableProvider
            this.isScreenEligibleProvider = isScreenEligibleProvider
        }
    }

    companion object {
        val DEFAULT_INELIGIBLE_ROUTES = setOf("splash", "onboarding", "quiz")

        @Volatile
        private var INSTANCE: InterstitialAdManager? = null

        fun getInstance(): InterstitialAdManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: InterstitialAdManager().also { INSTANCE = it }
            }
        }
    }
}

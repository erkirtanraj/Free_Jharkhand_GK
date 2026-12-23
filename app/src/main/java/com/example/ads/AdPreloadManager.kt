package com.example.ads

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min

/**
 * Coordinates background ad preloading across all placements with:
 * - Single-flight request deduplication (no simultaneous duplicate loads for the same placement)
 * - Network availability awareness via [ConnectivityManager.NetworkCallback]
 * - Exponential backoff retry scheduling using Kotlin Coroutines
 * - Automatic pending-preload replay when connectivity returns
 */
class AdPreloadManager(
    private val appContext: Context,
    private val config: AdPreloadConfig = AdPreloadConfig(),
    private val logger: AdAnalyticsLogger = LogcatAdAnalyticsLogger(),
    private val networkChecker: (() -> Boolean)? = null,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val mainDispatch = mainDispatcher

    private val inFlight = ConcurrentHashMap<AdPlacement, Boolean>()
    private val retryAttempts = ConcurrentHashMap<AdPlacement, Int>()
    private val retryJobs = ConcurrentHashMap<AdPlacement, Job>()
    private val pendingOnReconnect = ConcurrentHashMap<AdPlacement, () -> Unit>()
    private val requestLoaders = ConcurrentHashMap<AdPlacement, () -> Unit>()
    private val isNetworkCallbackRegistered = AtomicBoolean(false)

    @Volatile
    private var canRequestAdsProvider: () -> Boolean = { false }

    @Volatile
    private var isNetworkAvailableOverride: Boolean? = null

    private val connectivityManager: ConnectivityManager? by lazy {
        runCatching {
            appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }.getOrNull()
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            flushPendingOnReconnect()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            if (networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                flushPendingOnReconnect()
            }
        }
    }

    fun setCanRequestAdsProvider(provider: () -> Boolean) {
        canRequestAdsProvider = provider
    }

    fun registerLoader(placement: AdPlacement, loader: () -> Unit) {
        requestLoaders[placement] = loader
    }

    fun startNetworkMonitoring() {
        if (!isNetworkCallbackRegistered.compareAndSet(false, true)) return
        val cm = connectivityManager ?: run {
            isNetworkCallbackRegistered.set(false)
            return
        }
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, networkCallback)
        }.onFailure {
            isNetworkCallbackRegistered.set(false)
        }
    }

    fun stopNetworkMonitoring() {
        if (!isNetworkCallbackRegistered.compareAndSet(true, false)) return
        runCatching {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        }
    }

    fun isNetworkAvailable(): Boolean {
        isNetworkAvailableOverride?.let { return it }
        networkChecker?.let { return it() }
        val cm = connectivityManager ?: return false
        return runCatching {
            val active = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(active) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
        }.getOrDefault(false)
    }

    /**
     * Attempts to reserve the single-flight slot for [placement].
     * Returns `true` if the caller may proceed with issuing a Google Mobile Ads load request.
     */
    fun tryBeginLoad(placement: AdPlacement): Boolean {
        if (!canRequestAdsProvider()) {
            logger.onAdSkipped(placement, "consent_or_sdk_not_ready")
            return false
        }
        if (!isNetworkAvailable()) {
            logger.onAdSkipped(placement, "offline_deferred")
            requestLoaders[placement]?.let { loader -> pendingOnReconnect[placement] = loader }
            return false
        }
        val previous = inFlight.putIfAbsent(placement, true)
        if (previous == true) {
            logger.onAdSkipped(placement, "duplicate_request_suppressed")
            return false
        }
        cancelRetry(placement)
        pendingOnReconnect.remove(placement)
        val attempt = (retryAttempts[placement] ?: 0) + 1
        logger.onAdRequestInitiated(placement, attempt)
        return true
    }

    fun isLoading(placement: AdPlacement): Boolean = inFlight[placement] == true

    fun markLoadSuccess(placement: AdPlacement, loadDurationMs: Long = 0L) {
        inFlight.remove(placement)
        retryAttempts.remove(placement)
        cancelRetry(placement)
        pendingOnReconnect.remove(placement)
        logger.onAdLoaded(placement, loadDurationMs)
    }

    /**
     * Clears the single-flight slot and schedules an exponential backoff retry if attempts remain.
     */
    fun markLoadFailure(
        placement: AdPlacement,
        errorCode: Int,
        errorMessage: String,
        retryAction: (() -> Unit)? = null
    ) {
        inFlight.remove(placement)
        val attempt = (retryAttempts[placement] ?: 0) + 1
        retryAttempts[placement] = attempt
        val canRetry = attempt <= config.maxRetryAttempts && canRequestAdsProvider()
        val delayMs = computeBackoffDelayMs(attempt)

        logger.onAdFailedToLoad(
            placement = placement,
            errorCode = errorCode,
            errorMessage = errorMessage,
            willRetry = canRetry,
            retryDelayMs = if (canRetry) delayMs else 0L
        )

        if (!canRetry) return
        val action = retryAction ?: requestLoaders[placement] ?: return

        if (!isNetworkAvailable()) {
            pendingOnReconnect[placement] = action
            return
        }

        cancelRetry(placement)
        retryJobs[placement] = scope.launch {
            delay(delayMs)
            if (canRequestAdsProvider() && isNetworkAvailable()) {
                logger.onAdReloadInitiated(placement, "backoff_retry_$attempt")
                launch(mainDispatch) { action() }
            } else {
                pendingOnReconnect[placement] = action
            }
        }
    }

    fun requestPreload(placement: AdPlacement, reason: String = "n_minus_1") {
        val loader = requestLoaders[placement] ?: return
        if (!canRequestAdsProvider()) return
        if (isLoading(placement)) return
        if (!isNetworkAvailable()) {
            pendingOnReconnect[placement] = loader
            logger.onAdSkipped(placement, "preload_queued_offline")
            return
        }
        logger.onAdReloadInitiated(placement, reason)
        scope.launch(mainDispatch) {
            loader()
        }
    }

    fun deferUntilReconnect(placement: AdPlacement) {
        requestLoaders[placement]?.let { loader ->
            pendingOnReconnect[placement] = loader
        }
    }

    fun computeBackoffDelayMs(attempt: Int): Long {
        val safeShift = (attempt - 1).coerceIn(0, 10)
        val raw = config.initialBackoffMs * (1L shl safeShift)
        return min(raw, config.maxBackoffMs)
    }

    fun cancelRetry(placement: AdPlacement) {
        retryJobs.remove(placement)?.cancel()
    }

    fun resetPlacement(placement: AdPlacement) {
        inFlight.remove(placement)
        retryAttempts.remove(placement)
        cancelRetry(placement)
        pendingOnReconnect.remove(placement)
    }

    fun flushPendingOnReconnect() {
        if (!canRequestAdsProvider()) return
        val snapshot = pendingOnReconnect.entries.toList()
        if (snapshot.isEmpty()) return
        snapshot.forEach { (placement, loader) ->
            pendingOnReconnect.remove(placement)
            if (!isLoading(placement)) {
                retryAttempts.remove(placement)
                logger.onAdReloadInitiated(placement, "network_reconnected")
                scope.launch(mainDispatch) { loader() }
            }
        }
    }

    /**
     * Releases all pending coroutines and network callbacks. Safe to call on app/test teardown.
     */
    fun release() {
        stopNetworkMonitoring()
        retryJobs.values.forEach { it.cancel() }
        retryJobs.clear()
        pendingOnReconnect.clear()
        inFlight.clear()
        retryAttempts.clear()
        scope.cancel()
    }
}

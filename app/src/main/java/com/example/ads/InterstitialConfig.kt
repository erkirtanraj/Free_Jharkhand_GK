package com.example.ads

import android.util.Log
import com.example.BuildConfig

/**
 * Centralized, validated configuration parameters for the singleton [InterstitialAdManager].
 *
 * NOTE: `clickThreshold` is an application-level frequency-control setting (NOT an official
 * Google-mandated minimum). All numeric bounds are validated safely so invalid remote values
 * fall back to safe defaults and never produce zero/negative cooldowns or aggressive spam.
 */
data class InterstitialConfig(
    val clickThreshold: Int = DEFAULT_CLICK_THRESHOLD,
    val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    val adExpiryMs: Long = DEFAULT_AD_EXPIRY_MS,
    val retryBackoffMs: Long = DEFAULT_RETRY_BACKOFF_MS,
    val newUserGracePeriodMs: Long = DEFAULT_NEW_USER_GRACE_PERIOD_MS,
    val enableNewUserGrace: Boolean = DEFAULT_ENABLE_NEW_USER_GRACE,
    val enableInterstitial: Boolean = DEFAULT_ENABLE_INTERSTITIAL
) {
    /**
     * N-1 lookahead prefetch trigger index (`clickThreshold - 1`, always >= 2 since threshold >= 3).
     */
    val preloadAtClickCount: Int
        get() = (validated().clickThreshold - 1).coerceAtLeast(2)

    /**
     * Returns a sanitized copy where every parameter obeys strict production safety bounds.
     */
    fun validated(): InterstitialConfig = copy(
        clickThreshold = if (clickThreshold >= MIN_CLICK_THRESHOLD) {
            clickThreshold
        } else {
            DEFAULT_CLICK_THRESHOLD
        },
        cooldownMs = if (cooldownMs > 0L) cooldownMs else DEFAULT_COOLDOWN_MS,
        adExpiryMs = if (adExpiryMs > 0L) adExpiryMs else DEFAULT_AD_EXPIRY_MS,
        retryBackoffMs = if (retryBackoffMs > 0L) retryBackoffMs else DEFAULT_RETRY_BACKOFF_MS,
        newUserGracePeriodMs = if (newUserGracePeriodMs >= 0L) {
            newUserGracePeriodMs
        } else {
            DEFAULT_NEW_USER_GRACE_PERIOD_MS
        }
    )

    companion object {
        // Remote Config Keys (drop-in compatible with Firebase Remote Config)
        const val KEY_CLICK_THRESHOLD = "interstitial_click_threshold"
        const val KEY_COOLDOWN_MS = "interstitial_cooldown_ms"
        const val KEY_AD_EXPIRY_MS = "interstitial_ad_expiry_ms"
        const val KEY_RETRY_BACKOFF_MS = "interstitial_retry_backoff_ms"
        const val KEY_NEW_USER_GRACE_PERIOD_MS = "interstitial_new_user_grace_period_ms"
        const val KEY_ENABLE_NEW_USER_GRACE = "interstitial_enable_new_user_grace"
        const val KEY_ENABLE_INTERSTITIAL = "interstitial_enabled"

        const val MIN_CLICK_THRESHOLD = 3
        const val DEFAULT_CLICK_THRESHOLD = 4
        const val DEFAULT_COOLDOWN_MS = 60_000L
        const val DEFAULT_AD_EXPIRY_MS = 3_600_000L
        const val DEFAULT_RETRY_BACKOFF_MS = 20_000L
        const val DEFAULT_NEW_USER_GRACE_PERIOD_MS = 120_000L
        const val DEFAULT_ENABLE_NEW_USER_GRACE = true
        const val DEFAULT_ENABLE_INTERSTITIAL = true

        /**
         * Safely builds and validates an [InterstitialConfig] from a raw key/value map
         * (e.g., sourced from Firebase Remote Config, JSON, or a local override table).
         */
        fun fromRawMap(raw: Map<String, Any?>): InterstitialConfig {
            fun asInt(key: String, fallback: Int): Int = when (val v = raw[key]) {
                is Number -> v.toInt()
                is String -> v.trim().toIntOrNull() ?: fallback
                else -> fallback
            }

            fun asLong(key: String, fallback: Long): Long = when (val v = raw[key]) {
                is Number -> v.toLong()
                is String -> v.trim().toLongOrNull() ?: fallback
                else -> fallback
            }

            fun asBoolean(key: String, fallback: Boolean): Boolean = when (val v = raw[key]) {
                is Boolean -> v
                is String -> when (v.trim().lowercase()) {
                    "true", "1" -> true
                    "false", "0" -> false
                    else -> fallback
                }
                else -> fallback
            }

            return InterstitialConfig(
                clickThreshold = asInt(KEY_CLICK_THRESHOLD, DEFAULT_CLICK_THRESHOLD),
                cooldownMs = asLong(KEY_COOLDOWN_MS, DEFAULT_COOLDOWN_MS),
                adExpiryMs = asLong(KEY_AD_EXPIRY_MS, DEFAULT_AD_EXPIRY_MS),
                retryBackoffMs = asLong(KEY_RETRY_BACKOFF_MS, DEFAULT_RETRY_BACKOFF_MS),
                newUserGracePeriodMs = asLong(KEY_NEW_USER_GRACE_PERIOD_MS, DEFAULT_NEW_USER_GRACE_PERIOD_MS),
                enableNewUserGrace = asBoolean(KEY_ENABLE_NEW_USER_GRACE, DEFAULT_ENABLE_NEW_USER_GRACE),
                enableInterstitial = asBoolean(KEY_ENABLE_INTERSTITIAL, DEFAULT_ENABLE_INTERSTITIAL)
            ).validated()
        }
    }
}

/**
 * Abstraction decoupling [InterstitialAdManager] from Firebase Remote Config so the project
 * stays free of unused Firebase dependencies today and accepts a Firebase-backed adapter later.
 */
interface InterstitialRemoteConfigProvider {
    fun getConfig(): InterstitialConfig
}

/**
 * Default local adapter backed by safe hardcoded defaults (or an optional raw map snapshot).
 * Never fetches over the network on every navigation click.
 */
class LocalInterstitialRemoteConfigAdapter(
    initialConfig: InterstitialConfig = InterstitialConfig()
) : InterstitialRemoteConfigProvider {
    @Volatile
    private var cachedConfig: InterstitialConfig = initialConfig.validated()

    override fun getConfig(): InterstitialConfig = cachedConfig

    fun applyRawValues(values: Map<String, Any?>): InterstitialConfig {
        val validated = runCatching {
            InterstitialConfig.fromRawMap(values)
        }.getOrDefault(InterstitialConfig())
        cachedConfig = validated
        return validated
    }

    fun updateConfig(newConfig: InterstitialConfig) {
        cachedConfig = newConfig.validated()
    }
}

/**
 * Structured, PII-free diagnostic logger for [InterstitialAdManager].
 * Debug output can be disabled completely in production builds.
 */
interface InterstitialLogger {
    fun logEvent(event: String, details: String = "")
}

class DefaultInterstitialLogger(
    @Volatile var debugEnabled: Boolean = BuildConfig.DEBUG,
    private val tag: String = "InterstitialAdManager"
) : InterstitialLogger {
    override fun logEvent(event: String, details: String) {
        if (!debugEnabled) return
        val message = if (details.isBlank()) event else "$event | $details"
        runCatching { Log.d(tag, message) }
    }
}

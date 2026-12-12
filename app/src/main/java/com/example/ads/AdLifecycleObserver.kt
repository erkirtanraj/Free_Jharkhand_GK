package com.example.ads

import android.app.Activity
import android.app.Application
import android.os.Bundle

/**
 * Single application-level lifecycle observer for foreground/background ad management and
 * policy-compliant App Open ads.
 *
 * Safeguards:
 * - Never triggers App Open ads on cold app launch (only after the app actually enters background
 *   and later returns to the foreground).
 * - Ignores Activity configuration changes (e.g., screen rotation or theme switch) so rotation
 *   never pauses ad refresh or spuriously triggers an App Open ad.
 * - Delegates all UMP consent, active-quiz, 4-hour cooldown/freshness, and post-full-screen-ad
 *   grace period checks to [AdMobManager].
 */
class AdLifecycleObserver(
    private val onForegrounded: () -> Unit,
    private val onBackgrounded: () -> Unit,
    private val onReturnFromBackground: (Activity) -> Unit
) : Application.ActivityLifecycleCallbacks {

    constructor(adMobManager: AdMobManager) : this(
        onForegrounded = { adMobManager.onAppForegrounded() },
        onBackgrounded = { adMobManager.onAppBackgrounded() },
        onReturnFromBackground = { activity -> adMobManager.maybeShowAppOpen(activity) }
    )

    private var startedActivityCount: Int = 0
    private var isChangingConfigurations: Boolean = false
    private var hasBeenBackgrounded: Boolean = false

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) {
        val returningFromConfigChange = isChangingConfigurations
        isChangingConfigurations = false

        val wasInBackground = startedActivityCount == 0
        startedActivityCount += 1

        if (wasInBackground && !returningFromConfigChange) {
            onForegrounded()
            if (hasBeenBackgrounded) {
                hasBeenBackgrounded = false
                onReturnFromBackground(activity)
            }
        }
    }

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) {
        isChangingConfigurations = activity.isChangingConfigurations
        startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)

        if (startedActivityCount == 0 && !isChangingConfigurations) {
            hasBeenBackgrounded = true
            onBackgrounded()
        }
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}

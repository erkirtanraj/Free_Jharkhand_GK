package com.example.ads

import android.app.Activity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import java.lang.ref.WeakReference
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Centralized lifecycle coordinator for Google AdMob formats.
 *
 * - Holds the current [Activity] via [WeakReference] to prevent memory leaks.
 * - Tracks background/foreground transitions so App Open ads show strictly on genuine return
 *   from background (never on cold start, splash, onboarding, or active quizzes).
 * - Coordinates pause/resume/destroy callbacks for Banner and Native ad components.
 */
class AdLifecycleManager(
    private val frequencyManager: AdFrequencyManager,
    private val blockedAppOpenRoutes: Set<String> = DEFAULT_BLOCKED_APP_OPEN_ROUTES
) : DefaultLifecycleObserver {

    interface LifecycleListener {
        fun onAppBackgrounded() {}
        fun onAppForegrounded(activity: Activity?, currentRoute: String?) {}
        fun onActivityPaused() {}
        fun onActivityResumed() {}
        fun onActivityDestroyed() {}
    }

    private val listeners = CopyOnWriteArraySet<LifecycleListener>()
    private val wasBackgrounded = AtomicBoolean(false)

    @Volatile
    private var activityRef: WeakReference<Activity>? = null

    @Volatile
    private var attachedLifecycle: Lifecycle? = null

    @Volatile
    var currentRoute: String? = null

    @Volatile
    var isAppInForeground: Boolean = false
        private set

    fun attach(lifecycleOwner: LifecycleOwner, activity: Activity) {
        activityRef = WeakReference(activity)
        val lifecycle = lifecycleOwner.lifecycle
        if (attachedLifecycle !== lifecycle) {
            attachedLifecycle?.removeObserver(this)
            attachedLifecycle = lifecycle
            lifecycle.addObserver(this)
        }
    }

    fun detach(lifecycleOwner: LifecycleOwner) {
        val lifecycle = lifecycleOwner.lifecycle
        if (attachedLifecycle === lifecycle) {
            lifecycle.removeObserver(this)
            attachedLifecycle = null
        }
        activityRef?.clear()
        activityRef = null
    }

    fun updateCurrentActivity(activity: Activity?) {
        activityRef = activity?.let { WeakReference(it) }
    }

    fun currentActivity(): Activity? {
        val candidate = activityRef?.get() ?: return null
        if (candidate.isFinishing || candidate.isDestroyed) return null
        return candidate
    }

    fun setActiveTestRunning(running: Boolean) {
        frequencyManager.isActiveTestRunning = running
    }

    fun isRouteBlockedForAppOpen(route: String? = currentRoute): Boolean {
        if (frequencyManager.isActiveTestRunning) return true
        return route == null || route in blockedAppOpenRoutes
    }

    fun addListener(listener: LifecycleListener) {
        listeners.add(listener)
    }

    fun removeListener(listener: LifecycleListener) {
        listeners.remove(listener)
    }

    override fun onStart(owner: LifecycleOwner) {
        isAppInForeground = true
        if (wasBackgrounded.compareAndSet(true, false)) {
            listeners.forEach { it.onAppForegrounded(currentActivity(), currentRoute) }
        }
    }

    override fun onResume(owner: LifecycleOwner) {
        isAppInForeground = true
        listeners.forEach { it.onActivityResumed() }
    }

    override fun onPause(owner: LifecycleOwner) {
        listeners.forEach { it.onActivityPaused() }
    }

    override fun onStop(owner: LifecycleOwner) {
        isAppInForeground = false
        wasBackgrounded.set(true)
        listeners.forEach { it.onAppBackgrounded() }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        listeners.forEach { it.onActivityDestroyed() }
        if (attachedLifecycle === owner.lifecycle) {
            owner.lifecycle.removeObserver(this)
            attachedLifecycle = null
        }
        activityRef?.clear()
        activityRef = null
    }

    companion object {
        val DEFAULT_BLOCKED_APP_OPEN_ROUTES = setOf("splash", "onboarding", "quiz")
    }
}

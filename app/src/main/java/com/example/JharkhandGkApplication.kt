package com.example

import android.app.Application
import android.content.Context
import com.example.ads.AdMobManager
import com.example.ads.DefaultInterstitialLogger
import com.example.ads.InterstitialAdManager
import com.example.ads.LocalInterstitialRemoteConfigAdapter
import com.example.data.local.LocalJsonQuestionRepository
import com.example.data.local.LocalJsonStudyRepository
import com.example.data.local.SharedPrefsUserProgressRepository
import com.example.data.repository.QuestionRepository
import com.example.data.repository.StudyRepository
import com.example.data.repository.UserProgressRepository
import com.example.data.sync.QuestionSyncManager

/**
 * Simple, zero-overhead dependency container.
 * Phase 1 + Excel Sync reads from synced local cache / bundled Excel JSONs and SharedPreferences.
 */
class AppContainer(application: Application) {
    val adMobManager: AdMobManager by lazy {
        AdMobManager(application.applicationContext)
    }

    val questionSyncManager: QuestionSyncManager by lazy {
        QuestionSyncManager(application.applicationContext)
    }

    val questionRepository: QuestionRepository by lazy {
        LocalJsonQuestionRepository(application.applicationContext)
    }

    val studyRepository: StudyRepository by lazy {
        LocalJsonStudyRepository(application.applicationContext)
    }

    val userProgressRepository: UserProgressRepository by lazy {
        SharedPrefsUserProgressRepository(application.applicationContext)
    }
}

class JharkhandGkApplication : Application() {
    val container: AppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AppContainer(this)
    }

    override fun onCreate() {
        super.onCreate()
        // Initialize singleton InterstitialAdManager with persistent first-session timestamp.
        // Intentionally does NOT preload any interstitial ad on application launch.
        runCatching {
            val prefs = getSharedPreferences(AD_PREFS_NAME, Context.MODE_PRIVATE)
            val savedFirstSession = prefs.getLong(KEY_FIRST_SESSION_TS, 0L)
            val firstSessionTs = if (savedFirstSession > 0L) {
                savedFirstSession
            } else {
                System.currentTimeMillis().also { now ->
                    prefs.edit().putLong(KEY_FIRST_SESSION_TS, now).apply()
                }
            }
            InterstitialAdManager.getInstance().initialize(
                firstSessionTimestamp = firstSessionTs,
                configProvider = LocalInterstitialRemoteConfigAdapter(),
                logger = DefaultInterstitialLogger(debugEnabled = BuildConfig.DEBUG)
            )
        }
        // Touch container safely without crashing process startup
        runCatching { container }
    }

    companion object {
        private const val AD_PREFS_NAME = "jharkhand_gk_ad_prefs"
        private const val KEY_FIRST_SESSION_TS = "first_session_timestamp_ms"
    }
}

package com.example

import android.app.Application
import com.example.ads.AdLifecycleObserver
import com.example.ads.AdMobManager
import com.example.data.local.LocalJsonQuestionRepository
import com.example.data.local.LocalJsonStudyRepository
import com.example.data.local.SharedPrefsUserProgressRepository
import com.example.data.repository.QuestionRepository
import com.example.data.repository.StudyRepository
import com.example.data.repository.UserProgressRepository
import com.example.data.sync.QuestionSyncManager
import java.io.File

/**
 * Simple, zero-overhead dependency container.
 * Phase 1 + Excel Sync reads from synced local cache / bundled Excel JSONs and SharedPreferences.
 */
class AppContainer(application: Application) {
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

    val adMobManager: AdMobManager by lazy {
        AdMobManager(application.applicationContext)
    }
}

class JharkhandGkApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        ensureWebViewCacheDirectories()
        container = AppContainer(this)
        registerActivityLifecycleCallbacks(AdLifecycleObserver(container.adMobManager))
    }

    /**
     * Eagerly prepares the Chromium WebView Simple Cache directory hierarchy before Google Mobile Ads
     * or UMP initializes WebView off the main thread, preventing first-launch cache creation races.
     */
    internal fun ensureWebViewCacheDirectories() {
        runCatching {
            val baseCache = cacheDir ?: return
            val orderedDirs = listOf(
                baseCache,
                File(baseCache, "WebView"),
                File(baseCache, "WebView/Default"),
                File(baseCache, "WebView/Default/HTTP Cache"),
                File(baseCache, "WebView/Default/HTTP Cache/Cache_Data"),
                File(baseCache, "WebView/Default/HTTP Cache/Code Cache"),
                File(baseCache, "WebView/Default/HTTP Cache/Code Cache/js"),
                File(baseCache, "WebView/Default/HTTP Cache/Code Cache/wasm")
            )
            orderedDirs.forEach { dir ->
                if (!dir.exists()) {
                    dir.mkdirs()
                }
                dir.setReadable(true, true)
                dir.setWritable(true, true)
                dir.setExecutable(true, true)
            }
        }
    }
}

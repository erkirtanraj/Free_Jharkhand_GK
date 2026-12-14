package com.example

import android.app.Application
import com.example.ads.AdMobManager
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
        // Touch container safely without crashing process startup
        runCatching { container }
    }
}

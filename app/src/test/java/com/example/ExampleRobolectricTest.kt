package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalJsonQuestionRepository
import com.example.data.local.LocalJsonStudyRepository
import com.example.data.local.SharedPrefsUserProgressRepository
import com.example.models.AppLanguage
import com.example.models.AppThemeMode
import com.example.models.QuizMode
import com.example.services.QuizEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name string matches Jharkhand GK`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Jharkhand GK", context.getString(R.string.app_name))
    }

    @Test
    fun `offline json database loads 100 plus valid bilingual questions and study notes`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val questionRepo = LocalJsonQuestionRepository(context)
        val studyRepo = LocalJsonStudyRepository(context)

        val questions = questionRepo.getAllQuestions()
        val notes = studyRepo.getAllStudyNotes()

        assertTrue("Expected >= 100 questions for full mock test, found ${questions.size}", questions.size >= 100)
        assertTrue("Expected offline study notes to be loaded", notes.size >= 5)

        // Verify every question has 4 Hindi & 4 English options and valid correctIndex
        questions.forEach { q ->
            assertEquals("Question ${q.id} must have 4 Hindi options", 4, q.optionsHi.size)
            assertEquals("Question ${q.id} must have 4 English options", 4, q.optionsEn.size)
            assertTrue("Question ${q.id} correctIndex out of range", q.correctIndex in 0..3)
            assertTrue("Question ${q.id} missing Hindi explanation", q.explanationHi.isNotBlank())
            assertTrue("Question ${q.id} missing English explanation", q.explanationEn.isNotBlank())
        }

        // Verify 100-question mock test produces 100 unique questions
        val mock100 = QuizEngine.selectQuestions(questions, QuizMode.MOCK_100)
        assertEquals(100, mock100.size)
        assertEquals(100, mock100.map { it.id }.toSet().size)
    }

    @Test
    fun `shared preferences repository persists bookmarks language theme and quiz history`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SharedPrefsUserProgressRepository(context)
        repo.resetAllProgress()

        repo.toggleBookmark("hist_001")
        repo.setLanguage(AppLanguage.HINDI)
        repo.setThemeMode(AppThemeMode.DARK)
        repo.recordPracticeAnswer("hist_001", isCorrect = true)
        repo.saveQuestionReport("hist_001", "Wrong Answer", "Verified from JPSC key")

        val progress = repo.progressFlow.first()
        val prefs = repo.preferencesFlow.first()

        assertTrue("hist_001" in progress.bookmarkedQuestionIds)
        assertTrue("hist_001" in progress.correctQuestionIds)
        assertTrue("hist_001" in progress.reportedQuestionIds)
        assertEquals(1, progress.currentStreakDays)
        assertEquals(AppLanguage.HINDI, prefs.language)
        assertEquals(AppThemeMode.DARK, prefs.themeMode)
    }

    @Test
    fun `quiz timer reconciles against clock deadline and auto-submits when time expires`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        java.io.File(context.filesDir, com.example.data.sync.QuestionSyncManager.CACHE_DIR_NAME).deleteRecursively()

        var fakeClockMs = 1_000_000L
        val questionRepo = LocalJsonQuestionRepository(context)
        val studyRepo = LocalJsonStudyRepository(context)
        val progressRepo = SharedPrefsUserProgressRepository(context)
        val syncManager = com.example.data.sync.QuestionSyncManager(context)

        val viewModel = com.example.providers.AppViewModel(
            questionRepository = questionRepo,
            studyRepository = studyRepo,
            userProgressRepository = progressRepo,
            questionSyncManager = syncManager,
            clockProvider = { fakeClockMs }
        )

        // Pump Robolectric main looper until IO question loading completes
        val deadlineWait = System.currentTimeMillis() + 5_000L
        while (viewModel.practiceState.value.questions.isEmpty() && System.currentTimeMillis() < deadlineWait) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(25L)
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertTrue(viewModel.practiceState.value.questions.isNotEmpty())

        // Verify bilingual search filtering (Hindi & English)
        viewModel.updatePracticeSearchQuery("हुंडरू")
        assertTrue(viewModel.practiceState.value.questions.any { it.id == "JGK-001" })
        viewModel.updatePracticeSearchQuery("Hundru")
        assertTrue(viewModel.practiceState.value.questions.any { it.id == "JGK-001" })
        viewModel.updatePracticeSearchQuery("")

        // Start a Daily 10 quiz (600 seconds) and verify clock-accurate timer + auto-submit
        assertTrue(viewModel.startQuiz(QuizMode.DAILY_10))
        val active = viewModel.activeQuiz.value!!
        assertEquals(600, active.remainingSeconds)

        // Simulate 120 seconds elapsed while app was backgrounded
        fakeClockMs += 120_000L
        viewModel.syncQuizTimerWithClock()
        assertEquals(480, viewModel.activeQuiz.value!!.remainingSeconds)

        // Simulate deadline elapsed -> must auto-submit
        fakeClockMs += 500_000L
        viewModel.syncQuizTimerWithClock()
        assertTrue(viewModel.activeQuiz.value!!.isFinished)
    }

    @Test
    fun `shared preferences repository recovers safely from corrupted or wrong-type backup data`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawPrefs = context.getSharedPreferences(com.example.core.AppConfig.PREFS_NAME, Context.MODE_PRIVATE)
        rawPrefs.edit()
            .clear()
            .putString("current_streak", "not_an_int")
            .putInt("onboarding_done", 1)
            .putString("bookmarks", "not_a_string_set")
            .putString("quiz_history_json", "{malformed_json!!!")
            .putString("qb_local_version", "bad_version")
            .putInt("qb_has_remote_cache", 99)
            .commit()

        val progressRepo = SharedPrefsUserProgressRepository(context)
        val syncManager = com.example.data.sync.QuestionSyncManager(context)

        val progress = progressRepo.progressFlow.first()
        val prefs = progressRepo.preferencesFlow.first()
        val syncState = syncManager.syncState.value

        assertEquals(0, progress.currentStreakDays)
        assertTrue(progress.bookmarkedQuestionIds.isEmpty())
        assertTrue(progress.quizHistory.isEmpty())
        assertEquals(false, prefs.onboardingCompleted)
        assertTrue(syncState.localVersion >= 1)
    }

    @Test
    fun `main activity cold starts cleanly and loads launcher resources without crashing`() {
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        assertTrue(!activity.isFinishing)
        assertTrue(!activity.isDestroyed)

        // Verify all 3 high-res drawable-nodpi assets decode cleanly
        assertTrue(activity.resources.getDrawable(R.drawable.ic_jharkhand_gk_fg_1795108347617, activity.theme) != null)
        assertTrue(activity.resources.getDrawable(R.drawable.img_onboarding_study_1795108349314, activity.theme) != null)
        assertTrue(activity.resources.getDrawable(R.drawable.img_hero_jharkhand_1795108349333, activity.theme) != null)

        controller.pause().stop().destroy()
    }
}

package com.example

import android.content.Context
import android.graphics.BitmapFactory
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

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

        val progress = repo.progressFlow.first()
        val prefs = repo.preferencesFlow.first()

        assertTrue("hist_001" in progress.bookmarkedQuestionIds)
        assertTrue("hist_001" in progress.correctQuestionIds)
        assertEquals(1, progress.currentStreakDays)
        assertEquals(AppLanguage.HINDI, prefs.language)
        assertEquals(AppThemeMode.DARK, prefs.themeMode)
    }

    @Test
    fun `shared preferences repository recovers safely from corrupted or wrong-type backup data`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("jharkhand_gk_local_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("streak_days", "not_an_int")
            .putInt("bookmarks", 42)
            .putString("quiz_history_json", "{invalid-json")
            .putInt("language", 99)
            .putString("onboarding_done", "true_as_string")
            .commit()

        val repo = SharedPrefsUserProgressRepository(context)
        val loadedProgress = repo.progressFlow.first()
        val loadedPrefs = repo.preferencesFlow.first()

        assertEquals(0, loadedProgress.currentStreakDays)
        assertTrue(loadedProgress.bookmarkedQuestionIds.isEmpty())
        assertTrue(loadedProgress.quizHistory.isEmpty())
        assertEquals(AppLanguage.BILINGUAL, loadedPrefs.language)
    }

    @Test
    fun `main activity cold starts cleanly and loads launcher resources without crashing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val drawables = listOf(
            R.drawable.ic_jharkhand_gk_fg_1795108347617,
            R.drawable.img_hero_jharkhand_1795108349333,
            R.drawable.img_onboarding_study_1795108349314
        )
        drawables.forEach { resId ->
            BitmapFactory.decodeResource(context.resources, resId, opts)
            assertTrue("Expected drawable $resId to stay within GPU texture limits", opts.outWidth <= 2048)
            assertTrue("Expected drawable $resId height to stay within GPU texture limits", opts.outHeight <= 2048)
        }

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        ShadowLooper.idleMainLooper()
        val activity = controller.get()
        assertNotNull(activity)
        assertTrue(!activity.isFinishing)
        controller.pause().stop().destroy()
    }
}

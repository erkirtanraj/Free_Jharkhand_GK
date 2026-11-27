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

        val progress = repo.progressFlow.first()
        val prefs = repo.preferencesFlow.first()

        assertTrue("hist_001" in progress.bookmarkedQuestionIds)
        assertTrue("hist_001" in progress.correctQuestionIds)
        assertEquals(1, progress.currentStreakDays)
        assertEquals(AppLanguage.HINDI, prefs.language)
        assertEquals(AppThemeMode.DARK, prefs.themeMode)
    }
}

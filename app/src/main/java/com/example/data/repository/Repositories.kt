package com.example.data.repository

import com.example.models.AppLanguage
import com.example.models.AppPreferences
import com.example.models.AppThemeMode
import com.example.models.Difficulty
import com.example.models.Question
import com.example.models.QuizAttempt
import com.example.models.StudyNote
import com.example.models.SubjectId
import com.example.models.UserProgressSnapshot
import kotlinx.coroutines.flow.Flow

/**
 * Modular repository contracts designed for Phase 2 backend migration.
 * Phase 1 uses local JSON assets and SharedPreferences.
 * Phase 2 can inject RemoteApi / Cloud implementations without modifying UI or domain layers.
 */
interface QuestionRepository {
    suspend fun getAllQuestions(): List<Question>
    suspend fun getQuestionsBySubject(subjectId: SubjectId): List<Question>
    suspend fun getQuestionsBySection(section: com.example.models.QuestionSection): List<Question>
    suspend fun getQuestionsByExamType(examType: String): List<Question>
    suspend fun getDailyQuestions(dateKey: String? = null): List<Question>
    suspend fun getQuestionsByDifficulty(difficulty: Difficulty): List<Question>
    suspend fun getQuestionsByIds(ids: Collection<String>): List<Question>
    suspend fun getQuestionCountBySubject(): Map<SubjectId, Int>
    suspend fun reloadQuestions(): List<Question>
}

interface StudyRepository {
    suspend fun getAllStudyNotes(): List<StudyNote>
    suspend fun getStudyNoteById(id: String): StudyNote?
    suspend fun getStudyNotesBySubject(subjectId: SubjectId): List<StudyNote>
}

interface UserProgressRepository {
    val progressFlow: Flow<UserProgressSnapshot>
    val preferencesFlow: Flow<AppPreferences>

    suspend fun toggleBookmark(questionId: String)
    suspend fun recordPracticeAnswer(questionId: String, isCorrect: Boolean)
    suspend fun saveQuestionReport(questionId: String, reason: String, note: String = "")
    suspend fun saveQuizAttempt(attempt: QuizAttempt, isDailyQuiz: Boolean)
    suspend fun clearQuizHistory()
    suspend fun resetAllProgress()
    suspend fun setUnlockedRevisionBonus(unlocked: Boolean)

    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setThemeMode(themeMode: AppThemeMode)
    suspend fun setNegativeMarkingEnabled(enabled: Boolean)
}

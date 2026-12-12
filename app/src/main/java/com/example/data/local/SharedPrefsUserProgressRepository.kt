package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.core.AppConfig
import com.example.core.DateUtils
import com.example.data.repository.UserProgressRepository
import com.example.models.AppLanguage
import com.example.models.AppPreferences
import com.example.models.AppThemeMode
import com.example.models.QuizAttempt
import com.example.models.UserProgressSnapshot
import com.example.services.StreakCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SharedPrefsUserProgressRepository(
    context: Context
) : UserProgressRepository {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)

    private val attemptsAdapter = DomainJsonCodec.quizAttemptListAdapter

    private val _progressFlow = MutableStateFlow(readProgress())
    override val progressFlow: Flow<UserProgressSnapshot> = _progressFlow.asStateFlow()

    private val _preferencesFlow = MutableStateFlow(readPreferences())
    override val preferencesFlow: Flow<AppPreferences> = _preferencesFlow.asStateFlow()

    override suspend fun toggleBookmark(questionId: String) {
        val current = _progressFlow.value
        val updated = current.bookmarkedQuestionIds.toMutableSet().apply {
            if (!add(questionId)) remove(questionId)
        }
        prefs.edit().putStringSet(KEY_BOOKMARKS, updated).apply()
        _progressFlow.value = current.copy(bookmarkedQuestionIds = updated)
    }

    override suspend fun saveQuestionReport(questionId: String, reason: String, note: String) {
        val current = _progressFlow.value
        val updatedIds = current.reportedQuestionIds + questionId
        val existingEntries = prefs.getStringSet(KEY_REPORT_LOG, emptySet()).orEmpty().toMutableSet()
        val sanitizedNote = note.trim().replace("|", "/")
        val entry = "$questionId|${reason.trim()}|$sanitizedNote|${System.currentTimeMillis()}"
        existingEntries.add(entry)
        prefs.edit()
            .putStringSet(KEY_REPORTED_IDS, updatedIds)
            .putStringSet(KEY_REPORT_LOG, existingEntries)
            .apply()
        _progressFlow.value = current.copy(reportedQuestionIds = updatedIds)
    }

    override suspend fun recordPracticeAnswer(questionId: String, isCorrect: Boolean) {
        val current = _progressFlow.value
        val correctSet = current.correctQuestionIds.toMutableSet()
        val wrongSet = current.wrongQuestionIds.toMutableSet()
        if (isCorrect) {
            correctSet.add(questionId)
            wrongSet.remove(questionId)
        } else {
            wrongSet.add(questionId)
            correctSet.remove(questionId)
        }
        val streakUpdate = StreakCalculator.updateForActivity(
            currentStreak = current.currentStreakDays,
            longestStreak = current.longestStreakDays,
            lastActiveDateKey = current.lastActiveDateKey,
            todayKey = DateUtils.todayKey(),
            yesterdayKey = DateUtils.yesterdayKey()
        )
        prefs.edit()
            .putStringSet(KEY_CORRECT_IDS, correctSet)
            .putStringSet(KEY_WRONG_IDS, wrongSet)
            .putInt(KEY_CURRENT_STREAK, streakUpdate.currentStreak)
            .putInt(KEY_LONGEST_STREAK, streakUpdate.longestStreak)
            .putString(KEY_LAST_ACTIVE_DATE, streakUpdate.lastActiveDateKey)
            .apply()

        _progressFlow.value = current.copy(
            correctQuestionIds = correctSet,
            wrongQuestionIds = wrongSet,
            currentStreakDays = streakUpdate.currentStreak,
            longestStreakDays = streakUpdate.longestStreak,
            lastActiveDateKey = streakUpdate.lastActiveDateKey
        )
    }

    override suspend fun saveQuizAttempt(attempt: QuizAttempt, isDailyQuiz: Boolean) {
        val current = _progressFlow.value
        val updatedHistory = (listOf(attempt) + current.quizHistory).take(50)
        val correctSet = current.correctQuestionIds.toMutableSet()
        val wrongSet = current.wrongQuestionIds.toMutableSet()

        attempt.answers.forEach { rec ->
            if (rec.isCorrect) {
                correctSet.add(rec.questionId)
                wrongSet.remove(rec.questionId)
            } else if (rec.isWrong) {
                wrongSet.add(rec.questionId)
                correctSet.remove(rec.questionId)
            }
        }

        val today = DateUtils.todayKey()
        val streakUpdate = StreakCalculator.updateForActivity(
            currentStreak = current.currentStreakDays,
            longestStreak = current.longestStreakDays,
            lastActiveDateKey = current.lastActiveDateKey,
            todayKey = today,
            yesterdayKey = DateUtils.yesterdayKey()
        )
        val dailyDoneKey = if (isDailyQuiz) today else current.dailyQuizCompletedDateKey

        val historyJson = attemptsAdapter.toJson(updatedHistory)
        prefs.edit()
            .putString(KEY_QUIZ_HISTORY, historyJson)
            .putStringSet(KEY_CORRECT_IDS, correctSet)
            .putStringSet(KEY_WRONG_IDS, wrongSet)
            .putInt(KEY_CURRENT_STREAK, streakUpdate.currentStreak)
            .putInt(KEY_LONGEST_STREAK, streakUpdate.longestStreak)
            .putString(KEY_LAST_ACTIVE_DATE, streakUpdate.lastActiveDateKey)
            .putString(KEY_DAILY_DONE_DATE, dailyDoneKey)
            .apply()

        _progressFlow.value = current.copy(
            correctQuestionIds = correctSet,
            wrongQuestionIds = wrongSet,
            quizHistory = updatedHistory,
            currentStreakDays = streakUpdate.currentStreak,
            longestStreakDays = streakUpdate.longestStreak,
            lastActiveDateKey = streakUpdate.lastActiveDateKey,
            dailyQuizCompletedDateKey = dailyDoneKey
        )
    }

    override suspend fun clearQuizHistory() {
        val current = _progressFlow.value
        prefs.edit().remove(KEY_QUIZ_HISTORY).apply()
        _progressFlow.value = current.copy(quizHistory = emptyList())
    }

    override suspend fun resetAllProgress() {
        prefs.edit()
            .remove(KEY_BOOKMARKS)
            .remove(KEY_CORRECT_IDS)
            .remove(KEY_WRONG_IDS)
            .remove(KEY_QUIZ_HISTORY)
            .remove(KEY_CURRENT_STREAK)
            .remove(KEY_LONGEST_STREAK)
            .remove(KEY_LAST_ACTIVE_DATE)
            .remove(KEY_DAILY_DONE_DATE)
            .remove(KEY_REVISION_BONUS)
            .apply()
        _progressFlow.value = UserProgressSnapshot()
    }

    override suspend fun setUnlockedRevisionBonus(unlocked: Boolean) {
        val current = _progressFlow.value
        prefs.edit().putBoolean(KEY_REVISION_BONUS, unlocked).apply()
        _progressFlow.value = current.copy(unlockedRevisionBonus = unlocked)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        val current = _preferencesFlow.value
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, completed).apply()
        _preferencesFlow.value = current.copy(onboardingCompleted = completed)
    }

    override suspend fun setLanguage(language: AppLanguage) {
        val current = _preferencesFlow.value
        prefs.edit().putString(KEY_LANGUAGE, language.key).apply()
        _preferencesFlow.value = current.copy(language = language)
    }

    override suspend fun setThemeMode(themeMode: AppThemeMode) {
        val current = _preferencesFlow.value
        prefs.edit().putString(KEY_THEME, themeMode.key).apply()
        _preferencesFlow.value = current.copy(themeMode = themeMode)
    }

    override suspend fun setNegativeMarkingEnabled(enabled: Boolean) {
        val current = _preferencesFlow.value
        prefs.edit().putBoolean(KEY_NEGATIVE_MARKING, enabled).apply()
        _preferencesFlow.value = current.copy(negativeMarkingEnabled = enabled)
    }

    private fun readProgress(): UserProgressSnapshot {
        val historyJson = safeGetString(KEY_QUIZ_HISTORY, null)
        val history = if (historyJson.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching { attemptsAdapter.fromJson(historyJson).orEmpty() }.getOrDefault(emptyList())
        }
        return UserProgressSnapshot(
            bookmarkedQuestionIds = safeGetStringSet(KEY_BOOKMARKS),
            correctQuestionIds = safeGetStringSet(KEY_CORRECT_IDS),
            wrongQuestionIds = safeGetStringSet(KEY_WRONG_IDS),
            reportedQuestionIds = safeGetStringSet(KEY_REPORTED_IDS),
            quizHistory = history,
            currentStreakDays = safeGetInt(KEY_CURRENT_STREAK, 0),
            longestStreakDays = safeGetInt(KEY_LONGEST_STREAK, 0),
            lastActiveDateKey = safeGetString(KEY_LAST_ACTIVE_DATE, null),
            dailyQuizCompletedDateKey = safeGetString(KEY_DAILY_DONE_DATE, null),
            unlockedRevisionBonus = safeGetBoolean(KEY_REVISION_BONUS, false)
        )
    }

    private fun readPreferences(): AppPreferences = AppPreferences(
        onboardingCompleted = safeGetBoolean(KEY_ONBOARDING_DONE, false),
        language = AppLanguage.fromKey(safeGetString(KEY_LANGUAGE, AppLanguage.BILINGUAL.key).orEmpty()),
        themeMode = AppThemeMode.fromKey(safeGetString(KEY_THEME, AppThemeMode.SYSTEM.key).orEmpty()),
        negativeMarkingEnabled = safeGetBoolean(KEY_NEGATIVE_MARKING, true)
    )

    private fun safeGetString(key: String, defaultValue: String?): String? =
        runCatching { prefs.getString(key, defaultValue) }.getOrDefault(defaultValue)

    private fun safeGetStringSet(key: String): Set<String> =
        runCatching { prefs.getStringSet(key, emptySet()).orEmpty().toSet() }.getOrDefault(emptySet())

    private fun safeGetInt(key: String, defaultValue: Int): Int =
        runCatching { prefs.getInt(key, defaultValue) }.getOrDefault(defaultValue)

    private fun safeGetBoolean(key: String, defaultValue: Boolean): Boolean =
        runCatching { prefs.getBoolean(key, defaultValue) }.getOrDefault(defaultValue)

    companion object {
        private const val KEY_BOOKMARKS = "bookmarks"
        private const val KEY_CORRECT_IDS = "correct_ids"
        private const val KEY_WRONG_IDS = "wrong_ids"
        private const val KEY_REPORTED_IDS = "reported_question_ids"
        private const val KEY_REPORT_LOG = "reported_question_log"
        private const val KEY_QUIZ_HISTORY = "quiz_history_json"
        private const val KEY_CURRENT_STREAK = "current_streak"
        private const val KEY_LONGEST_STREAK = "longest_streak"
        private const val KEY_LAST_ACTIVE_DATE = "last_active_date"
        private const val KEY_DAILY_DONE_DATE = "daily_done_date"
        private const val KEY_REVISION_BONUS = "revision_bonus_unlocked"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_THEME = "app_theme"
        private const val KEY_NEGATIVE_MARKING = "negative_marking"
    }
}

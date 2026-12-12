package com.example.models

enum class SubjectId(val key: String) {
    HISTORY("history"),
    GEOGRAPHY("geography"),
    POLITY("polity"),
    ECONOMY("economy"),
    CULTURE("culture"),
    DISTRICTS("districts"),
    CURRENT_AFFAIRS("current_affairs"),
    PYQ("pyq");

    companion object {
        fun fromKey(key: String): SubjectId =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: HISTORY
    }
}

enum class Difficulty(val key: String) {
    EASY("EASY"),
    MEDIUM("MEDIUM"),
    HARD("HARD");

    companion object {
        fun fromKey(key: String): Difficulty =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MEDIUM
    }
}

enum class QuestionSection(val key: String) {
    JHARKHAND_GK("jharkhand_gk"),
    HISTORY_PYQ("history_pyq"),
    DAILY_QUESTION("daily_question"),
    EXAM_TYPE("exam_type");

    companion object {
        fun fromKey(key: String?): QuestionSection =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: JHARKHAND_GK
    }
}

object ExamTypeCatalog {
    val supportedExamTypes: List<String> = listOf(
        "JPSC",
        "JSSC CGL",
        "JSSC Inter Level",
        "JTET",
        "JHTET",
        "Jharkhand Police",
        "Excise Constable",
        "Panchayat Secretary",
        "Railway",
        "SSC",
        "Other Competitive Exams"
    )
}

data class Question(
    val id: String,
    val questionHi: String,
    val questionEn: String,
    val optionsHi: List<String>,
    val optionsEn: List<String>,
    val correctIndex: Int,
    val explanationHi: String,
    val explanationEn: String,
    val subject: String,
    val topic: String,
    val difficulty: String = "MEDIUM",
    val examCategory: String = "JPSC / JSSC",
    val section: String = "jharkhand_gk",
    val examType: String? = null,
    val examName: String? = null,
    val examYear: String? = null,
    val questionDate: String? = null,
    val status: String = "ACTIVE"
) {
    val subjectId: SubjectId get() = SubjectId.fromKey(subject)
    val difficultyLevel: Difficulty get() = Difficulty.fromKey(difficulty)
    val sectionType: QuestionSection get() = QuestionSection.fromKey(section)
    val isActive: Boolean get() = status.equals("ACTIVE", ignoreCase = true)
}

data class QuestionBankVersionManifest(
    val version: Int = 1,
    val last_updated: String = "",
    val total_active_questions: Int = 0,
    val files: Map<String, String> = emptyMap(),
    val counts: Map<String, Int> = emptyMap()
)

data class QuestionSyncState(
    val localVersion: Int = 1,
    val lastUpdatedDate: String = "",
    val lastSyncedAtMillis: Long? = null,
    val remoteBaseUrl: String = "",
    val isUsingRemoteCache: Boolean = false,
    val isSyncing: Boolean = false,
    val statusMessage: String = "Offline Excel Bank Ready",
    val lastError: String? = null
)

data class SubjectMeta(
    val id: SubjectId,
    val titleEn: String,
    val titleHi: String,
    val subtitleEn: String,
    val subtitleHi: String,
    val accentHex: Long,
    val totalQuestions: Int = 0,
    val masteredQuestions: Int = 0
)

enum class QuizMode(
    val id: String,
    val questionCount: Int,
    val durationMinutes: Int,
    val marksPerCorrect: Double,
    val negativeMarksPerWrong: Double
) {
    DAILY_10("daily_10", 10, 10, 2.0, 0.5),
    PRACTICE_20("practice_20", 20, 20, 2.0, 0.5),
    MOCK_50("mock_50", 50, 45, 2.0, 0.5),
    MOCK_100("mock_100", 100, 90, 2.0, 0.5),
    SUBJECT_QUIZ("subject_quiz", 15, 15, 2.0, 0.5),
    BOOKMARK_QUIZ("bookmark_quiz", 20, 20, 2.0, 0.0);

    companion object {
        fun fromId(id: String): QuizMode =
            entries.firstOrNull { it.id == id } ?: DAILY_10
    }
}

data class AnswerRecord(
    val questionId: String,
    val selectedIndex: Int?, // null if skipped
    val correctIndex: Int,
    val isMarkedForReview: Boolean = false
) {
    val isAttempted: Boolean get() = selectedIndex != null
    val isCorrect: Boolean get() = selectedIndex != null && selectedIndex == correctIndex
    val isWrong: Boolean get() = selectedIndex != null && selectedIndex != correctIndex
}

data class QuizAttempt(
    val id: String,
    val modeId: String,
    val titleEn: String,
    val titleHi: String,
    val subjectKey: String? = null,
    val timestampMillis: Long,
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val skippedCount: Int,
    val marksObtained: Double,
    val maxMarks: Double,
    val negativeMarkingEnabled: Boolean,
    val timeTakenSeconds: Int,
    val answers: List<AnswerRecord>
) {
    val accuracyPercent: Int
        get() = if (totalQuestions == 0) 0 else ((correctCount * 100.0) / totalQuestions).toInt()
}

data class StudyFact(
    val labelEn: String,
    val labelHi: String,
    val valueEn: String,
    val valueHi: String
)

data class StudyNote(
    val id: String,
    val subject: String,
    val titleEn: String,
    val titleHi: String,
    val summaryEn: String,
    val summaryHi: String,
    val readMinutes: Int,
    val examTag: String,
    val bulletPointsEn: List<String>,
    val bulletPointsHi: List<String>,
    val quickFacts: List<StudyFact> = emptyList()
)

enum class AppThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppLanguage(val key: String) {
    BILINGUAL("bilingual"),
    HINDI("hi"),
    ENGLISH("en");

    companion object {
        fun fromKey(key: String): AppLanguage =
            entries.firstOrNull { it.key == key } ?: BILINGUAL
    }
}

data class QuestionReport(
    val questionId: String,
    val reason: String,
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

data class UserProgressSnapshot(
    val bookmarkedQuestionIds: Set<String> = emptySet(),
    val correctQuestionIds: Set<String> = emptySet(),
    val wrongQuestionIds: Set<String> = emptySet(),
    val reportedQuestionIds: Set<String> = emptySet(),
    val quizHistory: List<QuizAttempt> = emptyList(),
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val lastActiveDateKey: String? = null,
    val dailyQuizCompletedDateKey: String? = null,
    val unlockedRevisionBonus: Boolean = false
)

data class AppPreferences(
    val onboardingCompleted: Boolean = false,
    val language: AppLanguage = AppLanguage.BILINGUAL,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val negativeMarkingEnabled: Boolean = true
)

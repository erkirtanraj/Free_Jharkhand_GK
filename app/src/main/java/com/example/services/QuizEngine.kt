package com.example.services

import com.example.core.DateUtils
import com.example.models.AnswerRecord
import com.example.models.Question
import com.example.models.QuizAttempt
import com.example.models.QuizMode
import com.example.models.SubjectId
import com.example.models.SubjectMeta
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

data class StreakUpdate(
    val currentStreak: Int,
    val longestStreak: Int,
    val lastActiveDateKey: String
)

object StreakCalculator {
    fun updateForActivity(
        currentStreak: Int,
        longestStreak: Int,
        lastActiveDateKey: String?,
        todayKey: String,
        yesterdayKey: String
    ): StreakUpdate {
        if (lastActiveDateKey == todayKey) {
            val safeCurrent = maxOf(1, currentStreak)
            return StreakUpdate(safeCurrent, maxOf(longestStreak, safeCurrent), todayKey)
        }
        val nextStreak = if (lastActiveDateKey == yesterdayKey) {
            currentStreak + 1
        } else {
            1
        }
        return StreakUpdate(
            currentStreak = nextStreak,
            longestStreak = maxOf(longestStreak, nextStreak),
            lastActiveDateKey = todayKey
        )
    }
}

object SubjectCatalog {
    fun allSubjects(
        counts: Map<SubjectId, Int> = emptyMap(),
        masteredBySubject: Map<SubjectId, Int> = emptyMap()
    ): List<SubjectMeta> = listOf(
        SubjectMeta(
            id = SubjectId.HISTORY,
            titleEn = "Jharkhand History",
            titleHi = "झारखंड का इतिहास",
            subtitleEn = "Tribal revolts, dynasties & statehood",
            subtitleHi = "आदिवासी विद्रोह, राजवंश एवं आंदोलन",
            accentHex = 0xFF9E3A1E,
            totalQuestions = counts[SubjectId.HISTORY] ?: 0,
            masteredQuestions = masteredBySubject[SubjectId.HISTORY] ?: 0
        ),
        SubjectMeta(
            id = SubjectId.GEOGRAPHY,
            titleEn = "Jharkhand Geography",
            titleHi = "झारखंड का भूगोल",
            subtitleEn = "Plateau, rivers, waterfalls & forests",
            subtitleHi = "पठार, नदियाँ, जलप्रपात एवं वन",
            accentHex = 0xFF145A32,
            totalQuestions = counts[SubjectId.GEOGRAPHY] ?: 0,
            masteredQuestions = masteredBySubject[SubjectId.GEOGRAPHY] ?: 0
        ),
        SubjectMeta(
            id = SubjectId.POLITY,
            titleEn = "Jharkhand Polity",
            titleHi = "झारखंड की राजव्यवस्था",
            subtitleEn = "Assembly, CNT/SPT Acts & governance",
            subtitleHi = "विधानसभा, CNT/SPT कानून व प्रशासन",
            accentHex = 0xFF1B4F72,
            totalQuestions = counts[SubjectId.POLITY] ?: 0,
            masteredQuestions = masteredBySubject[SubjectId.POLITY] ?: 0
        ),
        SubjectMeta(
            id = SubjectId.ECONOMY,
            titleEn = "Jharkhand Economy",
            titleHi = "झारखंड की अर्थव्यवस्था",
            subtitleEn = "Minerals, steel hubs, coal & crafts",
            subtitleHi = "खनिज, इस्पात संयंत्र, कोयला व उद्योग",
            accentHex = 0xFF9C640C,
            totalQuestions = counts[SubjectId.ECONOMY] ?: 0,
            masteredQuestions = masteredBySubject[SubjectId.ECONOMY] ?: 0
        ),
        SubjectMeta(
            id = SubjectId.CULTURE,
            titleEn = "Jharkhand Culture",
            titleHi = "कला, संस्कृति एवं जनजातियाँ",
            subtitleEn = "Festivals, Chhau, Sohrai & scripts",
            subtitleHi = "पर्व, छऊ, सोहराय, लिपि व जनजातियाँ",
            accentHex = 0xFF884EA0,
            totalQuestions = counts[SubjectId.CULTURE] ?: 0,
            masteredQuestions = masteredBySubject[SubjectId.CULTURE] ?: 0
        ),
        SubjectMeta(
            id = SubjectId.DISTRICTS,
            titleEn = "District GK (24 Districts)",
            titleHi = "जिलावार सामान्य ज्ञान",
            subtitleEn = "Divisions, Census 2011 & landmarks",
            subtitleHi = "24 जिले, जनगणना 2011 व पहचान",
            accentHex = 0xFF117864,
            totalQuestions = counts[SubjectId.DISTRICTS] ?: 0,
            masteredQuestions = masteredBySubject[SubjectId.DISTRICTS] ?: 0
        ),
        SubjectMeta(
            id = SubjectId.CURRENT_AFFAIRS,
            titleEn = "Current Affairs & Schemes",
            titleHi = "समसामयिकी एवं योजनाएँ",
            subtitleEn = "Welfare policies, awards & sports",
            subtitleHi = "कल्याणकारी योजनाएँ, पुरस्कार व खेल",
            accentHex = 0xFFC84B28,
            totalQuestions = counts[SubjectId.CURRENT_AFFAIRS] ?: 0,
            masteredQuestions = masteredBySubject[SubjectId.CURRENT_AFFAIRS] ?: 0
        ),
        SubjectMeta(
            id = SubjectId.PYQ,
            titleEn = "Previous Year Questions",
            titleHi = "विगत वर्षों के प्रश्न (PYQ)",
            subtitleEn = "JPSC Prelims & JSSC CGL archive",
            subtitleHi = "JPSC एवं JSSC पूछे गए प्रश्न",
            accentHex = 0xFF5D4037,
            totalQuestions = counts[SubjectId.PYQ] ?: 0,
            masteredQuestions = masteredBySubject[SubjectId.PYQ] ?: 0
        )
    )
}

object QuizEngine {

    /**
     * Selects random non-repeating questions for a given quiz mode.
     * Daily Quiz uses a date-based seed so every user gets a consistent curated daily set for that calendar day.
     */
    fun selectQuestions(
        pool: List<Question>,
        mode: QuizMode,
        subjectFilter: SubjectId? = null,
        todayKey: String = DateUtils.todayKey(),
        random: Random = Random.Default
    ): List<Question> {
        val filtered = if (subjectFilter != null) {
            pool.filter { it.subjectId == subjectFilter }
        } else {
            pool
        }
        if (filtered.isEmpty()) return emptyList()

        val rng = if (mode == QuizMode.DAILY_10) {
            Random(todayKey.hashCode())
        } else {
            random
        }
        val targetCount = minOf(mode.questionCount, filtered.size)
        return filtered.shuffled(rng).take(targetCount)
    }

    /**
     * Evaluates submitted quiz answers with configurable negative marking and returns a persistable [QuizAttempt].
     */
    fun evaluateAttempt(
        mode: QuizMode,
        titleEn: String,
        titleHi: String,
        subjectKey: String?,
        questions: List<Question>,
        selectedAnswers: Map<String, Int>,
        markedForReview: Set<String>,
        negativeMarkingEnabled: Boolean,
        timeTakenSeconds: Int
    ): QuizAttempt {
        val records = questions.map { q ->
            AnswerRecord(
                questionId = q.id,
                selectedIndex = selectedAnswers[q.id],
                correctIndex = q.correctIndex,
                isMarkedForReview = q.id in markedForReview
            )
        }
        val correctCount = records.count { it.isCorrect }
        val wrongCount = records.count { it.isWrong }
        val skippedCount = records.count { !it.isAttempted }

        val negativePenalty = if (negativeMarkingEnabled) mode.negativeMarksPerWrong else 0.0
        val rawMarks = (correctCount * mode.marksPerCorrect) - (wrongCount * negativePenalty)
        val roundedMarks = (rawMarks * 100.0).roundToInt() / 100.0
        val maxMarks = questions.size * mode.marksPerCorrect

        return QuizAttempt(
            id = UUID.randomUUID().toString(),
            modeId = mode.id,
            titleEn = titleEn,
            titleHi = titleHi,
            subjectKey = subjectKey,
            timestampMillis = System.currentTimeMillis(),
            totalQuestions = questions.size,
            correctCount = correctCount,
            wrongCount = wrongCount,
            skippedCount = skippedCount,
            marksObtained = roundedMarks,
            maxMarks = maxMarks,
            negativeMarkingEnabled = negativeMarkingEnabled,
            timeTakenSeconds = timeTakenSeconds.coerceAtLeast(1),
            answers = records
        )
    }
}

package com.example

import com.example.ads.AdFrequencyManager
import com.example.models.Question
import com.example.models.QuizMode
import com.example.models.SubjectId
import com.example.services.QuizEngine
import com.example.services.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JharkhandGkEngineTest {

    private fun sampleQuestions(count: Int): List<Question> = (1..count).map { i ->
        Question(
            id = "q_$i",
            questionHi = "प्रश्न $i",
            questionEn = "Question $i",
            optionsHi = listOf("अ", "ब", "स", "द"),
            optionsEn = listOf("A", "B", "C", "D"),
            correctIndex = i % 4,
            explanationHi = "व्याख्या $i",
            explanationEn = "Explanation $i",
            subject = if (i % 2 == 0) "history" else "geography",
            topic = "Topic $i",
            difficulty = "MEDIUM",
            examCategory = "JPSC"
        )
    }

    @Test
    fun `negative marking deducts 0_5 per wrong answer and awards 2 per correct`() {
        val qs = sampleQuestions(4)
        // q_1 correctIndex=1, q_2=2, q_3=3, q_4=0
        val answers = mapOf(
            "q_1" to 1, // correct (+2)
            "q_2" to 2, // correct (+2)
            "q_3" to 0  // wrong (-0.5)
            // q_4 skipped (0)
        )
        val attempt = QuizEngine.evaluateAttempt(
            mode = QuizMode.DAILY_10,
            titleEn = "Daily Quiz",
            titleHi = "दैनिक क्विज़",
            subjectKey = null,
            questions = qs,
            selectedAnswers = answers,
            markedForReview = emptySet(),
            negativeMarkingEnabled = true,
            timeTakenSeconds = 120
        )

        assertEquals(2, attempt.correctCount)
        assertEquals(1, attempt.wrongCount)
        assertEquals(1, attempt.skippedCount)
        assertEquals(3.5, attempt.marksObtained, 0.001)
        assertEquals(8.0, attempt.maxMarks, 0.001)
        assertEquals(50, attempt.accuracyPercent)
    }

    @Test
    fun `daily quiz selection is deterministic for same calendar day`() {
        val pool = sampleQuestions(40)
        val set1 = QuizEngine.selectQuestions(pool, QuizMode.DAILY_10, todayKey = "2026-11-19")
        val set2 = QuizEngine.selectQuestions(pool, QuizMode.DAILY_10, todayKey = "2026-11-19")
        assertEquals(10, set1.size)
        assertEquals(set1.map { it.id }, set2.map { it.id })
    }

    @Test
    fun `subject filter returns only matching subject questions`() {
        val pool = sampleQuestions(30)
        val selected = QuizEngine.selectQuestions(pool, QuizMode.SUBJECT_QUIZ, subjectFilter = SubjectId.HISTORY)
        assertTrue(selected.isNotEmpty())
        assertTrue(selected.all { it.subjectId == SubjectId.HISTORY })
    }

    @Test
    fun `streak calculator increments on consecutive days and resets on gap`() {
        val consecutive = StreakCalculator.updateForActivity(
            currentStreak = 4,
            longestStreak = 4,
            lastActiveDateKey = "2026-11-18",
            todayKey = "2026-11-19",
            yesterdayKey = "2026-11-18"
        )
        assertEquals(5, consecutive.currentStreak)
        assertEquals(5, consecutive.longestStreak)

        val afterGap = StreakCalculator.updateForActivity(
            currentStreak = 5,
            longestStreak = 7,
            lastActiveDateKey = "2026-11-10",
            todayKey = "2026-11-19",
            yesterdayKey = "2026-11-18"
        )
        assertEquals(1, afterGap.currentStreak)
        assertEquals(7, afterGap.longestStreak)
    }

    @Test
    fun `negative marking disabled awards full correct marks without wrong penalty`() {
        val qs = sampleQuestions(4)
        val answers = mapOf(
            "q_1" to 1, // correct (+2)
            "q_2" to 0, // wrong (0 penalty)
            "q_3" to 0  // wrong (0 penalty)
        )
        val attempt = QuizEngine.evaluateAttempt(
            mode = QuizMode.BOOKMARK_QUIZ,
            titleEn = "Bookmark Quiz",
            titleHi = "बुकमार्क क्विज़",
            subjectKey = null,
            questions = qs,
            selectedAnswers = answers,
            markedForReview = setOf("q_2"),
            negativeMarkingEnabled = false,
            timeTakenSeconds = 95
        )

        assertEquals(1, attempt.correctCount)
        assertEquals(2, attempt.wrongCount)
        assertEquals(1, attempt.skippedCount)
        assertEquals(2.0, attempt.marksObtained, 0.001)
        assertEquals(25, attempt.accuracyPercent)
        assertTrue(attempt.answers.first { it.questionId == "q_2" }.isMarkedForReview)
    }

    @Test
    fun `ad frequency manager strictly blocks all ads including banners during active test and enforces cooldown`() {
        var fakeNow = 1_000_000L
        val manager = AdFrequencyManager(timeProvider = { fakeNow })

        assertTrue(manager.canShowBanner())
        assertTrue(manager.canShowInterstitial())

        // Must never allow any ads while an active test is running
        manager.isActiveTestRunning = true
        assertFalse(manager.canShowBanner())
        assertFalse(manager.canShowInterstitial())
        assertFalse(manager.canShowRewarded())
        assertFalse(manager.canShowAppOpen())

        // After test ends, record impression and verify cooldown enforcement
        manager.isActiveTestRunning = false
        assertTrue(manager.canShowBanner())
        manager.recordInterstitialShown()
        assertFalse(manager.canShowInterstitial())

        // Advance time past 120s cooldown
        fakeNow += AdFrequencyManager.INTERSTITIAL_COOLDOWN_MS + 1_000L
        assertTrue(manager.canShowInterstitial())
    }

    @Test
    fun `ad config holds exact production AdMob App ID and all 6 unit IDs`() {
        assertEquals("ca-app-pub-1497999769346566~3795284391", com.example.ads.AdConfig.ADMOB_APP_ID)
        assertEquals("ca-app-pub-1497999769346566/3766977192", com.example.ads.AdConfig.PROD_APP_OPEN_ID)
        assertEquals("ca-app-pub-1497999769346566/3500605072", com.example.ads.AdConfig.PROD_BANNER_ID)
        assertEquals("ca-app-pub-1497999769346566/3309033383", com.example.ads.AdConfig.PROD_INTERSTITIAL_ID)
        assertEquals("ca-app-pub-1497999769346566/4866812586", com.example.ads.AdConfig.PROD_NATIVE_ID)
        assertEquals("ca-app-pub-1497999769346566/3251971878", com.example.ads.AdConfig.PROD_REWARDED_ID)
        assertEquals("ca-app-pub-1497999769346566/1310710956", com.example.ads.AdConfig.PROD_REWARDED_INTERSTITIAL_ID)
    }
}

package com.example

import com.example.data.local.DomainJsonCodec
import com.example.models.AnswerRecord
import com.example.models.Question
import com.example.models.QuestionBankVersionManifest
import com.example.models.QuizAttempt
import com.example.models.StudyFact
import com.example.models.StudyNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DomainJsonCodecTest {

    @Test
    fun questionListRoundTripPreservesDefaultsAndNullableFields() {
        val sample = listOf(
            Question(
                id = "q_1",
                questionHi = "झारखंड की राजधानी क्या है?",
                questionEn = "What is the capital of Jharkhand?",
                optionsHi = listOf("राँची", "धनबाद", "जमशेदपुर", "बोकारो"),
                optionsEn = listOf("Ranchi", "Dhanbad", "Jamshedpur", "Bokaro"),
                correctIndex = 0,
                explanationHi = "राँची राजधानी है।",
                explanationEn = "Ranchi is the capital.",
                subject = "geography",
                topic = "Capitals",
                difficulty = "EASY",
                examCategory = "JPSC",
                section = "jharkhand_gk",
                examType = "JPSC",
                examName = "JPSC Prelims",
                examYear = "2024",
                questionDate = "2026-11-27",
                status = "ACTIVE"
            )
        )
        val json = DomainJsonCodec.questionListAdapter.toJson(sample)
        val parsed = DomainJsonCodec.questionListAdapter.fromJson(json)
        assertEquals(sample, parsed)

        // Minimal JSON with missing optional fields should populate safe defaults
        val minimalJson = """
            [{"id":"q_min","questionHi":"Q","questionEn":"Q","optionsHi":["A","B","C","D"],"optionsEn":["A","B","C","D"],"correctIndex":1,"explanationHi":"E","explanationEn":"E","subject":"history","topic":"T","unknownExtraField":123}]
        """.trimIndent()
        val parsedMinimal = DomainJsonCodec.questionListAdapter.fromJson(minimalJson).orEmpty()
        assertEquals(1, parsedMinimal.size)
        assertEquals("MEDIUM", parsedMinimal.first().difficulty)
        assertEquals("ACTIVE", parsedMinimal.first().status)
        assertEquals("jharkhand_gk", parsedMinimal.first().section)
    }

    @Test
    fun quizAttemptAndStudyNoteRoundTripWorkWithoutReflection() {
        val attempts = listOf(
            QuizAttempt(
                id = "att_1",
                modeId = "daily_10",
                titleEn = "Daily Quiz",
                titleHi = "दैनिक क्विज़",
                subjectKey = "history",
                timestampMillis = 1700000000000L,
                totalQuestions = 10,
                correctCount = 8,
                wrongCount = 1,
                skippedCount = 1,
                marksObtained = 15.5,
                maxMarks = 20.0,
                negativeMarkingEnabled = true,
                timeTakenSeconds = 240,
                answers = listOf(
                    AnswerRecord("q_1", 0, 0, false),
                    AnswerRecord("q_2", null, 2, true)
                )
            )
        )
        val decodedAttempts = DomainJsonCodec.quizAttemptListAdapter.fromJson(
            DomainJsonCodec.quizAttemptListAdapter.toJson(attempts)
        )
        assertEquals(attempts, decodedAttempts)

        val notes = listOf(
            StudyNote(
                id = "n_1",
                subject = "polity",
                titleEn = "Jharkhand Polity",
                titleHi = "झारखंड राजव्यवस्था",
                summaryEn = "Summary",
                summaryHi = "सारांश",
                readMinutes = 4,
                examTag = "JPSC",
                bulletPointsEn = listOf("Point 1"),
                bulletPointsHi = listOf("बिंदु 1"),
                quickFacts = listOf(StudyFact("Capital", "राजधानी", "Ranchi", "राँची"))
            )
        )
        val decodedNotes = DomainJsonCodec.studyNoteListAdapter.fromJson(
            DomainJsonCodec.studyNoteListAdapter.toJson(notes)
        )
        assertEquals(notes, decodedNotes)
    }

    @Test
    fun bundledAssetsParseCleanlyWithZeroReflectionCodec() {
        val assetsDir = listOf(
            File("src/main/assets"),
            File("app/src/main/assets")
        ).firstOrNull { it.exists() }
        assertNotNull("Expected bundled assets directory to exist", assetsDir)

        val manifest = DomainJsonCodec.manifestAdapter.fromJson(
            File(assetsDir, "question_bank/version.json").readText(Charsets.UTF_8)
        )
        assertNotNull(manifest)
        assertTrue(manifest!!.version >= 1)
        assertTrue(manifest.files.isNotEmpty())

        val studyNotes = DomainJsonCodec.studyNoteListAdapter.fromJson(
            File(assetsDir, "study_notes.json").readText(Charsets.UTF_8)
        ).orEmpty()
        assertTrue("Expected bundled study notes to parse", studyNotes.isNotEmpty())

        val historyPyq = DomainJsonCodec.questionListAdapter.fromJson(
            File(assetsDir, "question_bank/history_pyq.json").readText(Charsets.UTF_8)
        ).orEmpty()
        assertTrue("Expected bundled history_pyq.json to parse", historyPyq.isNotEmpty())

        val dailyQuestions = DomainJsonCodec.questionListAdapter.fromJson(
            File(assetsDir, "question_bank/daily_question.json").readText(Charsets.UTF_8)
        ).orEmpty()
        assertTrue("Expected bundled daily_question.json to parse", dailyQuestions.isNotEmpty())

        val examType = DomainJsonCodec.questionListAdapter.fromJson(
            File(assetsDir, "question_bank/exam_type.json").readText(Charsets.UTF_8)
        ).orEmpty()
        assertTrue("Expected bundled exam_type.json to parse", examType.isNotEmpty())
    }
}

package com.example

import com.example.data.sync.SpreadsheetCsvParser
import com.example.data.sync.UrlSecurityValidator
import com.example.models.Question
import com.example.models.QuestionBankVersionManifest
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SpreadsheetCsvParserTest {

    private fun assetsDir(): File {
        val candidates = listOf(
            File("src/main/assets/question_bank"),
            File("app/src/main/assets/question_bank")
        )
        return candidates.first { it.isDirectory }
    }

    @Test
    fun `bundled Jharkhand_GK_Offline csv parses all 9433 active bilingual questions`() {
        val csvFile = File(assetsDir(), "Jharkhand_GK_Offline.csv")
        assertTrue("Expected bundled CSV spreadsheet at ${csvFile.absolutePath}", csvFile.isFile)

        val questions = SpreadsheetCsvParser.parseQuestions(csvFile.readText(Charsets.UTF_8))
        assertEquals(9433, questions.size)
        assertEquals("All Question_IDs must be unique", 9433, questions.map { it.id }.toSet().size)

        val q1 = questions.first { it.id == "JGK-001" }
        assertEquals("geography", q1.subject)
        assertEquals(0, q1.correctIndex)
        assertTrue(q1.questionHi.contains("हुंडरू"))
        assertTrue(q1.questionEn.contains("Hundru"))

        val q2 = questions.first { it.id == "JGK-002" }
        assertEquals("history", q2.subject)
        assertEquals(1, q2.correctIndex)

        val q3 = questions.first { it.id == "JGK-003" }
        assertEquals("culture", q3.subject)
        assertEquals(2, q3.correctIndex)

        val q1845 = questions.first { it.id == "JGK-1845" }
        assertEquals("polity", q1845.subject)
        assertEquals("50%", q1845.optionsEn[3])

        val q2094 = questions.first { it.id == "JGK-2094" }
        assertEquals("25 April 2000", q2094.optionsEn[0])

        val q2271 = questions.first { it.id == "JGK-2271" }
        assertEquals("9 January 1900", q2271.optionsEn[1])

        val q2360 = questions.first { it.id == "JGK-2360" }
        assertEquals("polity", q2360.subject)
        assertEquals(0, q2360.correctIndex)
        assertTrue(q2360.questionEn.contains("Jharkhand Public Service Commission"))

        val q7013 = questions.first { it.id == "JGK-7013" }
        assertEquals("geography", q7013.subject)
        assertEquals(0, q7013.correctIndex)
        assertTrue(q7013.questionEn.contains("Hazaribagh Wildlife Sanctuary"))

        val q9433 = questions.first { it.id == "JGK-9433" }
        assertEquals("history", q9433.subject)
        assertEquals(1, q9433.correctIndex)
        assertTrue(q9433.questionEn.contains("Albert Ekka"))

        questions.forEach { q ->
            assertEquals("Question ${q.id} must have 4 Hindi options", 4, q.optionsHi.size)
            assertEquals("Question ${q.id} must have 4 English options", 4, q.optionsEn.size)
            assertTrue("Question ${q.id} correctIndex out of range", q.correctIndex in 0..3)
            assertTrue("Question ${q.id} missing Hindi explanation", q.explanationHi.isNotBlank())
            assertTrue("Question ${q.id} missing English explanation", q.explanationEn.isNotBlank())
            assertTrue("Question ${q.id} must be ACTIVE", q.isActive)
        }
    }

    @Test
    fun `moshi reflection adapter deserializes all bundled question bank json files without KSP`() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val listType = Types.newParameterizedType(List::class.java, Question::class.java)
        val listAdapter = moshi.adapter<List<Question>>(listType)
        val manifestAdapter = moshi.adapter(QuestionBankVersionManifest::class.java)

        val dir = assetsDir()
        val manifest = manifestAdapter.fromJson(File(dir, "version.json").readText(Charsets.UTF_8))
        assertNotNull(manifest)
        assertEquals(9472, manifest!!.total_active_questions)

        val gk = listAdapter.fromJson(File(dir, "jharkhand_gk.json").readText(Charsets.UTF_8)).orEmpty()
        val historyPyq = listAdapter.fromJson(File(dir, "history_pyq.json").readText(Charsets.UTF_8)).orEmpty()
        val daily = listAdapter.fromJson(File(dir, "daily_question.json").readText(Charsets.UTF_8)).orEmpty()
        val examType = listAdapter.fromJson(File(dir, "exam_type.json").readText(Charsets.UTF_8)).orEmpty()

        assertEquals(9433, gk.size)
        assertEquals(18, historyPyq.size)
        assertEquals(10, daily.size)
        assertEquals(11, examType.size)
        assertEquals(9472, gk.size + historyPyq.size + daily.size + examType.size)
    }

    @Test
    fun `csv parser filters INACTIVE and DRAFT rows and deduplicates question IDs`() {
        val csv = """
            Question ID,Category,Sub-Topic,Difficulty Level,Question (Hindi),Question (English),Option A (Hindi),Option A (English),Option B (Hindi),Option B (English),Option C (Hindi),Option C (English),Option D (Hindi),Option D (English),Correct Answer,Explanation,Status
            JGK-901,Geography,Waterfalls,MEDIUM,हुंडरू जलप्रपात कहाँ है?,Where is Hundru Falls?,रांची,Ranchi,धनबाद,Dhanbad,बोकारो,Bokaro,दुमका,Dumka,A,"रांची जिले में स्थित है।",ACTIVE
            JGK-901,History,Duplicate,EASY,डुप्लिकेट?,Duplicate?,अ,A,ब,B,स,C,द,D,B,"डुप्लिकेट",ACTIVE
            JGK-902,History,Inactive,HARD,निष्क्रिय?,Inactive?,अ,A,ब,B,स,C,द,D,C,"हटाया गया",INACTIVE
            JGK-903,Polity & Administration,Draft,EASY,ड्राफ्ट?,Draft?,अ,A,ब,B,स,C,द,D,D,"ड्राफ्ट",DRAFT
        """.trimIndent()

        val parsed = SpreadsheetCsvParser.parseQuestions(csv)
        assertEquals(1, parsed.size)
        assertEquals("JGK-901", parsed.first().id)
        assertEquals("geography", parsed.first().subject)
        assertEquals("Waterfalls", parsed.first().topic)
        assertEquals("MEDIUM", parsed.first().difficulty)
    }

    @Test
    fun `inactive, draft, and malformed rows never block a subsequent valid ACTIVE revision with the same ID`() {
        val csv = """
            Question ID,Category,Sub-Topic,Difficulty Level,Question (Hindi),Question (English),Option A (Hindi),Option A (English),Option B (Hindi),Option B (English),Option C (Hindi),Option C (English),Option D (Hindi),Option D (English),Correct Answer,Explanation,Status
            JGK-501,History,Old Inactive,EASY,पुराना प्रश्न?,Old inactive question?,अ,A,ब,B,स,C,द,D,A,"पुराना",INACTIVE
            JGK-501,History,Draft Rev,MEDIUM,ड्राफ्ट प्रश्न?,Draft question?,अ,A,ब,B,स,C,द,D,B,"ड्राफ्ट",DRAFT
            JGK-501,History,Malformed Opts,MEDIUM,अधूरा प्रश्न?,Missing option D?,अ,A,ब,B,स,C,,,A,"अधूरा",ACTIVE
            JGK-501,History,Invalid Answer,MEDIUM,गलत उत्तर कोड?,Invalid answer letter?,अ,A,ब,B,स,C,द,D,Z,"गलत",ACTIVE
            JGK-501,History,Birsa Munda,EASY,बिरसा मुंडा का जन्म कहाँ हुआ था?,Where was Birsa Munda born?,उलिहातू,Ulihatu,रांची,Ranchi,हजारीबाग,Hazaribagh,दुमका,Dumka,A,"उलिहातू (खूंटी जिले) में हुआ था।",ACTIVE
            JGK-501,History,Duplicate Active,HARD,दूसरा सक्रिय डुप्लिकेट?,Second active duplicate?,अ,A,ब,B,स,C,द,D,D,"डुप्लिकेट",ACTIVE
        """.trimIndent()

        val parsed = SpreadsheetCsvParser.parseQuestions(csv)
        assertEquals("Only the single valid ACTIVE revision must be kept", 1, parsed.size)
        val q = parsed.first()
        assertEquals("JGK-501", q.id)
        assertEquals("Where was Birsa Munda born?", q.questionEn)
        assertTrue(q.questionHi.contains("बिरसा मुंडा"))
        assertEquals(0, q.correctIndex)
        assertEquals("Birsa Munda", q.topic)
    }

    @Test
    fun `url security validator recognizes Google Sheets CSV URLs and rejects insecure hosts`() {
        assertTrue(UrlSecurityValidator.isSpreadsheetCsvUrl("https://docs.google.com/spreadsheets/d/abc/export?format=csv"))
        assertTrue(UrlSecurityValidator.isSpreadsheetCsvUrl("https://example.com/questions.csv"))
        assertFalse(UrlSecurityValidator.isSpreadsheetCsvUrl("https://jharkhand-gk.web.app/question_bank"))

        assertNotNull(UrlSecurityValidator.validateHttpsSyncUrl("https://docs.google.com/spreadsheets/d/abc/export?format=csv"))
        assertNull(UrlSecurityValidator.validateHttpsSyncUrl("http://docs.google.com/spreadsheets/d/abc/export?format=csv"))
        assertNull(UrlSecurityValidator.validateHttpsSyncUrl("https://127.0.0.1/questions.csv"))
        assertNull(UrlSecurityValidator.validateHttpsSyncUrl("https://192.168.1.10/questions.csv"))
        assertNull(UrlSecurityValidator.validateHttpsSyncUrl("https://169.254.169.254/latest/meta-data"))
    }
}

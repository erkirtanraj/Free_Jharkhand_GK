package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalJsonQuestionRepository
import com.example.data.sync.QuestionSyncManager
import com.example.data.sync.RemoteQuestionFetcher
import com.example.data.sync.SyncCheckResult
import com.example.data.sync.UrlSecurityValidator
import com.example.models.ExamTypeCatalog
import com.example.models.QuestionSection
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private class FakeRemoteQuestionFetcher(
    private val responses: Map<String, String>
) : RemoteQuestionFetcher {
    val requestedUrls = mutableListOf<String>()

    override suspend fun fetchText(urlString: String): String {
        requestedUrls.add(urlString)
        return responses[urlString]
            ?: throw IllegalStateException("404 Not Found for $urlString")
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuestionSyncRobolectricTest {

    @Test
    fun `bundled user spreadsheet loads all 9433 JGK questions plus History PYQ, Daily, and Exam Type sheets`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Ensure clean cache before testing bundled spreadsheet
        File(context.filesDir, QuestionSyncManager.CACHE_DIR_NAME).deleteRecursively()

        val repo = LocalJsonQuestionRepository(context)
        val all = repo.getAllQuestions()

        // 9433 from Jharkhand_GK_Offline.csv + 18 History PYQ + 10 Daily Question + 11 Exam Type = 9472 ACTIVE
        assertEquals(9472, all.size)
        assertEquals("All Question_IDs must be unique", all.size, all.map { it.id }.toSet().size)

        val gk = repo.getQuestionsBySection(QuestionSection.JHARKHAND_GK)
        val historyPyq = repo.getQuestionsBySection(QuestionSection.HISTORY_PYQ)
        val daily = repo.getQuestionsBySection(QuestionSection.DAILY_QUESTION)
        val examType = repo.getQuestionsBySection(QuestionSection.EXAM_TYPE)

        assertEquals(9433, gk.size)
        assertEquals(18, historyPyq.size)
        assertEquals(10, daily.size)
        assertEquals(11, examType.size)

        // Verify exact first, middle, and last questions from user's spreadsheet
        val q1 = gk.first { it.id == "JGK-001" }
        assertEquals("geography", q1.subject)
        assertEquals(0, q1.correctIndex)
        assertTrue(q1.questionHi.contains("हुंडरू"))
        assertTrue(q1.questionEn.contains("Hundru"))

        val q2 = gk.first { it.id == "JGK-002" }
        assertEquals("history", q2.subject)
        assertEquals(1, q2.correctIndex)

        val q3 = gk.first { it.id == "JGK-003" }
        assertEquals("culture", q3.subject)
        assertEquals(2, q3.correctIndex)

        val q2360 = gk.first { it.id == "JGK-2360" }
        assertEquals("polity", q2360.subject)
        assertEquals(0, q2360.correctIndex)
        assertTrue(q2360.questionEn.contains("Jharkhand Public Service Commission"))

        val q7013 = gk.first { it.id == "JGK-7013" }
        assertEquals("geography", q7013.subject)
        assertEquals(0, q7013.correctIndex)
        assertTrue(q7013.questionEn.contains("Hazaribagh Wildlife Sanctuary"))

        val q9433 = gk.first { it.id == "JGK-9433" }
        assertEquals("history", q9433.subject)
        assertEquals(1, q9433.correctIndex)
        assertTrue(q9433.questionEn.contains("Albert Ekka"))

        // Verify DRAFT / INACTIVE rows never leak
        assertFalse(all.any { !it.isActive })

        // Verify all 11 supported competitive exam types exist
        ExamTypeCatalog.supportedExamTypes.forEach { exam ->
            val found = repo.getQuestionsByExamType(exam)
            assertTrue("Expected at least 1 question for exam type $exam", found.isNotEmpty())
        }

        // Verify Daily Questions have YYYY-MM-DD dates and Hindi Devanagari script intact
        daily.forEach { q ->
            assertNotNull("Daily question ${q.id} missing questionDate", q.questionDate)
            assertTrue(q.questionDate!!.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
            assertTrue("Expected Hindi Devanagari characters in ${q.id}", q.questionHi.any { it in '\u0900'..'\u097F' })
        }
    }

    @Test
    fun `live Google Sheets CSV URL sync fetches spreadsheet questions, filters INACTIVE, and caches offline`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        File(context.filesDir, QuestionSyncManager.CACHE_DIR_NAME).deleteRecursively()

        val csvUrl = "https://docs.google.com/spreadsheets/d/demo-sheet/export?format=csv"
        assertTrue(UrlSecurityValidator.isSpreadsheetCsvUrl(csvUrl))

        val sampleCsv = """
            Subject Domain,Sub-Topics Covered,Question Count,Difficulty Distribution,Question (Hindi),Question (English),Option A (Hindi),Option A (English),Option B (Hindi),Option B (English),Option C (Hindi),Option C (English),Option D (Hindi),Option D (English),Correct Answer,Explanation,Status
            JGK-901,Geography,Waterfalls,MEDIUM,हुंडरू जलप्रपात कहाँ है?,Where is Hundru Falls?,रांची,Ranchi,धनबाद,Dhanbad,बोकारो,Bokaro,दुमका,Dumka,A,"रांची जिले में स्वर्णरेखा नदी पर स्थित है।",ACTIVE
            JGK-902,History,Tribal Movements,EASY,उलगुलान किसने चलाया?,Who led Ulgulan?,तिलका मांझी,Tilka Manjhi,बिरसा मुंडा,Birsa Munda,सिद्धो,Sidhu,जतरा भगत,Jatra Bhagat,B,"बिरसा मुंडा ने 1899-1900 में उलगुलान चलाया।",ACTIVE
            JGK-903,History,Inactive Test,HARD,निष्क्रिय प्रश्न?,Inactive question?,अ,A,ब,B,स,C,द,D,A,"हटाया गया",INACTIVE
        """.trimIndent()

        val fakeFetcher = FakeRemoteQuestionFetcher(mapOf(csvUrl to sampleCsv))
        val syncManager = QuestionSyncManager(context, fetcher = fakeFetcher)
        assertTrue(syncManager.setRemoteBaseUrl(csvUrl))

        val syncResult = syncManager.syncIfNeeded(force = true, skipConnectivityCheck = true)
        assertTrue("Expected Updated result, got $syncResult", syncResult is SyncCheckResult.Updated)
        assertEquals(2, (syncResult as SyncCheckResult.Updated).questionCount)

        val offlineRepo = LocalJsonQuestionRepository(context)
        val loaded = offlineRepo.reloadQuestions()
        assertTrue(loaded.any { it.id == "JGK-901" && it.subject == "geography" })
        assertTrue(loaded.any { it.id == "JGK-902" && it.correctIndex == 1 })
        assertFalse(loaded.any { it.id == "JGK-903" })
    }

    @Test
    fun `versioned remote sync v2 adds new question, updates existing ID, removes INACTIVE, deduplicates, and caches offline`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        File(context.filesDir, QuestionSyncManager.CACHE_DIR_NAME).deleteRecursively()

        val baseUrl = "https://jharkhand-gk-prod.web.app/question_bank"
        val versionV2Json = """
            {
              "version": 2,
              "last_updated": "2026-11-21",
              "total_active_questions": 5,
              "files": {
                "jharkhand_gk": "jharkhand_gk.json",
                "history_pyq": "history_pyq.json",
                "daily_question": "daily_question.json",
                "exam_type": "exam_type.json"
              },
              "counts": {
                "jharkhand_gk": 2,
                "history_pyq": 1,
                "daily_question": 1,
                "exam_type": 1
              }
            }
        """.trimIndent()

        // Includes:
        // 1. hist_001 (edited text)
        // 2. jh_new_999 (newly added question)
        // 3. hist_001 (duplicate ID -> must be deduplicated)
        // 4. jh_deleted_001 (Status = INACTIVE -> must be excluded)
        val gkV2Json = """
            [
              {
                "id": "hist_001",
                "questionHi": "बिरसा मुंडा का जन्म कब हुआ था? (अपडेटेड v2)",
                "questionEn": "When was Birsa Munda born? (Updated v2)",
                "optionsHi": ["15 नवंबर 1875", "2 अक्टूबर 1875", "15 अगस्त 1875", "26 जनवरी 1875"],
                "optionsEn": ["15 November 1875", "2 October 1875", "15 August 1875", "26 January 1875"],
                "correctIndex": 0,
                "explanationHi": "बिरसा मुंडा का जन्म 15 नवंबर 1875 को उलिहातू में हुआ था।",
                "explanationEn": "Birsa Munda was born on 15 November 1875 at Ulihatu.",
                "subject": "history",
                "topic": "Jharkhand GK",
                "difficulty": "EASY",
                "examCategory": "JPSC / JSSC",
                "section": "jharkhand_gk",
                "status": "ACTIVE"
              },
              {
                "id": "jh_new_999",
                "questionHi": "झारखंड का सबसे ऊँचा शिखर कौन सा है?",
                "questionEn": "Which is the highest peak of Jharkhand?",
                "optionsHi": ["पारसनाथ", "नेतरहाट", "त्रिकूट", "टैगोर हिल"],
                "optionsEn": ["Parasnath", "Netarhat", "Trikut", "Tagore Hill"],
                "correctIndex": 0,
                "explanationHi": "पारसनाथ (सम्मेद शिखर) 1365 मीटर ऊँचा है।",
                "explanationEn": "Parasnath (Sammed Shikhar) is 1,365 m high.",
                "subject": "geography",
                "topic": "Jharkhand GK",
                "difficulty": "EASY",
                "examCategory": "JPSC",
                "section": "jharkhand_gk",
                "status": "ACTIVE"
              },
              {
                "id": "hist_001",
                "questionHi": "डुप्लिकेट प्रश्न",
                "questionEn": "Duplicate ID should be ignored",
                "optionsHi": ["क", "ख", "ग", "घ"],
                "optionsEn": ["A", "B", "C", "D"],
                "correctIndex": 0,
                "explanationHi": "डुप्लिकेट",
                "explanationEn": "Duplicate",
                "subject": "history",
                "topic": "Jharkhand GK",
                "difficulty": "EASY",
                "examCategory": "JPSC",
                "section": "jharkhand_gk",
                "status": "ACTIVE"
              },
              {
                "id": "jh_deleted_001",
                "questionHi": "निष्क्रिय प्रश्न",
                "questionEn": "Deactivated question",
                "optionsHi": ["क", "ख", "ग", "घ"],
                "optionsEn": ["A", "B", "C", "D"],
                "correctIndex": 1,
                "explanationHi": "निष्क्रिय",
                "explanationEn": "Inactive",
                "subject": "history",
                "topic": "Jharkhand GK",
                "difficulty": "MEDIUM",
                "examCategory": "JPSC",
                "section": "jharkhand_gk",
                "status": "INACTIVE"
              }
            ]
        """.trimIndent()

        val historyPyqV2Json = """
            [
              {
                "id": "hpyq_v2_001",
                "questionHi": "संथाल विद्रोह किस वर्ष हुआ था?",
                "questionEn": "In which year did the Santhal Rebellion take place?",
                "optionsHi": ["1855", "1857", "1831", "1899"],
                "optionsEn": ["1855", "1857", "1831", "1899"],
                "correctIndex": 0,
                "explanationHi": "संथाल हूल 30 जून 1855 को प्रारंभ हुआ।",
                "explanationEn": "The Santhal Hul began on 30 June 1855.",
                "subject": "history",
                "topic": "JPSC Prelims",
                "difficulty": "MEDIUM",
                "examCategory": "JPSC Prelims 2024",
                "section": "history_pyq",
                "examName": "JPSC Prelims",
                "examYear": "2024",
                "status": "ACTIVE"
              }
            ]
        """.trimIndent()

        val dailyV2Json = """
            [
              {
                "id": "dq_v2_001",
                "questionHi": "झारखंड की राजकीय भाषा क्या है?",
                "questionEn": "What is the official language of Jharkhand?",
                "optionsHi": ["हिन्दी", "बंगाली", "उड़िया", "संस्कृत"],
                "optionsEn": ["Hindi", "Bengali", "Odia", "Sanskrit"],
                "correctIndex": 0,
                "explanationHi": "झारखंड की प्रथम राजकीय भाषा हिन्दी है।",
                "explanationEn": "Hindi is the first official language of Jharkhand.",
                "subject": "polity",
                "topic": "Daily Practice",
                "difficulty": "EASY",
                "examCategory": "Daily GK",
                "section": "daily_question",
                "questionDate": "2026-11-21",
                "status": "ACTIVE"
              }
            ]
        """.trimIndent()

        val examTypeV2Json = """
            [
              {
                "id": "exam_v2_001",
                "questionHi": "दामोदर घाटी निगम (DVC) की स्थापना कब हुई थी?",
                "questionEn": "When was Damodar Valley Corporation (DVC) established?",
                "optionsHi": ["1948", "1950", "1956", "1947"],
                "optionsEn": ["1948", "1950", "1956", "1947"],
                "correctIndex": 0,
                "explanationHi": "DVC की स्थापना 7 जुलाई 1948 को हुई थी।",
                "explanationEn": "DVC was established on 7 July 1948.",
                "subject": "economy",
                "topic": "JSSC CGL",
                "difficulty": "MEDIUM",
                "examCategory": "JSSC CGL",
                "section": "exam_type",
                "examType": "JSSC CGL",
                "examName": "JSSC CGL Paper 3",
                "examYear": "2024",
                "status": "ACTIVE"
              }
            ]
        """.trimIndent()

        val fakeFetcher = FakeRemoteQuestionFetcher(
            mapOf(
                "$baseUrl/version.json" to versionV2Json,
                "$baseUrl/jharkhand_gk.json" to gkV2Json,
                "$baseUrl/history_pyq.json" to historyPyqV2Json,
                "$baseUrl/daily_question.json" to dailyV2Json,
                "$baseUrl/exam_type.json" to examTypeV2Json
            )
        )

        val syncManager = QuestionSyncManager(context, fetcher = fakeFetcher)
        assertTrue(syncManager.setRemoteBaseUrl(baseUrl))

        val result = syncManager.syncIfNeeded(force = false, skipConnectivityCheck = true)
        assertTrue("Expected Updated result, got $result", result is SyncCheckResult.Updated)
        val updated = result as SyncCheckResult.Updated
        assertEquals(2, updated.newVersion)
        assertEquals(5, updated.questionCount)
        assertEquals(2, syncManager.syncState.value.localVersion)
        assertTrue(syncManager.syncState.value.isUsingRemoteCache)

        // Verify second sync check without force skips re-downloading when already at v2
        val requestsBeforeSecondCheck = fakeFetcher.requestedUrls.size
        val secondResult = syncManager.syncIfNeeded(force = false, skipConnectivityCheck = true)
        assertTrue(secondResult is SyncCheckResult.UpToDate)
        assertEquals(requestsBeforeSecondCheck + 1, fakeFetcher.requestedUrls.size)

        // Verify offline repository reads directly from synced cache without network
        val offlineRepo = LocalJsonQuestionRepository(context)
        val cachedQuestions = offlineRepo.reloadQuestions()
        assertEquals(5, cachedQuestions.size)
        assertEquals(
            "When was Birsa Munda born? (Updated v2)",
            cachedQuestions.first { it.id == "hist_001" }.questionEn
        )
        assertTrue(cachedQuestions.any { it.id == "jh_new_999" })
        assertFalse(cachedQuestions.any { it.id == "jh_deleted_001" })
        assertEquals(1, offlineRepo.getQuestionsByExamType("JSSC CGL").size)
        assertEquals(1, offlineRepo.getDailyQuestions("2026-11-21").size)
    }

    @Test
    fun `url and filename security validator enforces HTTPS public hosts and safe json filenames`() {
        assertNotNull(UrlSecurityValidator.validateHttpsSyncUrl("https://jharkhand-gk.web.app/question_bank/"))
        assertNull(UrlSecurityValidator.validateHttpsSyncUrl("http://jharkhand-gk.web.app/question_bank"))
        assertNull(UrlSecurityValidator.validateHttpsSyncUrl("https://localhost/question_bank"))
        assertNull(UrlSecurityValidator.validateHttpsSyncUrl("https://127.0.0.1/question_bank"))
        assertNull(UrlSecurityValidator.validateHttpsSyncUrl("https://192.168.1.5/question_bank"))
        assertNull(UrlSecurityValidator.validateHttpsSyncUrl("https://169.254.169.254/latest/meta-data"))

        assertTrue(UrlSecurityValidator.isSafeJsonFilename("jharkhand_gk.json"))
        assertFalse(UrlSecurityValidator.isSafeJsonFilename("../secrets.json"))
        assertFalse(UrlSecurityValidator.isSafeJsonFilename("https://evil.com/x.json"))
        assertFalse(UrlSecurityValidator.isSafeJsonFilename("file.exe"))
    }
}

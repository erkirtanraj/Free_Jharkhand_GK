package com.example.data.local

import android.content.Context
import com.example.data.repository.QuestionRepository
import com.example.data.repository.StudyRepository
import com.example.data.sync.QuestionSyncManager
import com.example.data.sync.SpreadsheetCsvParser
import com.example.models.Difficulty
import com.example.models.Question
import com.example.models.QuestionSection
import com.example.models.StudyNote
import com.example.models.SubjectId
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline-first question repository powered by the Jharkhand GK spreadsheet (CSV) and Excel JSON bank.
 *
 * Loading priority (strictly deduplicated by Question_ID, only ACTIVE questions returned):
 * 1. Synced or user-imported cache in `filesDir/question_bank_cache/`
 *    - `spreadsheet_questions.csv` (fetched from Google Sheets / CSV URL or imported CSV)
 *    - 4-sheet JSON files (fetched from Firebase Hosting)
 * 2. Bundled spreadsheet `assets/question_bank/Jharkhand_GK_Offline.csv` (2,360 Jharkhand GK questions)
 *    merged with bundled `history_pyq.json`, `daily_question.json`, and `exam_type.json`
 * 3. Legacy `assets/questions/` JSON fallback if no spreadsheet/JSON bank is present
 */
class LocalJsonQuestionRepository(
    private val context: Context
) : QuestionRepository {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val listType = Types.newParameterizedType(List::class.java, Question::class.java)
    private val adapter = moshi.adapter<List<Question>>(listType)

    private val mutex = Mutex()
    private var cachedQuestions: List<Question>? = null

    private val legacyAssetFiles = listOf(
        "questions/history.json",
        "questions/geography.json",
        "questions/polity.json",
        "questions/economy.json",
        "questions/culture.json",
        "questions/districts.json",
        "questions/current_affairs.json",
        "questions/pyq.json"
    )

    override suspend fun getAllQuestions(): List<Question> = mutex.withLock {
        cachedQuestions?.let { return it }
        val loaded = loadMergedQuestionsLocked()
        cachedQuestions = loaded
        loaded
    }

    override suspend fun reloadQuestions(): List<Question> = mutex.withLock {
        val loaded = loadMergedQuestionsLocked()
        cachedQuestions = loaded
        loaded
    }

    private suspend fun loadMergedQuestionsLocked(): List<Question> = withContext(Dispatchers.IO) {
        val byId = LinkedHashMap<String, Question>()
        val cacheDir = File(context.filesDir, QuestionSyncManager.CACHE_DIR_NAME)
        val cachedCsvFile = File(cacheDir, QuestionSyncManager.CACHED_SPREADSHEET_CSV)
        val hasSyncedJsonCache = QuestionSyncManager.REQUIRED_SECTION_FILES.values.all {
            File(cacheDir, it).exists()
        }

        if (cachedCsvFile.exists()) {
            // Priority 1A: User-synced or imported CSV spreadsheet takes precedence for its questions
            val csvText = runCatching { cachedCsvFile.readText(Charsets.UTF_8) }.getOrDefault("")
            val parsedCsv = SpreadsheetCsvParser.parseQuestions(csvText)
            parsedCsv.filter { it.isActive && it.id.isNotBlank() }.forEach { q ->
                byId[q.id] = q
            }
            // Also load auxiliary sections (History PYQ, Daily Question, Exam Type) if not already covered
            val auxiliarySections = listOf(
                "history_pyq" to "history_pyq.json",
                "daily_question" to "daily_question.json",
                "exam_type" to "exam_type.json"
            )
            for ((sectionKey, filename) in auxiliarySections) {
                val file = File(cacheDir, filename)
                val items = if (file.exists()) {
                    runCatching { adapter.fromJson(file.readText(Charsets.UTF_8)).orEmpty() }.getOrDefault(emptyList())
                } else {
                    readBundledJsonSheet(filename)
                }
                items.filter { it.isActive && it.id.isNotBlank() }.forEach { q ->
                    val normalized = if (q.section.isBlank()) q.copy(section = sectionKey) else q
                    byId.putIfAbsent(normalized.id, normalized)
                }
            }
        } else if (hasSyncedJsonCache) {
            // Priority 1B: Synced 4-sheet offline cache from Firebase Hosting / Excel publish
            for ((sectionKey, filename) in QuestionSyncManager.REQUIRED_SECTION_FILES) {
                val file = File(cacheDir, filename)
                val items = runCatching {
                    adapter.fromJson(file.readText(Charsets.UTF_8)).orEmpty()
                }.getOrDefault(emptyList())
                items.filter { it.isActive && it.id.isNotBlank() }.forEach { q ->
                    val normalized = if (q.section.isBlank()) q.copy(section = sectionKey) else q
                    byId[normalized.id] = normalized
                }
            }
        } else {
            // Priority 2: Bundled user Spreadsheet (Jharkhand_GK_Offline.csv) + remaining 3 Excel JSON sheets
            val bundledCsvQuestions = runCatching {
                context.assets.open(BUNDLED_SPREADSHEET_ASSET).bufferedReader(Charsets.UTF_8).use { reader ->
                    SpreadsheetCsvParser.parseQuestions(
                        csvText = reader.readText(),
                        defaultSection = QuestionSection.JHARKHAND_GK
                    )
                }
            }.getOrDefault(emptyList())

            if (bundledCsvQuestions.isNotEmpty()) {
                bundledCsvQuestions.forEach { q -> byId[q.id] = q }
            } else {
                // Fallback to jharkhand_gk.json if CSV asset is absent
                readBundledJsonSheet("jharkhand_gk.json")
                    .filter { it.isActive && it.id.isNotBlank() }
                    .forEach { q -> byId[q.id] = q.copy(section = q.section.ifBlank { "jharkhand_gk" }) }
            }

            for ((sectionKey, filename) in listOf(
                "history_pyq" to "history_pyq.json",
                "daily_question" to "daily_question.json",
                "exam_type" to "exam_type.json"
            )) {
                readBundledJsonSheet(filename)
                    .filter { it.isActive && it.id.isNotBlank() }
                    .forEach { q ->
                        val normalized = if (q.section.isBlank()) q.copy(section = sectionKey) else q
                        byId.putIfAbsent(normalized.id, normalized)
                    }
            }

            // Priority 3: Legacy fallback if nothing loaded
            if (byId.isEmpty()) {
                legacyAssetFiles.forEach { path ->
                    val items = runCatching {
                        context.assets.open(path).bufferedReader().use { reader ->
                            adapter.fromJson(reader.readText()).orEmpty()
                        }
                    }.getOrDefault(emptyList())
                    items.filter { it.isActive && it.id.isNotBlank() }.forEach { q ->
                        byId.putIfAbsent(q.id, q)
                    }
                }
            }
        }

        byId.values.toList()
    }

    private fun readBundledJsonSheet(filename: String): List<Question> = runCatching {
        context.assets.open("question_bank/$filename").bufferedReader(Charsets.UTF_8).use { reader ->
            adapter.fromJson(reader.readText()).orEmpty()
        }
    }.getOrDefault(emptyList())

    companion object {
        const val BUNDLED_SPREADSHEET_ASSET = "question_bank/Jharkhand_GK_Offline.csv"
    }

    override suspend fun getQuestionsBySubject(subjectId: SubjectId): List<Question> =
        getAllQuestions().filter { it.subjectId == subjectId }

    override suspend fun getQuestionsBySection(section: QuestionSection): List<Question> =
        getAllQuestions().filter { it.sectionType == section }

    override suspend fun getQuestionsByExamType(examType: String): List<Question> =
        getAllQuestions().filter { q ->
            q.examType.equals(examType, ignoreCase = true) ||
                q.examCategory.contains(examType, ignoreCase = true)
        }

    override suspend fun getDailyQuestions(dateKey: String?): List<Question> {
        val daily = getQuestionsBySection(QuestionSection.DAILY_QUESTION)
        if (dateKey.isNullOrBlank()) {
            return daily.sortedByDescending { it.questionDate.orEmpty() }
        }
        val exact = daily.filter { it.questionDate == dateKey }
        return if (exact.isNotEmpty()) exact else daily.sortedByDescending { it.questionDate.orEmpty() }
    }

    override suspend fun getQuestionsByDifficulty(difficulty: Difficulty): List<Question> =
        getAllQuestions().filter { it.difficultyLevel == difficulty }

    override suspend fun getQuestionsByIds(ids: Collection<String>): List<Question> {
        val idSet = ids.toSet()
        return getAllQuestions().filter { it.id in idSet }
    }

    override suspend fun getQuestionCountBySubject(): Map<SubjectId, Int> =
        getAllQuestions().groupingBy { it.subjectId }.eachCount()
}

class LocalJsonStudyRepository(
    private val context: Context
) : StudyRepository {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val listType = Types.newParameterizedType(List::class.java, StudyNote::class.java)
    private val adapter = moshi.adapter<List<StudyNote>>(listType)

    private val mutex = Mutex()
    private var cachedNotes: List<StudyNote>? = null

    override suspend fun getAllStudyNotes(): List<StudyNote> = mutex.withLock {
        cachedNotes?.let { return it }
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("study_notes.json").bufferedReader().use { reader ->
                    adapter.fromJson(reader.readText()).orEmpty()
                }
            }.getOrDefault(emptyList())
        }
        cachedNotes = loaded
        loaded
    }

    override suspend fun getStudyNoteById(id: String): StudyNote? =
        getAllStudyNotes().firstOrNull { it.id == id }

    override suspend fun getStudyNotesBySubject(subjectId: SubjectId): List<StudyNote> =
        getAllStudyNotes().filter { SubjectId.fromKey(it.subject) == subjectId }
}

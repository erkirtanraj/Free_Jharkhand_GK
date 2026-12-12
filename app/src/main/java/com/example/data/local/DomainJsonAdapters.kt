package com.example.data.local

import com.example.models.AnswerRecord
import com.example.models.Question
import com.example.models.QuestionBankVersionManifest
import com.example.models.QuizAttempt
import com.example.models.StudyFact
import com.example.models.StudyNote
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.lang.reflect.Type

/**
 * Zero-reflection, R8-immune Moshi JSON adapters for all app domain models.
 *
 * Eliminates runtime `kotlin-reflect` / `KotlinJsonAdapterFactory` usage so release builds
 * minified with R8 full mode never fail with reflection, `DefaultConstructorMarker`, or
 * `BuiltInsLoader` errors during cold start.
 */
object DomainJsonCodec {

    private val moshi: Moshi = Moshi.Builder()
        .add(DomainJsonAdapterFactory)
        .build()

    private val questionListType: Type =
        Types.newParameterizedType(List::class.java, Question::class.java)
    private val studyNoteListType: Type =
        Types.newParameterizedType(List::class.java, StudyNote::class.java)
    private val quizAttemptListType: Type =
        Types.newParameterizedType(List::class.java, QuizAttempt::class.java)

    val questionListAdapter: JsonAdapter<List<Question>> =
        moshi.adapter(questionListType)

    val studyNoteListAdapter: JsonAdapter<List<StudyNote>> =
        moshi.adapter(studyNoteListType)

    val quizAttemptListAdapter: JsonAdapter<List<QuizAttempt>> =
        moshi.adapter(quizAttemptListType)

    val manifestAdapter: JsonAdapter<QuestionBankVersionManifest> =
        moshi.adapter(QuestionBankVersionManifest::class.java)
}

private object DomainJsonAdapterFactory : JsonAdapter.Factory {
    override fun create(
        type: Type,
        annotations: MutableSet<out Annotation>,
        moshi: Moshi
    ): JsonAdapter<*>? {
        if (annotations.isNotEmpty()) return null
        return when (Types.getRawType(type)) {
            Question::class.java -> QuestionJsonAdapter.nullSafe()
            QuestionBankVersionManifest::class.java -> ManifestJsonAdapter.nullSafe()
            AnswerRecord::class.java -> AnswerRecordJsonAdapter.nullSafe()
            QuizAttempt::class.java -> QuizAttemptJsonAdapter.nullSafe()
            StudyFact::class.java -> StudyFactJsonAdapter.nullSafe()
            StudyNote::class.java -> StudyNoteJsonAdapter.nullSafe()
            else -> null
        }
    }
}

private fun JsonReader.readStringOrDefault(defaultValue: String = ""): String =
    if (peek() == JsonReader.Token.NULL) {
        nextNull<Unit>()
        defaultValue
    } else {
        nextString()
    }

private fun JsonReader.readNullableString(): String? =
    if (peek() == JsonReader.Token.NULL) {
        nextNull<Unit>()
        null
    } else {
        nextString()
    }

private fun JsonReader.readIntOrDefault(defaultValue: Int = 0): Int =
    if (peek() == JsonReader.Token.NULL) {
        nextNull<Unit>()
        defaultValue
    } else {
        nextInt()
    }

private fun JsonReader.readNullableInt(): Int? =
    if (peek() == JsonReader.Token.NULL) {
        nextNull<Unit>()
        null
    } else {
        nextInt()
    }

private fun JsonReader.readLongOrDefault(defaultValue: Long = 0L): Long =
    if (peek() == JsonReader.Token.NULL) {
        nextNull<Unit>()
        defaultValue
    } else {
        nextLong()
    }

private fun JsonReader.readDoubleOrDefault(defaultValue: Double = 0.0): Double =
    if (peek() == JsonReader.Token.NULL) {
        nextNull<Unit>()
        defaultValue
    } else {
        nextDouble()
    }

private fun JsonReader.readBooleanOrDefault(defaultValue: Boolean = false): Boolean =
    if (peek() == JsonReader.Token.NULL) {
        nextNull<Unit>()
        defaultValue
    } else {
        nextBoolean()
    }

private fun JsonReader.readStringList(): List<String> {
    if (peek() == JsonReader.Token.NULL) {
        nextNull<Unit>()
        return emptyList()
    }
    val items = mutableListOf<String>()
    beginArray()
    while (hasNext()) {
        items.add(readStringOrDefault(""))
    }
    endArray()
    return items
}

private fun JsonWriter.writeStringList(values: List<String>) {
    beginArray()
    for (item in values) {
        value(item)
    }
    endArray()
}

private object QuestionJsonAdapter : JsonAdapter<Question>() {
    override fun fromJson(reader: JsonReader): Question {
        var id = ""
        var questionHi = ""
        var questionEn = ""
        var optionsHi: List<String> = emptyList()
        var optionsEn: List<String> = emptyList()
        var correctIndex = 0
        var explanationHi = ""
        var explanationEn = ""
        var subject = "history"
        var topic = ""
        var difficulty = "MEDIUM"
        var examCategory = "JPSC / JSSC"
        var section = "jharkhand_gk"
        var examType: String? = null
        var examName: String? = null
        var examYear: String? = null
        var questionDate: String? = null
        var status = "ACTIVE"

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.readStringOrDefault("")
                "questionHi" -> questionHi = reader.readStringOrDefault("")
                "questionEn" -> questionEn = reader.readStringOrDefault("")
                "optionsHi" -> optionsHi = reader.readStringList()
                "optionsEn" -> optionsEn = reader.readStringList()
                "correctIndex" -> correctIndex = reader.readIntOrDefault(0)
                "explanationHi" -> explanationHi = reader.readStringOrDefault("")
                "explanationEn" -> explanationEn = reader.readStringOrDefault("")
                "subject" -> subject = reader.readStringOrDefault("history")
                "topic" -> topic = reader.readStringOrDefault("")
                "difficulty" -> difficulty = reader.readStringOrDefault("MEDIUM")
                "examCategory" -> examCategory = reader.readStringOrDefault("JPSC / JSSC")
                "section" -> section = reader.readStringOrDefault("jharkhand_gk")
                "examType" -> examType = reader.readNullableString()
                "examName" -> examName = reader.readNullableString()
                "examYear" -> examYear = reader.readNullableString()
                "questionDate" -> questionDate = reader.readNullableString()
                "status" -> status = reader.readStringOrDefault("ACTIVE")
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return Question(
            id = id,
            questionHi = questionHi,
            questionEn = questionEn,
            optionsHi = optionsHi,
            optionsEn = optionsEn,
            correctIndex = correctIndex,
            explanationHi = explanationHi,
            explanationEn = explanationEn,
            subject = subject,
            topic = topic,
            difficulty = difficulty,
            examCategory = examCategory,
            section = section,
            examType = examType,
            examName = examName,
            examYear = examYear,
            questionDate = questionDate,
            status = status
        )
    }

    override fun toJson(writer: JsonWriter, value: Question?) {
        if (value == null) {
            writer.nullValue()
            return
        }
        writer.beginObject()
        writer.name("id").value(value.id)
        writer.name("questionHi").value(value.questionHi)
        writer.name("questionEn").value(value.questionEn)
        writer.name("optionsHi").writeStringList(value.optionsHi)
        writer.name("optionsEn").writeStringList(value.optionsEn)
        writer.name("correctIndex").value(value.correctIndex)
        writer.name("explanationHi").value(value.explanationHi)
        writer.name("explanationEn").value(value.explanationEn)
        writer.name("subject").value(value.subject)
        writer.name("topic").value(value.topic)
        writer.name("difficulty").value(value.difficulty)
        writer.name("examCategory").value(value.examCategory)
        writer.name("section").value(value.section)
        writer.name("examType").value(value.examType)
        writer.name("examName").value(value.examName)
        writer.name("examYear").value(value.examYear)
        writer.name("questionDate").value(value.questionDate)
        writer.name("status").value(value.status)
        writer.endObject()
    }
}

private object ManifestJsonAdapter : JsonAdapter<QuestionBankVersionManifest>() {
    override fun fromJson(reader: JsonReader): QuestionBankVersionManifest {
        var version = 1
        var lastUpdated = ""
        var totalActiveQuestions = 0
        val files = linkedMapOf<String, String>()
        val counts = linkedMapOf<String, Int>()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "version" -> version = reader.readIntOrDefault(1)
                "last_updated" -> lastUpdated = reader.readStringOrDefault("")
                "total_active_questions" -> totalActiveQuestions = reader.readIntOrDefault(0)
                "files" -> {
                    if (reader.peek() == JsonReader.Token.NULL) {
                        reader.nextNull<Unit>()
                    } else {
                        reader.beginObject()
                        while (reader.hasNext()) {
                            val key = reader.nextName()
                            files[key] = reader.readStringOrDefault("")
                        }
                        reader.endObject()
                    }
                }
                "counts" -> {
                    if (reader.peek() == JsonReader.Token.NULL) {
                        reader.nextNull<Unit>()
                    } else {
                        reader.beginObject()
                        while (reader.hasNext()) {
                            val key = reader.nextName()
                            counts[key] = reader.readIntOrDefault(0)
                        }
                        reader.endObject()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return QuestionBankVersionManifest(
            version = version,
            last_updated = lastUpdated,
            total_active_questions = totalActiveQuestions,
            files = files,
            counts = counts
        )
    }

    override fun toJson(writer: JsonWriter, value: QuestionBankVersionManifest?) {
        if (value == null) {
            writer.nullValue()
            return
        }
        writer.beginObject()
        writer.name("version").value(value.version)
        writer.name("last_updated").value(value.last_updated)
        writer.name("total_active_questions").value(value.total_active_questions)
        writer.name("files").beginObject()
        for ((k, v) in value.files) {
            writer.name(k).value(v)
        }
        writer.endObject()
        writer.name("counts").beginObject()
        for ((k, v) in value.counts) {
            writer.name(k).value(v)
        }
        writer.endObject()
        writer.endObject()
    }
}

private object AnswerRecordJsonAdapter : JsonAdapter<AnswerRecord>() {
    override fun fromJson(reader: JsonReader): AnswerRecord {
        var questionId = ""
        var selectedIndex: Int? = null
        var correctIndex = 0
        var isMarkedForReview = false

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "questionId" -> questionId = reader.readStringOrDefault("")
                "selectedIndex" -> selectedIndex = reader.readNullableInt()
                "correctIndex" -> correctIndex = reader.readIntOrDefault(0)
                "isMarkedForReview" -> isMarkedForReview = reader.readBooleanOrDefault(false)
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return AnswerRecord(
            questionId = questionId,
            selectedIndex = selectedIndex,
            correctIndex = correctIndex,
            isMarkedForReview = isMarkedForReview
        )
    }

    override fun toJson(writer: JsonWriter, value: AnswerRecord?) {
        if (value == null) {
            writer.nullValue()
            return
        }
        writer.beginObject()
        writer.name("questionId").value(value.questionId)
        writer.name("selectedIndex").value(value.selectedIndex)
        writer.name("correctIndex").value(value.correctIndex)
        writer.name("isMarkedForReview").value(value.isMarkedForReview)
        writer.endObject()
    }
}

private object QuizAttemptJsonAdapter : JsonAdapter<QuizAttempt>() {
    override fun fromJson(reader: JsonReader): QuizAttempt {
        var id = ""
        var modeId = ""
        var titleEn = ""
        var titleHi = ""
        var subjectKey: String? = null
        var timestampMillis = 0L
        var totalQuestions = 0
        var correctCount = 0
        var wrongCount = 0
        var skippedCount = 0
        var marksObtained = 0.0
        var maxMarks = 0.0
        var negativeMarkingEnabled = true
        var timeTakenSeconds = 0
        val answers = mutableListOf<AnswerRecord>()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.readStringOrDefault("")
                "modeId" -> modeId = reader.readStringOrDefault("")
                "titleEn" -> titleEn = reader.readStringOrDefault("")
                "titleHi" -> titleHi = reader.readStringOrDefault("")
                "subjectKey" -> subjectKey = reader.readNullableString()
                "timestampMillis" -> timestampMillis = reader.readLongOrDefault(0L)
                "totalQuestions" -> totalQuestions = reader.readIntOrDefault(0)
                "correctCount" -> correctCount = reader.readIntOrDefault(0)
                "wrongCount" -> wrongCount = reader.readIntOrDefault(0)
                "skippedCount" -> skippedCount = reader.readIntOrDefault(0)
                "marksObtained" -> marksObtained = reader.readDoubleOrDefault(0.0)
                "maxMarks" -> maxMarks = reader.readDoubleOrDefault(0.0)
                "negativeMarkingEnabled" -> negativeMarkingEnabled = reader.readBooleanOrDefault(true)
                "timeTakenSeconds" -> timeTakenSeconds = reader.readIntOrDefault(0)
                "answers" -> {
                    if (reader.peek() == JsonReader.Token.NULL) {
                        reader.nextNull<Unit>()
                    } else {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            answers.add(AnswerRecordJsonAdapter.fromJson(reader))
                        }
                        reader.endArray()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return QuizAttempt(
            id = id,
            modeId = modeId,
            titleEn = titleEn,
            titleHi = titleHi,
            subjectKey = subjectKey,
            timestampMillis = timestampMillis,
            totalQuestions = totalQuestions,
            correctCount = correctCount,
            wrongCount = wrongCount,
            skippedCount = skippedCount,
            marksObtained = marksObtained,
            maxMarks = maxMarks,
            negativeMarkingEnabled = negativeMarkingEnabled,
            timeTakenSeconds = timeTakenSeconds,
            answers = answers
        )
    }

    override fun toJson(writer: JsonWriter, value: QuizAttempt?) {
        if (value == null) {
            writer.nullValue()
            return
        }
        writer.beginObject()
        writer.name("id").value(value.id)
        writer.name("modeId").value(value.modeId)
        writer.name("titleEn").value(value.titleEn)
        writer.name("titleHi").value(value.titleHi)
        writer.name("subjectKey").value(value.subjectKey)
        writer.name("timestampMillis").value(value.timestampMillis)
        writer.name("totalQuestions").value(value.totalQuestions)
        writer.name("correctCount").value(value.correctCount)
        writer.name("wrongCount").value(value.wrongCount)
        writer.name("skippedCount").value(value.skippedCount)
        writer.name("marksObtained").value(value.marksObtained)
        writer.name("maxMarks").value(value.maxMarks)
        writer.name("negativeMarkingEnabled").value(value.negativeMarkingEnabled)
        writer.name("timeTakenSeconds").value(value.timeTakenSeconds)
        writer.name("answers").beginArray()
        for (record in value.answers) {
            AnswerRecordJsonAdapter.toJson(writer, record)
        }
        writer.endArray()
        writer.endObject()
    }
}

private object StudyFactJsonAdapter : JsonAdapter<StudyFact>() {
    override fun fromJson(reader: JsonReader): StudyFact {
        var labelEn = ""
        var labelHi = ""
        var valueEn = ""
        var valueHi = ""

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "labelEn" -> labelEn = reader.readStringOrDefault("")
                "labelHi" -> labelHi = reader.readStringOrDefault("")
                "valueEn" -> valueEn = reader.readStringOrDefault("")
                "valueHi" -> valueHi = reader.readStringOrDefault("")
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return StudyFact(
            labelEn = labelEn,
            labelHi = labelHi,
            valueEn = valueEn,
            valueHi = valueHi
        )
    }

    override fun toJson(writer: JsonWriter, value: StudyFact?) {
        if (value == null) {
            writer.nullValue()
            return
        }
        writer.beginObject()
        writer.name("labelEn").value(value.labelEn)
        writer.name("labelHi").value(value.labelHi)
        writer.name("valueEn").value(value.valueEn)
        writer.name("valueHi").value(value.valueHi)
        writer.endObject()
    }
}

private object StudyNoteJsonAdapter : JsonAdapter<StudyNote>() {
    override fun fromJson(reader: JsonReader): StudyNote {
        var id = ""
        var subject = "history"
        var titleEn = ""
        var titleHi = ""
        var summaryEn = ""
        var summaryHi = ""
        var readMinutes = 3
        var examTag = ""
        var bulletPointsEn: List<String> = emptyList()
        var bulletPointsHi: List<String> = emptyList()
        val quickFacts = mutableListOf<StudyFact>()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.readStringOrDefault("")
                "subject" -> subject = reader.readStringOrDefault("history")
                "titleEn" -> titleEn = reader.readStringOrDefault("")
                "titleHi" -> titleHi = reader.readStringOrDefault("")
                "summaryEn" -> summaryEn = reader.readStringOrDefault("")
                "summaryHi" -> summaryHi = reader.readStringOrDefault("")
                "readMinutes" -> readMinutes = reader.readIntOrDefault(3)
                "examTag" -> examTag = reader.readStringOrDefault("")
                "bulletPointsEn" -> bulletPointsEn = reader.readStringList()
                "bulletPointsHi" -> bulletPointsHi = reader.readStringList()
                "quickFacts" -> {
                    if (reader.peek() == JsonReader.Token.NULL) {
                        reader.nextNull<Unit>()
                    } else {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            quickFacts.add(StudyFactJsonAdapter.fromJson(reader))
                        }
                        reader.endArray()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return StudyNote(
            id = id,
            subject = subject,
            titleEn = titleEn,
            titleHi = titleHi,
            summaryEn = summaryEn,
            summaryHi = summaryHi,
            readMinutes = readMinutes,
            examTag = examTag,
            bulletPointsEn = bulletPointsEn,
            bulletPointsHi = bulletPointsHi,
            quickFacts = quickFacts
        )
    }

    override fun toJson(writer: JsonWriter, value: StudyNote?) {
        if (value == null) {
            writer.nullValue()
            return
        }
        writer.beginObject()
        writer.name("id").value(value.id)
        writer.name("subject").value(value.subject)
        writer.name("titleEn").value(value.titleEn)
        writer.name("titleHi").value(value.titleHi)
        writer.name("summaryEn").value(value.summaryEn)
        writer.name("summaryHi").value(value.summaryHi)
        writer.name("readMinutes").value(value.readMinutes)
        writer.name("examTag").value(value.examTag)
        writer.name("bulletPointsEn").writeStringList(value.bulletPointsEn)
        writer.name("bulletPointsHi").writeStringList(value.bulletPointsHi)
        writer.name("quickFacts").beginArray()
        for (fact in value.quickFacts) {
            StudyFactJsonAdapter.toJson(writer, fact)
        }
        writer.endArray()
        writer.endObject()
    }
}

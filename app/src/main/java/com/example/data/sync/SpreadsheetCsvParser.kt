package com.example.data.sync

import com.example.models.Question
import com.example.models.QuestionSection

/**
 * RFC-4180 compliant CSV spreadsheet parser for Jharkhand GK question banks.
 *
 * Supports:
 * 1. The user's Jharkhand_GK_Question_Bank spreadsheet layout:
 *    Question ID, Category, Sub-Topic, Difficulty Level, Question (Hindi), Question (English),
 *    Option A..D (Hindi & English), Correct Answer, Explanation, Status
 * 2. Legacy Jharkhand_GK_Offline spreadsheet layout:
 *    Subject Domain (Question ID), Sub-Topics Covered (Subject), Question Count (Topic),
 *    Difficulty Distribution, Question (Hindi), Question (English),
 *    Option A..D (Hindi & English), Correct Answer, Explanation, Status
 * 3. Standard 4-sheet Excel CSV exports:
 *    Question_ID, Question_Hindi, Question_English, Option_A_Hindi..Option_D_English,
 *    Correct_Answer, Explanation_Hindi, Explanation_English, Subject, Difficulty,
 *    Exam_Type, Exam_Name, Exam_Year, Question_Date, Status
 */
object SpreadsheetCsvParser {

    fun parseQuestions(
        csvText: String,
        defaultSection: QuestionSection = QuestionSection.JHARKHAND_GK
    ): List<Question> {
        val cleaned = csvText.removePrefix("\uFEFF")
        val rows = parseCsvRows(cleaned)
        if (rows.size < 2) return emptyList()

        val headerIndex = rows.first()
            .mapIndexed { idx, raw -> normalizeHeader(raw) to idx }
            .toMap()

        val result = mutableListOf<Question>()
        val seenIds = hashSetOf<String>()

        for (rowIdx in 1 until rows.size) {
            val row = rows[rowIdx]
            if (row.all { it.isBlank() }) continue

            fun col(vararg aliases: String): String {
                for (alias in aliases) {
                    val idx = headerIndex[normalizeHeader(alias)]
                    if (idx != null && idx < row.size) {
                        val value = row[idx].trim()
                        if (value.isNotEmpty()) return value
                    }
                }
                return ""
            }

            val id = col("Question_ID", "Question ID", "ID", "Subject Domain")
            // Do not reserve an ID until the row has passed validation. An earlier DRAFT,
            // INACTIVE, or malformed row must not suppress a later valid ACTIVE revision.
            if (id.isBlank() || id in seenIds) continue

            val status = col("Status").ifBlank { "ACTIVE" }.uppercase()
            if (status != "ACTIVE") continue

            val questionHi = col("Question_Hindi", "Question (Hindi)")
            val questionEn = col("Question_English", "Question (English)")
            if (questionHi.isBlank() && questionEn.isBlank()) continue

            val optAHi = col("Option_A_Hindi", "Option A (Hindi)")
            val optBHi = col("Option_B_Hindi", "Option B (Hindi)")
            val optCHi = col("Option_C_Hindi", "Option C (Hindi)")
            val optDHi = col("Option_D_Hindi", "Option D (Hindi)")

            val optAEn = col("Option_A_English", "Option A (English)")
            val optBEn = col("Option_B_English", "Option B (English)")
            val optCEn = col("Option_C_English", "Option C (English)")
            val optDEn = col("Option_D_English", "Option D (English)")

            val optionsHi = listOf(
                optAHi.ifBlank { optAEn },
                optBHi.ifBlank { optBEn },
                optCHi.ifBlank { optCEn },
                optDHi.ifBlank { optDEn }
            )
            val optionsEn = listOf(
                optAEn.ifBlank { optAHi },
                optBEn.ifBlank { optBHi },
                optCEn.ifBlank { optCHi },
                optDEn.ifBlank { optDHi }
            )
            if (optionsHi.any { it.isBlank() } || optionsEn.any { it.isBlank() }) continue

            val correctLetter = col("Correct_Answer", "Correct Answer").uppercase().take(1)
            val correctIndex = when (correctLetter) {
                "A" -> 0
                "B" -> 1
                "C" -> 2
                "D" -> 3
                else -> continue
            }

            val rawExplanation = col("Explanation")
            val explanationHi = col("Explanation_Hindi", "Explanation (Hindi)").ifBlank { rawExplanation }
            val explanationEn = col("Explanation_English", "Explanation (English)").ifBlank { rawExplanation }

            val rawSubject = col("Subject", "Category", "Sub-Topics Covered")
            val rawTopic = col("Topic", "Sub-Topic", "Sub_Topic", "Question Count")
            val subjectKey = normalizeSubject(rawSubject, questionHi, questionEn)
            val topic = rawTopic.ifBlank { rawSubject.ifBlank { "Jharkhand GK" } }

            val difficulty = normalizeDifficulty(col("Difficulty", "Difficulty Level", "Difficulty Distribution"))
            val examType = col("Exam_Type", "Exam Type").takeIf { it.isNotBlank() }
            val examName = col("Exam_Name", "Exam Name").takeIf { it.isNotBlank() }
            val examYear = col("Exam_Year", "Exam Year").takeIf { it.isNotBlank() }
            val questionDate = col("Question_Date", "Question Date").takeIf { it.isNotBlank() }

            val sectionKey = when {
                questionDate != null -> QuestionSection.DAILY_QUESTION.key
                examType != null -> QuestionSection.EXAM_TYPE.key
                examName != null && subjectKey == "history" -> QuestionSection.HISTORY_PYQ.key
                else -> col("Section").lowercase().ifBlank { defaultSection.key }
            }

            val examCategory = when {
                examType != null -> examType
                examName != null && examYear != null -> "$examName $examYear"
                examName != null -> examName
                else -> "JPSC / JSSC"
            }

            if (!seenIds.add(id)) continue

            result.add(
                Question(
                    id = id,
                    questionHi = questionHi.ifBlank { questionEn },
                    questionEn = questionEn.ifBlank { questionHi },
                    optionsHi = optionsHi,
                    optionsEn = optionsEn,
                    correctIndex = correctIndex,
                    explanationHi = explanationHi.ifBlank { "सही उत्तर: $correctLetter" },
                    explanationEn = explanationEn.ifBlank { explanationHi.ifBlank { "Correct answer: $correctLetter" } },
                    subject = subjectKey,
                    topic = topic,
                    difficulty = difficulty,
                    examCategory = examCategory,
                    section = sectionKey,
                    examType = examType,
                    examName = examName,
                    examYear = examYear,
                    questionDate = questionDate,
                    status = "ACTIVE"
                )
            )
        }

        return result
    }

    internal fun normalizeSubject(rawSubject: String, questionHi: String, questionEn: String): String {
        val s = rawSubject.trim().lowercase()
        return when {
            s.contains("history") || s.contains("revolt") || s.contains("movement") -> "history"
            s.contains("geography") || s.contains("river") || s.contains("mineral") || s.contains("forest") -> "geography"
            s.contains("polity") || s.contains("governance") || s.contains("admin") || s.contains("constitution") -> "polity"
            s.contains("economy") || s.contains("industr") || s.contains("infra") || s.contains("agricult") || s.contains("plan") -> "economy"
            s.contains("culture") || s.contains("festival") || s.contains("heritage") || s.contains("demograph") || s.contains("society") || s.contains("tribe") || s.contains("tribal") || s.contains("art") || s.contains("dance") || s.contains("music") || s.contains("language") -> "culture"
            s.contains("district") -> "districts"
            s.contains("current") -> "current_affairs"
            s.contains("pyq") || s.contains("previous") -> "pyq"
            else -> inferSubjectFromQuestion(questionHi, questionEn)
        }
    }

    private fun inferSubjectFromQuestion(questionHi: String, questionEn: String): String {
        val text = "$questionHi $questionEn".lowercase()
        return when {
            listOf("waterfall", "falls", "river", "hill", "peak", "mine", "soil", "forest", "जलप्रपात", "नदी", "पहाड़ी").any { it in text } -> "geography"
            listOf("rebellion", "revolt", "movement", "birsa", "santhal", "1855", "1857", "विद्रोह", "आंदोलन", "बिरसा").any { it in text } -> "history"
            listOf("assembly", "governor", "high court", "act", "विधानसभा", "राज्यपाल", "न्यायालय").any { it in text } -> "polity"
            listOf("steel", "plant", "industry", "factory", "इस्पात", "उद्योग", "कारखाना").any { it in text } -> "economy"
            listOf("flower", "tree", "festival", "dance", "painting", "पुष्प", "त्योहार", "नृत्य", "चित्रकला").any { it in text } -> "culture"
            else -> "history"
        }
    }

    private fun normalizeDifficulty(raw: String): String = when (raw.trim().uppercase()) {
        "EASY" -> "EASY"
        "HARD" -> "HARD"
        else -> "MEDIUM"
    }

    private fun normalizeHeader(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

    /**
     * Pure RFC-4180 CSV tokenizer supporting quoted strings, escaped double quotes (""),
     * commas inside quotes, and CRLF / LF line breaks.
     */
    internal fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        val n = input.length

        while (i < n) {
            val ch = input[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < n && input[i + 1] == '"') {
                        cell.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    cell.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < n && input[i + 1] == '\n') i++
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> cell.append(ch)
                }
            }
            i++
        }

        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString())
            rows.add(currentRow.toList())
        }

        return rows
    }
}

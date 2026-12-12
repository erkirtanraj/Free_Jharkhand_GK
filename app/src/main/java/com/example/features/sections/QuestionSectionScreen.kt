package com.example.features.sections

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.QuestionSection
import com.example.models.SubjectId
import com.example.providers.MainUiState
import com.example.ui.theme.AccentIndigo
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppPrimaryButton
import com.example.widgets.AppSecondaryButton
import com.example.widgets.EmptyStateView
import com.example.widgets.subjectAccentColor

/**
 * Dedicated screen for Excel Sheet 2 (History PYQ) and Sheet 3 (Daily Question).
 * Supports exam/year & date filtering, subject filtering, Random Practice, and Timed Quiz launch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionSectionScreen(
    section: QuestionSection,
    uiState: MainUiState,
    onStartPractice: (SubjectId?, String?, Boolean) -> Unit,
    onStartQuiz: (String, String, List<String>) -> Unit,
    onBack: () -> Unit
) {
    val lang = uiState.preferences.language
    val sectionQuestions = remember(uiState.allQuestions, section) {
        uiState.allQuestions.filter { it.sectionType == section }
    }

    var selectedDate by remember { mutableStateOf<String?>(null) }
    var selectedYear by remember { mutableStateOf<String?>(null) }
    var selectedSubject by remember { mutableStateOf<SubjectId?>(null) }

    val availableDates = remember(sectionQuestions) {
        sectionQuestions.mapNotNull { it.questionDate }.distinct().sortedDescending()
    }
    val availableYears = remember(sectionQuestions) {
        sectionQuestions.mapNotNull { it.examYear }.distinct().sortedDescending()
    }
    val availableSubjects = remember(sectionQuestions) {
        sectionQuestions.map { it.subjectId }.distinct()
    }

    val filteredQuestions = remember(sectionQuestions, selectedDate, selectedYear, selectedSubject) {
        sectionQuestions.filter { q ->
            (selectedDate == null || q.questionDate == selectedDate) &&
                (selectedYear == null || q.examYear == selectedYear) &&
                (selectedSubject == null || q.subjectId == selectedSubject)
        }
    }

    val titleEn = when (section) {
        QuestionSection.HISTORY_PYQ -> "History PYQ"
        QuestionSection.DAILY_QUESTION -> "Daily Questions"
        QuestionSection.JHARKHAND_GK -> "Jharkhand GK"
        QuestionSection.EXAM_TYPE -> "Exam Wise Questions"
    }
    val titleHi = when (section) {
        QuestionSection.HISTORY_PYQ -> "इतिहास विगत वर्ष प्रश्न (PYQ)"
        QuestionSection.DAILY_QUESTION -> "दैनिक अभ्यास प्रश्न"
        QuestionSection.JHARKHAND_GK -> "झारखंड सामान्य ज्ञान"
        QuestionSection.EXAM_TYPE -> "परीक्षा-वार प्रश्न"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = StringsProvider.pickInline(lang, titleHi, titleEn),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${filteredQuestions.size} Active Questions • Excel Bank v${uiState.syncState.localVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("section_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("section_screen_${section.key}"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
        ) {
            // Action Hero Block (colored semantically per section)
            item {
                val sectionAccent = when (section) {
                    QuestionSection.DAILY_QUESTION -> AccentIndigo
                    QuestionSection.HISTORY_PYQ -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.primary
                }
                AppBlockSurface(
                    accentColor = sectionAccent,
                    fillIntensity = 0.16f
                ) {
                    Text(
                        text = if (section == QuestionSection.DAILY_QUESTION) {
                            "Date-wise curated daily questions directly from your Excel 'Daily Question' sheet."
                        } else {
                            "Previous-year Jharkhand History & exam questions with Exam Name and Year from Excel."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppSecondaryButton(
                            text = "Practice",
                            onClick = { onStartPractice(selectedSubject, selectedDate, false) },
                            leadingIcon = Icons.Filled.Quiz,
                            enabled = filteredQuestions.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                        AppSecondaryButton(
                            text = "Random",
                            onClick = { onStartPractice(selectedSubject, selectedDate, true) },
                            leadingIcon = Icons.Filled.Shuffle,
                            enabled = filteredQuestions.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                        AppPrimaryButton(
                            text = "Quiz",
                            onClick = {
                                onStartQuiz(
                                    "$titleEn Test",
                                    "$titleHi टेस्ट",
                                    filteredQuestions.map { it.id }
                                )
                            },
                            leadingIcon = Icons.Filled.PlayArrow,
                            enabled = filteredQuestions.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Date Filter (Daily Question) or Exam Year Filter (History PYQ)
            if (section == QuestionSection.DAILY_QUESTION && availableDates.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedDate == null,
                            onClick = { selectedDate = null },
                            label = { Text("All Dates") }
                        )
                        availableDates.forEach { d ->
                            FilterChip(
                                selected = selectedDate == d,
                                onClick = { selectedDate = d },
                                label = { Text(d) }
                            )
                        }
                    }
                }
            }

            if (section == QuestionSection.HISTORY_PYQ && availableYears.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedYear == null,
                            onClick = { selectedYear = null },
                            label = { Text("All Years") }
                        )
                        availableYears.forEach { yr ->
                            FilterChip(
                                selected = selectedYear == yr,
                                onClick = { selectedYear = yr },
                                label = { Text(yr) }
                            )
                        }
                    }
                }
            }

            // Subject filter if multiple subjects present
            if (availableSubjects.size > 1) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedSubject == null,
                            onClick = { selectedSubject = null },
                            label = { Text("All Subjects") }
                        )
                        availableSubjects.forEach { subj ->
                            FilterChip(
                                selected = selectedSubject == subj,
                                onClick = { selectedSubject = subj },
                                label = { Text(subj.key.replace("_", " ").replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }
            }

            if (filteredQuestions.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = if (section == QuestionSection.DAILY_QUESTION) Icons.Filled.CalendarMonth else Icons.Filled.HistoryEdu,
                        title = "No Questions Match Filter",
                        description = "Reset your date or subject filter to browse all questions in this Excel sheet.",
                        ctaLabel = "Clear Filters",
                        onCtaClick = {
                            selectedDate = null
                            selectedYear = null
                            selectedSubject = null
                        }
                    )
                }
            } else {
                itemsIndexed(filteredQuestions, key = { _, q -> q.id }) { idx, q ->
                    val qAccent = subjectAccentColor(q.subjectId)
                    AppBlockSurface(
                        accentColor = qAccent,
                        fillIntensity = 0.10f
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${idx + 1} • ${q.id}",
                                style = MaterialTheme.typography.labelSmall,
                                color = qAccent,
                                fontWeight = FontWeight.Bold
                            )
                            val metaBadge = when (section) {
                                QuestionSection.DAILY_QUESTION -> q.questionDate ?: q.subject
                                QuestionSection.HISTORY_PYQ -> listOfNotNull(q.examName, q.examYear).joinToString(" • ")
                                else -> q.examCategory
                            }
                            if (metaBadge.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = metaBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.HINDI -> q.questionHi
                                AppLanguage.ENGLISH -> q.questionEn
                                AppLanguage.BILINGUAL -> "${q.questionHi}\n${q.questionEn}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

package com.example.features.exams

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.AdaptiveBannerAdSlot
import com.example.localization.StringsProvider
import com.example.models.ExamTypeCatalog
import com.example.models.QuestionSection
import com.example.providers.MainUiState
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppIconBadge
import com.example.widgets.AppPrimaryButton
import com.example.widgets.AppSecondaryButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamWiseScreen(
    uiState: MainUiState,
    onPracticeExam: (String, Boolean) -> Unit,
    onStartExamQuiz: (String, List<String>) -> Unit,
    onPracticeAllExamsRandom: () -> Unit,
    onBack: () -> Unit
) {
    val lang = uiState.preferences.language

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = StringsProvider.pickInline(lang, "परीक्षा-वार प्रश्न", "Exam Wise Questions"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "11 Competitive Exams • Synced from Excel (v${uiState.syncState.localVersion})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("exam_wise_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        val examSheetQuestions = uiState.allQuestions.filter { it.sectionType == QuestionSection.EXAM_TYPE }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("exam_wise_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
        ) {
            item {
                AppBlockSurface(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                ) {
                    Text(
                        text = StringsProvider.pickInline(lang, "रैंडम परीक्षा अभ्यास", "Random Exam Practice"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${examSheetQuestions.size} exam-categorized questions across all 11 exams",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    AppPrimaryButton(
                        text = "Shuffle All Exams",
                        onClick = onPracticeAllExamsRandom,
                        leadingIcon = Icons.Filled.Shuffle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exam_random_practice_btn")
                    )
                }
            }

            items(ExamTypeCatalog.supportedExamTypes, key = { it }) { examName ->
                val matchingQuestions = uiState.allQuestions.filter { q ->
                    q.examType.equals(examName, ignoreCase = true) ||
                        q.examCategory.equals(examName, ignoreCase = true)
                }
                val years = matchingQuestions.mapNotNull { it.examYear }.distinct().sortedDescending()
                val accent = examAccentColor(examName)

                AppBlockSurface(
                    modifier = Modifier.testTag("exam_type_card_${examName.lowercase().replace(" ", "_")}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIconBadge(
                            icon = Icons.Filled.School,
                            contentDescription = examName,
                            accentColor = accent
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = examName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("${matchingQuestions.size} Active Question(s)")
                                    if (years.isNotEmpty()) {
                                        append(" • Years: ${years.joinToString(", ")}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppSecondaryButton(
                            text = "Practice",
                            onClick = { onPracticeExam(examName, false) },
                            leadingIcon = Icons.Filled.Quiz,
                            enabled = matchingQuestions.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                        AppPrimaryButton(
                            text = "Start Quiz",
                            onClick = {
                                onStartExamQuiz(examName, matchingQuestions.map { it.id })
                            },
                            leadingIcon = Icons.Filled.PlayArrow,
                            enabled = matchingQuestions.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                AdaptiveBannerAdSlot(adLabel = StringsProvider.forLanguage(lang).adLabel)
            }
        }
    }
}

private fun examAccentColor(examType: String): Color = when (examType) {
    "JPSC" -> Color(0xFF145A32)
    "JSSC CGL" -> Color(0xFFC84B28)
    "JSSC Inter Level" -> Color(0xFF1B4F72)
    "JTET", "JHTET" -> Color(0xFF7D3C98)
    "Jharkhand Police", "Excise Constable" -> Color(0xFF9E3A1E)
    "Panchayat Secretary" -> Color(0xFF117864)
    "Railway" -> Color(0xFF2E4053)
    "SSC" -> Color(0xFF9C640C)
    else -> Color(0xFF5D4037)
}

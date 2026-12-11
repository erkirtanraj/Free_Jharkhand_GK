package com.example.features.review

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.RemoveCircleOutline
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
import com.example.ads.AdaptiveBannerAdSlot
import com.example.localization.StringsProvider
import com.example.models.AnswerRecord
import com.example.models.AppLanguage
import com.example.models.Question
import com.example.models.QuizAttempt
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenBgDark
import com.example.ui.theme.CorrectGreenBgLight
import com.example.ui.theme.MarkedAmber
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedBgDark
import com.example.ui.theme.WrongRedBgLight
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens

private enum class ReviewFilter { ALL, CORRECT, WRONG, SKIPPED }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnswerReviewScreen(
    attempt: QuizAttempt?,
    allQuestions: List<Question>,
    bookmarkedIds: Set<String>,
    language: AppLanguage,
    onToggleBookmark: (String) -> Unit,
    onBack: () -> Unit
) {
    val strings = StringsProvider.forLanguage(language)
    var filter by remember { mutableStateOf(ReviewFilter.ALL) }
    val questionMap = remember(allQuestions) { allQuestions.associateBy { it.id } }

    val filteredRecords = remember(attempt, filter) {
        val list = attempt?.answers.orEmpty()
        when (filter) {
            ReviewFilter.ALL -> list
            ReviewFilter.CORRECT -> list.filter { it.isCorrect }
            ReviewFilter.WRONG -> list.filter { it.isWrong }
            ReviewFilter.SKIPPED -> list.filter { !it.isAttempted }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(strings.reviewAnswers, fontWeight = FontWeight.Bold)
                        attempt?.let {
                            Text(
                                text = "${it.correctCount} Correct • ${it.wrongCount} Wrong • ${it.skippedCount} Skipped",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("review_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            AdaptiveBannerAdSlot(
                adLabel = strings.adLabel,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("answer_review_screen")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filter == ReviewFilter.ALL,
                    onClick = { filter = ReviewFilter.ALL },
                    label = { Text("${strings.filterAll} (${attempt?.answers?.size ?: 0})") }
                )
                FilterChip(
                    selected = filter == ReviewFilter.CORRECT,
                    onClick = { filter = ReviewFilter.CORRECT },
                    label = { Text("${strings.correctLabel} (${attempt?.correctCount ?: 0})") }
                )
                FilterChip(
                    selected = filter == ReviewFilter.WRONG,
                    onClick = { filter = ReviewFilter.WRONG },
                    label = { Text("${strings.wrongLabel} (${attempt?.wrongCount ?: 0})") }
                )
                FilterChip(
                    selected = filter == ReviewFilter.SKIPPED,
                    onClick = { filter = ReviewFilter.SKIPPED },
                    label = { Text("${strings.skippedLabel} (${attempt?.skippedCount ?: 0})") }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
            ) {
                itemsIndexed(filteredRecords, key = { idx, rec -> "${rec.questionId}_$idx" }) { idx, record ->
                    val question = questionMap[record.questionId] ?: return@itemsIndexed
                    ReviewQuestionCard(
                        index = idx + 1,
                        question = question,
                        record = record,
                        isBookmarked = question.id in bookmarkedIds,
                        language = language,
                        explanationLabel = strings.explanationLabel,
                        onToggleBookmark = { onToggleBookmark(question.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewQuestionCard(
    index: Int,
    question: Question,
    record: AnswerRecord,
    isBookmarked: Boolean,
    language: AppLanguage,
    explanationLabel: String,
    onToggleBookmark: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val (statusColor, statusIcon, statusLabel) = when {
        record.isCorrect -> Triple(CorrectGreen, Icons.Filled.CheckCircle, "Correct")
        record.isWrong -> Triple(WrongRed, Icons.Filled.Close, "Incorrect")
        else -> Triple(MarkedAmber, Icons.Filled.RemoveCircleOutline, "Skipped")
    }

    AppBlockSurface {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = statusLabel,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Q$index • $statusLabel",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (language == AppLanguage.HINDI || language == AppLanguage.BILINGUAL) {
                Text(
                    text = question.questionHi,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            if (language == AppLanguage.ENGLISH || language == AppLanguage.BILINGUAL) {
                Text(
                    text = question.questionEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val letters = listOf("A", "B", "C", "D")
            for (i in 0 until 4) {
                val isCorrect = i == record.correctIndex
                val isUserWrong = record.selectedIndex == i && !isCorrect
                val bg = when {
                    isCorrect -> if (isDark) CorrectGreenBgDark else CorrectGreenBgLight
                    isUserWrong -> if (isDark) WrongRedBgDark else WrongRedBgLight
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppDesignTokens.OptionBlockShape,
                    color = bg,
                    border = if (isCorrect || isUserWrong) {
                        BorderStroke(1.5.dp, if (isCorrect) CorrectGreen else WrongRed)
                    } else {
                        BorderStroke(AppDesignTokens.BlockBorderWidth, MaterialTheme.colorScheme.outlineVariant)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${letters[i]}.",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isCorrect) CorrectGreen else if (isUserWrong) WrongRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = StringsProvider.pickInline(
                                language,
                                question.optionsHi.getOrElse(i) { "" },
                                question.optionsEn.getOrElse(i) { "" }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = AppDesignTokens.OptionBlockShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = explanationLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = StringsProvider.pick(language, question.explanationHi, question.explanationEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

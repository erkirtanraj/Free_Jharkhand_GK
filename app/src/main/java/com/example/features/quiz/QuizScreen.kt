package com.example.features.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.OutlinedFlag
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ads.AdaptiveBannerAdSlot
import com.example.core.DateUtils
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.providers.ActiveQuizState
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.MarkedAmber
import com.example.ui.theme.WrongRed
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppPrimaryButton
import com.example.widgets.AppSecondaryButton
import com.example.widgets.DifficultyBadge
import com.example.widgets.LanguageSelectorPill

/**
 * Active Timed Quiz / Mock Test screen with a clearly separated bottom Adaptive Banner Ad.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    quizState: ActiveQuizState?,
    language: AppLanguage,
    bookmarkedIds: Set<String>,
    onLanguageChange: (AppLanguage) -> Unit,
    onSelectOption: (String, Int) -> Unit,
    onClearOption: (String) -> Unit,
    onToggleReviewMark: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onJumpToIndex: (Int) -> Unit,
    onSubmit: () -> Unit,
    onAbort: () -> Unit,
    onQuizFinishedNavigate: () -> Unit
) {
    val strings = StringsProvider.forLanguage(language)
    var showPalette by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(quizState?.isFinished) {
        if (quizState?.isFinished == true) {
            onQuizFinishedNavigate()
        }
    }

    BackHandler(enabled = quizState != null && !quizState.isFinished) {
        showExitDialog = true
    }

    if (quizState == null || quizState.currentQuestion == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Preparing test session...")
        }
        return
    }

    val currentQ = quizState.currentQuestion!!
    val selectedOption = quizState.selectedAnswers[currentQ.id]
    val isMarked = currentQ.id in quizState.markedForReview
    val isBookmarked = currentQ.id in bookmarkedIds
    val lowTime = quizState.remainingSeconds <= 60

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { showExitDialog = true }, modifier = Modifier.testTag("quiz_close_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = "Exit quiz")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (language == AppLanguage.HINDI) quizState.titleHi else quizState.titleEn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Q ${quizState.currentIndex + 1}/${quizState.questions.size} • ${
                                if (quizState.negativeMarkingEnabled) strings.negativeMarkingOn else strings.negativeMarkingOff
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (lowTime) WrongRed.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = "Timer",
                                tint = if (lowTime) WrongRed else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = DateUtils.formatDuration(quizState.remainingSeconds),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (lowTime) WrongRed else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("quiz_timer_text")
                            )
                        }
                    }
                    IconButton(
                        onClick = { showPalette = true },
                        modifier = Modifier.testTag("quiz_palette_btn")
                    ) {
                        Icon(Icons.Filled.GridView, contentDescription = strings.questionPalette)
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppSecondaryButton(
                            text = if (isMarked) "Marked" else strings.markReview,
                            onClick = { onToggleReviewMark(currentQ.id) },
                            leadingIcon = if (isMarked) Icons.Filled.Flag else Icons.Filled.OutlinedFlag,
                            iconTint = if (isMarked) MarkedAmber else MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quiz_mark_review_btn")
                        )
                        if (selectedOption != null) {
                            AppSecondaryButton(
                                text = strings.clearChoice,
                                onClick = { onClearOption(currentQ.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppSecondaryButton(
                            text = strings.prevQuestion,
                            onClick = { onJumpToIndex(quizState.currentIndex - 1) },
                            leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
                            enabled = quizState.currentIndex > 0,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quiz_prev_btn")
                        )

                        if (quizState.currentIndex == quizState.questions.lastIndex) {
                            AppPrimaryButton(
                                text = strings.submitQuiz,
                                onClick = { showSubmitDialog = true },
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quiz_submit_btn")
                            )
                        } else {
                            AppPrimaryButton(
                                text = strings.nextQuestion,
                                onClick = { onJumpToIndex(quizState.currentIndex + 1) },
                                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quiz_next_btn")
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("quiz_screen")
        ) {
            LinearProgressIndicator(
                progress = { (quizState.currentIndex + 1f) / quizState.questions.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
            ) {
                // Header info bar (language toggle + difficulty + bookmark + submit shortcut)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DifficultyBadge(difficulty = currentQ.difficultyLevel)
                        LanguageSelectorPill(current = language, onSelect = onLanguageChange)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onToggleBookmark(currentQ.id) }) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "Bookmark question",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { showSubmitDialog = true },
                            shape = AppDesignTokens.ButtonShape,
                            modifier = Modifier.testTag("quiz_header_submit_btn")
                        ) {
                            Text("Finish", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Question Stem Block
                AppBlockSurface {
                    Text(
                        text = "${currentQ.topic} • ${currentQ.examCategory}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (language == AppLanguage.HINDI || language == AppLanguage.BILINGUAL) {
                        Text(
                            text = currentQ.questionHi,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (language == AppLanguage.BILINGUAL) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (language == AppLanguage.ENGLISH || language == AppLanguage.BILINGUAL) {
                        Text(
                            text = currentQ.questionEn,
                            style = if (language == AppLanguage.BILINGUAL) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                            fontWeight = if (language == AppLanguage.ENGLISH) FontWeight.Bold else FontWeight.Medium,
                            color = if (language == AppLanguage.BILINGUAL) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // 4 Identical Option Blocks
                val letters = listOf("A", "B", "C", "D")
                for (idx in 0 until 4) {
                    val isSelected = selectedOption == idx
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = AppDesignTokens.OptionMinHeight)
                            .clickable { onSelectOption(currentQ.id, idx) }
                            .testTag("quiz_option_$idx"),
                        shape = AppDesignTokens.OptionBlockShape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                        tonalElevation = 1.dp,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else AppDesignTokens.BlockBorderWidth,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(AppDesignTokens.IconBadgeSmallShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letters[idx],
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                if (language == AppLanguage.HINDI || language == AppLanguage.BILINGUAL) {
                                    Text(
                                        text = currentQ.optionsHi.getOrElse(idx) { "" },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (language == AppLanguage.ENGLISH || language == AppLanguage.BILINGUAL) {
                                    Text(
                                        text = currentQ.optionsEn.getOrElse(idx) { "" },
                                        style = if (language == AppLanguage.BILINGUAL) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge,
                                        color = if (language == AppLanguage.BILINGUAL) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                AdaptiveBannerAdSlot(adLabel = strings.adLabel)
            }
        }
    }

    if (showPalette) {
        ModalBottomSheet(onDismissRequest = { showPalette = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "${strings.questionPalette} (${quizState.answeredCount}/${quizState.questions.size} answered)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PaletteLegendDot(CorrectGreen, "Answered")
                    PaletteLegendDot(MarkedAmber, "Review")
                    PaletteLegendDot(MaterialTheme.colorScheme.surfaceVariant, "Unanswered")
                }
                Spacer(modifier = Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 48.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quizState.questions.size) { index ->
                        val q = quizState.questions[index]
                        val answered = quizState.selectedAnswers.containsKey(q.id)
                        val marked = q.id in quizState.markedForReview
                        val current = index == quizState.currentIndex
                        val bg = when {
                            marked -> MarkedAmber
                            answered -> CorrectGreen
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(AppDesignTokens.IconBadgeShape)
                                .background(bg)
                                .clickable {
                                    onJumpToIndex(index)
                                    showPalette = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (current) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (answered || marked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                AppPrimaryButton(
                    text = strings.submitQuiz,
                    onClick = {
                        showPalette = false
                        showSubmitDialog = true
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showSubmitDialog) {
        val unanswered = quizState.questions.size - quizState.answeredCount
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text(strings.finishConfirmTitle) },
            text = {
                Text(
                    "Answered: ${quizState.answeredCount} / ${quizState.questions.size}\n" +
                        "Unanswered: $unanswered\n\n${strings.finishConfirmBody}"
                )
            },
            confirmButton = {
                AppPrimaryButton(
                    text = strings.confirm,
                    onClick = {
                        showSubmitDialog = false
                        onSubmit()
                    },
                    modifier = Modifier.testTag("quiz_confirm_submit_btn")
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showSubmitDialog = false },
                    shape = AppDesignTokens.ButtonShape
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Leave Active Test?") },
            text = { Text("Your current timer and unsaved answers will be discarded if you leave now.") },
            confirmButton = {
                AppPrimaryButton(
                    text = "Exit Test",
                    onClick = {
                        showExitDialog = false
                        onAbort()
                    },
                    containerColor = WrongRed
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showExitDialog = false },
                    shape = AppDesignTokens.ButtonShape
                ) {
                    Text("Resume")
                }
            }
        )
    }
}

@Composable
private fun PaletteLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}

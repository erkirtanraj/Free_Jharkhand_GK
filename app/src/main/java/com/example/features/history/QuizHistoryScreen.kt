package com.example.features.history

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.core.DateUtils
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.QuizAttempt
import com.example.providers.MainUiState
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.MarkedAmber
import com.example.ui.theme.WrongRed
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppPrimaryButton
import com.example.widgets.EmptyStateView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizHistoryScreen(
    uiState: MainUiState,
    onOpenAttemptReview: (QuizAttempt) -> Unit,
    onClearHistory: () -> Unit,
    onStartDailyQuiz: () -> Unit,
    onBack: () -> Unit
) {
    val lang = uiState.preferences.language
    val strings = StringsProvider.forLanguage(lang)
    val history = uiState.progress.quizHistory
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(strings.historyTitle, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${history.size} recorded attempts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("history_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (history.isNotEmpty()) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear history")
                        }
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
        if (history.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.History,
                title = strings.emptyHistoryTitle,
                description = strings.emptyHistoryDesc,
                ctaLabel = strings.dailyQuizTitle,
                onCtaClick = onStartDailyQuiz,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("history_empty_view")
            )
        } else {
            val avgAccuracy = history.map { it.accuracyPercent }.average().toInt()
            val bestScore = history.maxOf { it.accuracyPercent }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("quiz_history_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
            ) {
                item {
                    AppBlockSurface(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            HistoryStatColumn("${history.size}", "Attempts")
                            HistoryStatColumn("$avgAccuracy%", "Avg Accuracy")
                            HistoryStatColumn("$bestScore%", "Best Score")
                        }
                    }
                }

                items(history, key = { it.id }) { attempt ->
                    val scoreColor = when {
                        attempt.accuracyPercent >= 70 -> CorrectGreen
                        attempt.accuracyPercent >= 45 -> MarkedAmber
                        else -> WrongRed
                    }
                    AppBlockSurface(
                        onClick = { onOpenAttemptReview(attempt) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = AppDesignTokens.IconBadgeShape,
                                color = scoreColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "${attempt.accuracyPercent}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = scoreColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (lang == AppLanguage.HINDI) attempt.titleHi else attempt.titleEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Marks: ${attempt.marksObtained}/${attempt.maxMarks} • ✓${attempt.correctCount} ✗${attempt.wrongCount} • ${DateUtils.formatDuration(attempt.timeTakenSeconds)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DateUtils.formatTimestamp(attempt.timestampMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = "Inspect answers",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Quiz History?") },
            text = { Text("This deletes saved previous attempt records from this device. Your bookmarks will remain safe.") },
            confirmButton = {
                AppPrimaryButton(
                    text = "Clear History",
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    },
                    containerColor = WrongRed
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearDialog = false },
                    shape = AppDesignTokens.ButtonShape
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun HistoryStatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
        )
    }
}

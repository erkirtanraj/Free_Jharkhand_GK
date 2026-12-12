package com.example.features.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ads.AdMobManager
import com.example.core.DateUtils
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.QuizAttempt
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.MarkedAmber
import com.example.ui.theme.WrongRed
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppPrimaryButton
import com.example.widgets.AppSecondaryButton
import com.example.widgets.MetricChipTile
import com.example.widgets.ScoreGaugeRing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizResultScreen(
    attempt: QuizAttempt?,
    language: AppLanguage,
    adMobManager: AdMobManager? = null,
    onReviewAnswers: () -> Unit,
    onRetake: () -> Unit,
    onGoHome: () -> Unit
) {
    val strings = StringsProvider.forLanguage(language)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.scoreSummary,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        if (attempt == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("No quiz result available yet.")
                Spacer(modifier = Modifier.height(14.dp))
                AppPrimaryButton(
                    text = strings.backToHome,
                    onClick = onGoHome,
                    leadingIcon = Icons.Filled.Home
                )
            }
            return@Scaffold
        }

        val performanceHeadline = when {
            attempt.accuracyPercent >= 80 -> "Outstanding Jharkhand Scholar!"
            attempt.accuracyPercent >= 60 -> "Strong Exam Readiness!"
            attempt.accuracyPercent >= 40 -> "Good Effort — Keep Revising!"
            else -> "Review Notes & Try Again!"
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag("quiz_result_screen"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
        ) {
            // Hero Score Block (filled dynamically by score tier: Green / Amber / Red)
            val scoreAccent = when {
                attempt.accuracyPercent >= 70 -> CorrectGreen
                attempt.accuracyPercent >= 45 -> MarkedAmber
                else -> WrongRed
            }
            AppBlockSurface(
                accentColor = scoreAccent,
                fillIntensity = 0.12f
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (language == AppLanguage.HINDI) attempt.titleHi else attempt.titleEn,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    ScoreGaugeRing(
                        percentage = attempt.accuracyPercent,
                        label = strings.accuracyLabel
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = performanceHeadline,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${strings.netScoreLabel}: ${attempt.marksObtained} / ${attempt.maxMarks}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 7.dp)
                                .testTag("result_net_marks_text")
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (attempt.negativeMarkingEnabled) {
                            "Scoring: +2 per correct, -0.5 per wrong"
                        } else {
                            "Scoring: +2 per correct (No negative marking)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2x2 Identical Metric Breakdown Blocks
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
            ) {
                MetricChipTile(
                    icon = Icons.Filled.CheckCircle,
                    value = "${attempt.correctCount}",
                    label = strings.correctLabel,
                    accentColor = CorrectGreen,
                    modifier = Modifier.weight(1f)
                )
                MetricChipTile(
                    icon = Icons.Filled.Close,
                    value = "${attempt.wrongCount}",
                    label = strings.wrongLabel,
                    accentColor = WrongRed,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
            ) {
                MetricChipTile(
                    icon = Icons.Filled.RemoveCircleOutline,
                    value = "${attempt.skippedCount}",
                    label = strings.skippedLabel,
                    accentColor = MarkedAmber,
                    modifier = Modifier.weight(1f)
                )
                MetricChipTile(
                    icon = Icons.Filled.Timer,
                    value = DateUtils.formatDuration(attempt.timeTakenSeconds),
                    label = strings.timeTakenLabel,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Identical Action Buttons
            AppPrimaryButton(
                text = strings.reviewAnswers,
                onClick = onReviewAnswers,
                leadingIcon = Icons.Filled.RateReview,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("result_review_answers_btn")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
            ) {
                AppSecondaryButton(
                    text = strings.retakeQuiz,
                    onClick = onRetake,
                    leadingIcon = Icons.Filled.Refresh,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_retake_btn")
                )
                AppSecondaryButton(
                    text = strings.backToHome,
                    onClick = onGoHome,
                    leadingIcon = Icons.Filled.Home,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_home_btn")
                )
            }
        }
    }
}

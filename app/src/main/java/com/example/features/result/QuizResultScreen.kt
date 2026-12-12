package com.example.features.result

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ads.AdaptiveBannerAdSlot
import com.example.core.DateUtils
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.QuizAttempt
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.MarkedAmber
import com.example.ui.theme.WrongRed
import com.example.widgets.MetricChipTile
import com.example.widgets.ScoreGaugeRing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizResultScreen(
    attempt: QuizAttempt?,
    language: AppLanguage,
    canShowAds: Boolean,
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
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onGoHome) { Text(strings.backToHome) }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Score Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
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
                    Spacer(modifier = Modifier.height(6.dp))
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

            // 2x2 Breakdown Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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

            // Action Buttons
            Button(
                onClick = onReviewAnswers,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("result_review_answers_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.RateReview, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.reviewAnswers, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onRetake,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("result_retake_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.retakeQuiz)
                }
                OutlinedButton(
                    onClick = onGoHome,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("result_home_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.backToHome)
                }
            }

            // Post-test Adaptive Banner (clearly below action buttons to prevent accidental taps)
            AdaptiveBannerAdSlot(
                canShowAds = canShowAds,
                adLabel = strings.adLabel
            )
        }
    }
}

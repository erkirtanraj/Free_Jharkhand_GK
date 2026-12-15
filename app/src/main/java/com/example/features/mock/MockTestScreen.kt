package com.example.features.mock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.AdMobManager
import com.example.localization.StringsProvider
import com.example.models.QuizMode
import com.example.providers.MainUiState
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.MarkedAmber
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppIconBadge
import com.example.widgets.AppPrimaryButton

@Composable
fun MockTestScreen(
    uiState: MainUiState,
    adMobManager: AdMobManager? = null,
    onToggleNegativeMarking: (Boolean) -> Unit,
    onStartMode: (QuizMode) -> Unit,
    onWatchRewardedForBonus: () -> Unit,
    contentPadding: PaddingValues
) {
    val lang = uiState.preferences.language
    val strings = StringsProvider.forLanguage(lang)

    fun bestScoreFor(mode: QuizMode): String? {
        val best = uiState.progress.quizHistory
            .filter { it.modeId == mode.id }
            .maxByOrNull { it.accuracyPercent } ?: return null
        return "Best: ${best.accuracyPercent}% (${best.marksObtained}/${best.maxMarks})"
    }

    val layoutDirection = LocalLayoutDirection.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("mock_test_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp,
            start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
            end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
    ) {
        item {
            Column {
                Text(
                    text = strings.mockTestsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = StringsProvider.pickInline(
                        lang,
                        "JPSC व JSSC परीक्षा पैटर्न पर आधारित पूर्ण ऑफ़लाइन टेस्ट सीरीज़",
                        "Exam-grade offline tests with random question sets, countdown timer & zero ads during tests"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Negative Marking Configuration Block (Amber caution tint when ON, Emerald safe tint when OFF)
        item {
            val markingAccent = if (uiState.preferences.negativeMarkingEnabled) MarkedAmber else CorrectGreen
            AppBlockSurface(
                accentColor = markingAccent,
                fillIntensity = 0.13f,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.preferences.negativeMarkingEnabled) {
                                strings.negativeMarkingOn
                            } else {
                                strings.negativeMarkingOff
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "+2 marks for correct • -0.5 penalty when enabled",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = uiState.preferences.negativeMarkingEnabled,
                        onCheckedChange = onToggleNegativeMarking,
                        modifier = Modifier.testTag("mock_negative_marking_switch")
                    )
                }
            }
        }

        // 4 Official Timed Test Modes (Strictly Identical Height & Geometry)
        item {
            MockTestModeCard(
                mode = QuizMode.DAILY_10,
                badge = "DAILY CHALLENGE",
                title = StringsProvider.pickInline(lang, "दैनिक GK क्विज़ (10 प्रश्न)", "Daily GK Quiz (10 Questions)"),
                description = "Curated daily Jharkhand set covering all 8 subjects. Builds your daily study streak.",
                icon = Icons.Filled.Bolt,
                accent = MaterialTheme.colorScheme.secondary,
                bestScoreText = bestScoreFor(QuizMode.DAILY_10),
                onStart = { onStartMode(QuizMode.DAILY_10) }
            )
        }

        item {
            MockTestModeCard(
                mode = QuizMode.PRACTICE_20,
                badge = "SPEED DRILL",
                title = StringsProvider.pickInline(lang, "अभ्यास टेस्ट (20 प्रश्न)", "Practice Test (20 Questions)"),
                description = "Randomized 20-question rapid test to sharpen accuracy across Jharkhand History, Geography & Polity.",
                icon = Icons.Filled.Timer,
                accent = MaterialTheme.colorScheme.primary,
                bestScoreText = bestScoreFor(QuizMode.PRACTICE_20),
                onStart = { onStartMode(QuizMode.PRACTICE_20) }
            )
        }

        item {
            MockTestModeCard(
                mode = QuizMode.MOCK_50,
                badge = "JSSC CGL PATTERN",
                title = StringsProvider.pickInline(lang, "JSSC मॉक टेस्ट (50 प्रश्न)", "JSSC CGL Mock Test (50 Questions)"),
                description = "50 unique randomized Jharkhand GK questions in 45 minutes with full answer review.",
                icon = Icons.AutoMirrored.Filled.Assignment,
                accent = MaterialTheme.colorScheme.tertiary,
                bestScoreText = bestScoreFor(QuizMode.MOCK_50),
                onStart = { onStartMode(QuizMode.MOCK_50) }
            )
        }

        item {
            MockTestModeCard(
                mode = QuizMode.MOCK_100,
                badge = "JPSC PAPER-II FULL MOCK",
                title = StringsProvider.pickInline(lang, "JPSC पूर्ण मॉक टेस्ट (100 प्रश्न)", "JPSC Full Mock Test (100 Questions)"),
                description = "Complete 100-question marathon (200 marks, 90 minutes) simulating JPSC Prelims Paper-II.",
                icon = Icons.Filled.School,
                accent = AccentIndigo,
                bestScoreText = bestScoreFor(QuizMode.MOCK_100),
                onStart = { onStartMode(QuizMode.MOCK_100) }
            )
        }

        // User-Initiated Rewarded Ad Bonus Strategy Block (Uniform AppBlockSurface & AppPrimaryButton)
        item {
            AppBlockSurface(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f),
                modifier = Modifier.testTag("rewarded_bonus_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (uiState.progress.unlockedRevisionBonus) Icons.Filled.Verified else Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.progress.unlockedRevisionBonus) {
                            "Unlocked: JPSC & JSSC Topper Exam Blueprint"
                        } else {
                            "Optional Bonus: Topper Revision Blueprint"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (uiState.progress.unlockedRevisionBonus) {
                    Text(
                        text = "• JPSC Paper-II High-Yield Split: CNT & SPT Acts (12 Qs), Jharkhand History & Revolts (15 Qs), Tribal Governance (8 Qs), Geography & Minerals (15 Qs), Culture & Literature (16 Qs).\n" +
                            "• Exam Strategy: Attempt assured static facts first; skip blind guesses when -0.5 negative marking is active; revise bookmarked mistakes daily.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                } else {
                    Text(
                        text = "Watch a short optional Rewarded Ad to unlock our JPSC Paper-II weightage & negative-marking blueprint (never shown during active exams).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                        textAlign = TextAlign.Justify
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AppPrimaryButton(
                        text = "Watch Ad to Unlock Blueprint",
                        onClick = onWatchRewardedForBonus,
                        leadingIcon = Icons.Filled.PlayCircle,
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("watch_rewarded_ad_btn")
                    )
                }
            }
        }
    }
}

@Composable
private fun MockTestModeCard(
    mode: QuizMode,
    badge: String,
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    bestScoreText: String?,
    onStart: () -> Unit
) {
    AppBlockSurface(
        accentColor = accent,
        fillIntensity = 0.12f,
        modifier = Modifier.testTag("mock_card_${mode.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.14f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = "${mode.questionCount} Qs • ${mode.durationMinutes} min",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(
                icon = icon,
                contentDescription = title,
                accentColor = accent
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = bestScoreText ?: "Not attempted yet",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (bestScoreText != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Justify
        )
        Spacer(modifier = Modifier.height(14.dp))

        AppPrimaryButton(
            text = "Start ${mode.questionCount}-Question Test",
            onClick = onStart,
            leadingIcon = Icons.Filled.PlayArrow,
            containerColor = accent,
            contentColor = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("start_mock_${mode.id}")
        )
    }
}

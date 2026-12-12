package com.example.features.mock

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.AdaptiveBannerAdSlot
import com.example.localization.StringsProvider
import com.example.models.QuizMode
import com.example.providers.MainUiState
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppIconBadge
import com.example.widgets.AppPrimaryButton
import com.example.widgets.AppSecondaryButton

@Composable
fun MockTestScreen(
    uiState: MainUiState,
    onToggleNegativeMarking: (Boolean) -> Unit,
    onStartMode: (QuizMode) -> Unit,
    onWatchRewardedForBonus: () -> Unit,
    onWatchRewardedInterstitialForSprint: () -> Unit = {},
    contentPadding: PaddingValues
) {
    val lang = uiState.preferences.language
    val strings = StringsProvider.forLanguage(lang)
    var showRewardedIntroDialog by remember { mutableStateOf(false) }
    var showRewardedInterstitialIntroDialog by remember { mutableStateOf(false) }

    fun bestScoreFor(mode: QuizMode): String? {
        val best = uiState.progress.quizHistory
            .filter { it.modeId == mode.id }
            .maxByOrNull { it.accuracyPercent } ?: return null
        return "Best: ${best.accuracyPercent}% (${best.marksObtained}/${best.maxMarks})"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("mock_test_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp,
            start = 16.dp,
            end = 16.dp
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
                        "Exam-grade offline tests with random question sets, countdown timer & detailed review"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Negative Marking Configuration Block
        item {
            AppBlockSurface(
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
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "+2 marks for correct • -0.5 penalty when enabled",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.preferences.negativeMarkingEnabled,
                        onCheckedChange = onToggleNegativeMarking,
                        modifier = Modifier.testTag("mock_negative_marking_switch")
                    )
                }
            }
        }

        // 4 Official Timed Test Modes (Identical Blocks & Buttons)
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
                accent = Color(0xFF1B4F72),
                bestScoreText = bestScoreFor(QuizMode.MOCK_100),
                onStart = { onStartMode(QuizMode.MOCK_100) }
            )
        }

        // User-Initiated Rewarded Ad Bonus Strategy Block (Identical Block & Button)
        item {
            AppBlockSurface(
                modifier = Modifier.testTag("rewarded_bonus_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconBadge(
                        icon = if (uiState.progress.unlockedRevisionBonus) Icons.Filled.Verified else Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        accentColor = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (uiState.progress.unlockedRevisionBonus) {
                            "Unlocked: JPSC & JSSC Topper Exam Blueprint"
                        } else {
                            "Optional Bonus: Topper Revision Blueprint"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (uiState.progress.unlockedRevisionBonus) {
                    Text(
                        text = "• JPSC Paper-II High-Yield Split: CNT & SPT Acts (12 Qs), Jharkhand History & Revolts (15 Qs), Tribal Governance (8 Qs), Geography & Minerals (15 Qs), Culture & Literature (16 Qs).\n" +
                            "• Exam Strategy: Attempt assured static facts first; skip blind guesses when -0.5 negative marking is active; revise bookmarked mistakes daily.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Watch a short optional Rewarded Ad to unlock our JPSC Paper-II weightage & negative-marking blueprint.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    AppPrimaryButton(
                        text = "Watch Ad to Unlock Blueprint",
                        onClick = { showRewardedIntroDialog = true },
                        leadingIcon = Icons.Filled.PlayCircle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("watch_rewarded_ad_btn")
                    )
                }
            }
        }

        // Optional Rewarded Interstitial Bonus Revision Sprint (explicitly disclosed & skippable)
        item {
            AppBlockSurface(
                modifier = Modifier.testTag("rewarded_interstitial_sprint_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconBadge(
                        icon = Icons.Filled.Bolt,
                        contentDescription = null,
                        accentColor = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Optional Bonus: 10-Q Revision Sprint",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Opt in to a short Rewarded Interstitial ad to launch an extra randomized 10-question Jharkhand GK revision sprint. Completely optional — you can skip anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                AppSecondaryButton(
                    text = "Unlock Bonus Sprint (Optional Ad)",
                    onClick = { showRewardedInterstitialIntroDialog = true },
                    leadingIcon = Icons.Filled.PlayCircle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("watch_rewarded_interstitial_btn")
                )
            }
        }

        item {
            AdaptiveBannerAdSlot(
                canShowAds = uiState.adStatus.canRequestAds,
                adLabel = strings.adLabel
            )
        }
    }

    if (showRewardedIntroDialog) {
        AlertDialog(
            onDismissRequest = { showRewardedIntroDialog = false },
            title = { Text("Watch Optional Rewarded Ad?") },
            text = {
                Text(
                    "Watch one short Rewarded Ad to unlock the JPSC & JSSC Topper Revision Blueprint. " +
                        "The reward is granted only after completing the ad. You can cancel anytime without affecting your free mock tests."
                )
            },
            confirmButton = {
                AppPrimaryButton(
                    text = "Watch Ad",
                    onClick = {
                        showRewardedIntroDialog = false
                        onWatchRewardedForBonus()
                    },
                    modifier = Modifier.testTag("confirm_rewarded_ad_btn")
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showRewardedIntroDialog = false },
                    modifier = Modifier.testTag("skip_rewarded_ad_btn")
                ) {
                    Text("Not Now")
                }
            }
        )
    }

    if (showRewardedInterstitialIntroDialog) {
        AlertDialog(
            onDismissRequest = { showRewardedInterstitialIntroDialog = false },
            title = { Text("Rewarded Interstitial — Bonus Sprint") },
            text = {
                Text(
                    "An optional Rewarded Interstitial ad will play next. Completing it unlocks and starts a bonus 10-question High-Yield Revision Sprint. " +
                        "Tap Skip if you prefer not to watch."
                )
            },
            confirmButton = {
                AppPrimaryButton(
                    text = "Continue to Ad",
                    onClick = {
                        showRewardedInterstitialIntroDialog = false
                        onWatchRewardedInterstitialForSprint()
                    },
                    modifier = Modifier.testTag("confirm_rewarded_interstitial_btn")
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showRewardedInterstitialIntroDialog = false },
                    modifier = Modifier.testTag("skip_rewarded_interstitial_btn")
                ) {
                    Text("Skip")
                }
            }
        )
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

        Row(verticalAlignment = Alignment.CenterVertically) {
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
                if (bestScoreText != null) {
                    Text(
                        text = bestScoreText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(14.dp))

        AppPrimaryButton(
            text = "Start ${mode.questionCount}-Question Test",
            onClick = onStart,
            leadingIcon = Icons.Filled.PlayArrow,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("start_mock_${mode.id}")
        )
    }
}

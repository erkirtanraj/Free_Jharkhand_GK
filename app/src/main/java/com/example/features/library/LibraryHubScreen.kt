package com.example.features.library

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.StringsProvider
import com.example.providers.MainUiState
import com.example.ui.theme.AccentIndigo
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppFeatureBannerBlock
import com.example.widgets.AppIconBadge

@Composable
fun LibraryHubScreen(
    uiState: MainUiState,
    onOpenDistrictMap: () -> Unit = {},
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    contentPadding: PaddingValues
) {
    val strings = StringsProvider.forLanguage(uiState.preferences.language)

    val layoutDirection = LocalLayoutDirection.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("library_hub_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp,
            start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
            end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
    ) {
        item {
            Text(
                text = strings.navMore,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Your local bookmarks, quiz history, streak progress & preferences",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Personal Progress Overview Block
        item {
            AppBlockSurface(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconBadge(
                        icon = Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        size = AppDesignTokens.IconBadgeSmallSize,
                        iconSize = 18.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${uiState.progress.currentStreakDays} ${strings.daysUnit} ${strings.streakLabel} • Best: ${uiState.progress.longestStreakDays}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
                ) {
                    ProgressPill("${uiState.progress.correctQuestionIds.size}", "Mastered", Modifier.weight(1f))
                    ProgressPill("${uiState.progress.wrongQuestionIds.size}", "To Revise", Modifier.weight(1f))
                    ProgressPill("${uiState.overallAccuracyPercent}%", strings.accuracyLabel, Modifier.weight(1f))
                }
            }
        }

        item {
            LibraryMenuRow(
                icon = Icons.Filled.Map,
                title = StringsProvider.pickInline(
                    uiState.preferences.language,
                    "झारखंड जिला मानचित्र",
                    "Interactive District Map"
                ),
                subtitle = StringsProvider.pickInline(
                    uiState.preferences.language,
                    "24 जिले • 5 प्रमंडल • भूगोल एवं इतिहास नोट्स",
                    "Explore all 24 districts with Geography & History GK notes"
                ),
                accent = MaterialTheme.colorScheme.primary,
                onClick = onOpenDistrictMap,
                tag = "library_district_map_row"
            )
        }

        item {
            LibraryMenuRow(
                icon = Icons.Filled.Bookmark,
                title = strings.bookmarksTitle,
                subtitle = "${uiState.progress.bookmarkedQuestionIds.size} saved questions for rapid revision",
                accent = MaterialTheme.colorScheme.secondary,
                onClick = onOpenBookmarks,
                tag = "library_bookmarks_row"
            )
        }

        item {
            LibraryMenuRow(
                icon = Icons.Filled.History,
                title = strings.historyTitle,
                subtitle = "${uiState.progress.quizHistory.size} completed quizzes & mock tests",
                accent = MaterialTheme.colorScheme.primary,
                onClick = onOpenHistory,
                tag = "library_history_row"
            )
        }

        item {
            LibraryMenuRow(
                icon = Icons.Filled.Settings,
                title = strings.settingsTitle,
                subtitle = "Language, Light/Dark theme, negative marking & sync",
                accent = MaterialTheme.colorScheme.tertiary,
                onClick = onOpenSettings,
                tag = "library_settings_row"
            )
        }

        item {
            LibraryMenuRow(
                icon = Icons.Filled.Info,
                title = strings.aboutTitle,
                subtitle = "Offline Jharkhand GK architecture, exam syllabus & roadmap",
                accent = AccentIndigo,
                onClick = onOpenAbout,
                tag = "library_about_row"
            )
        }
    }
}

@Composable
private fun ProgressPill(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LibraryMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    AppFeatureBannerBlock(
        title = title,
        subtitle = subtitle,
        icon = icon,
        accentColor = accent,
        trailingIcon = Icons.Filled.ChevronRight,
        onClick = onClick,
        modifier = Modifier.testTag(tag)
    )
}

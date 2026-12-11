package com.example.features.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.providers.MainUiState
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppIconBadge

@Composable
fun LibraryHubScreen(
    uiState: MainUiState,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    contentPadding: PaddingValues
) {
    val strings = StringsProvider.forLanguage(uiState.preferences.language)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("library_hub_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp,
            start = 16.dp,
            end = 16.dp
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
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ProgressPill("${uiState.progress.correctQuestionIds.size}", "Mastered")
                    ProgressPill("${uiState.progress.wrongQuestionIds.size}", "To Revise")
                    ProgressPill("${uiState.overallAccuracyPercent}%", strings.accuracyLabel)
                }
            }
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
                subtitle = "Language, Light/Dark theme, negative marking & ad consent",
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
                accent = Color(0xFF1B4F72),
                onClick = onOpenAbout,
                tag = "library_about_row"
            )
        }

        item {
            AdaptiveBannerAdSlot(adLabel = strings.adLabel)
        }
    }
}

@Composable
private fun ProgressPill(value: String, label: String) {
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

@Composable
private fun LibraryMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    AppBlockSurface(
        onClick = onClick,
        modifier = Modifier.testTag(tag)
    ) {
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
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

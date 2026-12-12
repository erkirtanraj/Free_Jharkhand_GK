package com.example.features.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.AdaptiveBannerAdSlot
import com.example.ads.NativeAdCardSlot
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.ExamTypeCatalog
import com.example.models.QuestionSection
import com.example.models.QuizMode
import com.example.models.SubjectId
import com.example.providers.MainUiState
import com.example.widgets.LanguageSelectorPill
import com.example.widgets.MetricChipTile
import com.example.widgets.SectionHeaderRow
import com.example.widgets.subjectIconFor

@Composable
fun HomeDashboardScreen(
    uiState: MainUiState,
    onLanguageChange: (AppLanguage) -> Unit,
    onStartQuiz: (QuizMode, SubjectId?) -> Unit,
    onOpenPractice: (SubjectId?) -> Unit,
    onOpenJharkhandGk: () -> Unit,
    onOpenHistoryPyq: () -> Unit,
    onOpenDailyQuestions: () -> Unit,
    onOpenExamWise: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenSubjects: () -> Unit,
    onOpenMockHub: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    contentPadding: PaddingValues
) {
    val lang = uiState.preferences.language
    val strings = StringsProvider.forLanguage(lang)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_dashboard_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 18.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Brand Bar + Language Switch
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.appSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LanguageSelectorPill(current = lang, onSelect = onLanguageChange)
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = strings.settingsTitle,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Hero Jharkhand Banner + Daily Quiz CTA
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_quiz_hero_card"),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 4.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_jharkhand_1795108349333),
                        contentDescription = "Jharkhand Chota Nagpur Plateau landscape",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(215.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(215.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF0A2A17).copy(alpha = 0.55f),
                                        Color(0xFF092414).copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFFF6C65B).copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = if (uiState.isDailyQuizDoneToday) {
                                        "✓ Completed Today"
                                    } else {
                                        strings.offlineReadyBadge
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFE599),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Text(
                                text = "${uiState.allQuestions.size} MCQs",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFD6F2E0),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        Text(
                            text = strings.dailyQuizTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.dailyQuizDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE3EFE7)
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { onStartQuiz(QuizMode.DAILY_10, null) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFD95B34),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("start_daily_quiz_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.startNow,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Streak, Accuracy & Solved Metrics Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricChipTile(
                    icon = Icons.Filled.LocalFireDepartment,
                    value = "${uiState.progress.currentStreakDays}",
                    label = strings.streakLabel,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                MetricChipTile(
                    icon = Icons.Filled.TrackChanges,
                    value = "${uiState.overallAccuracyPercent}%",
                    label = strings.accuracyLabel,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricChipTile(
                    icon = Icons.Filled.CheckCircle,
                    value = "${uiState.totalSolved}",
                    label = strings.solvedLabel,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Excel Question Bank Sync Status Pill + 4 Core Excel Sections
        item {
            val gkCount = uiState.sectionCounts[QuestionSection.JHARKHAND_GK] ?: 0
            val historyPyqCount = uiState.sectionCounts[QuestionSection.HISTORY_PYQ] ?: 0
            val dailyCount = uiState.sectionCounts[QuestionSection.DAILY_QUESTION] ?: 0
            val examTypeCount = uiState.sectionCounts[QuestionSection.EXAM_TYPE] ?: 0

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_sync_status_card"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = "Question bank status",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Excel Bank v${uiState.syncState.localVersion} • ${uiState.allQuestions.size} Active Qs",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = uiState.syncState.statusMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onSyncNow,
                        enabled = !uiState.syncState.isSyncing,
                        modifier = Modifier.testTag("home_sync_now_btn")
                    ) {
                        if (uiState.syncState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Sync,
                                contentDescription = "Sync question bank",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            SectionHeaderRow(
                title = StringsProvider.pickInline(lang, "एक्सेल प्रश्न बैंक अनुभाग", "Question Bank Sections")
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardSubjectTile(
                        title = StringsProvider.pickInline(lang, "झारखंड सामान्य ज्ञान", "Jharkhand GK"),
                        subtitle = "$gkCount Active Qs",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        accent = Color(0xFF145A32),
                        onClick = onOpenJharkhandGk,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_card_jharkhand_gk")
                    )
                    DashboardSubjectTile(
                        title = StringsProvider.pickInline(lang, "इतिहास PYQ", "History PYQ"),
                        subtitle = "$historyPyqCount PYQs",
                        icon = Icons.Filled.HistoryEdu,
                        accent = Color(0xFFC84B28),
                        onClick = onOpenHistoryPyq,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_card_history_pyq")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardSubjectTile(
                        title = StringsProvider.pickInline(lang, "दैनिक प्रश्न", "Daily Question"),
                        subtitle = "$dailyCount Dated Qs",
                        icon = Icons.Filled.CalendarMonth,
                        accent = Color(0xFF1B4F72),
                        onClick = onOpenDailyQuestions,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_card_daily_question")
                    )
                    DashboardSubjectTile(
                        title = StringsProvider.pickInline(lang, "परीक्षा-वार प्रश्न", "Exam Wise Questions"),
                        subtitle = "${ExamTypeCatalog.supportedExamTypes.size} Exams • $examTypeCount Qs",
                        icon = Icons.Filled.School,
                        accent = Color(0xFF7D3C98),
                        onClick = onOpenExamWise,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_card_exam_wise")
                    )
                }
            }
        }

        // Primary Exam Preparation Shortcuts (Practice, Mock Tests, Bookmarks, History)
        item {
            SectionHeaderRow(title = strings.quickActions)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionCard(
                    title = strings.practiceTitle,
                    subtitle = strings.practiceDesc,
                    icon = Icons.Filled.Quiz,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = { onOpenPractice(null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_practice_card")
                )
                QuickActionCard(
                    title = strings.mockTestsTitle,
                    subtitle = strings.mockTestsDesc,
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onOpenMockHub,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_mock_card")
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompactShortcutChip(
                    title = "${strings.bookmarksTitle} (${uiState.progress.bookmarkedQuestionIds.size})",
                    icon = Icons.Filled.Bookmark,
                    onClick = onOpenBookmarks,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_bookmarks_chip")
                )
                CompactShortcutChip(
                    title = "${strings.historyTitle} (${uiState.progress.quizHistory.size})",
                    icon = Icons.Filled.History,
                    onClick = onOpenHistory,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_history_chip")
                )
            }
        }

        // All 9 Jharkhand GK Study Categories (8 Subjects + Important Notes)
        item {
            SectionHeaderRow(
                title = strings.subjectsHeader,
                actionLabel = strings.viewAll,
                onActionClick = onOpenSubjects
            )
            Spacer(modifier = Modifier.height(8.dp))

            val subjectItems = uiState.subjects
            val rows = subjectItems.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { subject ->
                            DashboardSubjectTile(
                                title = when (lang) {
                                    AppLanguage.HINDI -> subject.titleHi
                                    AppLanguage.ENGLISH -> subject.titleEn
                                    AppLanguage.BILINGUAL -> subject.titleHi
                                },
                                subtitle = when (lang) {
                                    AppLanguage.HINDI -> "${subject.totalQuestions} प्रश्न"
                                    AppLanguage.ENGLISH -> "${subject.totalQuestions} Qs"
                                    AppLanguage.BILINGUAL -> "${subject.titleEn} • ${subject.totalQuestions} Qs"
                                },
                                icon = subjectIconFor(subject.id),
                                accent = Color(subject.accentHex),
                                onClick = { onOpenPractice(subject.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("subject_tile_${subject.id.key}")
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Important Notes & Offline PDFs Card (9th Dashboard Module)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenNotes() }
                        .testTag("home_important_notes_card"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.tertiary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = strings.importantNotesTitle,
                                tint = MaterialTheme.colorScheme.onTertiary
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.importantNotesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "${uiState.studyNotes.size} Topic Guides • Built-in Offline PDF Viewer",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        // Clearly separated Sponsored Native Ad placement (hidden automatically if offline)
        item {
            NativeAdCardSlot(
                nativeAd = uiState.adStatus.nativeAd,
                adLabel = strings.adLabel
            )
        }

        // Adaptive Banner Ad placement below content fold (never during tests)
        item {
            AdaptiveBannerAdSlot(
                canShowAds = uiState.adStatus.canRequestAds,
                adLabel = strings.adLabel
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = containerColor
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(contentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.82f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactShortcutChip(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardSubjectTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

package com.example.features.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.AdMobManager
import com.example.ads.NativeAdCardSlot
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.ExamTypeCatalog
import com.example.models.QuestionSection
import com.example.models.QuizMode
import com.example.models.SubjectId
import com.example.providers.MainUiState
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentRoyalPlum
import com.example.widgets.AppCompactBlockTile
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppFeatureBannerBlock
import com.example.widgets.AppGridBlockTile
import com.example.widgets.AppIconBadge
import com.example.widgets.AppPrimaryButton
import com.example.widgets.LanguageSelectorPill
import com.example.widgets.MetricChipTile
import com.example.widgets.SectionHeaderRow
import com.example.widgets.blockBorderColor
import com.example.widgets.blockFillColor
import com.example.widgets.subjectIconFor

@Composable
fun HomeDashboardScreen(
    uiState: MainUiState,
    adMobManager: AdMobManager? = null,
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
    onOpenDistrictMap: () -> Unit = {},
    contentPadding: PaddingValues
) {
    val lang = uiState.preferences.language
    val strings = StringsProvider.forLanguage(lang)
    val adStatusState = adMobManager?.status?.collectAsStateWithLifecycle()
    val adStatus = adStatusState?.value
    val spacing = AppDesignTokens.BlockSpacing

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
        verticalArrangement = Arrangement.spacedBy(spacing)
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
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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

        // Hero Jharkhand Banner + Daily Quiz CTA (Uniform 18dp BlockShape + full-width justified CTA)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .testTag("daily_quiz_hero_card"),
                shape = AppDesignTokens.BlockShape,
                border = BorderStroke(
                    AppDesignTokens.BlockBorderWidth,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                ),
                shadowElevation = 3.dp
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_jharkhand_1795108349333),
                        contentDescription = "Jharkhand Chota Nagpur Plateau landscape",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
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
                            .fillMaxSize()
                            .padding(16.dp),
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

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = strings.dailyQuizTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.dailyQuizDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE3EFE7),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        AppPrimaryButton(
                            text = strings.startNow,
                            onClick = { onStartQuiz(QuizMode.DAILY_10, null) },
                            leadingIcon = Icons.Filled.PlayArrow,
                            containerColor = Color(0xFFD95B34),
                            contentColor = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("start_daily_quiz_button")
                        )
                    }
                }
            }
        }

        // Streak, Accuracy & Solved Metrics Strip (3 Strictly Equal-Width & Identical-Height Blocks)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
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

        // Excel Question Bank Sync Status Block (Identical 74dp height & semantic Indigo-Teal sync fill)
        item {
            val syncAccent = AccentIndigo
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppDesignTokens.MetricTileHeight)
                    .testTag("home_sync_status_card"),
                shape = AppDesignTokens.BlockShape,
                color = blockFillColor(syncAccent, intensity = 0.13f),
                tonalElevation = 1.dp,
                border = BorderStroke(
                    AppDesignTokens.BlockBorderWidth,
                    blockBorderColor(syncAccent, alpha = 0.36f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconBadge(
                            icon = Icons.Filled.CloudDone,
                            contentDescription = "Question bank status",
                            accentColor = syncAccent
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Excel Bank v${uiState.syncState.localVersion} • ${uiState.allQuestions.size} Active Qs",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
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
        }

        // 4 Core Excel Question Bank Sections (Strictly Identical 2x2 Grid Blocks — 132dp height, weight(1f))
        item {
            val gkCount = uiState.sectionCounts[QuestionSection.JHARKHAND_GK] ?: 0
            val historyPyqCount = uiState.sectionCounts[QuestionSection.HISTORY_PYQ] ?: 0
            val dailyCount = uiState.sectionCounts[QuestionSection.DAILY_QUESTION] ?: 0
            val examTypeCount = uiState.sectionCounts[QuestionSection.EXAM_TYPE] ?: 0

            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                SectionHeaderRow(
                    title = StringsProvider.pickInline(lang, "एक्सेल प्रश्न बैंक अनुभाग", "Question Bank Sections")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    AppGridBlockTile(
                        title = StringsProvider.pickInline(lang, "झारखंड सामान्य ज्ञान", "Jharkhand GK"),
                        subtitle = "$gkCount Active Qs",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = onOpenJharkhandGk,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_card_jharkhand_gk")
                    )
                    AppGridBlockTile(
                        title = StringsProvider.pickInline(lang, "इतिहास PYQ", "History PYQ"),
                        subtitle = "$historyPyqCount PYQs",
                        icon = Icons.Filled.HistoryEdu,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenHistoryPyq,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_card_history_pyq")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    AppGridBlockTile(
                        title = StringsProvider.pickInline(lang, "दैनिक प्रश्न", "Daily Question"),
                        subtitle = "$dailyCount Dated Qs",
                        icon = Icons.Filled.CalendarMonth,
                        accentColor = AccentIndigo,
                        onClick = onOpenDailyQuestions,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_card_daily_question")
                    )
                    AppGridBlockTile(
                        title = StringsProvider.pickInline(lang, "परीक्षा-वार प्रश्न", "Exam Wise Questions"),
                        subtitle = "${ExamTypeCatalog.supportedExamTypes.size} Exams • $examTypeCount Qs",
                        icon = Icons.Filled.School,
                        accentColor = AccentRoyalPlum,
                        onClick = onOpenExamWise,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_card_exam_wise")
                    )
                }
            }
        }

        // Primary Exam Preparation Shortcuts (Identical 132dp Grid Tiles + Identical 60dp Compact Tiles + Identical 84dp Feature Banner)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                SectionHeaderRow(title = strings.quickActions)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    AppGridBlockTile(
                        title = strings.practiceTitle,
                        subtitle = strings.practiceDesc,
                        icon = Icons.Filled.Quiz,
                        accentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        titleColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        subtitleColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        subtitleMaxLines = 2,
                        onClick = { onOpenPractice(null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_practice_card")
                    )
                    AppGridBlockTile(
                        title = strings.mockTestsTitle,
                        subtitle = strings.mockTestsDesc,
                        icon = Icons.AutoMirrored.Filled.Assignment,
                        accentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                        titleColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        subtitleColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                        subtitleMaxLines = 2,
                        onClick = onOpenMockHub,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_mock_card")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    AppCompactBlockTile(
                        title = "${strings.bookmarksTitle} (${uiState.progress.bookmarkedQuestionIds.size})",
                        icon = Icons.Filled.Bookmark,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenBookmarks,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_bookmarks_chip")
                    )
                    AppCompactBlockTile(
                        title = "${strings.historyTitle} (${uiState.progress.quizHistory.size})",
                        icon = Icons.Filled.History,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = onOpenHistory,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_history_chip")
                    )
                }

                // Featured Interactive 24-District Map of Jharkhand Banner (Identical 84dp Feature Block)
                AppFeatureBannerBlock(
                    title = StringsProvider.pickInline(
                        lang,
                        "झारखंड का संवादात्मक जिला मानचित्र",
                        "Interactive Jharkhand District Map"
                    ),
                    subtitle = StringsProvider.pickInline(
                        lang,
                        "24 जिलों पर टैप करें • भूगोल व इतिहास GK नोट्स",
                        "Tap any of 24 districts for Geography & History GK notes"
                    ),
                    icon = Icons.Filled.Map,
                    accentColor = MaterialTheme.colorScheme.primary,
                    filledBadge = true,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                    titleColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    subtitleColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    trailingIcon = Icons.Filled.ChevronRight,
                    trailingTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onOpenDistrictMap,
                    modifier = Modifier.testTag("home_district_map_card")
                )
            }
        }

        // All 9 Jharkhand GK Study Categories (8 Identical 132dp Subject Tiles + Identical 84dp Notes Banner)
        item {
            val subjectItems = uiState.subjects
            val rows = subjectItems.chunked(2)

            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                SectionHeaderRow(
                    title = strings.subjectsHeader,
                    actionLabel = strings.viewAll,
                    onActionClick = onOpenSubjects
                )

                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing)
                    ) {
                        pair.forEach { subject ->
                            AppGridBlockTile(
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
                                accentColor = Color(subject.accentHex),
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

                // Important Notes & Offline PDFs Card (Identical 84dp Feature Block)
                AppFeatureBannerBlock(
                    title = strings.importantNotesTitle,
                    subtitle = "${uiState.studyNotes.size} Topic Guides • Built-in Offline PDF Viewer",
                    icon = Icons.Filled.Description,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    filledBadge = true,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f),
                    titleColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    subtitleColor = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                    trailingIcon = Icons.Filled.ChevronRight,
                    trailingTint = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = onOpenNotes,
                    modifier = Modifier.testTag("home_important_notes_card")
                )
            }
        }

        // Clearly separated Sponsored Native Ad placement (hidden automatically if offline)
        item {
            val adLabel = StringsProvider.pickInline(lang, "विज्ञापन", "Ad")
            NativeAdCardSlot(
                nativeAd = adStatus?.nativeAd,
                adLabel = adLabel
            )
        }
    }
}

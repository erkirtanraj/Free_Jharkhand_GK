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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppGridBlockTile
import com.example.widgets.AppIconBadge
import com.example.widgets.AppPrimaryButton
import com.example.widgets.LanguageSelectorPill
import com.example.widgets.MetricChipTile
import com.example.widgets.SectionHeaderRow
import com.example.widgets.subjectIconFor

import com.example.core.DateUtils
import com.example.models.QuizAttempt

@Composable
fun HomeDashboardScreen(
    uiState: MainUiState,
    onLanguageChange: (AppLanguage) -> Unit,
    onStartQuiz: (QuizMode, SubjectId?) -> Unit,
    onOpenPractice: (SubjectId?) -> Unit,
    onSearchQuestions: (String) -> Unit,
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
    onOpenAttemptReview: (QuizAttempt) -> Unit,
    onOpenSettings: () -> Unit,
    contentPadding: PaddingValues
) {
    val lang = uiState.preferences.language
    val strings = StringsProvider.forLanguage(lang)
    var searchDraft by remember { mutableStateOf("") }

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
        verticalArrangement = Arrangement.spacedBy(14.dp)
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

        // Bilingual Search Questions Bar
        item {
            OutlinedTextField(
                value = searchDraft,
                onValueChange = { searchDraft = it },
                placeholder = {
                    Text(
                        text = StringsProvider.pickInline(
                            lang,
                            "प्रश्न खोजें (हिन्दी / English)...",
                            "Search ${uiState.allQuestions.size} Jharkhand GK questions..."
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search questions",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchDraft.isNotBlank()) {
                        IconButton(
                            onClick = {
                                onSearchQuestions(searchDraft.trim())
                                searchDraft = ""
                            },
                            modifier = Modifier.testTag("home_search_submit_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = "Go to search results",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = AppDesignTokens.BlockShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        onSearchQuestions(searchDraft.trim())
                        searchDraft = ""
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )
        }

        // Hero Jharkhand Banner + Daily Quiz CTA
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_quiz_hero_card"),
                shape = AppDesignTokens.BlockShape,
                shadowElevation = 2.dp,
                border = BorderStroke(AppDesignTokens.BlockBorderWidth, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_jharkhand_1795108349333),
                        contentDescription = "Jharkhand Chota Nagpur Plateau landscape",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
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
                            .padding(AppDesignTokens.BlockPadding),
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

                        Spacer(modifier = Modifier.height(20.dp))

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
                        Spacer(modifier = Modifier.height(14.dp))

                        AppPrimaryButton(
                            text = strings.startNow,
                            onClick = { onStartQuiz(QuizMode.DAILY_10, null) },
                            leadingIcon = Icons.Filled.PlayArrow,
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("start_daily_quiz_button")
                        )
                    }
                }
            }
        }

        // Streak, Accuracy & Solved Metrics Strip (3 Identical Blocks)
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

        // Study Progress, Continue Learning & Recent Activity (strictly from real user data)
        item {
            val totalQuestions = uiState.allQuestions.size.coerceAtLeast(1)
            val solvedCount = uiState.totalSolved
            val masteredCount = uiState.progress.correctQuestionIds.size
            val progressRatio = (masteredCount.toFloat() / totalQuestions.toFloat()).coerceIn(0f, 1f)
            val recentAttempt = uiState.progress.quizHistory.firstOrNull()

            AppBlockSurface(modifier = Modifier.testTag("home_continue_learning_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = StringsProvider.pickInline(lang, "अध्ययन प्रगति", "Study Progress"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$masteredCount / ${uiState.allQuestions.size} mastered",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progressRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (recentAttempt != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAttemptReview(recentAttempt) }
                            .testTag("home_recent_activity_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Recent: ${if (lang == AppLanguage.HINDI) recentAttempt.titleHi else recentAttempt.titleEn}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${recentAttempt.correctCount}/${recentAttempt.totalQuestions} correct (${recentAttempt.accuracyPercent}%) • ${DateUtils.formatTimestamp(recentAttempt.timestampMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Review recent quiz",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPractice(null) }
                            .testTag("home_continue_practice_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (solvedCount > 0) {
                                    StringsProvider.pickInline(lang, "अभ्यास जारी रखें", "Continue Learning")
                                } else {
                                    StringsProvider.pickInline(lang, "अपना पहला अभ्यास शुरू करें", "Start Your First Practice")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$solvedCount questions attempted • ${uiState.allQuestions.size} available offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Continue learning",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Excel Question Bank Sync Status Block + 4 Core Excel Sections (Identical Grid Blocks)
        item {
            val gkCount = uiState.sectionCounts[QuestionSection.JHARKHAND_GK] ?: 0
            val historyPyqCount = uiState.sectionCounts[QuestionSection.HISTORY_PYQ] ?: 0
            val dailyCount = uiState.sectionCounts[QuestionSection.DAILY_QUESTION] ?: 0
            val examTypeCount = uiState.sectionCounts[QuestionSection.EXAM_TYPE] ?: 0

            AppBlockSurface(
                modifier = Modifier.testTag("home_sync_status_card"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            accentColor = MaterialTheme.colorScheme.primary,
                            size = AppDesignTokens.IconBadgeSmallSize,
                            iconSize = 18.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Excel Bank v${uiState.syncState.localVersion} • ${uiState.allQuestions.size} Active Qs",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                    AppGridBlockTile(
                        title = StringsProvider.pickInline(lang, "झारखंड सामान्य ज्ञान", "Jharkhand GK"),
                        subtitle = "$gkCount Active Qs",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        accentColor = Color(0xFF145A32),
                        onClick = onOpenJharkhandGk,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_card_jharkhand_gk")
                    )
                    AppGridBlockTile(
                        title = StringsProvider.pickInline(lang, "इतिहास PYQ", "History PYQ"),
                        subtitle = "$historyPyqCount PYQs",
                        icon = Icons.Filled.HistoryEdu,
                        accentColor = Color(0xFFC84B28),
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
                    AppGridBlockTile(
                        title = StringsProvider.pickInline(lang, "दैनिक प्रश्न", "Daily Question"),
                        subtitle = "$dailyCount Dated Qs",
                        icon = Icons.Filled.CalendarMonth,
                        accentColor = Color(0xFF1B4F72),
                        onClick = onOpenDailyQuestions,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_card_daily_question")
                    )
                    AppGridBlockTile(
                        title = StringsProvider.pickInline(lang, "परीक्षा-वार प्रश्न", "Exam Wise Questions"),
                        subtitle = "${ExamTypeCatalog.supportedExamTypes.size} Exams • $examTypeCount Qs",
                        icon = Icons.Filled.School,
                        accentColor = Color(0xFF7D3C98),
                        onClick = onOpenExamWise,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_card_exam_wise")
                    )
                }
            }
        }

        // Primary Exam Preparation Shortcuts (Identical Grid & Compact Blocks)
        item {
            SectionHeaderRow(title = strings.quickActions)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppGridBlockTile(
                    title = strings.practiceTitle,
                    subtitle = strings.practiceDesc,
                    icon = Icons.Filled.Quiz,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onOpenPractice(null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_practice_card")
                )
                AppGridBlockTile(
                    title = strings.mockTestsTitle,
                    subtitle = strings.mockTestsDesc,
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenMockHub,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_mock_card")
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactShortcutBlock(
                    title = "${strings.bookmarksTitle} (${uiState.progress.bookmarkedQuestionIds.size})",
                    icon = Icons.Filled.Bookmark,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenBookmarks,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_bookmarks_chip")
                )
                CompactShortcutBlock(
                    title = "${strings.historyTitle} (${uiState.progress.quizHistory.size})",
                    icon = Icons.Filled.History,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = onOpenHistory,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_history_chip")
                )
            }
        }

        // All 9 Jharkhand GK Study Categories (8 Identical Subject Blocks + Important Notes Block)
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

                // Important Notes & Offline PDFs Block (Matches Identical Block System)
                AppBlockSurface(
                    onClick = onOpenNotes,
                    modifier = Modifier.testTag("home_important_notes_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconBadge(
                            icon = Icons.Filled.Description,
                            contentDescription = strings.importantNotesTitle,
                            accentColor = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.importantNotesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${uiState.studyNotes.size} Topic Guides • Built-in Offline PDF Viewer",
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
        }

        // Single clearly separated ad placement below the content fold (never stack two ads back-to-back)
        item {
            if (uiState.adStatus.nativeAd != null) {
                NativeAdCardSlot(
                    nativeAd = uiState.adStatus.nativeAd,
                    adLabel = strings.adLabel
                )
            } else {
                AdaptiveBannerAdSlot(
                    canShowAds = uiState.adStatus.canRequestAds,
                    adLabel = strings.adLabel
                )
            }
        }
    }
}

@Composable
private fun CompactShortcutBlock(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(AppDesignTokens.CompactBlockHeight)
            .clickable(onClick = onClick),
        shape = AppDesignTokens.BlockShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        border = BorderStroke(AppDesignTokens.BlockBorderWidth, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(
                icon = icon,
                contentDescription = title,
                accentColor = accentColor,
                size = AppDesignTokens.IconBadgeSmallSize,
                iconSize = 18.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

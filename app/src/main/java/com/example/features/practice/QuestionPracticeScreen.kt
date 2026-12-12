package com.example.features.practice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.Difficulty
import com.example.models.QuestionSection
import com.example.models.SubjectId
import com.example.providers.MainUiState
import com.example.providers.PracticeSessionState
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenBgDark
import com.example.ui.theme.CorrectGreenBgLight
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedBgDark
import com.example.ui.theme.WrongRedBgLight
import com.example.widgets.DifficultyBadge
import com.example.widgets.EmptyStateView
import com.example.widgets.LanguageSelectorPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionPracticeScreen(
    uiState: MainUiState,
    practiceState: PracticeSessionState,
    onLanguageChange: (AppLanguage) -> Unit,
    onFilterChange: (SubjectId?, Difficulty?) -> Unit,
    onShuffleRandom: () -> Unit,
    onClearScope: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onNavigateIndex: (Int) -> Unit,
    onBack: () -> Unit
) {
    val lang = uiState.preferences.language
    val strings = StringsProvider.forLanguage(lang)
    val isDark = isSystemInDarkTheme()
    val currentQ = practiceState.currentQuestion
    val revealedChoice = currentQ?.let { practiceState.revealedAnswers[it.id] }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = strings.practiceTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (practiceState.questions.isNotEmpty()) {
                            Text(
                                text = "Question ${practiceState.currentIndex + 1} of ${practiceState.questions.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("practice_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onShuffleRandom,
                        modifier = Modifier.testTag("practice_shuffle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = "Shuffle questions",
                            tint = if (practiceState.isRandomOrder) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    LanguageSelectorPill(
                        current = lang,
                        onSelect = onLanguageChange,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            )
        },
        bottomBar = {
            if (practiceState.questions.isNotEmpty()) {
                Surface(
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onNavigateIndex(practiceState.currentIndex - 1) },
                            enabled = practiceState.currentIndex > 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("practice_prev_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.prevQuestion)
                        }
                        Button(
                            onClick = { onNavigateIndex(practiceState.currentIndex + 1) },
                            enabled = practiceState.currentIndex < practiceState.questions.lastIndex,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("practice_next_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(strings.nextQuestion)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("question_practice_screen")
        ) {
            // Active Excel Section / Exam Type / Date Scope Banner
            val hasScope = practiceState.selectedSection != null ||
                practiceState.selectedExamType != null ||
                practiceState.selectedDate != null
            if (hasScope) {
                val scopeLabel = buildList {
                    practiceState.selectedSection?.let { sec ->
                        add(
                            when (sec) {
                                QuestionSection.JHARKHAND_GK -> "Jharkhand GK"
                                QuestionSection.HISTORY_PYQ -> "History PYQ"
                                QuestionSection.DAILY_QUESTION -> "Daily Question"
                                QuestionSection.EXAM_TYPE -> "Exam Wise"
                            }
                        )
                    }
                    practiceState.selectedExamType?.let { add(it) }
                    practiceState.selectedDate?.let { add(it) }
                    if (practiceState.isRandomOrder) add("Random")
                }.joinToString(" • ")

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AssistChip(
                        onClick = onClearScope,
                        label = { Text("Scope: $scopeLabel") },
                        modifier = Modifier.testTag("practice_scope_chip")
                    )
                    TextButton(
                        onClick = onClearScope,
                        modifier = Modifier.testTag("practice_clear_scope_btn")
                    ) {
                        Text("Clear Scope")
                    }
                }
            }

            // Subject Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = practiceState.selectedSubject == null,
                    onClick = { onFilterChange(null, practiceState.selectedDifficulty) },
                    label = { Text(strings.filterAll) }
                )
                uiState.subjects.forEach { subj ->
                    FilterChip(
                        selected = practiceState.selectedSubject == subj.id,
                        onClick = { onFilterChange(subj.id, practiceState.selectedDifficulty) },
                        label = {
                            Text(if (lang == AppLanguage.HINDI) subj.titleHi else subj.titleEn.removePrefix("Jharkhand "))
                        }
                    )
                }
            }

            // Difficulty Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = practiceState.selectedDifficulty == null,
                    onClick = { onFilterChange(practiceState.selectedSubject, null) },
                    label = { Text("Any Level") }
                )
                Difficulty.entries.forEach { diff ->
                    FilterChip(
                        selected = practiceState.selectedDifficulty == diff,
                        onClick = { onFilterChange(practiceState.selectedSubject, diff) },
                        label = { Text(diff.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            if (currentQ == null) {
                EmptyStateView(
                    icon = Icons.Filled.Quiz,
                    title = "No Questions for Selected Filter",
                    description = "Try clearing the difficulty or subject filter to browse all Jharkhand GK practice questions.",
                    ctaLabel = "Show All Questions",
                    onCtaClick = { onFilterChange(null, null) }
                )
            } else {
                val isBookmarked = currentQ.id in uiState.progress.bookmarkedQuestionIds
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Metadata + Bookmark Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DifficultyBadge(difficulty = currentQ.difficultyLevel)
                            val contextMeta = listOfNotNull(
                                currentQ.examName?.takeIf { it.isNotBlank() },
                                currentQ.examYear?.takeIf { it.isNotBlank() },
                                currentQ.questionDate?.takeIf { it.isNotBlank() }
                            ).joinToString(" • ").ifBlank {
                                "${currentQ.topic} • ${currentQ.examType ?: currentQ.examCategory}"
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = contextMeta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onToggleBookmark(currentQ.id) },
                            modifier = Modifier.testTag("practice_bookmark_btn")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "Toggle bookmark",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Question Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            if (lang == AppLanguage.HINDI || lang == AppLanguage.BILINGUAL) {
                                Text(
                                    text = currentQ.questionHi,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (lang == AppLanguage.BILINGUAL) {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            if (lang == AppLanguage.ENGLISH || lang == AppLanguage.BILINGUAL) {
                                Text(
                                    text = currentQ.questionEn,
                                    style = if (lang == AppLanguage.BILINGUAL) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                                    fontWeight = if (lang == AppLanguage.ENGLISH) FontWeight.Bold else FontWeight.Medium,
                                    color = if (lang == AppLanguage.BILINGUAL) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // 4 Answer Options
                    val optionLabels = listOf("A", "B", "C", "D")
                    for (idx in 0 until 4) {
                        val isRevealed = revealedChoice != null
                        val isCorrectOption = idx == currentQ.correctIndex
                        val isSelectedWrong = isRevealed && revealedChoice == idx && !isCorrectOption

                        val bgColor = when {
                            isRevealed && isCorrectOption -> if (isDark) CorrectGreenBgDark else CorrectGreenBgLight
                            isSelectedWrong -> if (isDark) WrongRedBgDark else WrongRedBgLight
                            else -> MaterialTheme.colorScheme.surfaceContainerLowest
                        }
                        val borderColor = when {
                            isRevealed && isCorrectOption -> CorrectGreen
                            isSelectedWrong -> WrongRed
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isRevealed) { onSelectOption(idx) }
                                .testTag("practice_option_$idx"),
                            shape = RoundedCornerShape(16.dp),
                            color = bgColor,
                            border = BorderStroke(if (isRevealed && (isCorrectOption || isSelectedWrong)) 2.dp else 1.dp, borderColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isRevealed && isCorrectOption -> CorrectGreen
                                                isSelectedWrong -> WrongRed
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = optionLabels[idx],
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isRevealed && (isCorrectOption || isSelectedWrong)) {
                                            Color.White
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    if (lang == AppLanguage.HINDI || lang == AppLanguage.BILINGUAL) {
                                        Text(
                                            text = currentQ.optionsHi.getOrElse(idx) { "" },
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (lang == AppLanguage.ENGLISH || lang == AppLanguage.BILINGUAL) {
                                        Text(
                                            text = currentQ.optionsEn.getOrElse(idx) { "" },
                                            style = if (lang == AppLanguage.BILINGUAL) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge,
                                            color = if (lang == AppLanguage.BILINGUAL) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                if (isRevealed && isCorrectOption) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Correct", tint = CorrectGreen)
                                } else if (isSelectedWrong) {
                                    Icon(Icons.Filled.Close, contentDescription = "Incorrect", tint = WrongRed)
                                }
                            }
                        }
                    }

                    // Instant Bilingual Explanation
                    AnimatedVisibility(visible = revealedChoice != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("practice_explanation_card"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Lightbulb,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = strings.explanationLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                if (lang == AppLanguage.HINDI || lang == AppLanguage.BILINGUAL) {
                                    Text(
                                        text = currentQ.explanationHi,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                if (lang == AppLanguage.BILINGUAL) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                if (lang == AppLanguage.ENGLISH || lang == AppLanguage.BILINGUAL) {
                                    Text(
                                        text = currentQ.explanationEn,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

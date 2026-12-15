package com.example.features.notes

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.LocalPdfExporter
import com.example.core.PdfStudyGenerator
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.StudyNote
import com.example.models.SubjectId
import com.example.providers.MainUiState
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppPrimaryButton
import com.example.widgets.AppSecondaryButton
import com.example.widgets.EmptyStateView
import com.example.widgets.subjectAccentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StudyNotesScreen(
    uiState: MainUiState,
    onOpenNote: (String) -> Unit,
    onOpenNotePdf: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val lang = uiState.preferences.language
    val strings = StringsProvider.forLanguage(lang)
    var searchQuery by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf<SubjectId?>(null) }

    val filteredNotes = remember(uiState.studyNotes, searchQuery, selectedSubject) {
        uiState.studyNotes.filter { note ->
            val matchSubject = selectedSubject == null || SubjectId.fromKey(note.subject) == selectedSubject
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() ||
                note.titleEn.contains(q, ignoreCase = true) ||
                note.titleHi.contains(q, ignoreCase = true) ||
                note.summaryEn.contains(q, ignoreCase = true) ||
                note.summaryHi.contains(q, ignoreCase = true)
            matchSubject && matchQuery
        }
    }

    val layoutDirection = LocalLayoutDirection.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .testTag("study_notes_screen"),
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
                    text = strings.studyNotesTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Topic-wise bilingual notes, rapid revision facts & exportable offline PDF guides",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notes_search_input"),
                    placeholder = { Text(strings.searchNotesHint) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = AppDesignTokens.ButtonShape
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedSubject == null,
                    onClick = { selectedSubject = null },
                    label = { Text(strings.filterAll) }
                )
                listOf(
                    SubjectId.HISTORY to "History",
                    SubjectId.GEOGRAPHY to "Geography",
                    SubjectId.POLITY to "Polity & CNT/SPT",
                    SubjectId.ECONOMY to "Economy",
                    SubjectId.CULTURE to "Culture",
                    SubjectId.DISTRICTS to "Districts"
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = selectedSubject == id,
                        onClick = { selectedSubject = id },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filteredNotes.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.Description,
                    title = "No Study Notes Found",
                    description = "Try searching another Jharkhand topic or reset your filter.",
                    ctaLabel = "Reset Filter",
                    onCtaClick = {
                        searchQuery = ""
                        selectedSubject = null
                    }
                )
            }
        } else {
            items(filteredNotes, key = { it.id }) { note ->
                StudyNoteCard(
                    note = note,
                    language = lang,
                    pdfButtonLabel = strings.openPdfGuide,
                    onOpenDetail = { onOpenNote(note.id) },
                    onOpenPdf = { onOpenNotePdf(note.id) }
                )
            }
        }
    }
}

@Composable
private fun StudyNoteCard(
    note: StudyNote,
    language: AppLanguage,
    pdfButtonLabel: String,
    onOpenDetail: () -> Unit,
    onOpenPdf: () -> Unit
) {
    val noteAccent = subjectAccentColor(SubjectId.fromKey(note.subject))
    AppBlockSurface(
        accentColor = noteAccent,
        fillIntensity = 0.11f,
        onClick = onOpenDetail,
        modifier = Modifier.testTag("study_note_card_${note.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = noteAccent.copy(alpha = 0.18f)
            ) {
                Text(
                    text = note.examTag,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = noteAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${note.readMinutes} min read",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = when (language) {
                AppLanguage.HINDI -> note.titleHi
                AppLanguage.ENGLISH -> note.titleEn
                AppLanguage.BILINGUAL -> "${note.titleHi}\n${note.titleEn}"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (language == AppLanguage.HINDI) note.summaryHi else note.summaryEn,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppPrimaryButton(
                text = "Read Notes",
                onClick = onOpenDetail,
                leadingIcon = Icons.AutoMirrored.Filled.MenuBook,
                modifier = Modifier.weight(1f)
            )
            AppSecondaryButton(
                text = pdfButtonLabel,
                onClick = onOpenPdf,
                leadingIcon = Icons.Filled.PictureAsPdf,
                iconTint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_pdf_btn_${note.id}")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyNoteDetailScreen(
    note: StudyNote?,
    language: AppLanguage,
    onOpenPdf: (String) -> Unit,
    onPracticeSubject: (SubjectId) -> Unit,
    onBack: () -> Unit
) {
    val strings = StringsProvider.forLanguage(language)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var isExportingPdf by remember { mutableStateOf(false) }

    fun exportCurrentNotePdf() {
        val targetNote = note ?: return
        if (isExportingPdf) return
        scope.launch {
            isExportingPdf = true
            val result = withContext(Dispatchers.IO) {
                LocalPdfExporter.exportStudyNotePdf(context, targetNote, language)
            }
            isExportingPdf = false
            if (result.success) {
                val message = StringsProvider.pickInline(
                    language,
                    "वॉटरमार्क सहित PDF सेव हुआ: ${result.displayLocation}",
                    "Watermarked PDF saved: ${result.displayLocation}"
                )
                val action = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = StringsProvider.pickInline(language, "शेयर", "Share"),
                    duration = SnackbarDuration.Long
                )
                if (action == SnackbarResult.ActionPerformed) {
                    val shareFile = result.localFile ?: withContext(Dispatchers.IO) {
                        PdfStudyGenerator.ensureNotePdf(context, targetNote, language)
                    }
                    runCatching {
                        context.startActivity(
                            LocalPdfExporter.createSharePdfIntent(context, shareFile, targetNote.titleEn)
                        )
                    }
                }
            } else {
                snackbarHostState.showSnackbar(
                    result.errorMessage ?: "Unable to export note PDF."
                )
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = note?.let { if (language == AppLanguage.HINDI) it.titleHi else it.titleEn } ?: "Study Note",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (note != null) {
                        IconButton(
                            onClick = { exportCurrentNotePdf() },
                            enabled = !isExportingPdf,
                            modifier = Modifier.testTag("detail_top_export_pdf_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = "Export PDF locally",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onOpenPdf(note.id) }) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = strings.openPdfGuide,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (note == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Study note not found.")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag("study_note_detail_screen"),
            verticalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
        ) {
            val detailAccent = subjectAccentColor(SubjectId.fromKey(note.subject))
            AppBlockSurface(
                accentColor = detailAccent,
                fillIntensity = 0.16f
            ) {
                Text(
                    text = note.examTag,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = detailAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = StringsProvider.pick(language, note.titleHi, note.titleEn),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = StringsProvider.pick(language, note.summaryHi, note.summaryEn),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Bullet Points Block
            AppBlockSurface(
                accentColor = detailAccent,
                fillIntensity = 0.08f
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Detailed Study Points",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val count = maxOf(note.bulletPointsHi.size, note.bulletPointsEn.size)
                    for (i in 0 until count) {
                        val hi = note.bulletPointsHi.getOrElse(i) { "" }
                        val en = note.bulletPointsEn.getOrElse(i) { "" }
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = "${i + 1}.",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(24.dp)
                            )
                            Text(
                                text = StringsProvider.pick(language, hi, en),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (i < count - 1) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }

            // Quick Revision Facts Block
            if (note.quickFacts.isNotEmpty()) {
                AppBlockSurface(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.revisionFacts,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        note.quickFacts.forEach { fact ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = StringsProvider.pickInline(language, fact.labelHi, fact.labelEn),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.weight(0.45f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = StringsProvider.pickInline(language, fact.valueHi, fact.valueEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.weight(0.55f)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Actions: Uniform Justified Offline PDF Preview & Export + Related MCQs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
            ) {
                AppPrimaryButton(
                    text = strings.openPdfGuide,
                    onClick = { onOpenPdf(note.id) },
                    leadingIcon = Icons.Filled.PictureAsPdf,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_open_pdf_btn")
                )
                AppSecondaryButton(
                    text = if (isExportingPdf) {
                        StringsProvider.pickInline(language, "सेव हो रहा...", "Saving...")
                    } else {
                        StringsProvider.pickInline(language, "PDF एक्सपोर्ट", "Export PDF")
                    },
                    onClick = { exportCurrentNotePdf() },
                    enabled = !isExportingPdf,
                    leadingIcon = Icons.Filled.Download,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_export_pdf_btn")
                )
            }

            AppSecondaryButton(
                text = StringsProvider.pickInline(language, "संबंधित MCQ अभ्यास करें", "Practice Related MCQs"),
                onClick = { onPracticeSubject(SubjectId.fromKey(note.subject)) },
                leadingIcon = Icons.Filled.Quiz,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_practice_mcq_btn")
            )
        }
    }
}

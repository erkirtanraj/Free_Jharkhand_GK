package com.example.features.notes

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.LocalPdfExporter
import com.example.core.PdfStudyGenerator
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.StudyNote
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppPrimaryButton
import com.example.widgets.AppSecondaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalPdfViewerScreen(
    note: StudyNote?,
    language: AppLanguage = AppLanguage.BILINGUAL,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var renderedPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var generatedPdfFile by remember { mutableStateOf<File?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(note?.id, language) {
        if (note == null) {
            isLoading = false
            errorMessage = "Study note not found."
            return@LaunchedEffect
        }
        isLoading = true
        errorMessage = null
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val pdfFile = PdfStudyGenerator.ensureNotePdf(context, note, language)
                val pages = PdfStudyGenerator.renderAllPages(pdfFile)
                pdfFile to pages
            }
        }
        result.onSuccess { (pdfFile, pages) ->
            generatedPdfFile = pdfFile
            renderedPages = pages
            isLoading = false
        }.onFailure { err ->
            errorMessage = err.message ?: "Unable to render offline PDF."
            isLoading = false
        }
    }

    fun handleSharePdf() {
        val currentNote = note ?: return
        scope.launch {
            val file = generatedPdfFile ?: withContext(Dispatchers.IO) {
                PdfStudyGenerator.ensureNotePdf(context, currentNote, language)
            }
            generatedPdfFile = file
            runCatching {
                val intent = LocalPdfExporter.createSharePdfIntent(context, file, currentNote.titleEn)
                context.startActivity(intent)
            }.onFailure { err ->
                snackbarHostState.showSnackbar(err.message ?: "Unable to share PDF.")
            }
        }
    }

    fun handleExportPdf() {
        val currentNote = note ?: return
        if (isExporting) return
        scope.launch {
            isExporting = true
            val result = withContext(Dispatchers.IO) {
                LocalPdfExporter.exportStudyNotePdf(context, currentNote, language)
            }
            isExporting = false
            if (result.success) {
                val msg = StringsProvider.pickInline(
                    language,
                    "PDF सेव हो गया: ${result.displayLocation}",
                    "PDF saved to ${result.displayLocation}"
                )
                val action = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = StringsProvider.pickInline(language, "शेयर", "Share"),
                    duration = SnackbarDuration.Long
                )
                if (action == SnackbarResult.ActionPerformed) {
                    handleSharePdf()
                }
            } else {
                snackbarHostState.showSnackbar(
                    result.errorMessage ?: "Unable to save PDF locally."
                )
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = note?.let {
                                if (language == AppLanguage.HINDI) it.titleHi else it.titleEn
                            } ?: "Offline PDF",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Watermarked Offline PDF • ${renderedPages.size} page(s) • ${(zoomScale * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pdf_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.85f) }) {
                        Icon(Icons.Filled.Remove, contentDescription = "Zoom out")
                    }
                    IconButton(onClick = { zoomScale = (zoomScale + 0.15f).coerceAtMost(1.6f) }) {
                        Icon(Icons.Filled.Add, contentDescription = "Zoom in")
                    }
                    if (note != null) {
                        IconButton(
                            onClick = { handleExportPdf() },
                            enabled = !isExporting && !isLoading,
                            modifier = Modifier.testTag("pdf_export_download_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = "Save PDF locally",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { handleSharePdf() },
                            enabled = !isLoading,
                            modifier = Modifier.testTag("pdf_share_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share PDF"
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (note != null && !isLoading && errorMessage == null) {
                Surface(
                    tonalElevation = 3.dp,
                    shadowElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
                    ) {
                        AppPrimaryButton(
                            text = if (isExporting) {
                                StringsProvider.pickInline(language, "सेव हो रहा है...", "Saving PDF...")
                            } else {
                                StringsProvider.pickInline(language, "PDF सेव करें", "Save Local PDF")
                            },
                            onClick = { handleExportPdf() },
                            enabled = !isExporting,
                            leadingIcon = Icons.Filled.Download,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pdf_viewer_save_btn")
                        )
                        AppSecondaryButton(
                            text = StringsProvider.pickInline(language, "शेयर / खोलें", "Share PDF"),
                            onClick = { handleSharePdf() },
                            leadingIcon = Icons.Filled.Share,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pdf_viewer_share_btn")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .testTag("local_pdf_viewer_screen"),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            StringsProvider.pickInline(
                                language,
                                "वॉटरमार्क सहित ऑफ़लाइन PDF तैयार हो रहा है...",
                                "Generating watermarked offline PDF..."
                            )
                        )
                    }
                }
                errorMessage != null -> {
                    Text(errorMessage ?: "PDF error")
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(renderedPages) { index, bmp ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(zoomScale.coerceAtMost(1f)),
                                shape = AppDesignTokens.BlockShape,
                                shadowElevation = 2.dp,
                                color = Color.White
                            ) {
                                Column {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "PDF Page ${index + 1}",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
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

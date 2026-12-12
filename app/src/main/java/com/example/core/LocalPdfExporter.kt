package com.example.core

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.models.AppLanguage
import com.example.models.DistrictGkInfo
import com.example.models.StudyNote
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Result of saving an offline watermarked PDF document to local device storage.
 */
data class PdfExportResult(
    val success: Boolean,
    val fileName: String,
    val displayLocation: String,
    val savedUri: Uri? = null,
    val localFile: File? = null,
    val errorMessage: String? = null
)

/**
 * Zero-permission, Google Play Policy–compliant local PDF exporter.
 *
 * - Android 10+ (API 29+): writes directly to public `Downloads/JharkhandGK/` via
 *   [MediaStore.Downloads] (requires zero runtime or manifest storage permissions).
 * - Android 7–9 (API 24–28): writes to app-specific external Documents directory
 *   (`Documents/JharkhandGK/`) without requesting `WRITE_EXTERNAL_STORAGE`.
 * - Also supports sharing via [FileProvider] and user-selected Save-As URIs via SAF.
 */
object LocalPdfExporter {
    private const val EXPORT_SUBFOLDER = "JharkhandGK"
    private const val MIME_PDF = "application/pdf"

    fun sanitizePdfFileName(rawTitle: String, fallbackPrefix: String = "Jharkhand_GK"): String {
        val withoutExt = rawTitle.trim().replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
        val cleaned = withoutExt
            .replace(Regex("[^A-Za-z0-9\\-_\\s]"), "")
            .replace(Regex("\\s+"), "_")
            .trim('_')
            .take(64)
        val base = if (cleaned.isNotEmpty()) cleaned else fallbackPrefix
        return "$base.pdf"
    }

    fun noteExportFileName(note: StudyNote): String =
        sanitizePdfFileName("Jharkhand_GK_${note.titleEn}", fallbackPrefix = "Jharkhand_GK_Note_${note.id}")

    fun districtExportFileName(district: DistrictGkInfo): String =
        sanitizePdfFileName("Jharkhand_GK_${district.nameEn}_District_Summary", fallbackPrefix = "Jharkhand_GK_${district.id}")

    fun exportStudyNotePdf(
        context: Context,
        note: StudyNote,
        language: AppLanguage
    ): PdfExportResult = runCatching {
        val pdfFile = PdfStudyGenerator.ensureNotePdf(context, note, language)
        val fileName = noteExportFileName(note)
        savePdfToLocalDownloads(context, pdfFile, fileName)
    }.getOrElse { err ->
        PdfExportResult(
            success = false,
            fileName = noteExportFileName(note),
            displayLocation = "",
            errorMessage = err.message ?: "Unable to export study note PDF."
        )
    }

    fun exportDistrictSummaryPdf(
        context: Context,
        district: DistrictGkInfo,
        language: AppLanguage
    ): PdfExportResult = runCatching {
        val pdfFile = PdfStudyGenerator.ensureDistrictPdf(context, district, language)
        val fileName = districtExportFileName(district)
        savePdfToLocalDownloads(context, pdfFile, fileName)
    }.getOrElse { err ->
        PdfExportResult(
            success = false,
            fileName = districtExportFileName(district),
            displayLocation = "",
            errorMessage = err.message ?: "Unable to export district summary PDF."
        )
    }

    fun savePdfToLocalDownloads(
        context: Context,
        sourcePdf: File,
        displayFileName: String
    ): PdfExportResult {
        val safeName = sanitizePdfFileName(displayFileName)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, MIME_PDF)
                put(
                    MediaStore.Downloads.RELATIVE_PATH,
                    "${Environment.DIRECTORY_DOWNLOADS}/$EXPORT_SUBFOLDER"
                )
                put(MediaStore.Downloads.IS_PENDING, 1)
            }

            val insertedUri = runCatching {
                resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            }.getOrNull()

            if (insertedUri != null) {
                try {
                    resolver.openOutputStream(insertedUri)?.use { output ->
                        FileInputStream(sourcePdf).use { input ->
                            input.copyTo(output)
                        }
                    } ?: error("Failed to open Downloads output stream.")

                    val completeValues = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    resolver.update(insertedUri, completeValues, null, null)

                    return PdfExportResult(
                        success = true,
                        fileName = safeName,
                        displayLocation = "Downloads/$EXPORT_SUBFOLDER/$safeName",
                        savedUri = insertedUri,
                        localFile = sourcePdf
                    )
                } catch (err: Exception) {
                    runCatching { resolver.delete(insertedUri, null, null) }
                    // Fall through to app-scoped Documents folder so export never fails offline
                }
            }
        }

        // Fallback for API 24-28 or restricted profiles (zero storage permissions required)
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: File(context.filesDir, "exported_pdfs")
        val targetDir = File(baseDir, EXPORT_SUBFOLDER).apply { mkdirs() }
        val targetFile = File(targetDir, safeName)
        FileInputStream(sourcePdf).use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output)
            }
        }

        return PdfExportResult(
            success = true,
            fileName = safeName,
            displayLocation = "Documents/$EXPORT_SUBFOLDER/$safeName",
            localFile = targetFile
        )
    }

    /**
     * Copies a generated watermarked PDF into a user-selected SAF destination URI.
     */
    fun copyPdfToDestinationUri(
        context: Context,
        sourcePdf: File,
        destinationUri: Uri
    ): Boolean = runCatching {
        context.contentResolver.openOutputStream(destinationUri)?.use { output ->
            FileInputStream(sourcePdf).use { input ->
                input.copyTo(output)
            }
        } != null
    }.getOrDefault(false)

    /**
     * Builds a [FileProvider]-backed share intent so the user can open, print, or share the
     * watermarked PDF with any local PDF viewer or messaging app.
     */
    fun createSharePdfIntent(
        context: Context,
        pdfFile: File,
        documentTitle: String
    ): Intent {
        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, pdfFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = MIME_PDF
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, "$documentTitle — Jharkhand GK")
            putExtra(
                Intent.EXTRA_TEXT,
                "$documentTitle (Offline PDF)\nDownload Jharkhand GK on Google Play: ${AppConfig.PLAY_STORE_URL}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share / Open PDF")
    }
}

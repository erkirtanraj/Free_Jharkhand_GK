package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.models.StudyNote
import java.io.File
import java.io.FileOutputStream

/**
 * Generates real, cleanly formatted local offline PDF study guides using Android's native
 * [PdfDocument] API and renders pages into Bitmaps using [PdfRenderer] so users can read
 * offline PDFs without external viewer apps or internet access.
 */
object PdfStudyGenerator {
    private const val PAGE_WIDTH = 595 // A4 width at 72 dpi
    private const val PAGE_HEIGHT = 842 // A4 height at 72 dpi
    private const val MARGIN = 42

    fun ensureNotePdf(context: Context, note: StudyNote): File {
        val dir = File(context.filesDir, "offline_pdfs").apply { mkdirs() }
        val file = File(dir, "jharkhand_gk_${note.id}_v1.pdf")
        if (file.exists() && file.length() > 1024) return file

        val document = PdfDocument()
        val headerBgPaint = Paint().apply { color = Color.parseColor("#145A32") }
        val accentPaint = Paint().apply { color = Color.parseColor("#C84B28") }
        val cardBgPaint = Paint().apply { color = Color.parseColor("#F4F1E9") }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6F2E0")
            textSize = 11f
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#145A32")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2421")
            textSize = 11.5f
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5B635E")
            textSize = 9.5f
        }

        val contentWidth = PAGE_WIDTH - (MARGIN * 2)
        var pageNumber = 1

        fun startNewPage(): Pair<PdfDocument.Page, Float> {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.parseColor("#FAF8F3"))

            if (pageNumber == 1) {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 112f, headerBgPaint)
                canvas.drawRect(0f, 112f, PAGE_WIDTH.toFloat(), 116f, accentPaint)
                drawWrappedText(canvas, "${note.titleEn} | ${note.titleHi}", titlePaint, MARGIN.toFloat(), 24f, contentWidth)
                canvas.drawText(
                    "Jharkhand GK • Offline Study Guide • ${note.examTag}",
                    MARGIN.toFloat(),
                    94f,
                    subtitlePaint
                )
                return page to 136f
            } else {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 44f, headerBgPaint)
                canvas.drawText(
                    "${note.titleEn} — Page $pageNumber",
                    MARGIN.toFloat(),
                    28f,
                    subtitlePaint
                )
                return page to 66f
            }
        }

        fun finishPage(page: PdfDocument.Page) {
            page.canvas.drawText(
                "Jharkhand GK – झारखंड सामान्य ज्ञान (Offline PDF) • Page $pageNumber",
                MARGIN.toFloat(),
                (PAGE_HEIGHT - 22).toFloat(),
                footerPaint
            )
            document.finishPage(page)
            pageNumber++
        }

        var (currentPage, cursorY) = startNewPage()

        fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > PAGE_HEIGHT - 54f) {
                finishPage(currentPage)
                val next = startNewPage()
                currentPage = next.first
                cursorY = next.second
            }
        }

        // Overview summary
        currentPage.canvas.drawText("Overview / सारांश", MARGIN.toFloat(), cursorY, sectionPaint)
        cursorY += 16f
        val summaryText = "${note.summaryHi}\n\n${note.summaryEn}"
        cursorY += drawWrappedText(currentPage.canvas, summaryText, bodyPaint, MARGIN.toFloat(), cursorY, contentWidth) + 18f

        // Key Points (Bilingual)
        ensureSpace(40f)
        currentPage.canvas.drawText("Important Revision Points / महत्वपूर्ण बिंदु", MARGIN.toFloat(), cursorY, sectionPaint)
        cursorY += 16f

        val count = maxOf(note.bulletPointsEn.size, note.bulletPointsHi.size)
        for (i in 0 until count) {
            val hi = note.bulletPointsHi.getOrNull(i).orEmpty()
            val en = note.bulletPointsEn.getOrNull(i).orEmpty()
            val combined = "${i + 1}. $hi\n    $en"
            val estHeight = measureWrappedHeight(combined, bodyPaint, contentWidth) + 14f
            ensureSpace(estHeight)
            cursorY += drawWrappedText(currentPage.canvas, combined, bodyPaint, MARGIN.toFloat(), cursorY, contentWidth) + 10f
        }

        // Quick Facts Table
        if (note.quickFacts.isNotEmpty()) {
            ensureSpace(50f)
            cursorY += 8f
            currentPage.canvas.drawText("Quick Exam Facts / त्वरित परीक्षा तथ्य", MARGIN.toFloat(), cursorY, sectionPaint)
            cursorY += 16f

            note.quickFacts.forEach { fact ->
                val factText = "• ${fact.labelHi} (${fact.labelEn}): ${fact.valueHi} — ${fact.valueEn}"
                val h = measureWrappedHeight(factText, bodyPaint, contentWidth - 16) + 16f
                ensureSpace(h + 8f)
                currentPage.canvas.drawRoundRect(
                    MARGIN.toFloat(),
                    cursorY - 4f,
                    (PAGE_WIDTH - MARGIN).toFloat(),
                    cursorY + h - 6f,
                    8f,
                    8f,
                    cardBgPaint
                )
                drawWrappedText(currentPage.canvas, factText, bodyPaint, (MARGIN + 8).toFloat(), cursorY + 2f, contentWidth - 16)
                cursorY += h + 4f
            }
        }

        finishPage(currentPage)

        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    fun renderAllPages(file: File, scale: Float = 2f): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val w = (page.width * scale).toInt().coerceAtMost(1400)
                        val h = (page.height * scale).toInt().coerceAtMost(2000)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    }
                }
            }
        }
        return bitmaps
    }

    private fun measureWrappedHeight(text: String, paint: TextPaint, width: Int): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.15f)
            .build()
        return layout.height.toFloat()
    }

    private fun drawWrappedText(
        canvas: android.graphics.Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int
    ): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.15f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }
}

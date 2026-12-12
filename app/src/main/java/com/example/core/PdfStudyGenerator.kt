package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.models.AppLanguage
import com.example.models.DistrictGkInfo
import com.example.models.StudyNote
import java.io.File
import java.io.FileOutputStream

/**
 * Generates formatted, multi-page local offline PDF documents using Android's native [PdfDocument]
 * API for both Study Notes and 24-District Geographical & Historical GK Summaries.
 *
 * Every generated page includes a diagonal semi-transparent watermark and a clean footer strip
 * bearing the official Google Play Store link ([AppConfig.PLAY_STORE_URL]).
 */
object PdfStudyGenerator {
    private const val PAGE_WIDTH = 595 // A4 width at 72 dpi
    private const val PAGE_HEIGHT = 842 // A4 height at 72 dpi
    private const val MARGIN = 42
    private const val FOOTER_RESERVED_HEIGHT = 64f
    private const val WATERMARK_CACHE_VERSION = "wm_v2"

    fun buildWatermarkPrimaryTitle(): String = "JHARKHAND GK"

    fun buildWatermarkPlayStoreLine(): String = AppConfig.PLAY_STORE_SHORT_URL

    fun buildFooterPlayStoreLine(): String = "Download on Google Play: ${AppConfig.PLAY_STORE_URL}"

    fun ensureNotePdf(
        context: Context,
        note: StudyNote,
        language: AppLanguage = AppLanguage.BILINGUAL,
        forceRegenerate: Boolean = false
    ): File {
        val dir = File(context.filesDir, "offline_pdfs").apply { mkdirs() }
        val file = File(dir, "jharkhand_gk_note_${note.id}_${language.key}_$WATERMARK_CACHE_VERSION.pdf")
        if (!forceRegenerate && file.exists() && file.length() > 1024) return file

        val document = PdfDocument()
        val paints = createPdfPaints(headerHex = "#145A32", accentHex = "#C84B28")
        val contentWidth = PAGE_WIDTH - (MARGIN * 2)
        var pageNumber = 1

        val headerTitle = when (language) {
            AppLanguage.HINDI -> note.titleHi
            AppLanguage.ENGLISH -> note.titleEn
            AppLanguage.BILINGUAL -> "${note.titleEn} | ${note.titleHi}"
        }

        fun startNewPage(): Pair<PdfDocument.Page, Float> {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.parseColor("#FAF8F3"))

            return if (pageNumber == 1) {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 114f, paints.headerBg)
                canvas.drawRect(0f, 114f, PAGE_WIDTH.toFloat(), 118f, paints.accent)
                drawWrappedText(canvas, headerTitle, paints.title, MARGIN.toFloat(), 22f, contentWidth)
                canvas.drawText(
                    "Jharkhand GK • Offline Study Notes • ${note.examTag}",
                    MARGIN.toFloat(),
                    98f,
                    paints.subtitle
                )
                page to 138f
            } else {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 44f, paints.headerBg)
                canvas.drawText(
                    "${note.titleEn} — Page $pageNumber",
                    MARGIN.toFloat(),
                    28f,
                    paints.subtitle
                )
                page to 66f
            }
        }

        fun finishPage(page: PdfDocument.Page) {
            drawPlayStoreWatermarkAndFooter(page.canvas, pageNumber, paints)
            document.finishPage(page)
            pageNumber++
        }

        var (currentPage, cursorY) = startNewPage()

        fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > PAGE_HEIGHT - FOOTER_RESERVED_HEIGHT) {
                finishPage(currentPage)
                val next = startNewPage()
                currentPage = next.first
                cursorY = next.second
            }
        }

        // Overview summary
        val overviewHeading = when (language) {
            AppLanguage.HINDI -> "सारांश (Overview)"
            AppLanguage.ENGLISH -> "Overview"
            AppLanguage.BILINGUAL -> "Overview / सारांश"
        }
        currentPage.canvas.drawText(overviewHeading, MARGIN.toFloat(), cursorY, paints.section)
        cursorY += 16f
        val summaryText = pickPdfText(language, note.summaryHi, note.summaryEn)
        cursorY += drawWrappedText(currentPage.canvas, summaryText, paints.body, MARGIN.toFloat(), cursorY, contentWidth) + 18f

        // Key Revision Points
        ensureSpace(40f)
        val pointsHeading = when (language) {
            AppLanguage.HINDI -> "महत्वपूर्ण संशोधन बिंदु"
            AppLanguage.ENGLISH -> "Important Revision Points"
            AppLanguage.BILINGUAL -> "Important Revision Points / महत्वपूर्ण बिंदु"
        }
        currentPage.canvas.drawText(pointsHeading, MARGIN.toFloat(), cursorY, paints.section)
        cursorY += 16f

        val count = maxOf(note.bulletPointsEn.size, note.bulletPointsHi.size)
        for (i in 0 until count) {
            val hi = note.bulletPointsHi.getOrNull(i).orEmpty()
            val en = note.bulletPointsEn.getOrNull(i).orEmpty()
            val combined = when (language) {
                AppLanguage.HINDI -> "${i + 1}. $hi"
                AppLanguage.ENGLISH -> "${i + 1}. $en"
                AppLanguage.BILINGUAL -> "${i + 1}. $hi\n    $en"
            }
            val estHeight = measureWrappedHeight(combined, paints.body, contentWidth) + 12f
            ensureSpace(estHeight)
            cursorY += drawWrappedText(currentPage.canvas, combined, paints.body, MARGIN.toFloat(), cursorY, contentWidth) + 10f
        }

        // Quick Exam Facts
        if (note.quickFacts.isNotEmpty()) {
            ensureSpace(50f)
            cursorY += 8f
            val factsHeading = when (language) {
                AppLanguage.HINDI -> "त्वरित परीक्षा तथ्य"
                AppLanguage.ENGLISH -> "Quick Exam Facts"
                AppLanguage.BILINGUAL -> "Quick Exam Facts / त्वरित परीक्षा तथ्य"
            }
            currentPage.canvas.drawText(factsHeading, MARGIN.toFloat(), cursorY, paints.section)
            cursorY += 16f

            note.quickFacts.forEach { fact ->
                val factText = when (language) {
                    AppLanguage.HINDI -> "• ${fact.labelHi}: ${fact.valueHi}"
                    AppLanguage.ENGLISH -> "• ${fact.labelEn}: ${fact.valueEn}"
                    AppLanguage.BILINGUAL -> "• ${fact.labelHi} (${fact.labelEn}): ${fact.valueHi} — ${fact.valueEn}"
                }
                val h = measureWrappedHeight(factText, paints.body, contentWidth - 16) + 14f
                ensureSpace(h + 8f)
                currentPage.canvas.drawRoundRect(
                    MARGIN.toFloat(),
                    cursorY - 4f,
                    (PAGE_WIDTH - MARGIN).toFloat(),
                    cursorY + h - 4f,
                    8f,
                    8f,
                    paints.cardBg
                )
                drawWrappedText(currentPage.canvas, factText, paints.body, (MARGIN + 8).toFloat(), cursorY + 2f, contentWidth - 16)
                cursorY += h + 6f
            }
        }

        finishPage(currentPage)

        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    /**
     * Generates a structured, watermarked local A4 PDF for any Jharkhand district's
     * Geographical, Economic, Historical & Cultural GK summary.
     */
    fun ensureDistrictPdf(
        context: Context,
        district: DistrictGkInfo,
        language: AppLanguage = AppLanguage.BILINGUAL,
        forceRegenerate: Boolean = false
    ): File {
        val dir = File(context.filesDir, "offline_pdfs").apply { mkdirs() }
        val file = File(dir, "jharkhand_gk_district_${district.id}_${language.key}_$WATERMARK_CACHE_VERSION.pdf")
        if (!forceRegenerate && file.exists() && file.length() > 1024) return file

        val document = PdfDocument()
        val divisionHex = String.format("#%06X", (0xFFFFFF and district.division.accentHex.toInt()))
        val paints = createPdfPaints(headerHex = "#145A32", accentHex = divisionHex)
        val contentWidth = PAGE_WIDTH - (MARGIN * 2)
        var pageNumber = 1

        val districtTitle = when (language) {
            AppLanguage.HINDI -> "${district.nameHi} जिला — भौगोलिक एवं ऐतिहासिक सार"
            AppLanguage.ENGLISH -> "${district.nameEn} District — Geographical & GK Summary"
            AppLanguage.BILINGUAL -> "${district.nameEn} (${district.nameHi}) — District GK Summary"
        }
        val divisionSubtitle = buildString {
            append(
                when (language) {
                    AppLanguage.HINDI -> "${district.division.titleHi} प्रमंडल"
                    AppLanguage.ENGLISH -> "${district.division.titleEn} Division"
                    AppLanguage.BILINGUAL -> "${district.division.titleEn} Division • ${district.division.titleHi}"
                }
            )
            if (district.isCapital) append("  ★ State Capital")
            else if (district.isSubCapital) append("  ● Sub-Capital")
            append("  •  Jharkhand GK")
        }

        fun startNewPage(): Pair<PdfDocument.Page, Float> {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.parseColor("#FAF8F3"))

            return if (pageNumber == 1) {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 118f, paints.headerBg)
                canvas.drawRect(0f, 118f, PAGE_WIDTH.toFloat(), 123f, paints.accent)
                drawWrappedText(canvas, districtTitle, paints.title, MARGIN.toFloat(), 20f, contentWidth)
                canvas.drawText(divisionSubtitle, MARGIN.toFloat(), 84f, paints.subtitle)
                val tagline = pickSingleLineText(language, district.taglineHi, district.taglineEn)
                canvas.drawText(tagline, MARGIN.toFloat(), 104f, paints.subtitle)
                page to 142f
            } else {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 44f, paints.headerBg)
                canvas.drawText(
                    "${district.nameEn} District GK Summary — Page $pageNumber",
                    MARGIN.toFloat(),
                    28f,
                    paints.subtitle
                )
                page to 66f
            }
        }

        fun finishPage(page: PdfDocument.Page) {
            drawPlayStoreWatermarkAndFooter(page.canvas, pageNumber, paints)
            document.finishPage(page)
            pageNumber++
        }

        var (currentPage, cursorY) = startNewPage()

        fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > PAGE_HEIGHT - FOOTER_RESERVED_HEIGHT) {
                finishPage(currentPage)
                val next = startNewPage()
                currentPage = next.first
                cursorY = next.second
            }
        }

        // 1. Geographical Profile Box (HQ, Est., Area, Bordering States)
        val profileHeading = when (language) {
            AppLanguage.HINDI -> "भौगोलिक प्रोफ़ाइल (Geographical Profile)"
            AppLanguage.ENGLISH -> "Geographical Profile"
            AppLanguage.BILINGUAL -> "Geographical Profile / भौगोलिक प्रोफ़ाइल"
        }
        currentPage.canvas.drawText(profileHeading, MARGIN.toFloat(), cursorY, paints.section)
        cursorY += 14f

        val hqText = when (language) {
            AppLanguage.HINDI -> "मुख्यालय: ${district.headquartersHi}   |   स्थापना: ${district.establishedYear}   |   क्षेत्रफल: ${district.areaSqKm} वर्ग किमी"
            AppLanguage.ENGLISH -> "Headquarters: ${district.headquartersEn}   |   Est.: ${district.establishedYear}   |   Area: ${district.areaSqKm} km²"
            AppLanguage.BILINGUAL -> "HQ: ${district.headquartersEn} (${district.headquartersHi})  |  Est.: ${district.establishedYear}  |  Area: ${district.areaSqKm} km²"
        }
        val borderText = when (language) {
            AppLanguage.HINDI -> "सीमावर्ती राज्य: ${district.borderingStatesHi}"
            AppLanguage.ENGLISH -> "Bordering States: ${district.borderingStatesEn}"
            AppLanguage.BILINGUAL -> "Bordering States: ${district.borderingStatesEn} (${district.borderingStatesHi})"
        }
        val profileSummary = "$hqText\n$borderText"
        val profileHeight = measureWrappedHeight(profileSummary, paints.bodyBold, contentWidth - 20) + 18f
        ensureSpace(profileHeight + 8f)
        currentPage.canvas.drawRoundRect(
            MARGIN.toFloat(),
            cursorY,
            (PAGE_WIDTH - MARGIN).toFloat(),
            cursorY + profileHeight,
            10f,
            10f,
            paints.cardBg
        )
        drawWrappedText(currentPage.canvas, profileSummary, paints.bodyBold, (MARGIN + 10).toFloat(), cursorY + 9f, contentWidth - 20)
        cursorY += profileHeight + 16f

        // 2. JPSC / JSSC Must-Know Exam Highlight Callout
        val highlightTitle = when (language) {
            AppLanguage.HINDI -> "★ JPSC / JSSC परीक्षा विशेष तथ्य"
            AppLanguage.ENGLISH -> "★ JPSC / JSSC Must-Know Exam Highlight"
            AppLanguage.BILINGUAL -> "★ JPSC / JSSC Exam Highlight / परीक्षा विशेष तथ्य"
        }
        val highlightBody = pickPdfText(language, district.examHighlightHi, district.examHighlightEn)
        val highlightContent = "$highlightTitle\n$highlightBody"
        val highlightHeight = measureWrappedHeight(highlightContent, paints.body, contentWidth - 24) + 18f
        ensureSpace(highlightHeight + 8f)
        currentPage.canvas.drawRoundRect(
            MARGIN.toFloat(),
            cursorY,
            (PAGE_WIDTH - MARGIN).toFloat(),
            cursorY + highlightHeight,
            10f,
            10f,
            paints.highlightBg
        )
        currentPage.canvas.drawRect(
            MARGIN.toFloat(),
            cursorY + 6f,
            (MARGIN + 4).toFloat(),
            cursorY + highlightHeight - 6f,
            paints.accent
        )
        drawWrappedText(currentPage.canvas, highlightContent, paints.body, (MARGIN + 14).toFloat(), cursorY + 9f, contentWidth - 24)
        cursorY += highlightHeight + 18f

        // 3. Geographical & Economic GK Notes
        val geoHeading = when (language) {
            AppLanguage.HINDI -> "भौगोलिक व आर्थिक सामान्य ज्ञान"
            AppLanguage.ENGLISH -> "Geographical & Economic GK Notes"
            AppLanguage.BILINGUAL -> "Geographical & Economic GK / भौगोलिक व आर्थिक ज्ञान"
        }
        ensureSpace(36f)
        currentPage.canvas.drawText(geoHeading, MARGIN.toFloat(), cursorY, paints.section)
        cursorY += 16f

        val geoCount = maxOf(district.geographyNotesHi.size, district.geographyNotesEn.size)
        for (i in 0 until geoCount) {
            val hi = district.geographyNotesHi.getOrNull(i).orEmpty()
            val en = district.geographyNotesEn.getOrNull(i).orEmpty()
            val point = when (language) {
                AppLanguage.HINDI -> "• $hi"
                AppLanguage.ENGLISH -> "• $en"
                AppLanguage.BILINGUAL -> "• $hi\n   $en"
            }
            val estHeight = measureWrappedHeight(point, paints.body, contentWidth) + 10f
            ensureSpace(estHeight)
            cursorY += drawWrappedText(currentPage.canvas, point, paints.body, MARGIN.toFloat(), cursorY, contentWidth) + 8f
        }

        // 4. Historical & Cultural GK Notes
        cursorY += 10f
        val historyHeading = when (language) {
            AppLanguage.HINDI -> "ऐतिहासिक व सांस्कृतिक सामान्य ज्ञान"
            AppLanguage.ENGLISH -> "Historical & Cultural GK Notes"
            AppLanguage.BILINGUAL -> "Historical & Cultural GK / ऐतिहासिक व सांस्कृतिक ज्ञान"
        }
        ensureSpace(36f)
        currentPage.canvas.drawText(historyHeading, MARGIN.toFloat(), cursorY, paints.section)
        cursorY += 16f

        val histCount = maxOf(district.historyNotesHi.size, district.historyNotesEn.size)
        for (i in 0 until histCount) {
            val hi = district.historyNotesHi.getOrNull(i).orEmpty()
            val en = district.historyNotesEn.getOrNull(i).orEmpty()
            val point = when (language) {
                AppLanguage.HINDI -> "• $hi"
                AppLanguage.ENGLISH -> "• $en"
                AppLanguage.BILINGUAL -> "• $hi\n   $en"
            }
            val estHeight = measureWrappedHeight(point, paints.body, contentWidth) + 10f
            ensureSpace(estHeight)
            cursorY += drawWrappedText(currentPage.canvas, point, paints.body, MARGIN.toFloat(), cursorY, contentWidth) + 8f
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

    /**
     * Draws a diagonal semi-transparent Play Store watermark across the page and a clean footer
     * strip containing the full official Play Store URL.
     */
    private fun drawPlayStoreWatermarkAndFooter(
        canvas: Canvas,
        pageNumber: Int,
        paints: PdfPaints
    ) {
        val primaryTitle = buildWatermarkPrimaryTitle()
        val shortUrl = buildWatermarkPlayStoreLine()
        val footerLink = buildFooterPlayStoreLine()

        // 1. Diagonal centered semi-transparent watermark (non-intrusive yet unmistakably clear)
        canvas.save()
        canvas.translate(PAGE_WIDTH / 2f, PAGE_HEIGHT / 2f)
        canvas.rotate(-34f)
        canvas.drawText(primaryTitle, 0f, -12f, paints.watermarkTitle)
        canvas.drawText(shortUrl, 0f, 14f, paints.watermarkUrl)
        canvas.restore()

        // Subtle secondary angled marks near top-right & bottom-left for full-page attribution
        canvas.save()
        canvas.translate(PAGE_WIDTH * 0.5f, PAGE_HEIGHT * 0.25f)
        canvas.rotate(-34f)
        canvas.drawText("Jharkhand GK • $shortUrl", 0f, 0f, paints.watermarkSecondary)
        canvas.restore()

        canvas.save()
        canvas.translate(PAGE_WIDTH * 0.5f, PAGE_HEIGHT * 0.76f)
        canvas.rotate(-34f)
        canvas.drawText("Jharkhand GK • $shortUrl", 0f, 0f, paints.watermarkSecondary)
        canvas.restore()

        // 2. Clean footer divider & Play Store download link strip
        val dividerY = (PAGE_HEIGHT - 46).toFloat()
        canvas.drawLine(
            MARGIN.toFloat(),
            dividerY,
            (PAGE_WIDTH - MARGIN).toFloat(),
            dividerY,
            paints.footerDivider
        )
        canvas.drawText(
            "Jharkhand GK – झारखंड सामान्य ज्ञान (Offline PDF) • Page $pageNumber",
            MARGIN.toFloat(),
            (PAGE_HEIGHT - 30).toFloat(),
            paints.footerMeta
        )
        canvas.drawText(
            footerLink,
            MARGIN.toFloat(),
            (PAGE_HEIGHT - 16).toFloat(),
            paints.footerLink
        )
    }

    private fun pickPdfText(language: AppLanguage, hi: String, en: String): String = when (language) {
        AppLanguage.HINDI -> hi
        AppLanguage.ENGLISH -> en
        AppLanguage.BILINGUAL -> "$hi\n\n$en"
    }

    private fun pickSingleLineText(language: AppLanguage, hi: String, en: String): String = when (language) {
        AppLanguage.HINDI -> hi
        AppLanguage.ENGLISH -> en
        AppLanguage.BILINGUAL -> "$en • $hi"
    }

    private fun measureWrappedHeight(text: String, paint: TextPaint, width: Int): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.15f)
            .build()
        return layout.height.toFloat()
    }

    private fun drawWrappedText(
        canvas: Canvas,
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

    private data class PdfPaints(
        val headerBg: Paint,
        val accent: Paint,
        val cardBg: Paint,
        val highlightBg: Paint,
        val title: TextPaint,
        val subtitle: TextPaint,
        val section: TextPaint,
        val body: TextPaint,
        val bodyBold: TextPaint,
        val watermarkTitle: Paint,
        val watermarkUrl: Paint,
        val watermarkSecondary: Paint,
        val footerDivider: Paint,
        val footerMeta: TextPaint,
        val footerLink: TextPaint
    )

    private fun createPdfPaints(headerHex: String, accentHex: String): PdfPaints {
        val primaryForest = Color.parseColor("#145A32")
        return PdfPaints(
            headerBg = Paint().apply { color = Color.parseColor(headerHex) },
            accent = Paint().apply { color = Color.parseColor(accentHex) },
            cardBg = Paint().apply { color = Color.parseColor("#F1EDE3") },
            highlightBg = Paint().apply { color = Color.parseColor("#FFF4E0") },
            title = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 17f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            },
            subtitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D6F2E0")
                textSize = 10.5f
            },
            section = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryForest
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            },
            body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1F2421")
                textSize = 11f
            },
            bodyBold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1B221E")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            },
            watermarkTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(26, 20, 90, 50)
                textSize = 36f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            },
            watermarkUrl = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(30, 20, 90, 50)
                textSize = 13f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            },
            watermarkSecondary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(18, 20, 90, 50)
                textSize = 11f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            },
            footerDivider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5CE")
                strokeWidth = 0.8f
            },
            footerMeta = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#5B635E")
                textSize = 8.5f
            },
            footerLink = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryForest
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
    }
}

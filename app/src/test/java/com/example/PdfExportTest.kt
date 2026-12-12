package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppConfig
import com.example.core.LocalPdfExporter
import com.example.core.PdfStudyGenerator
import com.example.data.local.JharkhandDistrictCatalog
import com.example.models.AppLanguage
import com.example.models.StudyFact
import com.example.models.StudyNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PdfExportTest {

    private val sampleNote = StudyNote(
        id = "test_birsa_note",
        subject = "history",
        titleEn = "Birsa Munda & Ulgulan Movement",
        titleHi = "बिरसा मुंडा एवं उलगुलान आंदोलन",
        summaryEn = "Key historical milestones of Birsa Munda's movement and its impact on the CNT Act 1908.",
        summaryHi = "बिरसा मुंडा के उलगुलान आंदोलन और छोटानागपुर काश्तकारी अधिनियम 1908 के प्रमुख तथ्य।",
        examTag = "JPSC / JSSC High Yield",
        readMinutes = 4,
        bulletPointsEn = listOf(
            "Birsa Munda was born on 15 November 1875 at Ulihatu in Khunti district.",
            "The Ulgulan (1899-1900) led directly to the Chotanagpur Tenancy (CNT) Act of 1908."
        ),
        bulletPointsHi = listOf(
            "बिरसा मुंडा का जन्म 15 नवंबर 1875 को खूंटी जिले के उलिहातू में हुआ था।",
            "उलगुलान (1899-1900) के परिणामस्वरूप 1908 का सीएनटी अधिनियम लागू हुआ।"
        ),
        quickFacts = listOf(
            StudyFact(
                labelEn = "Birthplace",
                labelHi = "जन्मस्थान",
                valueEn = "Ulihatu, Khunti",
                valueHi = "उलिहातू, खूंटी"
            ),
            StudyFact(
                labelEn = "Key Legislation",
                labelHi = "प्रमुख अधिनियम",
                valueEn = "CNT Act, 1908",
                valueHi = "सीएनटी अधिनियम, 1908"
            )
        )
    )

    @Test
    fun `official Play Store URL and watermark strings match app applicationId`() {
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.freejharkhand.gk",
            AppConfig.PLAY_STORE_URL
        )
        assertEquals(
            "play.google.com/store/apps/details?id=com.freejharkhand.gk",
            AppConfig.PLAY_STORE_SHORT_URL
        )
        assertEquals("JHARKHAND GK", PdfStudyGenerator.buildWatermarkPrimaryTitle())
        assertEquals(
            "play.google.com/store/apps/details?id=com.freejharkhand.gk",
            PdfStudyGenerator.buildWatermarkPlayStoreLine()
        )
        assertTrue(
            PdfStudyGenerator.buildFooterPlayStoreLine()
                .contains("https://play.google.com/store/apps/details?id=com.freejharkhand.gk")
        )
    }

    @Test
    fun `sanitizePdfFileName and export filename builders produce clean pdf names`() {
        assertEquals(
            "Jharkhand_GK_Birsa_Munda_Movement.pdf",
            LocalPdfExporter.sanitizePdfFileName("Jharkhand GK: Birsa Munda / Movement!")
        )
        assertEquals(
            "Jharkhand_GK_Fallback.pdf",
            LocalPdfExporter.sanitizePdfFileName("   ???   ", fallbackPrefix = "Jharkhand_GK_Fallback")
        )
        assertEquals(
            "Ranchi_Summary.pdf",
            LocalPdfExporter.sanitizePdfFileName("Ranchi Summary.pdf")
        )

        val ranchi = JharkhandDistrictCatalog.getById("ranchi")!!
        assertEquals(
            "Jharkhand_GK_Birsa_Munda_Ulgulan_Movement.pdf",
            LocalPdfExporter.noteExportFileName(sampleNote)
        )
        assertEquals(
            "Jharkhand_GK_Ranchi_District_Summary.pdf",
            LocalPdfExporter.districtExportFileName(ranchi)
        )
    }

    @Test
    fun `savePdfToLocalDownloads exports PDF file cleanly without storage permissions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sourceDir = File(context.filesDir, "offline_pdfs").apply { mkdirs() }
        val samplePdf = File(sourceDir, "sample_watermarked.pdf").apply {
            writeBytes("%PDF-1.4\n% Jharkhand GK Play Store Watermark Test\n%%EOF\n".toByteArray())
        }

        val result = LocalPdfExporter.savePdfToLocalDownloads(
            context = context,
            sourcePdf = samplePdf,
            displayFileName = "Jharkhand_GK_Ranchi_District_Summary.pdf"
        )

        assertTrue("Local export must succeed: ${result.errorMessage}", result.success)
        assertEquals("Jharkhand_GK_Ranchi_District_Summary.pdf", result.fileName)
        assertTrue(result.displayLocation.contains("JharkhandGK/Jharkhand_GK_Ranchi_District_Summary.pdf"))
        val savedFile = result.localFile
        assertNotNull(savedFile)
        assertTrue(savedFile!!.exists())
        assertTrue(savedFile.length() > 0L)
    }

    @Test
    fun `all 24 Jharkhand districts have complete geographical and historical notes for PDF export`() {
        val districts = JharkhandDistrictCatalog.allDistricts
        assertEquals(24, districts.size)
        districts.forEach { district ->
            assertTrue("District ${district.id} must have geography notes (EN)", district.geographyNotesEn.isNotEmpty())
            assertTrue("District ${district.id} must have geography notes (HI)", district.geographyNotesHi.isNotEmpty())
            assertTrue("District ${district.id} must have history notes (EN)", district.historyNotesEn.isNotEmpty())
            assertTrue("District ${district.id} must have history notes (HI)", district.historyNotesHi.isNotEmpty())
            assertTrue(LocalPdfExporter.districtExportFileName(district).endsWith(".pdf"))
        }
    }

    @Test
    fun `share intent includes Play Store link and PDF mime type`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sourceDir = File(context.filesDir, "offline_pdfs").apply { mkdirs() }
        val samplePdf = File(sourceDir, "share_test.pdf").apply {
            writeBytes("%PDF-1.4\n%%EOF\n".toByteArray())
        }

        val chooser = LocalPdfExporter.createSharePdfIntent(
            context = context,
            pdfFile = samplePdf,
            documentTitle = "Ranchi District Summary"
        )
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val innerIntent = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        assertNotNull(innerIntent)
        assertEquals("application/pdf", innerIntent!!.type)
        val shareText = innerIntent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(shareText.contains(AppConfig.PLAY_STORE_URL))
        assertTrue((innerIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
    }
}

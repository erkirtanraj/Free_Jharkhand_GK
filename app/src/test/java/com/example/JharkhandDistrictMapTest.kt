package com.example

import com.example.data.local.JharkhandDistrictCatalog
import com.example.data.local.JharkhandDistrictPolygons
import com.example.data.local.MapGeometry
import com.example.models.JharkhandDivision
import com.example.models.MapPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JharkhandDistrictMapTest {

    @Test
    fun `catalog contains all 24 unique Jharkhand districts across all 5 divisions`() {
        val districts = JharkhandDistrictCatalog.allDistricts
        assertEquals(24, districts.size)
        assertEquals(24, districts.map { it.id }.toSet().size)

        assertEquals(3, JharkhandDistrictCatalog.byDivision(JharkhandDivision.PALAMU).size)
        assertEquals(7, JharkhandDistrictCatalog.byDivision(JharkhandDivision.NORTH_CHOTANAGPUR).size)
        assertEquals(6, JharkhandDistrictCatalog.byDivision(JharkhandDivision.SANTHAL_PARGANA).size)
        assertEquals(5, JharkhandDistrictCatalog.byDivision(JharkhandDivision.SOUTH_CHOTANAGPUR).size)
        assertEquals(3, JharkhandDistrictCatalog.byDivision(JharkhandDivision.KOLHAN).size)
    }

    @Test
    fun `every district has complete bilingual geographical and historical GK notes and valid polygon`() {
        val districts = JharkhandDistrictCatalog.allDistricts
        districts.forEach { d ->
            assertTrue("${d.id} missing English name", d.nameEn.isNotBlank())
            assertTrue("${d.id} missing Hindi name", d.nameHi.isNotBlank())
            assertTrue("${d.id} needs >= 3 English geography notes", d.geographyNotesEn.size >= 3)
            assertTrue("${d.id} needs >= 3 Hindi geography notes", d.geographyNotesHi.size >= 3)
            assertTrue("${d.id} needs >= 3 English history notes", d.historyNotesEn.size >= 3)
            assertTrue("${d.id} needs >= 3 Hindi history notes", d.historyNotesHi.size >= 3)
            assertTrue("${d.id} missing exam highlight EN", d.examHighlightEn.isNotBlank())
            assertTrue("${d.id} missing exam highlight HI", d.examHighlightHi.isNotBlank())
            assertTrue("${d.id} polygon needs >= 7 vertices", d.polygon.size >= 7)

            d.polygon.forEach { pt ->
                assertTrue("${d.id} vertex x=${pt.x} out of bounds", pt.x in 0f..JharkhandDistrictPolygons.VIEWPORT_WIDTH)
                assertTrue("${d.id} vertex y=${pt.y} out of bounds", pt.y in 0f..JharkhandDistrictPolygons.VIEWPORT_HEIGHT)
            }
        }

        // Verify detailed outer state silhouette stays within viewport bounds
        assertTrue(JharkhandDistrictPolygons.stateOutline.size >= 80)
        JharkhandDistrictPolygons.stateOutline.forEach { pt ->
            assertTrue("stateOutline x=${pt.x} out of bounds", pt.x in 0f..JharkhandDistrictPolygons.VIEWPORT_WIDTH)
            assertTrue("stateOutline y=${pt.y} out of bounds", pt.y in 0f..JharkhandDistrictPolygons.VIEWPORT_HEIGHT)
        }
    }

    @Test
    fun `tapping label centroid accurately selects each of the 24 districts with zero polygon overlaps`() {
        val districts = JharkhandDistrictCatalog.allDistricts
        districts.forEach { expected ->
            val hit = MapGeometry.findDistrictAtPoint(
                point = expected.labelPoint,
                districts = districts,
                fallbackRadius = 0f
            )
            assertNotNull("Expected polygon hit for ${expected.id}", hit)
            assertEquals("Tap at ${expected.id} centroid hit wrong district", expected.id, hit?.id)
        }

        // Dense grid check guarantees zero overlaps between any two district polygons
        for (gx in 10..990 step 12) {
            for (gy in 10..750 step 12) {
                val pt = MapPoint(gx + 0.3f, gy + 0.3f)
                val containing = districts.filter { MapGeometry.isPointInPolygon(pt, it.polygon) }
                assertTrue(
                    "Overlap detected at ($gx, $gy): ${containing.map { it.id }}",
                    containing.size <= 1
                )
            }
        }

        // Tapping outside the state (including the iconic West Bengal Purulia notch) returns null
        assertNull(MapGeometry.findDistrictAtPoint(MapPoint(10f, 10f), districts))
        assertNull(MapGeometry.findDistrictAtPoint(MapPoint(980f, 740f), districts))
        assertNull(MapGeometry.findDistrictAtPoint(MapPoint(750f, 450f), districts, fallbackRadius = 0f))
    }

    @Test
    fun `district search matches English and Hindi geography and history keywords`() {
        val birsaMatches = JharkhandDistrictCatalog.search("Birsa")
        assertTrue(birsaMatches.any { it.id == "khunti" })

        val gangaMatches = JharkhandDistrictCatalog.search("Ganga")
        assertTrue(gangaMatches.any { it.id == "sahibganj" })

        val parasnathMatches = JharkhandDistrictCatalog.search("Parasnath")
        assertTrue(parasnathMatches.any { it.id == "giridih" })

        val micaMatches = JharkhandDistrictCatalog.search("Mica")
        assertTrue(micaMatches.any { it.id == "koderma" })

        val chhauMatches = JharkhandDistrictCatalog.search("Chhau")
        assertTrue(chhauMatches.any { it.id == "seraikela_kharsawan" })

        val hindiSarandaMatches = JharkhandDistrictCatalog.search("सारंडा")
        assertTrue(hindiSarandaMatches.any { it.id == "west_singhbhum" })
    }
}

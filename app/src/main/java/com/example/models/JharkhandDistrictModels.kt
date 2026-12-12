package com.example.models

/**
 * The 5 official administrative divisions (प्रमंडल) of Jharkhand.
 */
enum class JharkhandDivision(
    val key: String,
    val titleEn: String,
    val titleHi: String,
    val accentHex: Long,
    val lightFillHex: Long,
    val darkFillHex: Long
) {
    PALAMU(
        key = "palamu",
        titleEn = "Palamu",
        titleHi = "पलामू प्रमंडल",
        accentHex = 0xFFC85A32,
        lightFillHex = 0xFFF4C7B3,
        darkFillHex = 0xFF6B311C
    ),
    NORTH_CHOTANAGPUR(
        key = "north_chotanagpur",
        titleEn = "North Chotanagpur",
        titleHi = "उत्तरी छोटानागपुर",
        accentHex = 0xFF1A6B3C,
        lightFillHex = 0xFFB8E0C6,
        darkFillHex = 0xFF1D4F32
    ),
    SANTHAL_PARGANA(
        key = "santhal_pargana",
        titleEn = "Santhal Pargana",
        titleHi = "संथाल परगना",
        accentHex = 0xFFB87A14,
        lightFillHex = 0xFFF7DFA6,
        darkFillHex = 0xFF614312
    ),
    SOUTH_CHOTANAGPUR(
        key = "south_chotanagpur",
        titleEn = "South Chotanagpur",
        titleHi = "दक्षिणी छोटानागपुर",
        accentHex = 0xFF146C78,
        lightFillHex = 0xFFB2DFDB,
        darkFillHex = 0xFF164A52
    ),
    KOLHAN(
        key = "kolhan",
        titleEn = "Kolhan",
        titleHi = "कोल्हान प्रमंडल",
        accentHex = 0xFF51459E,
        lightFillHex = 0xFFC8C2EE,
        darkFillHex = 0xFF342D66
    )
}

/**
 * Normalized coordinate point inside the 1000 x 760 Jharkhand map canvas viewport.
 */
data class MapPoint(
    val x: Float,
    val y: Float
)

/**
 * Complete offline Geographical & Historical GK profile for one of Jharkhand's 24 districts.
 */
data class DistrictGkInfo(
    val id: String,
    val nameEn: String,
    val nameHi: String,
    val headquartersEn: String,
    val headquartersHi: String,
    val division: JharkhandDivision,
    val establishedYear: String,
    val areaSqKm: Int,
    val taglineEn: String,
    val taglineHi: String,
    val borderingStatesEn: String,
    val borderingStatesHi: String,
    val isCapital: Boolean = false,
    val isSubCapital: Boolean = false,
    val geographyNotesEn: List<String>,
    val geographyNotesHi: List<String>,
    val historyNotesEn: List<String>,
    val historyNotesHi: List<String>,
    val examHighlightEn: String,
    val examHighlightHi: String,
    val polygon: List<MapPoint>,
    val labelPoint: MapPoint
)

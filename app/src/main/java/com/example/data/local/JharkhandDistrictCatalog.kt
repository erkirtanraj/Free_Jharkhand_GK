package com.example.data.local

import com.example.models.DistrictGkInfo
import com.example.models.JharkhandDivision

/**
 * Complete offline catalog of all 24 districts of Jharkhand across all 5 official divisions,
 * with bilingual Geographical & Historical GK notes and search helpers.
 */
object JharkhandDistrictCatalog {

    val allDistricts: List<DistrictGkInfo> by lazy {
        palamuAndNorthChotanagpurDistricts() + santhalSouthChotanagpurAndKolhanDistricts()
    }

    private val byIdMap: Map<String, DistrictGkInfo> by lazy {
        allDistricts.associateBy { it.id }
    }

    fun getById(id: String): DistrictGkInfo? = byIdMap[id]

    fun byDivision(division: JharkhandDivision?): List<DistrictGkInfo> =
        if (division == null) allDistricts else allDistricts.filter { it.division == division }

    fun search(query: String, division: JharkhandDivision? = null): List<DistrictGkInfo> {
        val base = byDivision(division)
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return base
        return base.filter { d ->
            d.nameEn.lowercase().contains(trimmed) ||
                d.nameHi.lowercase().contains(trimmed) ||
                d.headquartersEn.lowercase().contains(trimmed) ||
                d.headquartersHi.lowercase().contains(trimmed) ||
                d.taglineEn.lowercase().contains(trimmed) ||
                d.taglineHi.lowercase().contains(trimmed) ||
                d.examHighlightEn.lowercase().contains(trimmed) ||
                d.examHighlightHi.lowercase().contains(trimmed) ||
                d.geographyNotesEn.any { it.lowercase().contains(trimmed) } ||
                d.historyNotesEn.any { it.lowercase().contains(trimmed) } ||
                d.geographyNotesHi.any { it.lowercase().contains(trimmed) } ||
                d.historyNotesHi.any { it.lowercase().contains(trimmed) }
        }
    }
}

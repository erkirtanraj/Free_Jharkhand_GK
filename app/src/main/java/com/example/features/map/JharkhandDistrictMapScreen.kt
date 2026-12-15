package com.example.features.map

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.AdMobManager
import com.example.core.LocalPdfExporter
import com.example.core.PdfStudyGenerator
import com.example.data.local.JharkhandDistrictCatalog
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.DistrictGkInfo
import com.example.models.JharkhandDivision
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppIconBadge
import com.example.widgets.LanguageSelectorPill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Interactive 24-District Map of Jharkhand.
 * - Compact screens: Full interactive vector map + division filter + searchable district chips +
 *   ModalBottomSheet displaying rich Geographical & Historical GK notes on tap.
 * - Expanded/Tablet screens (>= 760.dp): Side-by-side Supporting Pane layout with interactive map
 *   on the left and live-updating Geographical & Historical GK notes on the right.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JharkhandDistrictMapScreen(
    language: AppLanguage,
    adMobManager: AdMobManager? = null,
    onLanguageChange: (AppLanguage) -> Unit,
    onPracticeDistrictsGk: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val allDistricts = remember { JharkhandDistrictCatalog.allDistricts }
    var selectedDivision by remember { mutableStateOf<JharkhandDivision?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDistrict by remember {
        mutableStateOf(JharkhandDistrictCatalog.getById("ranchi") ?: allDistricts.first())
    }
    var showDetailSheet by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }
    var exportStatusMessage by remember { mutableStateOf<String?>(null) }

    val filteredDistricts = remember(selectedDivision, searchQuery) {
        JharkhandDistrictCatalog.search(query = searchQuery, division = selectedDivision)
    }
    val highlightedIds = remember(filteredDistricts) {
        filteredDistricts.map { it.id }.toSet()
    }

    fun selectDistrict(district: DistrictGkInfo, openSheetOnCompact: Boolean) {
        if (district.id != selectedDistrict.id) {
            exportStatusMessage = null
        }
        selectedDistrict = district
        if (openSheetOnCompact) {
            showDetailSheet = true
        }
    }

    fun stepDistrict(delta: Int) {
        val pool = if (filteredDistricts.isNotEmpty()) filteredDistricts else allDistricts
        val idx = pool.indexOfFirst { it.id == selectedDistrict.id }.takeIf { it >= 0 } ?: 0
        val nextIndex = (idx + delta + pool.size) % pool.size
        exportStatusMessage = null
        selectedDistrict = pool[nextIndex]
    }

    fun shareDistrictPdf(district: DistrictGkInfo) {
        scope.launch {
            isExportingPdf = true
            val fileResult = withContext(Dispatchers.IO) {
                runCatching { PdfStudyGenerator.ensureDistrictPdf(context, district, language) }
            }
            isExportingPdf = false
            fileResult.onSuccess { pdfFile ->
                runCatching {
                    context.startActivity(
                        LocalPdfExporter.createSharePdfIntent(
                            context = context,
                            pdfFile = pdfFile,
                            documentTitle = "${district.nameEn} District Geographical Summary"
                        )
                    )
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Unable to share district PDF.")
                }
            }.onFailure { err ->
                snackbarHostState.showSnackbar(err.message ?: "Unable to generate district PDF.")
            }
        }
    }

    fun exportDistrictPdf(district: DistrictGkInfo) {
        if (isExportingPdf) return
        scope.launch {
            isExportingPdf = true
            val result = withContext(Dispatchers.IO) {
                LocalPdfExporter.exportDistrictSummaryPdf(context, district, language)
            }
            isExportingPdf = false
            if (result.success) {
                val msg = StringsProvider.pickInline(
                    language,
                    "वॉटरमार्क सहित PDF सेव हुआ: ${result.displayLocation}",
                    "Watermarked PDF saved: ${result.displayLocation}"
                )
                exportStatusMessage = msg
                val action = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = StringsProvider.pickInline(language, "शेयर", "Share"),
                    duration = SnackbarDuration.Long
                )
                if (action == SnackbarResult.ActionPerformed) {
                    shareDistrictPdf(district)
                }
            } else {
                val errMsg = result.errorMessage ?: "Unable to export district summary PDF."
                exportStatusMessage = errMsg
                snackbarHostState.showSnackbar(errMsg)
            }
        }
    }

    val currentPositionLabel = remember(selectedDistrict, filteredDistricts) {
        val pool = if (filteredDistricts.isNotEmpty()) filteredDistricts else allDistricts
        val idx = pool.indexOfFirst { it.id == selectedDistrict.id }
        if (idx >= 0) "${idx + 1} / ${pool.size}" else "${allDistricts.indexOf(selectedDistrict) + 1} / ${allDistricts.size}"
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = StringsProvider.pickInline(
                                language,
                                "झारखंड जिला मानचित्र",
                                "Jharkhand District Map"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = StringsProvider.pickInline(
                                language,
                                "24 जिले • 5 प्रमंडल • भूगोल एवं इतिहास",
                                "24 Districts • 5 Divisions • Geo & History GK"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("district_map_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { exportDistrictPdf(selectedDistrict) },
                        enabled = !isExportingPdf,
                        modifier = Modifier.testTag("map_top_export_pdf_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Export selected district PDF",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    LanguageSelectorPill(
                        current = language,
                        onSelect = onLanguageChange,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .testTag("jharkhand_district_map_screen")
        ) {
            val isExpandedLayout = maxWidth >= 760.dp

            if (isExpandedLayout) {
                // Tablet / Foldable Side-by-Side Supporting Pane Layout
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        item {
                            DistrictSearchAndDivisionControls(
                                searchQuery = searchQuery,
                                onSearchQueryChange = { searchQuery = it },
                                selectedDivision = selectedDivision,
                                onSelectDivision = { selectedDivision = it },
                                language = language
                            )
                        }
                        item {
                            JharkhandMapCanvas(
                                allDistricts = allDistricts,
                                highlightedDistrictIds = highlightedIds,
                                selectedDistrictId = selectedDistrict.id,
                                language = language,
                                onDistrictTapped = { selectDistrict(it, openSheetOnCompact = false) }
                            )
                        }
                        item {
                            DistrictQuickChipsStrip(
                                districts = filteredDistricts,
                                selectedDistrictId = selectedDistrict.id,
                                language = language,
                                onSelect = { selectDistrict(it, openSheetOnCompact = false) }
                            )
                        }
                    }

                    // Right Supporting Pane with Live District GK Notes
                    Surface(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        AnimatedContent(
                            targetState = selectedDistrict,
                            label = "tablet_district_detail_transition"
                        ) { district ->
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp)
                            ) {
                                DistrictGkDetailContent(
                                    district = district,
                                    language = language,
                                    districtPositionLabel = currentPositionLabel,
                                    onPreviousDistrict = { stepDistrict(-1) },
                                    onNextDistrict = { stepDistrict(1) },
                                    onPracticeDistrictsGk = onPracticeDistrictsGk,
                                    isExportingPdf = isExportingPdf,
                                    exportStatusMessage = exportStatusMessage,
                                    onExportDistrictPdf = { exportDistrictPdf(district) },
                                    onShareDistrictPdf = { shareDistrictPdf(district) }
                                )
                            }
                        }
                    }
                }
            } else {
                // Compact Phone Layout: Interactive Map + Quick Preview + Searchable Chips + ModalBottomSheet
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        DistrictSearchAndDivisionControls(
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            selectedDivision = selectedDivision,
                            onSelectDivision = { selectedDivision = it },
                            language = language
                        )
                    }

                    item {
                        // Subtle hint pill inviting user to tap any district on the map
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = StringsProvider.pickInline(
                                    language,
                                    "किसी भी जिले पर टैप करें — ज़ूम के लिए पिंच करें",
                                    "Tap any district on the map for Geography & History GK • Pinch to zoom"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        JharkhandMapCanvas(
                            allDistricts = allDistricts,
                            highlightedDistrictIds = highlightedIds,
                            selectedDistrictId = selectedDistrict.id,
                            language = language,
                            onDistrictTapped = { selectDistrict(it, openSheetOnCompact = true) }
                        )
                    }

                    // Active District Quick Preview Card (opens full GK bottom sheet on tap)
                    item {
                        val accent = Color(selectedDistrict.division.accentHex)
                        AppBlockSurface(
                            accentColor = accent,
                            fillIntensity = 0.14f,
                            onClick = { showDetailSheet = true },
                            modifier = Modifier.testTag("selected_district_preview_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconBadge(
                                    icon = Icons.Filled.Map,
                                    contentDescription = selectedDistrict.nameEn,
                                    accentColor = accent
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when (language) {
                                            AppLanguage.HINDI -> selectedDistrict.nameHi
                                            AppLanguage.ENGLISH -> selectedDistrict.nameEn
                                            AppLanguage.BILINGUAL -> "${selectedDistrict.nameHi} • ${selectedDistrict.nameEn}"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when (language) {
                                            AppLanguage.HINDI -> selectedDistrict.taglineHi
                                            AppLanguage.ENGLISH -> selectedDistrict.taglineEn
                                            AppLanguage.BILINGUAL -> selectedDistrict.taglineEn
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = StringsProvider.pickInline(language, "नोट्स पढ़ें", "View GK"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Searchable 24-District Directory Chips
                    item {
                        DistrictQuickChipsStrip(
                            districts = filteredDistricts,
                            selectedDistrictId = selectedDistrict.id,
                            language = language,
                            onSelect = { selectDistrict(it, openSheetOnCompact = true) }
                        )
                    }
                }
            }
        }
    }

    if (showDetailSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDetailSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp)
            ) {
                DistrictGkDetailContent(
                    district = selectedDistrict,
                    language = language,
                    districtPositionLabel = currentPositionLabel,
                    onPreviousDistrict = { stepDistrict(-1) },
                    onNextDistrict = { stepDistrict(1) },
                    onPracticeDistrictsGk = {
                        showDetailSheet = false
                        onPracticeDistrictsGk()
                    },
                    isExportingPdf = isExportingPdf,
                    exportStatusMessage = exportStatusMessage,
                    onExportDistrictPdf = { exportDistrictPdf(selectedDistrict) },
                    onShareDistrictPdf = { shareDistrictPdf(selectedDistrict) }
                )
            }
        }
    }
}

@Composable
private fun DistrictSearchAndDivisionControls(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedDivision: JharkhandDivision?,
    onSelectDivision: (JharkhandDivision?) -> Unit,
    language: AppLanguage
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = StringsProvider.pickInline(
                        language,
                        "जिला, नदी, खनिज या विद्रोह खोजें (जैसे: बिरसा, गंगा, पारसनाथ)",
                        "Search district, river, mineral, or history (e.g., Birsa, Ganga, Mica)"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = "Search districts")
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("district_map_search_input")
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedDivision == null,
                    onClick = { onSelectDivision(null) },
                    label = {
                        Text(
                            StringsProvider.pickInline(language, "सभी 24 जिले", "All 24")
                        )
                    },
                    modifier = Modifier.testTag("division_chip_all")
                )
            }
            items(JharkhandDivision.entries, key = { it.key }) { division ->
                val accent = Color(division.accentHex)
                val isSelected = selectedDivision == division
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectDivision(if (isSelected) null else division) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                    },
                    label = {
                        Text(
                            text = if (language == AppLanguage.HINDI) division.titleHi else division.titleEn,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.18f),
                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.testTag("division_chip_${division.key}")
                )
            }
        }
    }
}

@Composable
private fun DistrictQuickChipsStrip(
    districts: List<DistrictGkInfo>,
    selectedDistrictId: String,
    language: AppLanguage,
    onSelect: (DistrictGkInfo) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = StringsProvider.pickInline(
                language,
                "जिला सूची (${districts.size}) — सीधे चुनें",
                "District Directory (${districts.size}) — Tap to Inspect"
            ),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (districts.isEmpty()) {
            Text(
                text = StringsProvider.pickInline(
                    language,
                    "इस खोज से कोई जिला मेल नहीं खाया।",
                    "No districts matched your search."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(districts, key = { it.id }) { district ->
                val isSelected = district.id == selectedDistrictId
                val accent = Color(district.division.accentHex)
                Surface(
                    modifier = Modifier
                        .clickable { onSelect(district) }
                        .testTag("district_chip_${district.id}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        accent
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                        }
                        Text(
                            text = when (language) {
                                AppLanguage.HINDI -> district.nameHi
                                AppLanguage.ENGLISH -> district.nameEn
                                AppLanguage.BILINGUAL -> "${district.nameEn} • ${district.nameHi}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

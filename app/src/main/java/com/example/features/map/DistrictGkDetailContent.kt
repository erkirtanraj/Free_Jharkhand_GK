package com.example.features.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.DistrictGkInfo
import com.example.ui.theme.AccentIndigo
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppIconBadge
import com.example.widgets.AppPrimaryButton
import com.example.widgets.AppSecondaryButton
import com.example.widgets.blockBorderColor
import com.example.widgets.blockFillColor

/**
 * Rich bilingual Geographical & Historical GK Notes view for a tapped Jharkhand district.
 * Reused inside both the phone ModalBottomSheet and the tablet side-by-side Supporting Pane.
 */
@Composable
fun DistrictGkDetailContent(
    district: DistrictGkInfo,
    language: AppLanguage,
    districtPositionLabel: String,
    onPreviousDistrict: () -> Unit,
    onNextDistrict: () -> Unit,
    onPracticeDistrictsGk: () -> Unit,
    isExportingPdf: Boolean = false,
    exportStatusMessage: String? = null,
    onExportDistrictPdf: () -> Unit = {},
    onShareDistrictPdf: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val divisionColor = Color(district.division.accentHex)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("district_detail_${district.id}"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header: District Name + Division & Capital Badges
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = divisionColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(divisionColor)
                        )
                        Text(
                            text = when (language) {
                                AppLanguage.HINDI -> district.division.titleHi
                                AppLanguage.ENGLISH -> "${district.division.titleEn} Division"
                                AppLanguage.BILINGUAL -> "${district.division.titleHi} • ${district.division.titleEn}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = divisionColor
                        )
                    }
                }
                if (district.isCapital) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = StringsProvider.pickInline(language, "★ राज्य राजधानी", "★ State Capital"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else if (district.isSubCapital) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = StringsProvider.pickInline(language, "● उपराजधानी", "● Sub-Capital"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = when (language) {
                    AppLanguage.HINDI -> district.nameHi
                    AppLanguage.ENGLISH -> district.nameEn
                    AppLanguage.BILINGUAL -> "${district.nameHi} (${district.nameEn})"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = when (language) {
                    AppLanguage.HINDI -> district.taglineHi
                    AppLanguage.ENGLISH -> district.taglineEn
                    AppLanguage.BILINGUAL -> "${district.taglineEn} • ${district.taglineHi}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Quick Facts Grid (Headquarters, Est. Year, Area — Strictly Identical Size & Justified)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
        ) {
            DistrictStatPill(
                icon = Icons.Filled.LocationCity,
                label = StringsProvider.pickInline(language, "मुख्यालय", "HQ"),
                value = when (language) {
                    AppLanguage.HINDI -> district.headquartersHi
                    AppLanguage.ENGLISH -> district.headquartersEn
                    AppLanguage.BILINGUAL -> district.headquartersEn
                },
                accent = divisionColor,
                modifier = Modifier.weight(1f)
            )
            DistrictStatPill(
                icon = Icons.Filled.CalendarMonth,
                label = StringsProvider.pickInline(language, "स्थापना", "Est."),
                value = district.establishedYear,
                accent = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            DistrictStatPill(
                icon = Icons.Filled.Straighten,
                label = StringsProvider.pickInline(language, "क्षेत्रफल", "Area"),
                value = "${district.areaSqKm} km²",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        // Bordering States Row (Indigo geographic-border fill)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = AppDesignTokens.BlockShape,
            color = blockFillColor(AccentIndigo, intensity = 0.12f),
            border = BorderStroke(AppDesignTokens.BlockBorderWidth, blockBorderColor(AccentIndigo, alpha = 0.34f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = null,
                    tint = AccentIndigo,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = StringsProvider.pickInline(
                        language,
                        "सीमावर्ती राज्य: ${district.borderingStatesHi}",
                        "Bordering States: ${district.borderingStatesEn}"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // JPSC / JSSC Must-Know Exam Highlight Callout
        AppBlockSurface(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = StringsProvider.pickInline(
                        language,
                        "JPSC / JSSC परीक्षा विशेष तथ्य",
                        "JPSC / JSSC Must-Know Fact"
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            if (language == AppLanguage.BILINGUAL) {
                Text(
                    text = district.examHighlightHi,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = district.examHighlightEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                )
            } else {
                Text(
                    text = if (language == AppLanguage.HINDI) district.examHighlightHi else district.examHighlightEn,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }

        // Geographical & Economic GK Notes Section
        DistrictGkNotesSectionCard(
            title = StringsProvider.pickInline(
                language,
                "भौगोलिक व आर्थिक सामान्य ज्ञान (Geography GK)",
                "Geographical & Economic GK Notes"
            ),
            icon = Icons.Filled.Terrain,
            accentColor = MaterialTheme.colorScheme.primary,
            notesHi = district.geographyNotesHi,
            notesEn = district.geographyNotesEn,
            language = language
        )

        // Historical, Cultural & Freedom Movement GK Notes Section
        DistrictGkNotesSectionCard(
            title = StringsProvider.pickInline(
                language,
                "ऐतिहासिक व सांस्कृतिक सामान्य ज्ञान (History GK)",
                "Historical & Cultural GK Notes"
            ),
            icon = Icons.Filled.HistoryEdu,
            accentColor = MaterialTheme.colorScheme.secondary,
            notesHi = district.historyNotesHi,
            notesEn = district.historyNotesEn,
            language = language
        )

        // Watermarked Offline PDF Export & Share Controls (Identical Size & Justified)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
            ) {
                AppSecondaryButton(
                    text = if (isExportingPdf) {
                        StringsProvider.pickInline(language, "PDF सेव हो रहा...", "Saving PDF...")
                    } else {
                        StringsProvider.pickInline(language, "PDF एक्सपोर्ट करें", "Export GK PDF")
                    },
                    onClick = onExportDistrictPdf,
                    enabled = !isExportingPdf,
                    leadingIcon = Icons.Filled.Download,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("district_export_pdf_btn")
                )
                AppSecondaryButton(
                    text = StringsProvider.pickInline(language, "PDF शेयर करें", "Share PDF"),
                    onClick = onShareDistrictPdf,
                    enabled = !isExportingPdf,
                    leadingIcon = Icons.Filled.Share,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("district_share_pdf_btn")
                )
            }
            if (exportStatusMessage != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("district_pdf_export_status"),
                    shape = AppDesignTokens.BlockShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = exportStatusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Prev / Next District Navigation + Practice Districts CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppSecondaryButton(
                text = StringsProvider.pickInline(language, "पिछला", "Prev"),
                onClick = onPreviousDistrict,
                leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
                modifier = Modifier
                    .weight(1f)
                    .testTag("district_prev_btn")
            )
            Text(
                text = districtPositionLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AppSecondaryButton(
                text = StringsProvider.pickInline(language, "अगला", "Next"),
                onClick = onNextDistrict,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                modifier = Modifier
                    .weight(1f)
                    .testTag("district_next_btn")
            )
        }

        AppPrimaryButton(
            text = StringsProvider.pickInline(
                language,
                "झारखंड के जिले — MCQ अभ्यास शुरू करें",
                "Practice Jharkhand Districts MCQs"
            ),
            onClick = onPracticeDistrictsGk,
            leadingIcon = Icons.Filled.Quiz,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("district_practice_mcq_btn")
        )
    }
}

@Composable
private fun DistrictStatPill(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(AppDesignTokens.CompactStatHeight),
        shape = AppDesignTokens.BlockShape,
        color = blockFillColor(accent, intensity = 0.14f),
        tonalElevation = 1.dp,
        border = BorderStroke(AppDesignTokens.BlockBorderWidth, blockBorderColor(accent, alpha = 0.36f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DistrictGkNotesSectionCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    notesHi: List<String>,
    notesEn: List<String>,
    language: AppLanguage
) {
    AppBlockSurface(
        accentColor = accentColor,
        fillIntensity = 0.09f
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconBadge(
                icon = icon,
                contentDescription = title,
                accentColor = accentColor,
                size = 36.dp,
                iconSize = 18.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(10.dp))

        val count = maxOf(notesHi.size, notesEn.size)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (index in 0 until count) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        when (language) {
                            AppLanguage.HINDI -> {
                                notesHi.getOrNull(index)?.let { hi ->
                                    Text(
                                        text = hi,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            AppLanguage.ENGLISH -> {
                                notesEn.getOrNull(index)?.let { en ->
                                    Text(
                                        text = en,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            AppLanguage.BILINGUAL -> {
                                notesHi.getOrNull(index)?.let { hi ->
                                    Text(
                                        text = hi,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                notesEn.getOrNull(index)?.let { en ->
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = en,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

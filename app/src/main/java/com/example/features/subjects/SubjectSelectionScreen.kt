package com.example.features.subjects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.AdMobManager
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.SubjectId
import com.example.models.SubjectMeta
import com.example.providers.MainUiState
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppFeatureBannerBlock
import com.example.widgets.AppIconBadge
import com.example.widgets.AppPrimaryButton
import com.example.widgets.AppSecondaryButton
import com.example.widgets.subjectIconFor

@Composable
fun SubjectSelectionScreen(
    uiState: MainUiState,
    adMobManager: AdMobManager? = null,
    onOpenDistrictMap: () -> Unit = {},
    onPracticeSubject: (SubjectId) -> Unit,
    onStartSubjectQuiz: (SubjectId) -> Unit,
    contentPadding: PaddingValues
) {
    val lang = uiState.preferences.language
    val strings = StringsProvider.forLanguage(lang)

    val layoutDirection = LocalLayoutDirection.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("subject_selection_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp,
            start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
            end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = strings.subjectsHeader,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = StringsProvider.pickInline(
                        lang,
                        "विषय चुनें और अभ्यास या समयबद्ध क्विज़ शुरू करें",
                        "Choose any Jharkhand subject to practice or launch a timed quiz"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "subjects_interactive_map_card") {
            AppFeatureBannerBlock(
                title = StringsProvider.pickInline(
                    lang,
                    "झारखंड जिला मानचित्र (24 जिले)",
                    "Interactive 24-District Map"
                ),
                subtitle = StringsProvider.pickInline(
                    lang,
                    "हर जिले का भूगोल व इतिहास नोट्स देखने के लिए टैप करें",
                    "Tap districts to study Geography & History GK notes"
                ),
                icon = Icons.Filled.Map,
                accentColor = MaterialTheme.colorScheme.primary,
                filledBadge = true,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                titleColor = MaterialTheme.colorScheme.onPrimaryContainer,
                subtitleColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                trailingIcon = Icons.Filled.ChevronRight,
                trailingTint = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onOpenDistrictMap,
                modifier = Modifier.testTag("subjects_district_map_card")
            )
        }

        items(uiState.subjects, key = { it.id.key }) { subject ->
            SubjectDetailCard(
                subject = subject,
                language = lang,
                onPractice = { onPracticeSubject(subject.id) },
                onQuiz = { onStartSubjectQuiz(subject.id) }
            )
        }
    }
}

@Composable
private fun SubjectDetailCard(
    subject: SubjectMeta,
    language: AppLanguage,
    onPractice: () -> Unit,
    onQuiz: () -> Unit
) {
    val accent = Color(subject.accentHex)
    val progress = if (subject.totalQuestions > 0) {
        (subject.masteredQuestions.toFloat() / subject.totalQuestions.toFloat()).coerceIn(0f, 1f)
    } else 0f

    AppBlockSurface(
        accentColor = accent,
        fillIntensity = 0.11f,
        modifier = Modifier.testTag("subject_card_${subject.id.key}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconBadge(
                icon = subjectIconFor(subject.id),
                contentDescription = subject.titleEn,
                accentColor = accent
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (language) {
                        AppLanguage.HINDI -> subject.titleHi
                        AppLanguage.ENGLISH -> subject.titleEn
                        AppLanguage.BILINGUAL -> "${subject.titleHi} • ${subject.titleEn}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (language) {
                        AppLanguage.HINDI -> subject.subtitleHi
                        AppLanguage.ENGLISH -> subject.subtitleEn
                        AppLanguage.BILINGUAL -> subject.subtitleEn
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${subject.masteredQuestions} / ${subject.totalQuestions} Mastered",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = accent.copy(alpha = 0.20f)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
        ) {
            AppSecondaryButton(
                text = "Practice",
                onClick = onPractice,
                leadingIcon = Icons.Filled.Quiz,
                modifier = Modifier
                    .weight(1f)
                    .testTag("practice_btn_${subject.id.key}")
            )
            AppPrimaryButton(
                text = "Start Quiz",
                onClick = onQuiz,
                leadingIcon = Icons.Filled.PlayArrow,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quiz_btn_${subject.id.key}")
            )
        }
    }
}

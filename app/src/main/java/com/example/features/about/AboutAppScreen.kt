package com.example.features.about

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppConfig
import com.example.localization.StringsProvider
import com.example.models.AppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutAppScreen(
    language: AppLanguage,
    totalQuestions: Int,
    totalNotes: Int,
    onBack: () -> Unit
) {
    val strings = StringsProvider.forLanguage(language)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.aboutTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag("about_app_screen"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.size(88.dp),
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 4.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_jharkhand_gk_fg_1795108347617),
                    contentDescription = "Jharkhand GK logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.clip(RoundedCornerShape(22.dp))
                )
            }

            Text(
                text = "Jharkhand GK – झारखंड सामान्य ज्ञान",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Version ${AppConfig.APP_VERSION} • Phase 1 Completely Offline Edition",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            AboutInfoCard(
                title = "Exam Coverage & Offline Engine",
                body = "Built specifically for JPSC Prelims (Paper-II), JSSC CGL, JTET, Jharkhand Police, and State Secretariat aspirants. Contains $totalQuestions verified bilingual MCQs across 8 core Jharkhand domains and $totalNotes topic-wise offline study guides with a built-in local PDF viewer."
            )

            AboutInfoCard(
                title = "Zero Backend & Privacy First",
                body = "No registration, login, or server account is required. All quiz attempts, bookmarks, daily streaks, language choices, and theme settings remain strictly on your device via local SharedPreferences."
            )

            AboutInfoCard(
                title = "Responsible AdMob Integration",
                body = "Powered by Google Mobile Ads SDK with UMP consent support, strict frequency caps, clear 'Sponsored • Ad' distinction, and a hard guarantee that ads are never displayed during active quizzes or mock tests."
            )

            AboutInfoCard(
                title = "Phase 2 Ready Modular Architecture",
                body = "Questions, study notes, and user progress are decoupled behind clean Repository interfaces (QuestionRepository, StudyRepository, UserProgressRepository) so future cloud sync or live current-affairs feeds can be plugged in without rewriting screens."
            )

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Johar Jharkhand • जोहार झारखंड",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AboutInfoCard(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

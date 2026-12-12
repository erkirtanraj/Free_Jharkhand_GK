package com.example.features.about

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
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentTeal
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppDesignTokens

import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.filled.Email
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.widgets.AppSecondaryButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutAppScreen(
    language: AppLanguage,
    totalQuestions: Int,
    totalNotes: Int,
    onBack: () -> Unit
) {
    val strings = StringsProvider.forLanguage(language)
    val context = LocalContext.current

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
            verticalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
        ) {
            Surface(
                modifier = Modifier.size(88.dp),
                shape = AppDesignTokens.BlockShape,
                shadowElevation = 2.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_jharkhand_gk_fg_1795108347617),
                    contentDescription = "Jharkhand GK logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.clip(AppDesignTokens.BlockShape)
                )
            }

            Text(
                text = "Free Jharkhand GK – झारखंड सामान्य ज्ञान",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Version ${AppConfig.APP_VERSION} • ${AppConfig.DEVELOPER_NAME}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            AboutInfoCard(
                title = "Exam Coverage & Offline-First Engine",
                body = "Designed for JPSC Prelims (Paper-II), JSSC CGL, JTET, Jharkhand Police, and State Secretariat aspirants. Includes $totalQuestions active bilingual (Hindi & English) MCQs and $totalNotes offline study guides with a built-in local PDF viewer.",
                accentColor = MaterialTheme.colorScheme.primary
            )

            AboutInfoCard(
                title = "Google Sheets / CSV Sync & Local Data Safety",
                body = "Works completely offline with bundled questions and local progress storage. Optional HTTPS Google Sheets / CSV sync validates rows before caching and never overwrites a valid offline database with empty or invalid data.",
                accentColor = AccentIndigo
            )

            AboutInfoCard(
                title = "Privacy & Offline Watermarked PDFs",
                body = "No account or login is required. Bookmarks, quiz history, and exported watermarked study & district PDF summaries remain securely on your device.",
                accentColor = AccentTeal
            )

            AboutInfoCard(
                title = "Developer & Support",
                body = "Published and maintained by ${AppConfig.DEVELOPER_NAME}. For corrections, feedback, or privacy inquiries, contact ${AppConfig.SUPPORT_EMAIL}.",
                accentColor = MaterialTheme.colorScheme.secondary
            )

            AppSecondaryButton(
                text = "Contact ${AppConfig.DEVELOPER_NAME}",
                onClick = {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:${AppConfig.SUPPORT_EMAIL}")
                        putExtra(Intent.EXTRA_SUBJECT, "Free Jharkhand GK v${AppConfig.APP_VERSION} Inquiry")
                    }
                    runCatching { context.startActivity(intent) }
                },
                leadingIcon = Icons.Filled.Email,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_contact_btn")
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
private fun AboutInfoCard(
    title: String,
    body: String,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    AppBlockSurface(
        accentColor = accentColor,
        fillIntensity = 0.11f
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

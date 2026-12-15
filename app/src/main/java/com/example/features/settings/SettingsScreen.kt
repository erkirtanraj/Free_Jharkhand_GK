package com.example.features.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppConfig
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.AppThemeMode
import com.example.models.QuestionSection
import com.example.providers.MainUiState
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentRoyalPlum
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.WrongRed
import com.example.widgets.AppBlockSurface
import com.example.widgets.AppCompactBlockTile
import com.example.widgets.AppDesignTokens
import com.example.widgets.AppIconBadge
import com.example.widgets.AppPrimaryButton
import com.example.widgets.AppSecondaryButton
import com.example.widgets.MetricChipTile
import com.example.widgets.blockBorderColor
import com.example.widgets.blockFillColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    canRequestAds: Boolean = false,
    isPrivacyOptionsRequired: Boolean = false,
    onOpenPrivacyOptions: ((String) -> Unit) -> Unit = {},
    onOpenBookmarks: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onNegativeMarkingChange: (Boolean) -> Unit,
    onSaveSyncUrl: (String) -> Boolean,
    onSyncNow: ((String) -> Unit) -> Unit,
    onImportCsv: (String, (String) -> Unit) -> Unit,
    onResetProgress: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit
) {
    val lang = uiState.preferences.language
    val strings = StringsProvider.forLanguage(lang)
    val context = LocalContext.current
    var showResetDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var syncUrlDraft by remember(uiState.syncState.remoteBaseUrl) {
        mutableStateOf(uiState.syncState.remoteBaseUrl)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val csvText = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val out = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        val maxBytes = 15 * 1024 * 1024
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            total += read
                            if (total > maxBytes) {
                                throw IllegalStateException("Spreadsheet exceeds 15 MB limit.")
                            }
                            out.write(buffer, 0, read)
                        }
                        out.toString(Charsets.UTF_8.name())
                    }
                }.getOrNull()
            }
            if (csvText.isNullOrBlank()) {
                snackbarHostState.showSnackbar("Unable to read selected CSV spreadsheet.")
            } else {
                onImportCsv(csvText) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(strings.settingsTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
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
                .consumeWindowInsets(innerPadding)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag("settings_screen"),
            verticalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
        ) {
            // Streak, Accuracy & Solved Stats Strip (Moved from Home Screen)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_stats_strip"),
                horizontalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
            ) {
                MetricChipTile(
                    icon = Icons.Filled.LocalFireDepartment,
                    value = "${uiState.progress.currentStreakDays}",
                    label = strings.streakLabel,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                MetricChipTile(
                    icon = Icons.Filled.TrackChanges,
                    value = "${uiState.overallAccuracyPercent}%",
                    label = strings.accuracyLabel,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricChipTile(
                    icon = Icons.Filled.CheckCircle,
                    value = "${uiState.totalSolved}",
                    label = strings.solvedLabel,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Bookmarks & Quiz History Shortcuts (Moved from Home Screen)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppDesignTokens.BlockSpacing)
            ) {
                AppCompactBlockTile(
                    title = "${strings.bookmarksTitle} (${uiState.progress.bookmarkedQuestionIds.size})",
                    icon = Icons.Filled.Bookmark,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenBookmarks,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_bookmarks_chip")
                )
                AppCompactBlockTile(
                    title = "${strings.historyTitle} (${uiState.progress.quizHistory.size})",
                    icon = Icons.Filled.History,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = onOpenHistory,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_history_chip")
                )
            }

            // Excel Question Bank Quick Sync Status Card (Moved from Home Screen)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppDesignTokens.MetricTileHeight)
                    .testTag("settings_sync_status_card"),
                shape = AppDesignTokens.BlockShape,
                color = blockFillColor(AccentIndigo, intensity = 0.13f),
                tonalElevation = 1.dp,
                border = BorderStroke(
                    AppDesignTokens.BlockBorderWidth,
                    blockBorderColor(AccentIndigo, alpha = 0.36f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconBadge(
                            icon = Icons.Filled.CloudDone,
                            contentDescription = "Question bank status",
                            accentColor = AccentIndigo
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Excel Bank v${uiState.syncState.localVersion} • ${uiState.allQuestions.size} Active Qs",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = uiState.syncState.statusMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onSyncNow { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        },
                        enabled = !uiState.syncState.isSyncing,
                        modifier = Modifier.testTag("settings_quick_sync_btn")
                    ) {
                        if (uiState.syncState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Sync,
                                contentDescription = "Sync question bank",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Language Block
            SettingsSectionCard(
                title = strings.languageSetting,
                icon = Icons.Filled.Language,
                accentColor = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        AppLanguage.BILINGUAL to "Bilingual",
                        AppLanguage.HINDI to "हिन्दी",
                        AppLanguage.ENGLISH to "English"
                    ).forEach { (option, label) ->
                        FilterChip(
                            selected = uiState.preferences.language == option,
                            onClick = { onLanguageChange(option) },
                            label = { Text(label) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lang_${option.key}")
                        )
                    }
                }
            }

            // Theme Block
            SettingsSectionCard(
                title = strings.themeSetting,
                icon = Icons.Filled.DarkMode,
                accentColor = AccentRoyalPlum
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        AppThemeMode.SYSTEM to "System",
                        AppThemeMode.LIGHT to "Light",
                        AppThemeMode.DARK to "Dark"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = uiState.preferences.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            label = { Text(label) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_${mode.key}")
                        )
                    }
                }
            }

            // Negative Marking Default Block
            SettingsSectionCard(
                title = "Exam Scoring",
                icon = Icons.AutoMirrored.Filled.Rule,
                accentColor = MaterialTheme.colorScheme.tertiary
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.negativeMarkingOn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Deduct 0.5 marks for wrong answers in timed quizzes & mock tests.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.preferences.negativeMarkingEnabled,
                        onCheckedChange = onNegativeMarkingChange,
                        modifier = Modifier.testTag("settings_negative_switch")
                    )
                }
            }

            // Excel Question Bank Sync Block
            SettingsSectionCard(
                title = "Excel Question Bank Sync",
                icon = Icons.Filled.CloudSync,
                accentColor = AccentIndigo
            ) {
                val gkCount = uiState.sectionCounts[QuestionSection.JHARKHAND_GK] ?: 0
                val pyqCount = uiState.sectionCounts[QuestionSection.HISTORY_PYQ] ?: 0
                val dailyCount = uiState.sectionCounts[QuestionSection.DAILY_QUESTION] ?: 0
                val examCount = uiState.sectionCounts[QuestionSection.EXAM_TYPE] ?: 0

                Text(
                    text = "Local Version: v${uiState.syncState.localVersion}" +
                        if (uiState.syncState.lastUpdatedDate.isNotBlank()) {
                            " • Updated ${uiState.syncState.lastUpdatedDate}"
                        } else "",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Active Sheets: GK ($gkCount) • History PYQ ($pyqCount) • Daily ($dailyCount) • Exam Wise ($examCount)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = uiState.syncState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (!uiState.syncState.lastError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = uiState.syncState.lastError,
                        style = MaterialTheme.typography.bodySmall,
                        color = WrongRed
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = syncUrlDraft,
                    onValueChange = { syncUrlDraft = it },
                    label = { Text("Spreadsheet CSV / Firebase Hosting URL (HTTPS)") },
                    placeholder = { Text("https://docs.google.com/spreadsheets/.../export?format=csv") },
                    singleLine = true,
                    shape = AppDesignTokens.ButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_sync_url_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppSecondaryButton(
                        text = "Save URL",
                        onClick = {
                            val saved = onSaveSyncUrl(syncUrlDraft)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (saved) {
                                        "Sync URL saved."
                                    } else {
                                        "Enter a valid public https:// URL (or leave empty for offline mode)."
                                    }
                                )
                            }
                        },
                        leadingIcon = Icons.Filled.Save,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_save_url_btn")
                    )
                    AppPrimaryButton(
                        text = "Sync Now",
                        onClick = {
                            onSyncNow { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        },
                        leadingIcon = Icons.Filled.Sync,
                        isLoading = uiState.syncState.isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_sync_now_btn")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                AppSecondaryButton(
                    text = "Import Local Spreadsheet (.csv)",
                    onClick = {
                        csvPickerLauncher.launch(
                            arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")
                        )
                    },
                    leadingIcon = Icons.Filled.UploadFile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_import_csv_btn")
                )
            }

            // Privacy, AdMob & UMP Consent Block
            SettingsSectionCard(
                title = strings.privacyPolicySetting,
                icon = Icons.Filled.PrivacyTip,
                accentColor = AccentTeal
            ) {
                Text(
                    text = "Free Jharkhand GK requires no account or login. Your quiz progress, bookmarks, and preferences stay locally on your device. Non-intrusive Google AdMob ads help keep the question bank free and respect your Google UMP privacy consent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (canRequestAds) {
                        "Ad Consent Status: Active (UMP Verified)"
                    } else {
                        "Ad Consent Status: Ads Paused / Pending Consent"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (isPrivacyOptionsRequired) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AppSecondaryButton(
                        text = "Manage Ad Privacy Options",
                        onClick = {
                            onOpenPrivacyOptions { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        },
                        leadingIcon = Icons.Filled.PrivacyTip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_privacy_options_btn")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                AppSecondaryButton(
                    text = "View Privacy Policy",
                    onClick = { showPrivacyPolicyDialog = true },
                    leadingIcon = Icons.Filled.Policy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_privacy_policy_btn")
                )
            }

            // Support & Feedback Block (AK Infotek Services)
            SettingsSectionCard(
                title = "Support & Feedback",
                icon = Icons.Filled.Email,
                accentColor = MaterialTheme.colorScheme.secondary
            ) {
                Text(
                    text = "Developed by ${AppConfig.DEVELOPER_NAME}. Report content issues, suggest new Jharkhand GK topics, or request support.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                AppSecondaryButton(
                    text = "Contact Developer (${AppConfig.SUPPORT_EMAIL})",
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:${AppConfig.SUPPORT_EMAIL}")
                            putExtra(Intent.EXTRA_SUBJECT, "Free Jharkhand GK v${AppConfig.APP_VERSION} Feedback")
                        }
                        val opened = runCatching { context.startActivity(intent); true }.getOrDefault(false)
                        if (!opened) {
                            scope.launch { snackbarHostState.showSnackbar("Email us at ${AppConfig.SUPPORT_EMAIL}") }
                        }
                    },
                    leadingIcon = Icons.Filled.Email,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_contact_dev_btn")
                )
            }

            // About App Block
            AppBlockSurface(
                accentColor = AccentIndigo,
                fillIntensity = 0.11f,
                onClick = onOpenAbout,
                modifier = Modifier.testTag("settings_about_row")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconBadge(
                        icon = Icons.Filled.Info,
                        contentDescription = null,
                        accentColor = AccentIndigo,
                        size = AppDesignTokens.IconBadgeSmallSize,
                        iconSize = 18.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.aboutTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Version ${AppConfig.APP_VERSION} • ${AppConfig.DEVELOPER_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Reset Local Progress Block (Danger Red semantic fill)
            AppBlockSurface(
                accentColor = WrongRed,
                fillIntensity = 0.12f,
                onClick = { showResetDialog = true },
                modifier = Modifier.testTag("settings_reset_progress_row")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconBadge(
                        icon = Icons.Filled.DeleteForever,
                        contentDescription = null,
                        accentColor = WrongRed,
                        size = AppDesignTokens.IconBadgeSmallSize,
                        iconSize = 18.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.resetProgress,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = WrongRed
                        )
                        Text(
                            text = "Clears quiz history, streak, accuracy stats & bookmarks from this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicyDialog = false },
            title = { Text("Privacy Policy — Free Jharkhand GK") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Developer: ${AppConfig.DEVELOPER_NAME} (${AppConfig.SUPPORT_EMAIL})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "1. No Developer Account Required: AK Infotek Services does not require registration, login, or collection of your name, email, or phone number on our servers.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "2. Local Offline Storage: Quiz attempts, bookmarks, reported questions, language, and theme preferences are stored strictly on your device.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "3. Optional Question Sync: When you configure a public HTTPS CSV/JSON URL in Settings, the app fetches question updates over HTTPS and validates them locally without uploading personal data.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "4. Advertising & Consent (Google AdMob & UMP): This app displays ads via Google AdMob (App Open, Banner, Interstitial, Native, Rewarded, and Rewarded Interstitial). Ads are strictly gated by Google's User Messaging Platform (UMP). Where applicable, you can review or withdraw ad consent anytime via Settings → Manage Ad Privacy Options.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyPolicyDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset All Local Progress?") },
            text = { Text("All locally saved quiz attempts, streak counts, and bookmarks will be permanently cleared.") },
            confirmButton = {
                AppPrimaryButton(
                    text = "Reset",
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                        scope.launch { snackbarHostState.showSnackbar("Local progress reset.") }
                    },
                    containerColor = WrongRed
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    shape = AppDesignTokens.ButtonShape
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    AppBlockSurface(
        accentColor = accentColor,
        fillIntensity = 0.10f
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconBadge(
                icon = icon,
                contentDescription = title,
                accentColor = accentColor,
                size = AppDesignTokens.IconBadgeSmallSize,
                iconSize = 18.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

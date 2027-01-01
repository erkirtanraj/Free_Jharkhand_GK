package com.example.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.core.AppConfig
import com.example.data.local.DomainJsonCodec
import com.example.models.Question
import com.example.models.QuestionBankVersionManifest
import com.example.models.QuestionSyncState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL

/**
 * Abstraction for fetching JSON strings from Firebase Hosting / Storage so unit & Robolectric tests
 * can test the full versioned sync -> validation -> offline cache pipeline deterministically.
 */
interface RemoteQuestionFetcher {
    suspend fun fetchText(urlString: String): String
}

class HttpsQuestionFetcher : RemoteQuestionFetcher {
    override suspend fun fetchText(urlString: String): String = withContext(Dispatchers.IO) {
        var currentUrl = UrlSecurityValidator.validateHttpsSyncUrl(urlString)
            ?: throw IllegalArgumentException("Only valid public HTTPS URLs are allowed for question sync.")

        repeat(MAX_REDIRECTS + 1) { hop ->
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json, text/csv, text/plain")
                setRequestProperty("Cache-Control", "no-cache")
            }

            try {
                val status = conn.responseCode
                if (status in 301..308 && status != 304) {
                    if (hop >= MAX_REDIRECTS) {
                        throw IllegalStateException("Too many redirects while fetching spreadsheet.")
                    }
                    val location = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirect missing Location header.")
                    val resolved = runCatching { URI(currentUrl).resolve(location).toString() }.getOrNull()
                        ?: throw IllegalArgumentException("Invalid redirect URL.")
                    currentUrl = UrlSecurityValidator.validateHttpsSyncUrl(resolved)
                        ?: throw IllegalArgumentException("Redirect target is not a valid public HTTPS URL.")
                } else if (status !in 200..299) {
                    throw IllegalStateException("Sync server returned HTTP $status")
                } else {
                    return@withContext conn.inputStream.use { input ->
                        val out = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            total += read
                            if (total > MAX_PAYLOAD_BYTES) {
                                throw IllegalStateException("Response exceeds maximum allowed payload size.")
                            }
                            out.write(buffer, 0, read)
                        }
                        out.toString(Charsets.UTF_8.name())
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Unable to fetch remote spreadsheet.")
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val MAX_PAYLOAD_BYTES = 30 * 1024 * 1024 // 30 MB
        private const val MAX_REDIRECTS = 3
    }
}

object UrlSecurityValidator {
    private val SAFE_JSON_FILENAME = Regex("^[a-z0-9_]+\\.json$")

    fun isSafeJsonFilename(filename: String): Boolean = SAFE_JSON_FILENAME.matches(filename)

    /**
     * Validates a remote sync URL:
     * - Must use https:// scheme
     * - Must have a non-empty public hostname (blocks localhost, loopback, private & link-local IPs)
     */
    fun validateHttpsSyncUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase() ?: return null
        if (host.isBlank() || host == "localhost" || host.endsWith(".local")) return null

        // Block literal loopback/private/link-local IPs
        if (host.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$")) || host.contains(":")) {
            val addr = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return null
            if (addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress || addr.isAnyLocalAddress) {
                return null
            }
        }
        return trimmed
    }

    /**
     * Detects whether the user entered a direct CSV spreadsheet link (e.g., Google Sheets
     * published/export CSV link or a hosted .csv file) vs. a Firebase Hosting JSON directory.
     */
    fun isSpreadsheetCsvUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.endsWith(".csv") ||
            lower.contains("output=csv") ||
            lower.contains("format=csv") ||
            (lower.contains("docs.google.com/spreadsheets") && lower.contains("csv"))
    }
}

sealed class SyncCheckResult {
    data class Updated(val newVersion: Int, val questionCount: Int) : SyncCheckResult()
    data class UpToDate(val currentVersion: Int) : SyncCheckResult()
    data class SkippedOfflineOrUnconfigured(val reason: String) : SyncCheckResult()
    data class Failed(val errorMessage: String) : SyncCheckResult()
}

/**
 * Manages Excel-published question bank synchronization from Firebase Hosting / Storage:
 * - Reads remote `version.json`
 * - Compares remote version vs local cached version
 * - Downloads only when newer (or forced)
 * - Validates every question record (ACTIVE status, 4 options, valid answer index, unique ID)
 * - Writes atomically to local `filesDir/question_bank_cache/` for 100% offline access
 */
class QuestionSyncManager(
    private val context: Context,
    private val fetcher: RemoteQuestionFetcher = HttpsQuestionFetcher()
) {
    private val prefs = context.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)
    private val manifestAdapter = DomainJsonCodec.manifestAdapter
    private val questionListAdapter = DomainJsonCodec.questionListAdapter

    val cacheDir: File
        get() = File(context.filesDir, CACHE_DIR_NAME).apply { mkdirs() }

    private val _syncState = MutableStateFlow(loadInitialState())
    val syncState: StateFlow<QuestionSyncState> = _syncState.asStateFlow()

    fun setRemoteBaseUrl(url: String): Boolean {
        val cleaned = url.trim().trimEnd('/')
        if (cleaned.isEmpty()) {
            prefs.edit().remove(KEY_REMOTE_BASE_URL).apply()
            _syncState.value = _syncState.value.copy(
                remoteBaseUrl = "",
                statusMessage = "Using bundled offline Excel bank",
                lastError = null
            )
            return true
        }
        val validated = UrlSecurityValidator.validateHttpsSyncUrl(cleaned) ?: return false
        prefs.edit().putString(KEY_REMOTE_BASE_URL, validated).apply()
        _syncState.value = _syncState.value.copy(
            remoteBaseUrl = validated,
            statusMessage = "Firebase Hosting URL saved",
            lastError = null
        )
        return true
    }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun syncIfNeeded(force: Boolean = false, skipConnectivityCheck: Boolean = false): SyncCheckResult {
        val baseUrl = _syncState.value.remoteBaseUrl.trim()
        if (baseUrl.isEmpty() || baseUrl.contains("YOUR_FIREBASE_PROJECT_ID")) {
            val msg = "Offline mode — configure Firebase Hosting URL in Settings to sync remote Excel updates"
            _syncState.value = _syncState.value.copy(isSyncing = false, statusMessage = msg, lastError = null)
            return SyncCheckResult.SkippedOfflineOrUnconfigured(msg)
        }

        if (!skipConnectivityCheck && !isNetworkAvailable()) {
            val msg = "No internet connection — using cached offline questions (v${_syncState.value.localVersion})"
            _syncState.value = _syncState.value.copy(isSyncing = false, statusMessage = msg, lastError = null)
            return SyncCheckResult.SkippedOfflineOrUnconfigured(msg)
        }

        _syncState.value = _syncState.value.copy(
            isSyncing = true,
            statusMessage = if (UrlSecurityValidator.isSpreadsheetCsvUrl(baseUrl)) {
                "Fetching questions from remote CSV spreadsheet..."
            } else {
                "Checking version.json for updated questions..."
            },
            lastError = null
        )

        return try {
            if (UrlSecurityValidator.isSpreadsheetCsvUrl(baseUrl)) {
                val csvPayload = fetcher.fetchText(baseUrl)
                return importCsvSpreadsheet(
                    csvText = csvPayload,
                    sourceLabel = "Remote Spreadsheet Sync"
                )
            }

            val versionUrl = "$baseUrl/version.json"
            val manifestJson = fetcher.fetchText(versionUrl)
            val remoteManifest = manifestAdapter.fromJson(manifestJson)
                ?: throw IllegalStateException("Malformed version.json payload")

            val currentVersion = _syncState.value.localVersion
            val hasCacheFiles = REQUIRED_SECTION_FILES.values.all { File(cacheDir, it).exists() }

            if (!force && hasCacheFiles && remoteManifest.version <= currentVersion) {
                val now = System.currentTimeMillis()
                prefs.edit().putLong(KEY_LAST_SYNCED_MILLIS, now).apply()
                _syncState.value = _syncState.value.copy(
                    isSyncing = false,
                    lastSyncedAtMillis = now,
                    statusMessage = "Question bank is up to date (v$currentVersion)",
                    lastError = null
                )
                return SyncCheckResult.UpToDate(currentVersion)
            }

            // Download & validate all 4 sheet JSON files before replacing local cache atomically
            val validatedByFile = linkedMapOf<String, List<Question>>()
            val seenIds = hashSetOf<String>()

            for ((sectionKey, defaultFilename) in REQUIRED_SECTION_FILES) {
                val remoteFilename = remoteManifest.files[sectionKey] ?: defaultFilename
                if (!UrlSecurityValidator.isSafeJsonFilename(remoteFilename)) {
                    throw IllegalArgumentException("Invalid filename '$remoteFilename' in version.json")
                }
                val fileJson = fetcher.fetchText("$baseUrl/$remoteFilename")
                val parsed = questionListAdapter.fromJson(fileJson)
                    ?: throw IllegalStateException("Malformed JSON in $remoteFilename")

                val validQuestions = parsed.filter { q ->
                    q.id.isNotBlank() &&
                        q.isActive &&
                        q.optionsHi.size == 4 &&
                        q.optionsEn.size == 4 &&
                        q.correctIndex in 0..3 &&
                        seenIds.add(q.id)
                }.map { q ->
                    if (q.section.isBlank()) q.copy(section = sectionKey) else q
                }
                validatedByFile[defaultFilename] = validQuestions
            }

            val totalValid = validatedByFile.values.sumOf { it.size }
            if (totalValid == 0) {
                throw IllegalStateException("Downloaded question bank contained 0 valid ACTIVE questions.")
            }

            // Atomic commit to local offline cache directory
            withContext(Dispatchers.IO) {
                val dir = cacheDir
                // Clear standalone CSV cache when syncing full 4-sheet Firebase Hosting JSON bundle
                File(dir, CACHED_SPREADSHEET_CSV).delete()
                for ((filename, questions) in validatedByFile) {
                    val tmpFile = File(dir, "$filename.tmp")
                    val targetFile = File(dir, filename)
                    tmpFile.writeText(questionListAdapter.toJson(questions), Charsets.UTF_8)
                    if (targetFile.exists()) targetFile.delete()
                    if (!tmpFile.renameTo(targetFile)) {
                        tmpFile.copyTo(targetFile, overwrite = true)
                        tmpFile.delete()
                    }
                }
                val versionTmp = File(dir, "version.json.tmp")
                val versionTarget = File(dir, "version.json")
                versionTmp.writeText(manifestAdapter.toJson(remoteManifest), Charsets.UTF_8)
                if (versionTarget.exists()) versionTarget.delete()
                if (!versionTmp.renameTo(versionTarget)) {
                    versionTmp.copyTo(versionTarget, overwrite = true)
                    versionTmp.delete()
                }
            }

            val now = System.currentTimeMillis()
            prefs.edit()
                .putInt(KEY_LOCAL_VERSION, remoteManifest.version)
                .putString(KEY_LAST_UPDATED_DATE, remoteManifest.last_updated)
                .putLong(KEY_LAST_SYNCED_MILLIS, now)
                .putBoolean(KEY_HAS_REMOTE_CACHE, true)
                .apply()

            _syncState.value = _syncState.value.copy(
                localVersion = remoteManifest.version,
                lastUpdatedDate = remoteManifest.last_updated,
                lastSyncedAtMillis = now,
                isUsingRemoteCache = true,
                isSyncing = false,
                statusMessage = "Synced v${remoteManifest.version} ($totalValid active questions saved offline)",
                lastError = null
            )

            SyncCheckResult.Updated(remoteManifest.version, totalValid)
        } catch (e: Exception) {
            val errMsg = e.message ?: "Unable to sync question bank"
            _syncState.value = _syncState.value.copy(
                isSyncing = false,
                statusMessage = "Offline cache active (v${_syncState.value.localVersion})",
                lastError = errMsg
            )
            SyncCheckResult.Failed(errMsg)
        }
    }

    /**
     * Validates and atomically caches a CSV spreadsheet (from remote Google Sheets/HTTPS CSV
     * or user-picked local CSV file) for instant offline question fetching.
     */
    suspend fun importCsvSpreadsheet(
        csvText: String,
        sourceLabel: String = "Imported CSV Spreadsheet"
    ): SyncCheckResult {
        return try {
            val parsed = SpreadsheetCsvParser.parseQuestions(csvText)
            if (parsed.isEmpty()) {
                val err = "No valid ACTIVE questions found in CSV spreadsheet."
                _syncState.value = _syncState.value.copy(isSyncing = false, lastError = err)
                return SyncCheckResult.Failed(err)
            }

            withContext(Dispatchers.IO) {
                val dir = cacheDir
                val tmp = File(dir, "$CACHED_SPREADSHEET_CSV.tmp")
                val target = File(dir, CACHED_SPREADSHEET_CSV)
                tmp.writeText(csvText, Charsets.UTF_8)
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
            }

            val nextVersion = _syncState.value.localVersion + 1
            val now = System.currentTimeMillis()
            val today = com.example.core.DateUtils.todayKey()

            prefs.edit()
                .putInt(KEY_LOCAL_VERSION, nextVersion)
                .putString(KEY_LAST_UPDATED_DATE, today)
                .putLong(KEY_LAST_SYNCED_MILLIS, now)
                .putBoolean(KEY_HAS_REMOTE_CACHE, true)
                .apply()

            _syncState.value = _syncState.value.copy(
                localVersion = nextVersion,
                lastUpdatedDate = today,
                lastSyncedAtMillis = now,
                isUsingRemoteCache = true,
                isSyncing = false,
                statusMessage = "$sourceLabel: ${parsed.size} active questions cached offline (v$nextVersion)",
                lastError = null
            )
            SyncCheckResult.Updated(nextVersion, parsed.size)
        } catch (e: Exception) {
            val err = e.message ?: "Failed to import CSV spreadsheet"
            _syncState.value = _syncState.value.copy(isSyncing = false, lastError = err)
            SyncCheckResult.Failed(err)
        }
    }

    private fun loadInitialState(): QuestionSyncState = runCatching {
        val bundledManifest = runCatching {
            context.assets.open("question_bank/version.json").bufferedReader().use {
                manifestAdapter.fromJson(it.readText())
            }
        }.getOrNull()

        val bundledVersion = bundledManifest?.version ?: 1
        val cachedCsvFile = File(cacheDir, CACHED_SPREADSHEET_CSV)
        val cachedJsonFile = File(cacheDir, "jharkhand_gk.json")
        val hasCachedFiles = runCatching { cachedCsvFile.exists() || cachedJsonFile.exists() }.getOrDefault(false)
        val storedVersion = runCatching { prefs.getInt(KEY_LOCAL_VERSION, bundledVersion) }
            .getOrDefault(bundledVersion)
        val hasRemoteCachePref = runCatching { prefs.getBoolean(KEY_HAS_REMOTE_CACHE, false) }.getOrDefault(false)

        // If the updated app bundles a newer question bank than an older cached sync, drop the stale cache.
        val hasRemoteCache = if (hasRemoteCachePref && hasCachedFiles && storedVersion < bundledVersion) {
            runCatching {
                cachedCsvFile.delete()
                REQUIRED_SECTION_FILES.values.forEach { File(cacheDir, it).delete() }
                File(cacheDir, "version.json").delete()
                prefs.edit()
                    .putInt(KEY_LOCAL_VERSION, bundledVersion)
                    .putString(KEY_LAST_UPDATED_DATE, bundledManifest?.last_updated ?: "")
                    .putBoolean(KEY_HAS_REMOTE_CACHE, false)
                    .apply()
            }
            false
        } else {
            hasRemoteCachePref && hasCachedFiles
        }

        val localVersion = if (hasRemoteCache) storedVersion else bundledVersion
        val lastUpdated = if (hasRemoteCache) {
            runCatching { prefs.getString(KEY_LAST_UPDATED_DATE, bundledManifest?.last_updated ?: "") }
                .getOrNull().orEmpty()
        } else {
            bundledManifest?.last_updated ?: ""
        }
        val lastSynced = runCatching { prefs.getLong(KEY_LAST_SYNCED_MILLIS, -1L) }
            .getOrDefault(-1L)
            .takeIf { it > 0L }
        val savedUrl = runCatching { prefs.getString(KEY_REMOTE_BASE_URL, DEFAULT_HOSTING_URL) }
            .getOrNull().orEmpty()

        QuestionSyncState(
            localVersion = localVersion,
            lastUpdatedDate = lastUpdated,
            lastSyncedAtMillis = lastSynced,
            remoteBaseUrl = savedUrl,
            isUsingRemoteCache = hasRemoteCache,
            isSyncing = false,
            statusMessage = if (hasRemoteCache) {
                "Synced spreadsheet cache v$localVersion (Offline Ready)"
            } else {
                "Spreadsheet bank ready (Jharkhand_GK_Offline.csv)"
            }
        )
    }.getOrElse {
        QuestionSyncState(
            localVersion = 1,
            isUsingRemoteCache = false,
            isSyncing = false,
            statusMessage = "Spreadsheet bank ready (Jharkhand_GK_Offline.csv)"
        )
    }

    companion object {
        const val CACHE_DIR_NAME = "question_bank_cache"
        const val CACHED_SPREADSHEET_CSV = "spreadsheet_questions.csv"
        const val DEFAULT_HOSTING_URL = "" // Set to Google Sheets CSV URL or Firebase Hosting URL in Settings

        val REQUIRED_SECTION_FILES = linkedMapOf(
            "jharkhand_gk" to "jharkhand_gk.json",
            "history_pyq" to "history_pyq.json",
            "daily_question" to "daily_question.json",
            "exam_type" to "exam_type.json"
        )

        private const val KEY_LOCAL_VERSION = "qb_local_version"
        private const val KEY_LAST_UPDATED_DATE = "qb_last_updated_date"
        private const val KEY_LAST_SYNCED_MILLIS = "qb_last_synced_millis"
        private const val KEY_REMOTE_BASE_URL = "qb_remote_base_url"
        private const val KEY_HAS_REMOTE_CACHE = "qb_has_remote_cache"
    }
}

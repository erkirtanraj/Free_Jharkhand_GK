package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

import com.example.BuildConfig

object AppConfig {
    val APP_VERSION: String get() = BuildConfig.VERSION_NAME
    const val APP_DISPLAY_TITLE = "Jharkhand GK"
    const val DEVELOPER_NAME = "AK Infotek Services"
    const val SUPPORT_EMAIL = "akinfotekind@gmail.com"
    const val PREFS_NAME = "jharkhand_gk_offline_prefs"
    val PLAY_STORE_URL: String
        get() = "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
    val PLAY_STORE_SHORT_URL: String
        get() = "play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
}

object DateUtils {
    private val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
        dayKeyFormat.format(Date(nowMillis))

    fun yesterdayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return dayKeyFormat.format(cal.time)
    }

    fun formatTimestamp(millis: Long): String = displayDateFormat.format(Date(millis))

    fun formatDuration(totalSeconds: Int): String {
        val mins = totalSeconds / 60
        val secs = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

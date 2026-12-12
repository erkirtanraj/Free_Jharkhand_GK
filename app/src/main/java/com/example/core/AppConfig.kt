package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object AppConfig {
    const val APP_VERSION = "1.0.0"
    const val SUPPORT_EMAIL = "jharkhandgk.offline@example.com"
    const val PREFS_NAME = "jharkhand_gk_offline_prefs"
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

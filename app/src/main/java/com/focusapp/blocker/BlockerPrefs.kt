package com.focusapp.blocker

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BlockerPrefs {
    private const val PREFS_NAME = "focus_shield_prefs_v2"

    const val PKG_YOUTUBE = "com.google.android.youtube"
    const val PKG_INSTAGRAM = "com.instagram.android"

    const val MODE_OFF = "OFF"
    const val MODE_PARTIAL = "PARTIAL"
    const val MODE_FULL = "FULL"

    private const val KEY_FOCUS_END_TIME = "focus_end_time"
    private const val KEY_STRICT_MODE = "strict_mode"
    private const val KEY_YOUTUBE_MODE = "youtube_mode"
    private const val KEY_INSTAGRAM_MODE = "instagram_mode"
    private const val KEY_BLOCKED_APPS = "blocked_apps"
    private const val KEY_STATS_DATE = "stats_date"
    private const val KEY_BLOCKED_TODAY = "blocked_today"
    private const val KEY_FOCUS_MINUTES_TODAY = "focus_minutes_today"
    private const val KEY_ACTIVE_SESSION_MINS = "active_session_mins"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun ensureToday(context: Context) {
        val p = prefs(context)
        val today = todayKey()
        if (p.getString(KEY_STATS_DATE, "") != today) {
            p.edit()
                .putString(KEY_STATS_DATE, today)
                .putInt(KEY_BLOCKED_TODAY, 0)
                .putInt(KEY_FOCUS_MINUTES_TODAY, 0)
                .apply()
        }
    }

    // --- Focus Timer (Background-Accurate) ---
    fun startFocusSession(context: Context, durationMinutes: Int) {
        val endTime = System.currentTimeMillis() + durationMinutes * 60_000L
        prefs(context).edit()
            .putLong(KEY_FOCUS_END_TIME, endTime)
            .putInt(KEY_ACTIVE_SESSION_MINS, durationMinutes)
            .apply()
    }

    fun stopFocusSession(context: Context) {
        prefs(context).edit()
            .putLong(KEY_FOCUS_END_TIME, 0L)
            .putInt(KEY_ACTIVE_SESSION_MINS, 0)
            .apply()
    }

    fun completeFocusSessionIfNeeded(context: Context) {
        val p = prefs(context)
        val pendingMins = p.getInt(KEY_ACTIVE_SESSION_MINS, 0)
        if (pendingMins > 0 && !isFocusActive(context)) {
            ensureToday(context)
            val current = p.getInt(KEY_FOCUS_MINUTES_TODAY, 0)
            p.edit()
                .putInt(KEY_FOCUS_MINUTES_TODAY, current + pendingMins)
                .putInt(KEY_ACTIVE_SESSION_MINS, 0)
                .putLong(KEY_FOCUS_END_TIME, 0L)
                .apply()
        }
    }

    fun getFocusEndTime(context: Context): Long =
        prefs(context).getLong(KEY_FOCUS_END_TIME, 0L)

    fun isFocusActive(context: Context): Boolean =
        getFocusEndTime(context) > System.currentTimeMillis()

    fun getRemainingSeconds(context: Context): Int {
        val diff = getFocusEndTime(context) - System.currentTimeMillis()
        return if (diff > 0L) ((diff + 999L) / 1000L).toInt() else 0
    }

    // --- Strict Mode ---
    fun isStrictMode(context: Context): Boolean =
        prefs(context).getBoolean(KEY_STRICT_MODE, false)

    fun setStrictMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_STRICT_MODE, enabled).apply()
    }

    // --- YouTube & Instagram 3-Way Modes ---
    fun getYouTubeMode(context: Context): String =
        prefs(context).getString(KEY_YOUTUBE_MODE, MODE_PARTIAL) ?: MODE_PARTIAL

    fun setYouTubeMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_YOUTUBE_MODE, mode).apply()
    }

    fun getInstagramMode(context: Context): String =
        prefs(context).getString(KEY_INSTAGRAM_MODE, MODE_PARTIAL) ?: MODE_PARTIAL

    fun setInstagramMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_INSTAGRAM_MODE, mode).apply()
    }

    // --- All Other Blocked Apps ---
    fun getBlockedApps(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_BLOCKED_APPS, emptySet())?.toSet() ?: emptySet()

    fun setBlockedApps(context: Context, packages: Set<String>) {
        prefs(context).edit().putStringSet(KEY_BLOCKED_APPS, packages).apply()
    }

    // --- Daily Stats ---
    fun getBlockedCountToday(context: Context): Int {
        ensureToday(context)
        return prefs(context).getInt(KEY_BLOCKED_TODAY, 0)
    }

    fun incrementBlockedCount(context: Context) {
        ensureToday(context)
        val p = prefs(context)
        p.edit().putInt(KEY_BLOCKED_TODAY, p.getInt(KEY_BLOCKED_TODAY, 0) + 1).apply()
    }

    fun getFocusMinutesToday(context: Context): Int {
        ensureToday(context)
        return prefs(context).getInt(KEY_FOCUS_MINUTES_TODAY, 0)
    }
}

package com.focusapp.blocker

import android.content.Context

object BlockerPrefs {
    private const val PREF_NAME = "focus_shield_prefs"
    private const val KEY_FOCUS_ACTIVE = "focus_active"
    private const val KEY_BLOCK_SHORTS = "block_shorts"
    private const val KEY_BLOCKED_APPS = "blocked_apps"

    val defaultApps = listOf(
        "Instagram" to "com.instagram.android",
        "YouTube" to "com.google.android.youtube",
        "Snapchat" to "com.snapchat.android",
        "X / Twitter" to "com.twitter.android",
        "Reddit" to "com.reddit.frontpage"
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isFocusActive(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FOCUS_ACTIVE, false)

    fun setFocusActive(context: Context, active: Boolean) {
        prefs(context).edit().putBoolean(KEY_FOCUS_ACTIVE, active).apply()
    }

    fun isBlockShortsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BLOCK_SHORTS, true)

    fun setBlockShortsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BLOCK_SHORTS, enabled).apply()
    }

    fun getBlockedApps(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_BLOCKED_APPS, setOf("com.instagram.android")) ?: emptySet()

    fun setBlockedApps(context: Context, packages: Set<String>) {
        prefs(context).edit().putStringSet(KEY_BLOCKED_APPS, packages).apply()
    }
}

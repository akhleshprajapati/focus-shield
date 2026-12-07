package com.focusapp.blocker

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class FocusBlockerService : AccessibilityService() {

    private var lastTriggerTime = 0L

    private val youtubeShortsIds = listOf(
        "com.google.android.youtube:id/reel_recycler",
        "com.google.android.youtube:id/reel_player_page_container",
        "com.google.android.youtube:id/shorts_player_video_title"
    )

    private val instagramReelsIds = listOf(
        "com.instagram.android:id/clips_viewer_view_pager",
        "com.instagram.android:id/clips_video_container"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        val now = System.currentTimeMillis()
        if (now - lastTriggerTime < 900) return

        // 1. Block entire app if Focus Timer is running
        if (BlockerPrefs.isFocusActive(this)) {
            val blockedApps = BlockerPrefs.getBlockedApps(this)
            if (pkg in blockedApps) {
                lastTriggerTime = now
                performGlobalAction(GLOBAL_ACTION_HOME)
                return
            }
        }

        // 2. Always block Reels & Shorts when toggle is on (keeps normal YouTube/IG DMs usable)
        if (BlockerPrefs.isBlockShortsEnabled(this)) {
            val root = rootInActiveWindow ?: return
            val detected = when (pkg) {
                "com.google.android.youtube" -> hasAnyViewId(root, youtubeShortsIds)
                "com.instagram.android" -> hasAnyViewId(root, instagramReelsIds)
                else -> false
            }
            if (detected) {
                lastTriggerTime = now
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }
    }

    private fun hasAnyViewId(root: AccessibilityNodeInfo, ids: List<String>): Boolean {
        for (id in ids) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            if (!nodes.isNullOrEmpty()) return true
        }
        return false
    }

    override fun onInterrupt() {}
}

package com.focusapp.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class FocusBlockerService : AccessibilityService() {

    private var lastActionTime = 0L
    private val cooldownMs = 1400L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        BlockerPrefs.completeFocusSessionIfNeeded(this)
        val focusActive = BlockerPrefs.isFocusActive(this)

        // 1. Full App mode on YouTube/Instagram (works 24/7 when selected)
        if (shouldFullBlockApp(pkg)) {
            if (canTriggerAction()) {
                BlockerPrefs.incrementBlockedCount(this)
                launchBlockedScreen(pkg)
            }
            return
        }

        // 2. Other selected apps (blocked during an active Focus session)
        if (focusActive && pkg in BlockerPrefs.getBlockedApps(this)) {
            if (canTriggerAction()) {
                BlockerPrefs.incrementBlockedCount(this)
                launchBlockedScreen(pkg)
            }
            return
        }

        val root = rootInActiveWindow ?: return

        // 3. YouTube Shorts Only (24/7)
        if (pkg == BlockerPrefs.PKG_YOUTUBE &&
            BlockerPrefs.getYouTubeMode(this) == BlockerPrefs.MODE_PARTIAL
        ) {
            if (isYouTubeShortsOpen(root) && canTriggerAction()) {
                BlockerPrefs.incrementBlockedCount(this)
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
            return
        }

        // 4. Instagram Reels Only (24/7) - allow Messages, Profile, and Stories
        if (pkg == BlockerPrefs.PKG_INSTAGRAM &&
            BlockerPrefs.getInstagramMode(this) == BlockerPrefs.MODE_PARTIAL
        ) {
            if (isAllowedInstagramScreen(root)) return
            if (isInstagramReelsOpen(root) && canTriggerAction()) {
                BlockerPrefs.incrementBlockedCount(this)
                if (!clickNodeById(root, "com.instagram.android:id/feed_tab")) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
            }
        }
    }

    private fun shouldFullBlockApp(pkg: String): Boolean {
        return when (pkg) {
            BlockerPrefs.PKG_YOUTUBE ->
                BlockerPrefs.getYouTubeMode(this) == BlockerPrefs.MODE_FULL
            BlockerPrefs.PKG_INSTAGRAM ->
                BlockerPrefs.getInstagramMode(this) == BlockerPrefs.MODE_FULL
            else -> false
        }
    }

    private fun isAllowedInstagramScreen(root: AccessibilityNodeInfo): Boolean {
        val threadOrStoryIds = listOf(
            "com.instagram.android:id/direct_thread_container",
            "com.instagram.android:id/reel_viewer_root"
        )
        if (threadOrStoryIds.any { root.findAccessibilityNodeInfosByViewId(it).isNotEmpty() }) {
            return true
        }
        return hasTextOrDescContaining(root, listOf("Direct", "Message", "Messages", "Profile", "Story"))
    }

    private fun isYouTubeShortsOpen(root: AccessibilityNodeInfo): Boolean {
        val shortsIds = listOf(
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_watch_fragment_root",
            "com.google.android.youtube:id/shorts_player_view"
        )
        return shortsIds.any { id ->
            root.findAccessibilityNodeInfosByViewId(id).isNotEmpty()
        }
    }

    private fun isInstagramReelsOpen(root: AccessibilityNodeInfo): Boolean {
        val reelsViewerIds = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_viewer_fragment",
            "com.instagram.android:id/clips_video_container",
            "com.instagram.android:id/reel_pager"
        )
        if (reelsViewerIds.any { root.findAccessibilityNodeInfosByViewId(it).isNotEmpty() }) {
            return true
        }
        return hasTextOrDescContaining(root, listOf("Reels", "Use audio", "Audio"))
    }

    private fun hasTextOrDescContaining(node: AccessibilityNodeInfo?, keywords: List<String>): Boolean {
        if (node == null) return false
        val desc = node.contentDescription?.toString()?.lowercase()
        val text = node.text?.toString()?.lowercase()
        val matches = keywords.any { kw ->
            val target = kw.lowercase()
            (desc != null && desc.contains(target)) || (text != null && text.contains(target))
        }
        if (matches) return true
        for (i in 0 until node.childCount) {
            if (hasTextOrDescContaining(node.getChild(i), keywords)) {
                return true
            }
        }
        return false
    }

    private fun clickNodeById(root: AccessibilityNodeInfo, viewId: String): Boolean {
        val nodes = root.findAccessibilityNodeInfosByViewId(viewId)
        for (node in nodes) {
            if (node.isClickable) {
                return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            var parent = node.parent
            while (parent != null) {
                if (parent.isClickable) {
                    return parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
                parent = parent.parent
            }
        }
        return false
    }

    private fun launchBlockedScreen(pkg: String) {
        val appLabel = try {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            "This app"
        }

        val intent = Intent(this, BlockedActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("app_name", appLabel)
        }
        startActivity(intent)
    }

    private fun canTriggerAction(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastActionTime < cooldownMs) return false
        lastActionTime = now
        return true
    }

    override fun onInterrupt() {}
}
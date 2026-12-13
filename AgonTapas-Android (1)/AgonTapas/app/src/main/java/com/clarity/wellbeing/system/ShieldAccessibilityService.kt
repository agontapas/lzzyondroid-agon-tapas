package com.clarity.wellbeing.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.clarity.wellbeing.data.local.GlobalFocusRepository
import com.clarity.wellbeing.data.local.PrefsManager
import com.clarity.wellbeing.ui.components.FocusOverlayActivity
import com.clarity.wellbeing.ui.components.UninstallWarningActivity

class ShieldAccessibilityService : AccessibilityService() {

    private lateinit var prefs: PrefsManager
    private var lastTriggerMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = PrefsManager(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!::prefs.isInitialized) prefs = PrefsManager(this)

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        val root = rootInActiveWindow

        // 1. Uninstall Protection (1-Day Delay or Password Lock): monitor Settings & PackageInstaller
        if (prefs.isUninstallGuardActive()) {
            if (isUninstallOrAdminDeactivationScreen(pkg, root)) {
                launchUninstallMotivationalGuard()
                return
            }
        }

        // 2. Custom Multi-Day App Blocker Lock
        val remainingLockMs = GlobalFocusRepository.getRemainingLockMs(prefs, pkg)
        if (remainingLockMs > 0L) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            launchFocusOverlay(
                "App locked for ${GlobalFocusRepository.formatLockCountdown(remainingLockMs)}."
            )
            return
        }

        // 3. Focus Mode: Block distracting social media apps while explicitly keeping YouTube allowed
        if (prefs.focusSessionActive && System.currentTimeMillis() < prefs.focusEndTimeMs) {
            val allowed = prefs.allowedFocusPackages
            if (pkg in DISTRACTING_SOCIAL_PACKAGES && pkg !in allowed) {
                performGlobalAction(GLOBAL_ACTION_HOME)
                launchFocusOverlay("Social app blocked during active Focus session.")
                return
            }
        }

        // 3. Device-Wide 18+ Content Blocker (across browsers and foreground windows)
        if (prefs.blockAdultContentDeviceWide && root != null) {
            val browserUrl = if (pkg in BROWSER_PACKAGES) extractBrowserUrl(root) else null
            if (browserUrl != null && SafeSearchBlocker.isAdultContent(browserUrl)) {
                performGlobalAction(GLOBAL_ACTION_HOME)
                launchFocusOverlay("18+ adult content blocked device-wide by Agon Tapas Shield.")
                return
            }
            val windowDump = collectNodeText(root)
            if (SafeSearchBlocker.isAdultContent(windowDump)) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                launchFocusOverlay("18+ adult content blocked device-wide by Agon Tapas Shield.")
                return
            }
        }

        // 4. Browser URL Bar Blocker (Custom Websites + Social Domains)
        if (prefs.blockCustomWebsites && pkg in BROWSER_PACKAGES && root != null) {
            val urlText = extractBrowserUrl(root)
            if (urlText != null && SafeSearchBlocker.isUrlBlocked(
                    urlText,
                    prefs.blockedCustomDomains,
                    blockAdult = prefs.blockAdultContentDeviceWide
                )
            ) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                launchFocusOverlay("Blocked website intercepted: $urlText")
                return
            }
        }

        // 5. Background Shorts & Reels Blocker
        if (prefs.blockShortsReels && (pkg == YOUTUBE_PACKAGE || pkg == INSTAGRAM_PACKAGE)) {
            if (containsShortsOrReelsView(root)) {
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }
    }

    override fun onInterrupt() = Unit

    private fun isUninstallOrAdminDeactivationScreen(
        pkg: String,
        root: AccessibilityNodeInfo?
    ): Boolean {
        if (root == null) return false
        val isInstallerOrSettings =
            pkg.contains("packageinstaller") || pkg == "com.android.settings"
        if (!isInstallerOrSettings) return false

        val textDump = collectNodeText(root).lowercase()
        val referencesApp = textDump.contains("agon tapas") ||
            textDump.contains("com.agontapas.app") ||
            textDump.contains("clarity")
        val mentionsRemoval = textDump.contains("uninstall") ||
            textDump.contains("deactivate") ||
            textDump.contains("device admin") ||
            textDump.contains("force stop")
        return referencesApp && mentionsRemoval
    }

    private fun extractBrowserUrl(root: AccessibilityNodeInfo): String? {
        for (viewId in BROWSER_URL_BAR_IDS) {
            val nodes = root.findAccessibilityNodeInfosByViewId(viewId)
            val candidate = nodes?.firstOrNull()?.text?.toString()?.trim()
            if (!candidate.isNullOrEmpty()) {
                return if (candidate.startsWith("http")) candidate else "https://$candidate"
            }
        }
        return null
    }

    private fun containsShortsOrReelsView(root: AccessibilityNodeInfo?): Boolean {
        if (root == null) return false
        val textDump = collectNodeText(root).lowercase()
        return textDump.contains("reel_player") ||
            textDump.contains("reel_recycler") ||
            textDump.contains("shorts_shelf") ||
            textDump.contains("shorts_video_player") ||
            textDump.contains("remix this short") ||
            textDump.contains("clips_viewer")
    }

    private fun collectNodeText(node: AccessibilityNodeInfo, depth: Int = 0): String {
        if (depth > 8) return ""
        val sb = StringBuilder()
        node.text?.let { sb.append(it).append(' ') }
        node.contentDescription?.let { sb.append(it).append(' ') }
        node.viewIdResourceName?.let { sb.append(it).append(' ') }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            sb.append(collectNodeText(child, depth + 1))
        }
        return sb.toString()
    }

    private fun launchFocusOverlay(reason: String) {
        val now = System.currentTimeMillis()
        if (now - lastTriggerMs < 1500L) return
        lastTriggerMs = now

        val intent = Intent(this, FocusOverlayActivity::class.java).apply {
            putExtra(FocusOverlayActivity.EXTRA_REASON, reason)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(intent)
    }

    private fun launchUninstallMotivationalGuard() {
        val now = System.currentTimeMillis()
        if (now - lastTriggerMs < 1500L) return
        lastTriggerMs = now

        performGlobalAction(GLOBAL_ACTION_HOME)
        val intent = Intent(this, UninstallWarningActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(intent)
    }

    companion object {
        const val YOUTUBE_PACKAGE = "com.google.android.youtube"
        const val INSTAGRAM_PACKAGE = "com.instagram.android"

        val DISTRACTING_SOCIAL_PACKAGES = setOf(
            "com.instagram.android",
            "com.zhiliaoapp.musically", // TikTok
            "com.ss.android.ugc.trill",
            "com.facebook.katana",
            "com.snapchat.android",
            "com.reddit.frontpage",
            "com.twitter.android"
        )

        private val BROWSER_PACKAGES = setOf(
            "com.android.chrome",
            "org.mozilla.firefox",
            "com.brave.browser",
            "com.microsoft.emmx",
            "com.sec.android.app.sbrowser"
        )

        private val BROWSER_URL_BAR_IDS = listOf(
            "com.android.chrome:id/url_bar",
            "com.brave.browser:id/url_bar",
            "com.microsoft.emmx:id/url_bar",
            "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
            "com.sec.android.app.sbrowser:id/location_bar_edit_text"
        )
    }
}

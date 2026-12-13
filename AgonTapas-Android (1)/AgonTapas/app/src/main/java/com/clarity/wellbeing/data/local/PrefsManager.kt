package com.clarity.wellbeing.data.local

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import java.util.Locale

enum class WallpaperMode(val id: String) {
    GLOBAL_FOCUS_EARTH("global_focus_earth"),
    EARTH("earth"),
    SOLID("solid"),
    SOLAR("solar"),
    NEPTUNE("neptune"),
    ECLIPSE("eclipse"),
    EARTH_MOON("earth_moon"),
    EUROPA("europa"),
    TITAN("titan"),
    PLUTO_CHARON("pluto_charon"),
    ISS_HORIZON("iss_horizon"),
    INNER_ORRERY("inner_orrery"),
    BINARY_SUNSET("binary_sunset"),
    NEBULA("nebula"),
    WIREFRAME_GLOBE("wireframe_globe");

    companion object {
        fun fromStoredId(raw: String?): WallpaperMode {
            if (raw.isNullOrBlank()) return GLOBAL_FOCUS_EARTH
            return entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.id.equals(raw, ignoreCase = true)
            } ?: GLOBAL_FOCUS_EARTH
        }
    }
}

enum class UninstallGuardMode {
    ONE_DAY_DELAY,
    PASSWORD
}

enum class SolidPalette(val hexColor: Long, val label: String) {
    AMOLED_BLACK(0xFF000000, "AMOLED Black"),
    CHARCOAL(0xFF141416, "Charcoal"),
    SLATE(0xFF1E293B, "Slate"),
    PAPER(0xFFF4F1EA, "Paper")
}

class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("clarity_prefs", Context.MODE_PRIVATE)

    var blockShortsReels: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_SHORTS_REELS, false)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_SHORTS_REELS, value).apply()

    var blockCustomWebsites: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_CUSTOM_WEBSITES, false)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_CUSTOM_WEBSITES, value).apply()

    var runProtectionInBackground: Boolean
        get() = prefs.getBoolean(KEY_RUN_BACKGROUND, false)
        set(value) = prefs.edit().putBoolean(KEY_RUN_BACKGROUND, value).apply()

    var settingsChangeDelayEnabled: Boolean
        get() = prefs.getBoolean(KEY_SETTINGS_DELAY, false)
        set(value) = prefs.edit().putBoolean(KEY_SETTINGS_DELAY, value).apply()

    var settingsDelayMinutes: Int
        get() = prefs.getInt(KEY_SETTINGS_DELAY_MINUTES, DEFAULT_SETTINGS_DELAY_MINUTES)
            .coerceIn(MIN_PRESET_DELAY_MINUTES, MAX_CUSTOM_DELAY_MINUTES)
        set(value) = prefs.edit()
            .putInt(KEY_SETTINGS_DELAY_MINUTES, value.coerceIn(MIN_PRESET_DELAY_MINUTES, MAX_CUSTOM_DELAY_MINUTES))
            .apply()

    var pendingShortsUnlockAtMs: Long
        get() = prefs.getLong(KEY_PENDING_SHORTS_UNLOCK_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_PENDING_SHORTS_UNLOCK_MS, value).apply()

    var pendingCustomWebUnlockAtMs: Long
        get() = prefs.getLong(KEY_PENDING_CUSTOM_WEB_UNLOCK_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_PENDING_CUSTOM_WEB_UNLOCK_MS, value).apply()

    var pendingBackgroundUnlockAtMs: Long
        get() = prefs.getLong(KEY_PENDING_BG_UNLOCK_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_PENDING_BG_UNLOCK_MS, value).apply()

    var pendingAdultUnlockAtMs: Long
        get() = prefs.getLong(KEY_PENDING_ADULT_UNLOCK_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_PENDING_ADULT_UNLOCK_MS, value).apply()

    var pendingUninstallUnlockAtMs: Long
        get() = prefs.getLong(KEY_PENDING_UNINSTALL_UNLOCK_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_PENDING_UNINSTALL_UNLOCK_MS, value).apply()

    var blockAdultContentDeviceWide: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_ADULT_DEVICE_WIDE, false)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_ADULT_DEVICE_WIDE, value).apply()

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, value).apply()

    var appLanguageTag: String
        get() = prefs.getString(KEY_APP_LANGUAGE_TAG, LocaleHelper.DEFAULT_LANGUAGE_TAG) ?: LocaleHelper.DEFAULT_LANGUAGE_TAG
        set(value) = prefs.edit().putString(KEY_APP_LANGUAGE_TAG, value).apply()

    var appWallpaperIndex: Int
        get() = prefs.getInt(KEY_APP_WALLPAPER_INDEX, 0).coerceIn(-1, 19)
        set(value) = prefs.edit().putInt(KEY_APP_WALLPAPER_INDEX, value.coerceIn(-1, 19)).apply()

    var focusSessionActive: Boolean
        get() = prefs.getBoolean(KEY_FOCUS_ACTIVE, false)
        set(value) = prefs.edit().putBoolean(KEY_FOCUS_ACTIVE, value).apply()

    var focusEndTimeMs: Long
        get() = prefs.getLong(KEY_FOCUS_END_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_FOCUS_END_MS, value).apply()

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, value).apply()

    var minimalistLauncherEnabled: Boolean
        get() = prefs.getBoolean(KEY_MINIMALIST_LAUNCHER, false)
        set(value) = prefs.edit().putBoolean(KEY_MINIMALIST_LAUNCHER, value).apply()

    var wallpaperMode: WallpaperMode
        get() = WallpaperMode.fromStoredId(prefs.getString(KEY_WALLPAPER_MODE, WallpaperMode.GLOBAL_FOCUS_EARTH.id))
        set(value) = prefs.edit().putString(KEY_WALLPAPER_MODE, value.id).apply()

    var solidPalette: SolidPalette
        get() {
            val raw = prefs.getString(KEY_SOLID_PALETTE, SolidPalette.AMOLED_BLACK.name)
            return runCatching { SolidPalette.valueOf(raw ?: SolidPalette.AMOLED_BLACK.name) }
                .getOrDefault(SolidPalette.AMOLED_BLACK)
        }
        set(value) = prefs.edit().putString(KEY_SOLID_PALETTE, value.name).apply()

    val hasPinnedLauncherSelection: Boolean
        get() = prefs.contains(KEY_PINNED_APPS)

    var pinnedLauncherPackages: List<String>
        get() {
            val raw = prefs.getString(KEY_PINNED_APPS, null) ?: return emptyList()
            return raw.split("|").filter { it.isNotBlank() }.distinct().take(6)
        }
        set(value) {
            val normalized = value.filter { it.isNotBlank() }.distinct().take(6)
            if (normalized.isNotEmpty()) {
                prefs.edit().putString(KEY_PINNED_APPS, normalized.joinToString("|")).apply()
            }
        }

    fun saveInitialDefaultPinnedPackages(defaults: List<String>) {
        if (!prefs.contains(KEY_PINNED_APPS)) {
            val normalized = defaults.filter { it.isNotBlank() }.distinct().take(6)
            prefs.edit().putString(KEY_PINNED_APPS, normalized.joinToString("|")).apply()
        }
    }

    var hiddenLauncherPackages: Set<String>
        get() = prefs.getStringSet(KEY_HIDDEN_LAUNCHER_PACKAGES, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_HIDDEN_LAUNCHER_PACKAGES, value).apply()

    // Uninstall Protection: 1-Day Delay (86,400,000 ms) or Password Lock
    var uninstallProtectionEnabled: Boolean
        get() = prefs.getBoolean(KEY_UNINSTALL_PROTECTED, false)
        set(value) = prefs.edit().putBoolean(KEY_UNINSTALL_PROTECTED, value).apply()

    var uninstallGuardMode: UninstallGuardMode
        get() {
            val raw = prefs.getString(KEY_UNINSTALL_GUARD_MODE, UninstallGuardMode.ONE_DAY_DELAY.name)
            return runCatching {
                UninstallGuardMode.valueOf(raw ?: UninstallGuardMode.ONE_DAY_DELAY.name)
            }.getOrDefault(UninstallGuardMode.ONE_DAY_DELAY)
        }
        set(value) = prefs.edit().putString(KEY_UNINSTALL_GUARD_MODE, value.name).apply()

    var uninstallPasswordHash: String
        get() = prefs.getString(KEY_UNINSTALL_PASSWORD_HASH, "") ?: ""
        private set(value) = prefs.edit().putString(KEY_UNINSTALL_PASSWORD_HASH, value).apply()

    var uninstallUnlockTimestampMs: Long
        get() = prefs.getLong(KEY_UNINSTALL_UNLOCK_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_UNINSTALL_UNLOCK_MS, value).apply()

    var allowedFocusPackages: Set<String>
        get() = prefs.getStringSet(KEY_ALLOWED_FOCUS_PACKAGES, DEFAULT_ALLOWED_PACKAGES) ?: DEFAULT_ALLOWED_PACKAGES
        set(value) = prefs.edit().putStringSet(KEY_ALLOWED_FOCUS_PACKAGES, value).apply()

    var blockedCustomDomains: Set<String>
        get() = prefs.getStringSet(KEY_CUSTOM_DOMAINS, setOf("reddit.com", "x.com", "tiktok.com")) ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_CUSTOM_DOMAINS, value).apply()

    var launcherNotes: String
        get() = prefs.getString(KEY_LAUNCHER_NOTES, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAUNCHER_NOTES, value).apply()

    var focusDurationMinutes: Int
        get() = prefs.getInt(KEY_FOCUS_DURATION_MINS, 25)
        set(value) = prefs.edit().putInt(KEY_FOCUS_DURATION_MINS, value.coerceIn(5, 180)).apply()

    var burnStreakJson: String?
        get() = prefs.getString(KEY_BURN_STREAK_JSON, null)
        set(value) = prefs.edit().putString(KEY_BURN_STREAK_JSON, value).apply()

    var userProfileJson: String?
        get() = prefs.getString(KEY_USER_PROFILE_JSON, null)
        set(value) = prefs.edit().putString(KEY_USER_PROFILE_JSON, value).apply()

    var globalUsersCacheJson: String?
        get() = prefs.getString(KEY_GLOBAL_USERS_CACHE_JSON, null)
        set(value) = prefs.edit().putString(KEY_GLOBAL_USERS_CACHE_JSON, value).apply()

    var globalUsersLastSyncedMs: Long
        get() = prefs.getLong(KEY_GLOBAL_USERS_LAST_SYNCED_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_GLOBAL_USERS_LAST_SYNCED_MS, value).apply()

    var countryPromptShown: Boolean
        get() = prefs.getBoolean(KEY_COUNTRY_PROMPT_SHOWN, false)
        set(value) = prefs.edit().putBoolean(KEY_COUNTRY_PROMPT_SHOWN, value).apply()

    var distractingApps: Set<String>
        get() {
            if (!prefs.contains(KEY_DISTRACTING_APPS)) {
                return com.clarity.wellbeing.system.ShieldAccessibilityService.DISTRACTING_SOCIAL_PACKAGES
            }
            return prefs.getStringSet(KEY_DISTRACTING_APPS, emptySet())?.toSet() ?: emptySet()
        }
        set(value) = prefs.edit().putStringSet(KEY_DISTRACTING_APPS, value.toSet()).apply()

    var appBlockLocksJson: String?
        get() = prefs.getString(KEY_APP_BLOCK_LOCKS_JSON, null)
        set(value) = prefs.edit().putString(KEY_APP_BLOCK_LOCKS_JSON, value).apply()

    fun hasUninstallPassword(): Boolean = uninstallPasswordHash.isNotEmpty()

    fun setUninstallPassword(plainPassword: String) {
        val clean = plainPassword.trim()
        uninstallPasswordHash = if (clean.isEmpty()) "" else sha256(clean)
    }

    fun verifyUninstallPassword(candidate: String): Boolean {
        val stored = uninstallPasswordHash
        if (stored.isEmpty()) return false
        return stored == sha256(candidate.trim())
    }

    fun isUninstallGuardActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!uninstallProtectionEnabled) return false
        return if (uninstallGuardMode == UninstallGuardMode.PASSWORD && hasUninstallPassword()) {
            true
        } else {
            remainingUninstallLockMs(nowMs) > 0L
        }
    }

    fun beginUninstallCoolingOff(nowMs: Long = System.currentTimeMillis()) {
        uninstallUnlockTimestampMs = nowMs + ONE_DAY_MILLIS
    }

    fun remainingUninstallLockMs(nowMs: Long = System.currentTimeMillis()): Long {
        if (!uninstallProtectionEnabled) return 0L
        if (uninstallGuardMode == UninstallGuardMode.PASSWORD && hasUninstallPassword()) return 0L
        val target = uninstallUnlockTimestampMs
        if (target <= 0L) return ONE_DAY_MILLIS
        return (target - nowMs).coerceAtLeast(0L)
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("agontapas_guard:$input").toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { String.format(Locale.US, "%02x", it) }
    }

    fun beginShortsUnlockDelay(nowMs: Long = System.currentTimeMillis()) {
        pendingShortsUnlockAtMs = nowMs + settingsDelayMinutes * 60_000L
    }

    fun clearShortsUnlockDelay() {
        pendingShortsUnlockAtMs = 0L
    }

    fun remainingShortsUnlockMs(nowMs: Long = System.currentTimeMillis()): Long {
        val target = pendingShortsUnlockAtMs
        if (target <= 0L) return 0L
        return (target - nowMs).coerceAtLeast(0L)
    }

    fun beginCustomWebUnlockDelay(nowMs: Long = System.currentTimeMillis()) {
        pendingCustomWebUnlockAtMs = nowMs + settingsDelayMinutes * 60_000L
    }

    fun clearCustomWebUnlockDelay() {
        pendingCustomWebUnlockAtMs = 0L
    }

    fun remainingCustomWebUnlockMs(nowMs: Long = System.currentTimeMillis()): Long {
        val target = pendingCustomWebUnlockAtMs
        if (target <= 0L) return 0L
        return (target - nowMs).coerceAtLeast(0L)
    }

    fun beginBackgroundUnlockDelay(nowMs: Long = System.currentTimeMillis()) {
        pendingBackgroundUnlockAtMs = nowMs + settingsDelayMinutes * 60_000L
    }

    fun clearBackgroundUnlockDelay() {
        pendingBackgroundUnlockAtMs = 0L
    }

    fun remainingBackgroundUnlockMs(nowMs: Long = System.currentTimeMillis()): Long {
        val target = pendingBackgroundUnlockAtMs
        if (target <= 0L) return 0L
        return (target - nowMs).coerceAtLeast(0L)
    }

    fun beginAdultUnlockDelay(nowMs: Long = System.currentTimeMillis()) {
        pendingAdultUnlockAtMs = nowMs + settingsDelayMinutes * 60_000L
    }

    fun clearAdultUnlockDelay() {
        pendingAdultUnlockAtMs = 0L
    }

    fun remainingAdultUnlockMs(nowMs: Long = System.currentTimeMillis()): Long {
        val target = pendingAdultUnlockAtMs
        if (target <= 0L) return 0L
        return (target - nowMs).coerceAtLeast(0L)
    }

    fun beginUninstallUnlockDelay(nowMs: Long = System.currentTimeMillis()) {
        pendingUninstallUnlockAtMs = nowMs + settingsDelayMinutes * 60_000L
    }

    fun clearUninstallUnlockDelay() {
        pendingUninstallUnlockAtMs = 0L
    }

    fun remainingUninstallUnlockDelayMs(nowMs: Long = System.currentTimeMillis()): Long {
        val target = pendingUninstallUnlockAtMs
        if (target <= 0L) return 0L
        return (target - nowMs).coerceAtLeast(0L)
    }

    fun clearAllPendingDelays() {
        clearShortsUnlockDelay()
        clearCustomWebUnlockDelay()
        clearBackgroundUnlockDelay()
        clearAdultUnlockDelay()
        clearUninstallUnlockDelay()
    }

    companion object {
        const val ONE_DAY_MILLIS = 86_400_000L
        const val DEFAULT_SETTINGS_DELAY_MINUTES = 10
        const val MIN_PRESET_DELAY_MINUTES = 10
        const val MIN_CUSTOM_DELAY_MINUTES = 25
        const val MAX_CUSTOM_DELAY_MINUTES = 360

        private const val KEY_BLOCK_SHORTS_REELS = "block_shorts_reels"
        private const val KEY_BLOCK_CUSTOM_WEBSITES = "block_custom_websites"
        private const val KEY_RUN_BACKGROUND = "run_background"
        private const val KEY_SETTINGS_DELAY = "settings_delay"
        private const val KEY_SETTINGS_DELAY_MINUTES = "settings_delay_minutes"
        private const val KEY_PENDING_SHORTS_UNLOCK_MS = "pending_shorts_unlock_ms"
        private const val KEY_PENDING_CUSTOM_WEB_UNLOCK_MS = "pending_custom_web_unlock_ms"
        private const val KEY_PENDING_BG_UNLOCK_MS = "pending_bg_unlock_ms"
        private const val KEY_PENDING_ADULT_UNLOCK_MS = "pending_adult_unlock_ms"
        private const val KEY_PENDING_UNINSTALL_UNLOCK_MS = "pending_uninstall_unlock_ms"
        private const val KEY_BLOCK_ADULT_DEVICE_WIDE = "block_adult_device_wide"
        private const val KEY_APP_WALLPAPER_INDEX = "app_wallpaper_index"
        private const val KEY_FOCUS_ACTIVE = "focus_active"
        private const val KEY_FOCUS_END_MS = "focus_end_ms"
        private const val KEY_FOCUS_DURATION_MINS = "focus_duration_mins"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_MINIMALIST_LAUNCHER = "minimalist_launcher"
        private const val KEY_WALLPAPER_MODE = "wallpaper_mode"
        private const val KEY_SOLID_PALETTE = "solid_palette"
        private const val KEY_PINNED_APPS = "pinned_apps"
        private const val KEY_HIDDEN_LAUNCHER_PACKAGES = "hidden_launcher_packages"
        private const val KEY_UNINSTALL_PROTECTED = "uninstall_protected"
        private const val KEY_UNINSTALL_GUARD_MODE = "uninstall_guard_mode"
        private const val KEY_UNINSTALL_PASSWORD_HASH = "uninstall_password_hash"
        private const val KEY_UNINSTALL_UNLOCK_MS = "uninstall_unlock_ms"
        private const val KEY_ALLOWED_FOCUS_PACKAGES = "allowed_focus_packages"
        private const val KEY_CUSTOM_DOMAINS = "custom_domains"
        private const val KEY_LAUNCHER_NOTES = "launcher_notes"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_APP_LANGUAGE_TAG = LocaleHelper.KEY_APP_LANGUAGE_TAG
        private const val KEY_BURN_STREAK_JSON = "agon_tapas_burn_streak_v1"
        private const val KEY_USER_PROFILE_JSON = "agon_tapas_user_profile_v1"
        private const val KEY_GLOBAL_USERS_CACHE_JSON = "agon_tapas_global_users_v1"
        private const val KEY_GLOBAL_USERS_LAST_SYNCED_MS = "agon_tapas_global_last_synced_ms"
        private const val KEY_COUNTRY_PROMPT_SHOWN = "agon_tapas_country_prompt_shown"
        private const val KEY_DISTRACTING_APPS = "agon_tapas_distracting_apps_v1"
        private const val KEY_APP_BLOCK_LOCKS_JSON = "agon_tapas_app_block_locks_v1"

        private val DEFAULT_ALLOWED_PACKAGES = setOf(
            "com.google.android.youtube", // Explicitly allowed for study lectures
            "com.android.dialer",
            "com.google.android.apps.docs",
            "md.obsidian"
        )
    }
}

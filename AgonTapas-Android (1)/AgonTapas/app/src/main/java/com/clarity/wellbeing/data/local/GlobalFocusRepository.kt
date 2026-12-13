package com.clarity.wellbeing.data.local

import android.app.usage.UsageStatsManager
import android.content.Context
import com.clarity.wellbeing.system.ShieldAccessibilityService
import com.clarity.wellbeing.system.UsageStatsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

data class CountryCoord(
    val code: String,
    val name: String,
    val lat: Double,
    val lng: Double
)

data class GlobalUserRecord(
    val c: String,
    val n: String,
    val lat: Double,
    val lng: Double,
    val s: Int
)

data class LocalUserProfile(
    val uid: String,
    val c: String,
    val n: String,
    val lat: Double,
    val lng: Double
)

data class GlobalLeaderboardRow(
    val uid: String,
    val countryCode: String,
    val countryName: String,
    val nickname: String,
    val streakDays: Int,
    val isSelf: Boolean
)

data class GlobalSyncResult(
    val users: Map<String, GlobalUserRecord>,
    val lastSyncedAtMs: Long,
    val isOnline: Boolean,
    val errorMessage: String? = null
)

enum class FireStage {
    EXTINGUISHED,
    SPARK,
    FLAME,
    BLAZE,
    INFERNO
}

data class BurnStreakState(
    val streakDays: Int,
    val dailyDistractingMinutes: Int,
    val consecutiveOverLimitDays: Int,
    val fireLevel: Int,
    val lastDateKey: String
)

data class AppLockEntry(
    val packageName: String,
    val label: String,
    val unlockAtMs: Long,
    val daysLocked: Int
)

object GlobalFocusRepository {

    const val NPOINT_GLOBAL_BIN_URL = "https://api.npoint.io/600b2658f028105c4e42"
    const val DISTRACTING_DAILY_LIMIT_MIN = 30
    private const val CONNECT_TIMEOUT_MS = 8000
    private const val READ_TIMEOUT_MS = 8000

    val COUNTRIES_LIST: List<CountryCoord> = listOf(
        CountryCoord("AU", "Australia", -25.27, 133.77),
        CountryCoord("AT", "Austria", 47.51, 14.55),
        CountryCoord("AR", "Argentina", -38.41, -63.61),
        CountryCoord("BD", "Bangladesh", 23.68, 90.35),
        CountryCoord("BE", "Belgium", 50.5, 4.46),
        CountryCoord("BR", "Brazil", -14.23, -51.92),
        CountryCoord("CA", "Canada", 56.13, -106.34),
        CountryCoord("CL", "Chile", -35.67, -71.54),
        CountryCoord("CN", "China", 35.86, 104.19),
        CountryCoord("CO", "Colombia", 4.57, -74.29),
        CountryCoord("CZ", "Czechia", 49.81, 15.47),
        CountryCoord("DK", "Denmark", 56.26, 9.5),
        CountryCoord("EG", "Egypt", 26.82, 30.8),
        CountryCoord("ET", "Ethiopia", 9.14, 40.48),
        CountryCoord("FI", "Finland", 61.92, 25.74),
        CountryCoord("FR", "France", 46.22, 2.21),
        CountryCoord("DE", "Germany", 51.16, 10.45),
        CountryCoord("GH", "Ghana", 7.94, -1.02),
        CountryCoord("GR", "Greece", 39.07, 21.82),
        CountryCoord("HK", "Hong Kong", 22.31, 114.16),
        CountryCoord("HU", "Hungary", 47.16, 19.5),
        CountryCoord("IS", "Iceland", 64.96, -19.02),
        CountryCoord("IN", "India", 20.59, 78.96),
        CountryCoord("ID", "Indonesia", -0.78, 113.92),
        CountryCoord("IE", "Ireland", 53.41, -8.24),
        CountryCoord("IL", "Israel", 31.04, 34.85),
        CountryCoord("IT", "Italy", 41.87, 12.56),
        CountryCoord("JP", "Japan", 36.2, 138.25),
        CountryCoord("KE", "Kenya", -0.02, 37.9),
        CountryCoord("KR", "South Korea", 35.9, 127.76),
        CountryCoord("MY", "Malaysia", 4.21, 101.97),
        CountryCoord("MX", "Mexico", 23.63, -102.55),
        CountryCoord("MA", "Morocco", 31.79, -7.09),
        CountryCoord("NP", "Nepal", 28.39, 84.12),
        CountryCoord("NL", "Netherlands", 52.13, 5.29),
        CountryCoord("NZ", "New Zealand", -40.9, 174.88),
        CountryCoord("NG", "Nigeria", 9.08, 8.67),
        CountryCoord("NO", "Norway", 60.47, 8.46),
        CountryCoord("PK", "Pakistan", 30.37, 69.34),
        CountryCoord("PE", "Peru", -9.19, -75.01),
        CountryCoord("PH", "Philippines", 12.87, 121.77),
        CountryCoord("PL", "Poland", 51.91, 19.14),
        CountryCoord("PT", "Portugal", 39.39, -8.22),
        CountryCoord("RO", "Romania", 45.94, 24.96),
        CountryCoord("RU", "Russia", 61.52, 105.31),
        CountryCoord("SA", "Saudi Arabia", 23.88, 45.07),
        CountryCoord("SG", "Singapore", 1.35, 103.81),
        CountryCoord("ZA", "South Africa", -30.55, 22.93),
        CountryCoord("ES", "Spain", 40.46, -3.74),
        CountryCoord("LK", "Sri Lanka", 7.87, 80.77),
        CountryCoord("SE", "Sweden", 60.12, 18.64),
        CountryCoord("CH", "Switzerland", 46.81, 8.22),
        CountryCoord("TW", "Taiwan", 23.69, 120.96),
        CountryCoord("TH", "Thailand", 15.87, 100.99),
        CountryCoord("TR", "Turkey", 38.96, 35.24),
        CountryCoord("UA", "Ukraine", 48.37, 31.16),
        CountryCoord("AE", "United Arab Emirates", 23.42, 53.84),
        CountryCoord("GB", "United Kingdom", 55.37, -3.43),
        CountryCoord("US", "United States", 37.09, -95.71),
        CountryCoord("VN", "Vietnam", 14.05, 108.27)
    )

    fun generateUniqueUid(): String {
        val hex = UUID.randomUUID().toString().replace("-", "").take(14)
        return "agon_$hex"
    }

    fun applyCoordinateOffset(baseLat: Double, baseLng: Double): Pair<Double, Double> {
        val latJitter = (Random.nextDouble() * 2.0 - 1.0) * 1.5
        val lngJitter = (Random.nextDouble() * 2.0 - 1.0) * 1.5
        val lat = (((baseLat + latJitter).coerceIn(-84.0, 84.0)) * 1000.0).roundToInt() / 1000.0
        var lng = baseLng + lngJitter
        if (lng > 180.0) lng -= 360.0
        if (lng < -180.0) lng += 360.0
        val roundedLng = (lng * 1000.0).roundToInt() / 1000.0
        return lat to roundedLng
    }

    fun findCountryName(codeOrName: String): String {
        val byCode = COUNTRIES_LIST.firstOrNull { it.code.equals(codeOrName, ignoreCase = true) }
        if (byCode != null) return byCode.name
        val byName = COUNTRIES_LIST.firstOrNull { it.name.equals(codeOrName, ignoreCase = true) }
        return byName?.name ?: codeOrName
    }

    fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
    }

    fun fireLevelForStreakDays(streakDays: Int): Int = when {
        streakDays <= 0 -> 0
        streakDays <= 2 -> 1
        streakDays <= 6 -> 2
        streakDays <= 13 -> 3
        else -> 4
    }

    fun fireStageFromLevel(level: Int): FireStage = when {
        level <= 0 -> FireStage.EXTINGUISHED
        level == 1 -> FireStage.SPARK
        level == 2 -> FireStage.FLAME
        level == 3 -> FireStage.BLAZE
        else -> FireStage.INFERNO
    }

    fun getEffectiveFireLevel(state: BurnStreakState): Int {
        if (state.consecutiveOverLimitDays >= 7 || state.streakDays <= 0 || state.fireLevel <= 0) {
            return 0
        }
        if (state.dailyDistractingMinutes > DISTRACTING_DAILY_LIMIT_MIN) {
            if (state.consecutiveOverLimitDays + 1 >= 7) return 0
            return max(1, state.fireLevel - 1)
        }
        return state.fireLevel
    }

    fun evaluateCompletedDay(prev: BurnStreakState, nextDateKey: String): BurnStreakState {
        val exceeded = prev.dailyDistractingMinutes > DISTRACTING_DAILY_LIMIT_MIN
        if (!exceeded) {
            val nextStreak = prev.streakDays + 1
            return BurnStreakState(
                streakDays = nextStreak,
                dailyDistractingMinutes = 0,
                consecutiveOverLimitDays = 0,
                fireLevel = fireLevelForStreakDays(nextStreak),
                lastDateKey = nextDateKey
            )
        }

        val nextOverDays = prev.consecutiveOverLimitDays + 1
        if (nextOverDays >= 7) {
            return BurnStreakState(
                streakDays = 0,
                dailyDistractingMinutes = 0,
                consecutiveOverLimitDays = nextOverDays,
                fireLevel = 0,
                lastDateKey = nextDateKey
            )
        }

        val baseLevel = if (prev.fireLevel > 0) prev.fireLevel else fireLevelForStreakDays(prev.streakDays)
        val lowered = if (prev.streakDays <= 0) 0 else max(1, baseLevel - 1)
        return BurnStreakState(
            streakDays = prev.streakDays,
            dailyDistractingMinutes = 0,
            consecutiveOverLimitDays = nextOverDays,
            fireLevel = lowered,
            lastDateKey = nextDateKey
        )
    }

    fun loadBurnStreak(prefs: PrefsManager, nowMs: Long = System.currentTimeMillis()): BurnStreakState {
        val todayKey = todayDateKey(nowMs)
        val raw = prefs.burnStreakJson
        val loaded = if (raw.isNullOrBlank()) {
            BurnStreakState(
                streakDays = 1,
                dailyDistractingMinutes = 0,
                consecutiveOverLimitDays = 0,
                fireLevel = 1,
                lastDateKey = todayKey
            )
        } else {
            runCatching {
                val obj = JSONObject(raw)
                BurnStreakState(
                    streakDays = obj.optInt("streakDays", 1).coerceAtLeast(0),
                    dailyDistractingMinutes = obj.optInt("dailyDistractingMinutes", 0).coerceAtLeast(0),
                    consecutiveOverLimitDays = obj.optInt("consecutiveOverLimitDays", 0).coerceAtLeast(0),
                    fireLevel = obj.optInt("fireLevel", 1).coerceIn(0, 4),
                    lastDateKey = obj.optString("lastDateKey", todayKey).ifBlank { todayKey }
                )
            }.getOrElse {
                BurnStreakState(1, 0, 0, 1, todayKey)
            }
        }

        val finalized = if (loaded.lastDateKey != todayKey) {
            evaluateCompletedDay(loaded, todayKey).also { saveBurnStreak(prefs, it) }
        } else {
            loaded
        }
        if (raw.isNullOrBlank()) {
            saveBurnStreak(prefs, finalized)
        }
        return finalized
    }

    fun saveBurnStreak(prefs: PrefsManager, state: BurnStreakState) {
        val obj = JSONObject().apply {
            put("streakDays", state.streakDays)
            put("dailyDistractingMinutes", state.dailyDistractingMinutes)
            put("consecutiveOverLimitDays", state.consecutiveOverLimitDays)
            put("fireLevel", state.fireLevel)
            put("lastDateKey", state.lastDateKey)
        }
        prefs.burnStreakJson = obj.toString()
    }

    fun refreshDailyDistractingMinutesFromUsageStats(
        context: Context,
        prefs: PrefsManager,
        nowMs: Long = System.currentTimeMillis()
    ): BurnStreakState {
        val current = loadBurnStreak(prefs, nowMs)
        if (!UsageStatsHelper.hasUsageAccessPermission(context)) return current

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return current
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val distractingPkgs = prefs.distractingApps
        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, cal.timeInMillis, nowMs)
        }.getOrNull() ?: return current

        val totalMs = stats
            .filter { it.packageName in distractingPkgs }
            .sumOf { it.totalTimeInForeground }
        val mins = floor(totalMs / 60_000.0).toInt().coerceAtLeast(0)

        return if (mins > current.dailyDistractingMinutes) {
            current.copy(dailyDistractingMinutes = mins).also { saveBurnStreak(prefs, it) }
        } else {
            current
        }
    }

    fun loadAppBlockLocks(
        prefs: PrefsManager,
        nowMs: Long = System.currentTimeMillis()
    ): Map<String, AppLockEntry> {
        val raw = prefs.appBlockLocksJson ?: return emptyMap()
        if (raw.isBlank()) return emptyMap()
        val parsed = LinkedHashMap<String, AppLockEntry>()
        var changed = false
        runCatching {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                val rec = obj.optJSONObject(pkg) ?: continue
                val unlockAt = rec.optLong("unlockAtMs", 0L)
                if (unlockAt > nowMs) {
                    parsed[pkg] = AppLockEntry(
                        packageName = pkg,
                        label = rec.optString("label", pkg),
                        unlockAtMs = unlockAt,
                        daysLocked = rec.optInt("daysLocked", 1).coerceIn(1, 365)
                    )
                } else {
                    changed = true
                }
            }
        }
        if (changed) {
            saveAppBlockLocks(prefs, parsed)
        }
        return parsed
    }

    fun saveAppBlockLocks(prefs: PrefsManager, locks: Map<String, AppLockEntry>) {
        val obj = JSONObject()
        locks.forEach { (pkg, entry) ->
            val rec = JSONObject().apply {
                put("label", entry.label)
                put("unlockAtMs", entry.unlockAtMs)
                put("daysLocked", entry.daysLocked)
            }
            obj.put(pkg, rec)
        }
        prefs.appBlockLocksJson = obj.toString()
    }

    fun blockAppsForDays(
        prefs: PrefsManager,
        apps: List<Pair<String, String>>,
        days: Int,
        nowMs: Long = System.currentTimeMillis()
    ): Map<String, AppLockEntry> {
        val clampedDays = days.coerceIn(1, 365)
        val unlockAtMs = nowMs + clampedDays.toLong() * PrefsManager.ONE_DAY_MILLIS
        val next = LinkedHashMap(loadAppBlockLocks(prefs, nowMs))
        apps.forEach { (pkg, label) ->
            next[pkg] = AppLockEntry(
                packageName = pkg,
                label = label,
                unlockAtMs = unlockAtMs,
                daysLocked = clampedDays
            )
        }
        saveAppBlockLocks(prefs, next)
        return next
    }

    fun getRemainingLockMs(
        prefs: PrefsManager,
        packageName: String,
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        val entry = loadAppBlockLocks(prefs, nowMs)[packageName] ?: return 0L
        return (entry.unlockAtMs - nowMs).coerceAtLeast(0L)
    }

    fun formatLockCountdown(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val days = totalSec / 86_400L
        val hours = (totalSec % 86_400L) / 3_600L
        val mins = (totalSec % 3_600L) / 60L
        val secs = totalSec % 60L
        return if (days > 0L) {
            String.format(Locale.US, "%dd %02dh %02dm %02ds", days, hours, mins, secs)
        } else {
            String.format(Locale.US, "%02dh %02dm %02ds", hours, mins, secs)
        }
    }

    fun loadLocalUserProfile(prefs: PrefsManager): LocalUserProfile? {
        val raw = prefs.userProfileJson ?: return null
        if (raw.isBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val uid = obj.optString("uid", "").trim()
            val c = obj.optString("c", "").trim()
            val lat = obj.optDouble("lat", Double.NaN)
            val lng = obj.optDouble("lng", Double.NaN)
            if (uid.isEmpty() || c.isEmpty() || lat.isNaN() || lng.isNaN()) {
                null
            } else {
                LocalUserProfile(
                    uid = uid,
                    c = c,
                    n = obj.optString("n", ""),
                    lat = lat,
                    lng = lng
                )
            }
        }.getOrNull()
    }

    fun saveLocalUserProfile(prefs: PrefsManager, profile: LocalUserProfile) {
        val obj = JSONObject().apply {
            put("uid", profile.uid)
            put("c", profile.c)
            put("n", profile.n)
            put("lat", profile.lat)
            put("lng", profile.lng)
        }
        prefs.userProfileJson = obj.toString()
    }

    fun loadGlobalUsersCache(prefs: PrefsManager): Pair<Map<String, GlobalUserRecord>, Long> {
        val raw = prefs.globalUsersCacheJson
        val lastSynced = prefs.globalUsersLastSyncedMs
        if (raw.isNullOrBlank()) return emptyMap<String, GlobalUserRecord>() to lastSynced

        val parsed = runCatching {
            parseUsersJson(JSONObject(raw))
        }.getOrDefault(emptyMap())
        return parsed to lastSynced
    }

    fun saveGlobalUsersCache(
        prefs: PrefsManager,
        users: Map<String, GlobalUserRecord>,
        lastSyncedAtMs: Long
    ) {
        prefs.globalUsersCacheJson = serializeUsersMap(users).toString()
        prefs.globalUsersLastSyncedMs = lastSyncedAtMs
    }

    private fun parseUsersJson(usersObj: JSONObject?): Map<String, GlobalUserRecord> {
        if (usersObj == null) return emptyMap()
        val preserved = LinkedHashMap<String, GlobalUserRecord>()
        val keys = usersObj.keys()
        while (keys.hasNext()) {
            val uid = keys.next()
            val recObj = usersObj.optJSONObject(uid) ?: continue
            val lat = recObj.optDouble("lat", 0.0).let { if (it.isFinite()) it else 0.0 }
            val lng = recObj.optDouble("lng", 0.0).let { if (it.isFinite()) it else 0.0 }
            val s = recObj.optInt("s", 0).coerceAtLeast(0)
            preserved[uid] = GlobalUserRecord(
                c = recObj.optString("c", ""),
                n = recObj.optString("n", ""),
                lat = lat,
                lng = lng,
                s = s
            )
        }
        return preserved
    }

    private fun serializeUsersMap(users: Map<String, GlobalUserRecord>): JSONObject {
        val usersObj = JSONObject()
        users.forEach { (uid, rec) ->
            val recObj = JSONObject().apply {
                put("c", rec.c)
                put("n", rec.n)
                put("lat", rec.lat)
                put("lng", rec.lng)
                put("s", rec.s.coerceAtLeast(0))
            }
            usersObj.put(uid, recObj)
        }
        return usersObj
    }

    /**
     * Performs a real background HTTP GET -> merge (preserving all existing users) -> HTTP POST sync
     * against https://api.npoint.io/600b2658f028105c4e42 on Dispatchers.IO and updates the
     * local SharedPreferences cache. Never deletes past or inactive users.
     */
    suspend fun syncWithNpoint(
        prefs: PrefsManager,
        profile: LocalUserProfile?,
        streakDays: Int,
        onGetSuccess: ((Map<String, GlobalUserRecord>) -> Unit)? = null
    ): GlobalSyncResult = withContext(Dispatchers.IO) {
        val (cachedUsers, cachedLastSyncedAt) = loadGlobalUsersCache(prefs)
        val localUsers = LinkedHashMap<String, GlobalUserRecord>(cachedUsers)
        val safeStreak = streakDays.coerceAtLeast(0)

        if (profile != null) {
            localUsers[profile.uid] = GlobalUserRecord(
                c = profile.c,
                n = profile.n,
                lat = profile.lat,
                lng = profile.lng,
                s = safeStreak
            )
        }

        saveGlobalUsersCache(prefs, localUsers, cachedLastSyncedAt)

        var getSucceeded = false
        var mergedUsers: Map<String, GlobalUserRecord> = localUsers

        try {
            // 1. Real HTTP GET from npoint.io
            val remoteJsonText = httpGet(NPOINT_GLOBAL_BIN_URL)
            val remoteRoot = if (remoteJsonText.isBlank()) JSONObject() else JSONObject(remoteJsonText)
            val remoteUsers = parseUsersJson(remoteRoot.optJSONObject("users"))

            // Always preserve all existing entries in users; never remove inactive users
            val merged = LinkedHashMap<String, GlobalUserRecord>(localUsers.size + remoteUsers.size + 1)
            merged.putAll(localUsers)
            merged.putAll(remoteUsers)

            if (profile != null) {
                merged[profile.uid] = GlobalUserRecord(
                    c = profile.c,
                    n = profile.n,
                    lat = profile.lat,
                    lng = profile.lng,
                    s = safeStreak
                )
            }

            getSucceeded = true
            mergedUsers = merged
            val getNow = System.currentTimeMillis()
            saveGlobalUsersCache(prefs, merged, getNow)

            // Switch UI badge from Offline cache to Synced immediately upon GET success
            if (onGetSuccess != null) {
                withContext(Dispatchers.Main) {
                    onGetSuccess(merged)
                }
            }

            // 2. Real HttpsURLConnection POST back to npoint.io when local user profile is set
            if (profile != null) {
                runCatching {
                    val payload = JSONObject().apply {
                        put("users", serializeUsersMap(merged))
                    }
                    httpPostJson(NPOINT_GLOBAL_BIN_URL, payload.toString())
                }
            }

            val now = System.currentTimeMillis()
            saveGlobalUsersCache(prefs, merged, now)
            GlobalSyncResult(
                users = merged,
                lastSyncedAtMs = now,
                isOnline = true,
                errorMessage = null
            )
        } catch (t: Throwable) {
            GlobalSyncResult(
                users = mergedUsers,
                lastSyncedAtMs = if (getSucceeded) System.currentTimeMillis() else cachedLastSyncedAt,
                isOnline = getSucceeded,
                errorMessage = t.message
            )
        }
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpsURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("npoint GET failed ($code): $body")
            }
            return body
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPostJson(urlString: String, jsonBody: String): String {
        val conn = (URL(urlString).openConnection() as HttpsURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            useCaches = false
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(jsonBody)
                writer.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("npoint POST failed ($code): $body")
            }
            return body
        } finally {
            conn.disconnect()
        }
    }

    fun buildGlobalLeaderboard(
        users: Map<String, GlobalUserRecord>,
        selfUid: String?
    ): List<GlobalLeaderboardRow> {
        return users.entries
            .map { (uid, rec) ->
                GlobalLeaderboardRow(
                    uid = uid,
                    countryCode = rec.c,
                    countryName = findCountryName(rec.c),
                    nickname = rec.n.trim(),
                    streakDays = rec.s,
                    isSelf = uid == selfUid
                )
            }
            .sortedWith(
                compareByDescending<GlobalLeaderboardRow> { it.streakDays }
                    .thenByDescending { it.isSelf }
                    .thenBy { it.countryName }
            )
    }
}

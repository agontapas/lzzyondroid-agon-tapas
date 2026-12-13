package com.clarity.wellbeing.ui.launcher

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.clarity.wellbeing.MainActivity
import com.clarity.wellbeing.R
import com.clarity.wellbeing.data.local.AppLockEntry
import com.clarity.wellbeing.data.local.GlobalFocusRepository
import com.clarity.wellbeing.data.local.LocaleHelper
import com.clarity.wellbeing.data.local.PrefsManager
import com.clarity.wellbeing.data.local.SolidPalette
import com.clarity.wellbeing.data.local.WallpaperMode
import com.clarity.wellbeing.system.InstalledAppInfo
import com.clarity.wellbeing.system.InstalledAppsHelper
import com.clarity.wellbeing.system.SafeSearchBlocker
import com.clarity.wellbeing.ui.theme.AccentBlue
import com.clarity.wellbeing.ui.theme.AmoledBlack
import com.clarity.wellbeing.ui.theme.ClarityTheme
import com.clarity.wellbeing.ui.theme.HairlineBorder
import com.clarity.wellbeing.ui.theme.SurfaceDark
import com.clarity.wellbeing.ui.theme.SurfaceElevated
import com.clarity.wellbeing.ui.theme.TextPrimary
import com.clarity.wellbeing.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MinimalistHomeActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = PrefsManager(this)

        setContent {
            ClarityTheme {
                MinimalistLauncherRoot(prefs = prefs)
            }
        }
    }
}

@Composable
private fun MinimalistLauncherRoot(prefs: PrefsManager) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var wallpaperMode by remember { mutableStateOf(prefs.wallpaperMode) }
    var solidPalette by remember { mutableStateOf(prefs.solidPalette) }
    var hiddenPackages by remember { mutableStateOf(prefs.hiddenLauncherPackages) }
    var distractingApps by remember { mutableStateOf(prefs.distractingApps) }
    var appBlockLocks by remember { mutableStateOf(GlobalFocusRepository.loadAppBlockLocks(prefs)) }
    val isPaper = wallpaperMode == WallpaperMode.SOLID && solidPalette == SolidPalette.PAPER
    val inkColor = if (isPaper) Color(0xFF18181B) else Color(0xFFF4F4F5)
    val mutedInk = inkColor.copy(alpha = 0.65f)
    val cardBg = if (isPaper) Color(0xFFE7E2D8).copy(alpha = 0.85f) else Color(0xCC0B0B0D)
    val borderCol = if (isPaper) Color(0xFFD4CFC4) else Color(0xFF232328)

    // Center Page = index 1 (0 = Productivity Bar, 1 = Main Home, 2 = App Drawer)
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })

    var allApps by remember {
        mutableStateOf(InstalledAppsHelper.queryAllLaunchableApps(context))
    }
    var pinnedPackages by remember {
        mutableStateOf(InstalledAppsHelper.resolveOrInitPinnedPackages(context, prefs, allApps))
    }

    var globalUserDots by remember {
        mutableStateOf(GlobalFocusRepository.loadGlobalUsersCache(prefs).first.values.toList())
    }
    var activeLockedDialogEntry by remember { mutableStateOf<AppLockEntry?>(null) }

    LaunchedEffect(Unit) {
        val profile = GlobalFocusRepository.loadLocalUserProfile(prefs)
        val streak = GlobalFocusRepository.loadBurnStreak(prefs)
        val synced = GlobalFocusRepository.syncWithNpoint(prefs, profile, streak.streakDays)
        globalUserDots = synced.users.values.toList()
    }

    // Periodically expire finished app locks
    LaunchedEffect(Unit) {
        while (true) {
            appBlockLocks = GlobalFocusRepository.loadAppBlockLocks(prefs)
            delay(1000L)
        }
    }

    // Re-query installed apps & custom pinned selection on resume so edits reflect immediately
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val refreshed = InstalledAppsHelper.queryAllLaunchableApps(context)
                allApps = refreshed
                pinnedPackages = InstalledAppsHelper.resolveOrInitPinnedPackages(context, prefs, refreshed)
                hiddenPackages = prefs.hiddenLauncherPackages
                distractingApps = prefs.distractingApps
                appBlockLocks = GlobalFocusRepository.loadAppBlockLocks(prefs)
                wallpaperMode = prefs.wallpaperMode
                solidPalette = prefs.solidPalette
                globalUserDots = GlobalFocusRepository.loadGlobalUsersCache(prefs).first.values.toList()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MinimalistWallpaperBackground(
            mode = wallpaperMode,
            solidPalette = solidPalette,
            globalUserDots = globalUserDots
        )

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> ProductivityBarPage(
                        prefs = prefs,
                        inkColor = inkColor,
                        mutedInk = mutedInk,
                        cardBg = cardBg,
                        borderCol = borderCol
                    )
                    1 -> MainHomePage(
                        prefs = prefs,
                        allApps = allApps,
                        pinnedPackages = pinnedPackages,
                        appBlockLocks = appBlockLocks,
                        onOpenLockedDialog = { entry -> activeLockedDialogEntry = entry },
                        inkColor = inkColor,
                        mutedInk = mutedInk,
                        cardBg = cardBg,
                        borderCol = borderCol
                    )
                    2 -> AppDrawerPage(
                        prefs = prefs,
                        allApps = allApps,
                        hiddenPackages = hiddenPackages,
                        onToggleHidden = { pkg ->
                            val updated = if (pkg in hiddenPackages) {
                                hiddenPackages - pkg
                            } else {
                                hiddenPackages + pkg
                            }
                            hiddenPackages = updated
                            prefs.hiddenLauncherPackages = updated
                        },
                        distractingApps = distractingApps,
                        onToggleDistracting = { pkg ->
                            val updated = if (pkg in distractingApps) {
                                distractingApps - pkg
                            } else {
                                distractingApps + pkg
                            }
                            distractingApps = updated
                            prefs.distractingApps = updated
                        },
                        appBlockLocks = appBlockLocks,
                        onLockApps = { appsToLock, days ->
                            appBlockLocks = GlobalFocusRepository.blockAppsForDays(prefs, appsToLock, days)
                        },
                        onOpenLockedDialog = { entry -> activeLockedDialogEntry = entry },
                        wallpaperMode = wallpaperMode,
                        solidPalette = solidPalette,
                        onChangeWallpaperMode = { mode ->
                            wallpaperMode = mode
                            prefs.wallpaperMode = mode
                        },
                        onChangeSolidPalette = { palette ->
                            solidPalette = palette
                            prefs.solidPalette = palette
                        },
                        inkColor = inkColor,
                        mutedInk = mutedInk,
                        cardBg = cardBg,
                        borderCol = borderCol
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (selected) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (selected) inkColor else inkColor.copy(alpha = 0.25f))
                    )
                }
            }
        }
    }

    activeLockedDialogEntry?.let { entry ->
        AppLockedCountdownDialog(
            entry = entry,
            onDismiss = { activeLockedDialogEntry = null }
        )
    }
}

@Composable
private fun MainHomePage(
    prefs: PrefsManager,
    allApps: List<InstalledAppInfo>,
    pinnedPackages: List<String>,
    appBlockLocks: Map<String, AppLockEntry>,
    onOpenLockedDialog: (AppLockEntry) -> Unit,
    inkColor: Color,
    mutedInk: Color,
    cardBg: Color,
    borderCol: Color
) {
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var searchQuery by remember { mutableStateOf("") }
    var activeSearchUrl by remember { mutableStateOf<String?>(null) }
    var blockedReason by remember { mutableStateOf<String?>(null) }
    val blockedQueryMsg = stringResource(R.string.search_blocked_query_msg)

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val timeStr = remember(nowMs / 1000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs))
    }
    val dateStr = remember(nowMs / 60_000L) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs))
    }

    val pinnedApps = remember(pinnedPackages, allApps) {
        val appsByPkg = allApps.associateBy { it.packageName }
        pinnedPackages
            .take(InstalledAppsHelper.MAX_PINNED_APPS)
            .mapNotNull { pkg -> appsByPkg[pkg] }
    }

    val triggerHomeSearch: () -> Unit = {
        val trimmed = searchQuery.trim()
        if (trimmed.isNotEmpty()) {
            if (prefs.blockAdultContentDeviceWide && SafeSearchBlocker.isQueryBlocked(trimmed)) {
                activeSearchUrl = null
                blockedReason = blockedQueryMsg
            } else {
                blockedReason = null
                activeSearchUrl = SafeSearchBlocker.buildSafeSearchUrl(trimmed)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = timeStr,
                fontSize = 48.sp,
                fontWeight = FontWeight.Light,
                color = inkColor,
                letterSpacing = (-1).sp
            )
            Text(
                text = dateStr,
                fontSize = 15.sp,
                color = mutedInk
            )
        }

        if (activeSearchUrl != null || blockedReason != null) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = AccentBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.search_reader_header),
                            fontSize = 12.sp,
                            color = inkColor
                        )
                    }
                    TextButton(
                        onClick = {
                            activeSearchUrl = null
                            blockedReason = null
                        }
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.close_search),
                            tint = inkColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.close_search), color = inkColor, fontSize = 12.sp)
                    }
                }

                if (blockedReason != null) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardBg)
                            .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.search_blocked_title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkColor
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = blockedReason ?: "",
                                fontSize = 13.sp,
                                color = mutedInk,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    HomeSafeSearchWebView(
                        url = activeSearchUrl!!,
                        customBlockedDomains = prefs.blockedCustomDomains,
                        blockAdult = prefs.blockAdultContentDeviceWide,
                        onBlockedNavigation = { reason ->
                            blockedReason = reason
                            activeSearchUrl = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                pinnedApps.forEach { app ->
                    val lockEntry = appBlockLocks[app.packageName]?.takeIf { it.unlockAtMs > nowMs }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (lockEntry != null) {
                                    onOpenLockedDialog(lockEntry)
                                } else {
                                    InstalledAppsHelper.launchPackage(context, app.packageName)
                                }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = app.label,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Normal,
                            color = if (lockEntry != null) mutedInk else inkColor
                        )
                        if (lockEntry != null) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Home Screen Search Bar only (zero streak cards or timers)
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, borderCol),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.search_go),
                        tint = mutedInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                color = mutedInk,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = inkColor, fontSize = 14.sp),
                            cursorBrush = SolidColor(inkColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { triggerHomeSearch() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.search_go),
                            color = AccentBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable { triggerHomeSearch() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val dialIntent = Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(dialIntent) }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(cardBg)
                        .border(1.dp, borderCol, CircleShape)
                ) {
                    Icon(Icons.Outlined.Call, contentDescription = null, tint = inkColor)
                }

                IconButton(
                    onClick = {
                        val smsIntent = Intent.makeMainSelectorActivity(
                            Intent.ACTION_MAIN,
                            Intent.CATEGORY_APP_MESSAGING
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(smsIntent) }.onFailure {
                            val fallback = Intent(Intent.ACTION_MAIN).apply {
                                addCategory(Intent.CATEGORY_APP_MESSAGING)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(fallback) }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(cardBg)
                        .border(1.dp, borderCol, CircleShape)
                ) {
                    Icon(Icons.Outlined.Message, contentDescription = null, tint = inkColor)
                }
            }
        }
    }
}

@Composable
private fun ProductivityBarPage(
    prefs: PrefsManager,
    inkColor: Color,
    mutedInk: Color,
    cardBg: Color,
    borderCol: Color
) {
    val context = LocalContext.current
    var noteText by remember { mutableStateOf(prefs.launcherNotes) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(stringResource(R.string.app_name), fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = inkColor)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                label = stringResource(R.string.tile_calendar),
                cardBg = cardBg,
                borderCol = borderCol,
                inkColor = inkColor,
                modifier = Modifier.weight(1f),
                onClick = {
                    val calIntent = Intent.makeMainSelectorActivity(
                        Intent.ACTION_MAIN,
                        Intent.CATEGORY_APP_CALENDAR
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(calIntent) }.onFailure {
                        InstalledAppsHelper.launchPackage(context, "com.google.android.calendar")
                    }
                }
            )
            QuickTile(
                label = stringResource(R.string.tile_drive),
                cardBg = cardBg,
                borderCol = borderCol,
                inkColor = inkColor,
                modifier = Modifier.weight(1f),
                onClick = { InstalledAppsHelper.launchPackage(context, "com.google.android.apps.docs") }
            )
            QuickTile(
                label = stringResource(R.string.app_name),
                cardBg = cardBg,
                borderCol = borderCol,
                inkColor = inkColor,
                modifier = Modifier.weight(1f),
                onClick = {
                    context.startActivity(
                        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            )
        }

        Surface(
            color = cardBg,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, borderCol),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.notes_title), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = mutedInk)
                Spacer(Modifier.height(10.dp))
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (noteText.isEmpty()) {
                        Text(
                            text = stringResource(R.string.notes_placeholder),
                            fontSize = 14.sp,
                            color = mutedInk
                        )
                    }
                    BasicTextField(
                        value = noteText,
                        onValueChange = {
                            noteText = it
                            prefs.launcherNotes = it
                        },
                        textStyle = TextStyle(color = inkColor, fontSize = 14.sp, lineHeight = 20.sp),
                        cursorBrush = SolidColor(inkColor),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppDrawerPage(
    prefs: PrefsManager,
    allApps: List<InstalledAppInfo>,
    hiddenPackages: Set<String>,
    onToggleHidden: (String) -> Unit,
    distractingApps: Set<String>,
    onToggleDistracting: (String) -> Unit,
    appBlockLocks: Map<String, AppLockEntry>,
    onLockApps: (List<Pair<String, String>>, Int) -> Unit,
    onOpenLockedDialog: (AppLockEntry) -> Unit,
    wallpaperMode: WallpaperMode,
    solidPalette: SolidPalette,
    onChangeWallpaperMode: (WallpaperMode) -> Unit,
    onChangeSolidPalette: (SolidPalette) -> Unit,
    inkColor: Color,
    mutedInk: Color,
    cardBg: Color,
    borderCol: Color
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showHiddenApps by remember { mutableStateOf(false) }
    var selectedAppForOptions by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var showMultiBlockDialog by remember { mutableStateOf(false) }
    var preselectedPackagesForBlock by remember { mutableStateOf<Set<String>>(emptySet()) }

    val visibleApps = remember(searchQuery, allApps, hiddenPackages) {
        val q = searchQuery.trim().lowercase()
        allApps.filter { app ->
            app.packageName !in hiddenPackages &&
                (q.isEmpty() || app.label.lowercase().contains(q))
        }
    }

    val hiddenApps = remember(allApps, hiddenPackages) {
        allApps.filter { it.packageName in hiddenPackages }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Surface(
            color = cardBg,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, borderCol),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = mutedInk, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(stringResource(R.string.search_apps_placeholder), color = mutedInk, fontSize = 14.sp)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = inkColor, fontSize = 14.sp),
                        cursorBrush = SolidColor(inkColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Block Multiple Apps bar (Custom Multi-Day App Blocker)
        Surface(
            color = cardBg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, borderCol),
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    preselectedPackagesForBlock = emptySet()
                    showMultiBlockDialog = true
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.btn_block_multiple_apps),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = inkColor
                    )
                }
                if (appBlockLocks.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.locked_count_badge_fmt, appBlockLocks.size),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF59E0B)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Surface(
            color = cardBg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, borderCol),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.launcher_wallpaper), fontSize = 11.sp, color = mutedInk, fontWeight = FontWeight.Medium)
                    Text(stringResource(wallpaperMode.titleRes()), fontSize = 11.sp, color = inkColor, fontWeight = FontWeight.SemiBold)
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(WallpaperMode.entries, key = { it.id }) { mode ->
                        val active = wallpaperMode == mode
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) inkColor else Color.Transparent)
                                .border(1.dp, if (active) inkColor else borderCol, RoundedCornerShape(8.dp))
                                .clickable { onChangeWallpaperMode(mode) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(mode.swatchColor())
                            )
                            Text(
                                text = stringResource(mode.titleRes()),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (active) (if (inkColor == Color(0xFF18181B)) Color.White else Color.Black) else inkColor
                            )
                        }
                    }
                }
                if (wallpaperMode == WallpaperMode.SOLID) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SolidPalette.entries.forEach { palette ->
                            val active = solidPalette == palette
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, if (active) inkColor else borderCol, RoundedCornerShape(8.dp))
                                    .clickable { onChangeSolidPalette(palette) }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = palette.label.substringBefore(" "),
                                    fontSize = 10.sp,
                                    color = inkColor
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        val nowMs = System.currentTimeMillis()
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(visibleApps, key = { it.packageName }) { app ->
                val lockEntry = appBlockLocks[app.packageName]?.takeIf { it.unlockAtMs > nowMs }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                if (lockEntry != null) {
                                    onOpenLockedDialog(lockEntry)
                                } else {
                                    InstalledAppsHelper.launchPackage(context, app.packageName)
                                }
                            },
                            onLongClick = { selectedAppForOptions = app }
                        )
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Clean app names (no flame icons next to distracting apps) + subtle lock icon when blocked
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = app.label,
                            fontSize = 17.sp,
                            color = if (lockEntry != null) mutedInk else inkColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (lockEntry != null) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = stringResource(R.string.app_locked_title),
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { selectedAppForOptions = app },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = app.label,
                            tint = mutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (hiddenApps.isNotEmpty()) {
                item(key = "hidden_apps_header") {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showHiddenApps = !showHiddenApps },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.hidden_apps_fmt, hiddenApps.size),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = inkColor
                                )
                                Text(
                                    text = stringResource(if (showHiddenApps) R.string.btn_hide else R.string.btn_open),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = mutedInk
                                )
                            }
                            if (showHiddenApps) {
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(color = borderCol)
                                Spacer(Modifier.height(4.dp))
                                hiddenApps.forEach { hidden ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = hidden.label,
                                            fontSize = 14.sp,
                                            color = mutedInk,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { selectedAppForOptions = hidden }
                                        )
                                        Text(
                                            text = stringResource(R.string.btn_unhide),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = inkColor,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, borderCol, RoundedCornerShape(8.dp))
                                                .clickable { onToggleHidden(hidden.packageName) }
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedAppForOptions?.let { app ->
        val isHidden = app.packageName in hiddenPackages
        val isDistracting = app.packageName in distractingApps
        val activeLock = appBlockLocks[app.packageName]?.takeIf { it.unlockAtMs > System.currentTimeMillis() }
        AlertDialog(
            onDismissRequest = { selectedAppForOptions = null },
            containerColor = SurfaceDark,
            title = {
                Column {
                    Text(app.label, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(app.packageName, color = TextSecondary, fontSize = 11.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            selectedAppForOptions = null
                            if (activeLock != null) {
                                onOpenLockedDialog(activeLock)
                            } else {
                                InstalledAppsHelper.launchPackage(context, app.packageName)
                            }
                        },
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.app_opt_open), color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            onToggleDistracting(app.packageName)
                            selectedAppForOptions = null
                        },
                        border = BorderStroke(1.dp, if (isDistracting) Color(0xFFF97316) else HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(
                                if (isDistracting) R.string.app_opt_unmark_distracting
                                else R.string.app_opt_mark_distracting
                            ),
                            color = if (isDistracting) Color(0xFFF97316) else TextPrimary
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            selectedAppForOptions = null
                            if (activeLock != null) {
                                onOpenLockedDialog(activeLock)
                            } else {
                                preselectedPackagesForBlock = setOf(app.packageName)
                                showMultiBlockDialog = true
                            }
                        },
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.app_opt_block_app), color = Color(0xFFFBBF24))
                    }
                    OutlinedButton(
                        onClick = {
                            selectedAppForOptions = null
                            openAppInfo(context, app.packageName)
                        },
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.app_opt_info), color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            onToggleHidden(app.packageName)
                            selectedAppForOptions = null
                        },
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(if (isHidden) R.string.app_opt_unhide else R.string.app_opt_hide),
                            color = TextPrimary
                        )
                    }
                    OutlinedButton(
                        enabled = !app.isSystemApp,
                        onClick = {
                            selectedAppForOptions = null
                            requestUninstallApp(context, app.packageName)
                        },
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(if (app.isSystemApp) R.string.app_opt_system else R.string.app_opt_uninstall),
                            color = if (app.isSystemApp) TextSecondary else Color(0xFFF87171)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedAppForOptions = null }) {
                    Text(stringResource(R.string.btn_close), color = TextSecondary)
                }
            }
        )
    }

    if (showMultiBlockDialog) {
        BlockMultipleAppsDialog(
            allApps = allApps,
            distractingApps = distractingApps,
            initialSelectedPackages = preselectedPackagesForBlock,
            onDismiss = { showMultiBlockDialog = false },
            onConfirmLock = { selectedPkgs, days ->
                val pairs = allApps
                    .filter { it.packageName in selectedPkgs }
                    .map { it.packageName to it.label }
                if (pairs.isNotEmpty()) {
                    onLockApps(pairs, days)
                }
                showMultiBlockDialog = false
            }
        )
    }
}

@Composable
private fun BlockMultipleAppsDialog(
    allApps: List<InstalledAppInfo>,
    distractingApps: Set<String>,
    initialSelectedPackages: Set<String>,
    onDismiss: () -> Unit,
    onConfirmLock: (Set<String>, Int) -> Unit
) {
    var selectedPackages by remember(initialSelectedPackages) {
        mutableStateOf(initialSelectedPackages)
    }
    var daysInput by remember { mutableStateOf("7") }
    var searchFilter by remember { mutableStateOf("") }

    val parsedDays = daysInput.trim().toIntOrNull()?.coerceIn(1, 365) ?: 0
    val filteredApps = remember(allApps, searchFilter) {
        val q = searchFilter.trim().lowercase()
        if (q.isEmpty()) allApps else allApps.filter { it.label.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Text(
                text = stringResource(R.string.block_apps_modal_title),
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = daysInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        daysInput = digits
                    },
                    singleLine = true,
                    label = { Text(stringResource(R.string.custom_days_label), fontSize = 12.sp) },
                    placeholder = { Text(stringResource(R.string.custom_days_hint), fontSize = 12.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchFilter,
                        onValueChange = { searchFilter = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.search_apps_placeholder), fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            val matchingDistracting = allApps
                                .filter { it.packageName in distractingApps }
                                .map { it.packageName }
                                .toSet()
                            selectedPackages = selectedPackages + matchingDistracting
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.btn_select_distracting),
                            color = Color(0xFFF59E0B),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val checked = app.packageName in selectedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (checked) Color(0x1AF59E0B) else AmoledBlack)
                                .border(
                                    1.dp,
                                    if (checked) Color(0x66F59E0B) else HairlineBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    selectedPackages = if (checked) {
                                        selectedPackages - app.packageName
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = app.label,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedPackages = if (checked) {
                                        selectedPackages - app.packageName
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Color(0xFFF59E0B),
                                    checkmarkColor = AmoledBlack
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedPackages.isNotEmpty() && parsedDays in 1..365,
                onClick = { onConfirmLock(selectedPackages, parsedDays) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF59E0B),
                    contentColor = AmoledBlack
                )
            ) {
                Text(
                    text = stringResource(R.string.btn_lock_selected_fmt, selectedPackages.size),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = TextSecondary)
            }
        }
    )
}

@Composable
private fun AppLockedCountdownDialog(
    entry: AppLockEntry,
    onDismiss: () -> Unit
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(entry.packageName) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val remainingMs = (entry.unlockAtMs - nowMs).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "${entry.label} · ${stringResource(R.string.app_locked_title)}",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.app_locked_desc),
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
                Surface(
                    color = AmoledBlack,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0x4DF59E0B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.remaining_countdown_label),
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = GlobalFocusRepository.formatLockCountdown(remainingMs),
                            color = Color(0xFFFBBF24),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TextPrimary,
                    contentColor = AmoledBlack
                )
            ) {
                Text(stringResource(R.string.btn_back_to_drawer), fontSize = 12.sp)
            }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun HomeSafeSearchWebView(
    url: String,
    customBlockedDomains: Set<String>,
    blockAdult: Boolean,
    onBlockedNavigation: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val blockedPrefix = stringResource(R.string.search_blocked_title)
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.apply {
                    javaScriptEnabled = true
                    loadsImagesAutomatically = false
                    blockNetworkImage = true
                    domStorageEnabled = false
                    cacheMode = WebSettings.LOAD_NO_CACHE
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val target = request?.url?.toString() ?: return false
                        if (SafeSearchBlocker.isUrlBlocked(target, customBlockedDomains, blockAdult)) {
                            onBlockedNavigation("$blockedPrefix: ${request.url.host}")
                            return true
                        }
                        return false
                    }

                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val reqUrl = request?.url?.toString() ?: return null
                        if (SafeSearchBlocker.shouldBlockRequestAsAdOrTracker(reqUrl) ||
                            SafeSearchBlocker.isUrlBlocked(reqUrl, customBlockedDomains, blockAdult)
                        ) {
                            return SafeSearchBlocker.emptyWebResourceResponse()
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                        super.onPageFinished(view, loadedUrl)
                        view?.evaluateJavascript(SafeSearchBlocker.DISTRACTION_STRIP_JS, null)
                    }
                }
                loadUrl(url)
            }
        },
        update = { webView ->
            if (webView.url != url) {
                webView.loadUrl(url)
            }
        }
    )
}

@Composable
private fun QuickTile(
    label: String,
    cardBg: Color,
    borderCol: Color,
    inkColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = cardBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderCol),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = inkColor)
        }
    }
}

private fun openAppInfo(context: Context, pkg: String) {
    val infoIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", pkg, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(infoIntent) }
}

private fun requestUninstallApp(context: Context, pkg: String) {
    val deleteIntent = Intent(Intent.ACTION_DELETE).apply {
        data = Uri.fromParts("package", pkg, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(deleteIntent) }.onFailure {
        openAppInfo(context, pkg)
    }
}

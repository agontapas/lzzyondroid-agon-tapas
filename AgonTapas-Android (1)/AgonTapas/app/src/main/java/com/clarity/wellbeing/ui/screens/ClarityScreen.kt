package com.clarity.wellbeing.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.clarity.wellbeing.R
import com.clarity.wellbeing.data.local.FireStage
import com.clarity.wellbeing.data.local.GlobalFocusRepository
import com.clarity.wellbeing.data.local.LocalUserProfile
import com.clarity.wellbeing.data.local.LocaleHelper
import com.clarity.wellbeing.data.local.PrefsManager
import com.clarity.wellbeing.system.DailyUsagePoint
import com.clarity.wellbeing.system.SafeSearchBlocker
import com.clarity.wellbeing.system.UsageStatsHelper
import com.clarity.wellbeing.ui.components.CountrySetupDialog
import com.clarity.wellbeing.ui.theme.APP_DOT_LINE_WALLPAPERS
import com.clarity.wellbeing.ui.theme.AccentBlue
import com.clarity.wellbeing.ui.theme.AccentDanger
import com.clarity.wellbeing.ui.theme.AmoledBlack
import com.clarity.wellbeing.ui.theme.AppDotLineWallpaper
import com.clarity.wellbeing.ui.theme.EmeraldAccent
import com.clarity.wellbeing.ui.theme.HairlineBorder
import com.clarity.wellbeing.ui.theme.SurfaceDark
import com.clarity.wellbeing.ui.theme.SurfaceElevated
import com.clarity.wellbeing.ui.theme.TextMuted
import com.clarity.wellbeing.ui.theme.TextPrimary
import com.clarity.wellbeing.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun ClarityScreen(
    prefs: PrefsManager,
    appWallpaperIndex: Int,
    onAppWallpaperChange: (Int) -> Unit,
    currentLanguageTag: String,
    onOpenLanguagePicker: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasUsagePermission by remember {
        mutableStateOf(UsageStatsHelper.hasUsageAccessPermission(context))
    }
    var weeklyUsage by remember {
        mutableStateOf(
            if (hasUsagePermission) UsageStatsHelper.getWeeklyScreenTime(context)
            else emptyList()
        )
    }

    var burnStreakState by remember {
        mutableStateOf(GlobalFocusRepository.refreshDailyDistractingMinutesFromUsageStats(context, prefs))
    }
    var localProfile by remember {
        mutableStateOf(GlobalFocusRepository.loadLocalUserProfile(prefs))
    }
    var globalUsers by remember {
        mutableStateOf(GlobalFocusRepository.loadGlobalUsersCache(prefs).first)
    }
    var isSyncingGlobal by remember { mutableStateOf(false) }
    var isOnlineSync by remember { mutableStateOf(false) }
    var showCountryDialog by remember { mutableStateOf(false) }
    var showQuickGuideDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    val runGlobalSync: (LocalUserProfile?, Int) -> Unit = { activeProfile, streakDays ->
        scope.launch {
            isSyncingGlobal = true
            val result = GlobalFocusRepository.syncWithNpoint(
                prefs = prefs,
                profile = activeProfile,
                streakDays = streakDays,
                onGetSuccess = { fetchedUsers ->
                    globalUsers = fetchedUsers
                    isOnlineSync = true
                }
            )
            globalUsers = result.users
            isOnlineSync = result.isOnline
            isSyncingGlobal = false
        }
    }

    LaunchedEffect(Unit) {
        val refreshed = GlobalFocusRepository.refreshDailyDistractingMinutesFromUsageStats(context, prefs)
        burnStreakState = refreshed
        runGlobalSync(localProfile, refreshed.streakDays)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = UsageStatsHelper.hasUsageAccessPermission(context)
                hasUsagePermission = granted
                if (granted) {
                    weeklyUsage = UsageStatsHelper.getWeeklyScreenTime(context)
                }
                val refreshed = GlobalFocusRepository.refreshDailyDistractingMinutesFromUsageStats(context, prefs)
                burnStreakState = refreshed
                runGlobalSync(localProfile, refreshed.streakDays)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var searchQuery by remember { mutableStateOf("") }
    var activeSearchUrl by remember { mutableStateOf<String?>(null) }
    var blockedReason by remember { mutableStateOf<String?>(null) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showNotice by remember { mutableStateOf(false) }

    val tipOptions = listOf(10, 20, 50, 100)
    val blockedQueryMsg = stringResource(R.string.search_blocked_query_msg)

    val categories: List<Pair<String, Int>> = listOf(
        "Flowers" to R.string.cat_flowers,
        "Space" to R.string.cat_space,
        "Paintings" to R.string.cat_paintings
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = activeSearchUrl == null && blockedReason == null,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = SurfaceDark,
                drawerContentColor = TextPrimary,
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.menu_title), style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.close_menu_desc),
                                tint = TextSecondary
                            )
                        }
                    }
                    HorizontalDivider(color = HairlineBorder)

                    // Language & Region Selector Card
                    Surface(
                        color = AmoledBlack,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch { drawerState.close() }
                                onOpenLanguagePicker()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = null,
                                    tint = AccentBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.language_picker_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp)
                                    )
                                    Text(
                                        text = LocaleHelper.findLabel(currentLanguageTag),
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.btn_open),
                                color = AccentBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // 1. Voluntary Support Card
                    Surface(
                        color = AmoledBlack,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(R.string.support_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.support_subtitle),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                tipOptions.take(2).forEach { amount ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SurfaceElevated)
                                            .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                            .clickable {
                                                val payUrl = Uri.parse(
                                                    "https://clarity-wellbeing.example/support?amount=$amount&currency=INR"
                                                )
                                                context.startActivity(Intent(Intent.ACTION_VIEW, payUrl))
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("₹$amount", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                tipOptions.drop(2).forEach { amount ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SurfaceElevated)
                                            .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                            .clickable {
                                                val payUrl = Uri.parse(
                                                    "https://clarity-wellbeing.example/support?amount=$amount&currency=INR"
                                                )
                                                context.startActivity(Intent(Intent.ACTION_VIEW, payUrl))
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("₹$amount", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }

                    // 2. 20 Dot-Art App Wallpapers (Flowers, Space & Paintings)
                    Surface(
                        color = AmoledBlack,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.dot_wallpapers_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp)
                                )
                                val offText = stringResource(R.string.off_label)
                                Text(
                                    text = if (appWallpaperIndex == -1) "$offText ✓" else offText,
                                    color = if (appWallpaperIndex == -1) AccentBlue else TextSecondary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.clickable { onAppWallpaperChange(-1) }
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            categories.forEach { (categoryKey, @StringRes categoryRes) ->
                                val catPresets = APP_DOT_LINE_WALLPAPERS.filter { it.category == categoryKey }
                                Text(
                                    text = "${stringResource(categoryRes)} (${catPresets.size})",
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(bottom = 6.dp, top = 2.dp)
                                )
                                catPresets.chunked(4).forEach { rowPresets ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowPresets.forEach { preset ->
                                            val selected = appWallpaperIndex == preset.id
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(AmoledBlack)
                                                    .border(
                                                        width = if (selected) 1.5.dp else 1.dp,
                                                        color = if (selected) AccentBlue else HairlineBorder,
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable { onAppWallpaperChange(preset.id) }
                                            ) {
                                                AppDotLineWallpaper(styleIndex = preset.id, isThumbnail = true)
                                            }
                                        }
                                        repeat(4 - rowPresets.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                            val activePreset = APP_DOT_LINE_WALLPAPERS.getOrNull(appWallpaperIndex)
                            val activeLabel = if (activePreset != null) {
                                "${activePreset.name} · ${activePreset.category}"
                            } else {
                                stringResource(R.string.pure_amoled_black)
                            }
                            Text(
                                text = "${stringResource(R.string.selected_label)}: $activeLabel",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // 3. Notice (Open / Hide feature)
                    Surface(
                        color = AmoledBlack,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showNotice = !showNotice },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.notice_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp)
                                )
                                Text(
                                    text = stringResource(if (showNotice) R.string.btn_hide else R.string.btn_open),
                                    color = AccentBlue,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (showNotice) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.notice_body),
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.zero_ads_footer),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .padding(horizontal = 16.dp)
        ) {
            if (activeSearchUrl != null || blockedReason != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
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
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.search_reader_header),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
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
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.close_search), color = TextPrimary)
                    }
                }

                if (blockedReason != null) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceDark)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.search_blocked_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = blockedReason ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    InlineSafeSearchWebView(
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
                            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = stringResource(R.string.open_menu_desc),
                                tint = TextPrimary
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.app_tagline),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        IconButton(
                            onClick = { showQuickGuideDialog = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.HelpOutline,
                                contentDescription = stringResource(R.string.quick_guide_desc),
                                tint = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = onOpenLanguagePicker,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = stringResource(R.string.language_button_label),
                                tint = TextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(R.string.weekly_screen_time),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (hasUsagePermission && weeklyUsage.isNotEmpty()) {
                                    val avgMins = weeklyUsage.map { it.minutes }.average().toInt()
                                    Text(
                                        text = stringResource(
                                            R.string.usage_stats_avg_fmt,
                                            avgMins / 60,
                                            avgMins % 60
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AccentBlue
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            if (!hasUsagePermission) {
                                Text(
                                    text = stringResource(R.string.usage_stats_prompt),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        UsageStatsHelper.openUsageAccessSettings(context)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TextPrimary,
                                        contentColor = AmoledBlack
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(stringResource(R.string.grant_usage_access))
                                }
                            } else {
                                WeeklyBarChart(points = weeklyUsage)
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Burn Fire Streak Card
                    val effectiveLevel = GlobalFocusRepository.getEffectiveFireLevel(burnStreakState)
                    val fireStage = GlobalFocusRepository.fireStageFromLevel(effectiveLevel)
                    val stageLabel = stringResource(
                        when (fireStage) {
                            FireStage.EXTINGUISHED -> R.string.burn_stage_extinguished
                            FireStage.SPARK -> R.string.burn_stage_spark
                            FireStage.FLAME -> R.string.burn_stage_flame
                            FireStage.BLAZE -> R.string.burn_stage_blaze
                            FireStage.INFERNO -> R.string.burn_stage_inferno
                        }
                    )
                    val fireColor = when (fireStage) {
                        FireStage.EXTINGUISHED -> TextMuted
                        FireStage.SPARK -> Color(0xFFFBBF24)
                        FireStage.FLAME -> Color(0xFFF97316)
                        FireStage.BLAZE -> Color(0xFFEA580C)
                        FireStage.INFERNO -> Color(0xFFEF4444)
                    }
                    val usageFraction = (burnStreakState.dailyDistractingMinutes.toFloat() /
                        GlobalFocusRepository.DISTRACTING_DAILY_LIMIT_MIN.toFloat()).coerceIn(0f, 1f)

                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = fireColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.burn_streak_title),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Surface(
                                    color = fireColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, fireColor.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = stageLabel,
                                        color = fireColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.burn_streak_sub),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp)
                            )

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.burn_days_fmt, burnStreakState.streakDays),
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(
                                        R.string.burn_usage_today_fmt,
                                        burnStreakState.dailyDistractingMinutes
                                    ),
                                    color = if (burnStreakState.dailyDistractingMinutes > 30) AccentDanger else TextSecondary,
                                    fontSize = 12.sp
                                )
                            }

                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { usageFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = if (burnStreakState.dailyDistractingMinutes > 30) AccentDanger else EmeraldAccent,
                                trackColor = SurfaceElevated
                            )

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val currentProfile = localProfile
                                Text(
                                    text = if (currentProfile != null) {
                                        val nick = currentProfile.n.ifBlank { stringResource(R.string.global_peer_fallback) }
                                        "$nick · ${GlobalFocusRepository.findCountryName(currentProfile.c)}"
                                    } else {
                                        stringResource(R.string.country_setup_title)
                                    },
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { showCountryDialog = true },
                                    border = BorderStroke(1.dp, HairlineBorder)
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (currentProfile != null) R.string.burn_streak_edit_country
                                            else R.string.burn_streak_join_btn
                                        ),
                                        color = TextPrimary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Global Highest Fire Streak Ranking Card (real Dispatchers.IO npoint.io sync)
                    val leaderboardRows = remember(globalUsers, localProfile) {
                        GlobalFocusRepository.buildGlobalLeaderboard(
                            users = globalUsers,
                            selfUid = localProfile?.uid
                        ).take(10)
                    }
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Public,
                                        contentDescription = null,
                                        tint = AccentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = stringResource(R.string.global_ranking_title),
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(R.string.global_users_count_fmt, globalUsers.size),
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val badgeBg = when {
                                        isSyncingGlobal -> AccentBlue.copy(alpha = 0.14f)
                                        isOnlineSync -> EmeraldAccent.copy(alpha = 0.14f)
                                        else -> SurfaceElevated
                                    }
                                    val badgeColor = when {
                                        isSyncingGlobal -> AccentBlue
                                        isOnlineSync -> EmeraldAccent
                                        else -> TextMuted
                                    }
                                    Surface(
                                        color = badgeBg,
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = stringResource(
                                                when {
                                                    isSyncingGlobal -> R.string.global_status_syncing
                                                    isOnlineSync -> R.string.global_status_live
                                                    else -> R.string.global_status_offline
                                                }
                                            ),
                                            color = badgeColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (!isSyncingGlobal) {
                                                runGlobalSync(localProfile, burnStreakState.streakDays)
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Refresh,
                                            contentDescription = stringResource(R.string.global_sync_desc),
                                            tint = if (isSyncingGlobal) AccentBlue else TextSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            if (leaderboardRows.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.global_empty_ranking),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    leaderboardRows.forEachIndexed { idx, row ->
                                        val rowHighlight = row.isSelf
                                        val stageLevel = GlobalFocusRepository.fireLevelForStreakDays(row.streakDays)
                                        val rowFireColor = when {
                                            stageLevel >= 4 -> Color(0xFFEF4444)
                                            stageLevel == 3 -> Color(0xFFEA580C)
                                            stageLevel == 2 -> Color(0xFFF97316)
                                            stageLevel == 1 -> Color(0xFFFBBF24)
                                            else -> TextMuted
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (rowHighlight) Color(0x1AF59E0B) else AmoledBlack)
                                                .border(
                                                    1.dp,
                                                    if (rowHighlight) Color(0x4DF59E0B) else HairlineBorder,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = "#${idx + 1}",
                                                    color = if (idx < 3) Color(0xFFFBBF24) else TextMuted,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.width(24.dp)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(rowFireColor)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    val displayName = row.nickname.ifBlank {
                                                        stringResource(R.string.global_peer_fallback)
                                                    }
                                                    val suffix = if (row.isSelf) " ${stringResource(R.string.global_you_tag)}" else ""
                                                    Text(
                                                        text = "$displayName$suffix",
                                                        color = TextPrimary,
                                                        fontSize = 13.sp,
                                                        fontWeight = if (row.isSelf) FontWeight.SemiBold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = row.countryName,
                                                        color = TextSecondary,
                                                        fontSize = 11.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${row.streakDays}d",
                                                color = rowFireColor,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.search_go),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                            cursorBrush = SolidColor(TextPrimary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    submitInlineSearch(
                                        query = searchQuery,
                                        blockAdult = prefs.blockAdultContentDeviceWide,
                                        blockedQueryMsg = blockedQueryMsg,
                                        onAllowed = { url ->
                                            blockedReason = null
                                            activeSearchUrl = url
                                        },
                                        onBlocked = { reason ->
                                            activeSearchUrl = null
                                            blockedReason = reason
                                        }
                                    )
                                }
                            ),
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
                                .clickable {
                                    submitInlineSearch(
                                        query = searchQuery,
                                        blockAdult = prefs.blockAdultContentDeviceWide,
                                        blockedQueryMsg = blockedQueryMsg,
                                        onAllowed = { url ->
                                            blockedReason = null
                                            activeSearchUrl = url
                                        },
                                        onBlocked = { reason ->
                                            activeSearchUrl = null
                                            blockedReason = reason
                                        }
                                    )
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }

    if (showCountryDialog) {
        CountrySetupDialog(
            initialProfile = localProfile,
            onDismiss = { showCountryDialog = false },
            onSave = { selectedCountry, nickname ->
                val existingUid = localProfile?.uid ?: GlobalFocusRepository.generateUniqueUid()
                val (jitterLat, jitterLng) = GlobalFocusRepository.applyCoordinateOffset(
                    selectedCountry.lat,
                    selectedCountry.lng
                )
                val newProfile = LocalUserProfile(
                    uid = existingUid,
                    c = selectedCountry.code,
                    n = nickname.trim().take(24),
                    lat = jitterLat,
                    lng = jitterLng
                )
                GlobalFocusRepository.saveLocalUserProfile(prefs, newProfile)
                prefs.countryPromptShown = true
                localProfile = newProfile
                showCountryDialog = false
                runGlobalSync(newProfile, burnStreakState.streakDays)
            }
        )
    }

    if (showQuickGuideDialog) {
        QuickGuideDialog(onDismiss = { showQuickGuideDialog = false })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickGuideDialog(onDismiss: () -> Unit) {
    val cards = listOf(
        Triple(Icons.Outlined.Public, Color(0xFF38BDF8), Pair(R.string.guide_card1_title, R.string.guide_card1_desc to R.string.guide_card1_hint)),
        Triple(Icons.Outlined.LocalFireDepartment, Color(0xFFF97316), Pair(R.string.guide_card2_title, R.string.guide_card2_desc to R.string.guide_card2_hint)),
        Triple(Icons.Outlined.Lock, Color(0xFFF59E0B), Pair(R.string.guide_card3_title, R.string.guide_card3_desc to R.string.guide_card3_hint)),
        Triple(Icons.Outlined.Timer, EmeraldAccent, Pair(R.string.guide_card4_title, R.string.guide_card4_desc to R.string.guide_card4_hint))
    )
    val pagerState = rememberPagerState(pageCount = { cards.size })
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.quick_guide_title),
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.quick_guide_step_fmt, pagerState.currentPage + 1),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.btn_close), tint = TextSecondary)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth()
                ) { idx ->
                    val (icon, accent, resTriple) = cards[idx]
                    val (titleRes, descHint) = resTriple
                    val (descRes, hintRes) = descHint
                    Surface(
                        color = AmoledBlack,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.14f))
                                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            }
                            Text(
                                text = stringResource(titleRes),
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(descRes),
                                color = TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                            HorizontalDivider(color = HairlineBorder)
                            Text(
                                text = stringResource(hintRes),
                                color = accent,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(cards.size) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(6.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) TextPrimary else TextMuted)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pagerState.currentPage < cards.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = AmoledBlack)
            ) {
                Text(
                    stringResource(
                        if (pagerState.currentPage < cards.lastIndex) R.string.onboard_next else R.string.btn_got_it
                    ),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            if (pagerState.currentPage > 0) {
                TextButton(
                    onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } }
                ) {
                    Text(stringResource(R.string.btn_back), color = TextSecondary)
                }
            }
        }
    )
}

private fun submitInlineSearch(
    query: String,
    blockAdult: Boolean,
    blockedQueryMsg: String,
    onAllowed: (String) -> Unit,
    onBlocked: (String) -> Unit
) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return
    if (blockAdult && SafeSearchBlocker.isQueryBlocked(trimmed)) {
        onBlocked(blockedQueryMsg)
        return
    }
    onAllowed(SafeSearchBlocker.buildSafeSearchUrl(trimmed))
}

@Composable
private fun WeeklyBarChart(points: List<DailyUsagePoint>) {
    val maxMins = (points.maxOfOrNull { it.minutes } ?: 1).coerceAtLeast(60)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        points.forEach { point ->
            val ratio = (point.minutes.toFloat() / maxMins.toFloat()).coerceIn(0.06f, 1f)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "${point.minutes / 60}h",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height((96f * ratio).dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(TextPrimary)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = point.dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InlineSafeSearchWebView(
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

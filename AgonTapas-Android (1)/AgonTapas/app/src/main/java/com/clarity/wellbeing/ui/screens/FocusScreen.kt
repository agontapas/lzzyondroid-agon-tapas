package com.clarity.wellbeing.ui.screens

import android.Manifest
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.clarity.wellbeing.R
import com.clarity.wellbeing.data.local.PrefsManager
import com.clarity.wellbeing.system.FocusForegroundService
import com.clarity.wellbeing.system.ShieldAccessibilityService
import com.clarity.wellbeing.ui.theme.AccentBlue
import com.clarity.wellbeing.ui.theme.AmoledBlack
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.scale
import com.clarity.wellbeing.ui.theme.HairlineBorder
import com.clarity.wellbeing.ui.theme.SurfaceDark
import com.clarity.wellbeing.ui.theme.TextPrimary
import com.clarity.wellbeing.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

enum class FocusToolMode(@StringRes val labelRes: Int) {
    TIMER(R.string.mode_focus_timer),
    STOPWATCH(R.string.mode_stopwatch),
    MEDITATION(R.string.mode_meditation),
    YOGA(R.string.mode_yoga)
}

enum class FocusPreset(
    @StringRes val labelRes: Int,
    val focusMinutes: Int,
    val breakMinutes: Int
) {
    POMODORO(R.string.preset_pomodoro, 25, 5),
    LONG_STUDY(R.string.preset_long_study, 90, 15),
    CUSTOM(R.string.preset_custom, 45, 10)
}

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val isSocialDistraction: Boolean,
    val isYouTube: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScreen(prefs: PrefsManager) {
    val context = LocalContext.current
    var toolMode by remember { mutableStateOf(FocusToolMode.TIMER) }
    var selectedPreset by remember { mutableStateOf(FocusPreset.POMODORO) }
    var customMinutes by remember { mutableIntStateOf(45) }
    var isRunning by remember { mutableStateOf(prefs.focusSessionActive) }
    var remainingSeconds by remember {
        val left = ((prefs.focusEndTimeMs - System.currentTimeMillis()) / 1000L).toInt()
        mutableIntStateOf(if (prefs.focusSessionActive && left > 0) left else 25 * 60)
    }
    var showAppsSheet by remember { mutableStateOf(false) }

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    var notificationsEnabled by remember { mutableStateOf(prefs.notificationsEnabled) }

    val startFocusSession: () -> Unit = {
        val endMs = System.currentTimeMillis() + remainingSeconds * 1000L
        prefs.focusEndTimeMs = endMs
        prefs.focusSessionActive = true
        isRunning = true
        FocusForegroundService.start(context)
    }

    val toggleNotifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        notificationsEnabled = granted
        prefs.notificationsEnabled = granted
        Toast.makeText(
            context,
            context.getString(if (granted) R.string.notifications_enabled else R.string.notifications_muted),
            Toast.LENGTH_SHORT
        ).show()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            notificationsEnabled = true
            prefs.notificationsEnabled = true
        }
        startFocusSession()
    }

    // Monotonic Stopwatch State
    var stopwatchRunning by remember { mutableStateOf(false) }
    var stopwatchAccumulatedMs by remember { mutableLongStateOf(0L) }
    var stopwatchStartElapsedMs by remember { mutableLongStateOf(0L) }
    var stopwatchElapsedMs by remember { mutableLongStateOf(0L) }
    var stopwatchLaps by remember { mutableStateOf<List<Long>>(emptyList()) }

    // Meditation & Yoga Mindful Session State
    var mindfulMinutes by remember { mutableIntStateOf(10) }
    var mindfulRemainingSeconds by remember { mutableIntStateOf(10 * 60) }
    var mindfulRunning by remember { mutableStateOf(false) }
    var mindfulHasStarted by remember { mutableStateOf(false) }
    var yogaIntervalSec by remember { mutableIntStateOf(60) }
    var breathCycleSeconds by remember { mutableIntStateOf(0) }

    val yogaFlowCues = remember {
        listOf(
            "Mountain & Grounding",
            "Sun Breath Reach",
            "Standing Forward Fold",
            "Low Lunge Open",
            "Plank & Cobra Lift",
            "Downward Dog",
            "Warrior Flow",
            "Seated Spinal Twist",
            "Savasana Rest"
        )
    }

    var allowedPackages by remember { mutableStateOf(prefs.allowedFocusPackages) }

    val installedApps = remember {
        loadInstalledApps(context.packageManager, context.packageName)
    }

    LaunchedEffect(toolMode, mindfulMinutes) {
        if (toolMode == FocusToolMode.MEDITATION || toolMode == FocusToolMode.YOGA) {
            mindfulRunning = false
            mindfulHasStarted = false
            mindfulRemainingSeconds = mindfulMinutes * 60
            breathCycleSeconds = 0
        }
    }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 45) }.getOrNull()
    }
    DisposableEffect(toneGenerator) {
        onDispose {
            runCatching { toneGenerator?.release() }
        }
    }

    LaunchedEffect(mindfulRunning, toolMode, yogaIntervalSec) {
        if (!mindfulRunning) return@LaunchedEffect
        while (mindfulRunning && mindfulRemainingSeconds > 0) {
            delay(1000L)
            mindfulRemainingSeconds -= 1
            breathCycleSeconds = (breathCycleSeconds + 1) % 14
            val elapsed = (mindfulMinutes * 60) - mindfulRemainingSeconds
            if (toolMode == FocusToolMode.YOGA && mindfulRemainingSeconds > 0 && elapsed > 0 && elapsed % yogaIntervalSec == 0) {
                playAndroidSoftBell(toneGenerator, ToneGenerator.TONE_PROP_BEEP, 180)
            }
            if (mindfulRemainingSeconds <= 0) {
                mindfulRunning = false
                playAndroidSoftBell(toneGenerator, ToneGenerator.TONE_PROP_BEEP2, 320)
                FocusForegroundService.postWellbeingAlert(
                    context = context,
                    notificationId = FocusForegroundService.ALERT_FOCUS_COMPLETE_ID,
                    title = context.getString(toolMode.labelRes),
                    body = context.getString(R.string.focus_complete_body)
                )
            }
        }
    }

    LaunchedEffect(isRunning) {
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds <= 0) {
                isRunning = false
                prefs.focusSessionActive = false
                prefs.focusEndTimeMs = 0L
                FocusForegroundService.postFocusCompleteNotification(context)
                FocusForegroundService.stop(context)
            }
        }
    }

    LaunchedEffect(stopwatchRunning) {
        while (stopwatchRunning) {
            stopwatchElapsedMs = stopwatchAccumulatedMs + (SystemClock.elapsedRealtime() - stopwatchStartElapsedMs)
            delay(50L)
        }
    }

    val activeDurationMinutes = when (selectedPreset) {
        FocusPreset.POMODORO -> selectedPreset.focusMinutes
        FocusPreset.LONG_STUDY -> selectedPreset.focusMinutes
        FocusPreset.CUSTOM -> customMinutes
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.focus_title), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.focus_subtitle),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            val notifActive = notificationsEnabled && hasNotifPermission
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (notifActive) AccentBlue.copy(alpha = 0.16f) else SurfaceDark)
                    .border(
                        1.dp,
                        if (notifActive) AccentBlue.copy(alpha = 0.55f) else HairlineBorder,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        if (notifActive) {
                            notificationsEnabled = false
                            prefs.notificationsEnabled = false
                            Toast.makeText(
                                context,
                                context.getString(R.string.notifications_muted),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                            toggleNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            notificationsEnabled = true
                            prefs.notificationsEnabled = true
                            Toast.makeText(
                                context,
                                context.getString(R.string.notifications_enabled),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = stringResource(
                        if (notifActive) R.string.notifications_enabled else R.string.notifications_muted
                    ),
                    color = if (notifActive) AccentBlue else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Focus Timer vs Stopwatch Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceDark)
                .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FocusToolMode.entries.forEach { mode ->
                val selected = toolMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) TextPrimary else Color.Transparent)
                        .clickable { toolMode = mode }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(mode.labelRes),
                        color = if (selected) AmoledBlack else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (toolMode == FocusToolMode.TIMER) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FocusPreset.entries.forEach { preset ->
                    val active = selectedPreset == preset
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) TextPrimary else SurfaceDark)
                            .border(1.dp, if (active) TextPrimary else HairlineBorder, RoundedCornerShape(12.dp))
                            .clickable(enabled = !isRunning) {
                                selectedPreset = preset
                                remainingSeconds = when (preset) {
                                    FocusPreset.POMODORO -> preset.focusMinutes * 60
                                    FocusPreset.LONG_STUDY -> preset.focusMinutes * 60
                                    FocusPreset.CUSTOM -> customMinutes * 60
                                }
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(preset.labelRes),
                            color = if (active) AmoledBlack else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (selectedPreset == FocusPreset.CUSTOM && !isRunning) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            stringResource(R.string.custom_duration_fmt, customMinutes),
                            color = TextPrimary,
                            fontSize = 13.sp
                        )
                        Slider(
                            value = customMinutes.toFloat(),
                            onValueChange = {
                                customMinutes = it.toInt()
                                remainingSeconds = customMinutes * 60
                            },
                            valueRange = 10f..180f,
                            steps = 16
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 36.dp, horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val mins = remainingSeconds / 60
                    val secs = remainingSeconds % 60
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", mins, secs),
                        fontSize = 56.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        letterSpacing = 2.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isRunning) {
                            stringResource(R.string.deep_focus_active)
                        } else {
                            stringResource(
                                R.string.focus_break_fmt,
                                activeDurationMinutes,
                                selectedPreset.breakMinutes
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.focus_notif_permission_note),
                            color = AccentBlue,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.height(24.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                if (isRunning) {
                                    isRunning = false
                                    prefs.focusSessionActive = false
                                    prefs.focusEndTimeMs = 0L
                                    remainingSeconds = activeDurationMinutes * 60
                                    FocusForegroundService.stop(context)
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    startFocusSession()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TextPrimary,
                                contentColor = AmoledBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = stringResource(if (isRunning) R.string.btn_end_session else R.string.btn_start_focus),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedButton(
                            onClick = { showAppsSheet = true },
                            border = BorderStroke(1.dp, HairlineBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(stringResource(R.string.btn_allowed_blocked_apps), color = TextPrimary)
                        }
                    }
                }
            }
        } else if (toolMode == FocusToolMode.STOPWATCH) {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 32.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = formatStopwatchMs(stopwatchElapsedMs),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (stopwatchRunning) {
                            stringResource(R.string.stopwatch_tracking)
                        } else if (stopwatchElapsedMs > 0L) {
                            stringResource(R.string.stopwatch_paused_fmt, stopwatchLaps.size)
                        } else {
                            stringResource(R.string.stopwatch_ready)
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (stopwatchRunning) {
                                    stopwatchAccumulatedMs += SystemClock.elapsedRealtime() - stopwatchStartElapsedMs
                                    stopwatchElapsedMs = stopwatchAccumulatedMs
                                    stopwatchRunning = false
                                } else {
                                    stopwatchStartElapsedMs = SystemClock.elapsedRealtime()
                                    stopwatchRunning = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TextPrimary,
                                contentColor = AmoledBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.2f).height(48.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    when {
                                        stopwatchRunning -> R.string.btn_pause
                                        stopwatchElapsedMs > 0L -> R.string.btn_resume
                                        else -> R.string.btn_start
                                    }
                                ),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedButton(
                            enabled = stopwatchRunning || stopwatchElapsedMs > 0L,
                            onClick = {
                                val current = if (stopwatchRunning) {
                                    stopwatchAccumulatedMs + (SystemClock.elapsedRealtime() - stopwatchStartElapsedMs)
                                } else {
                                    stopwatchElapsedMs
                                }
                                stopwatchLaps = listOf(current) + stopwatchLaps
                            },
                            border = BorderStroke(1.dp, HairlineBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(stringResource(R.string.btn_lap), color = TextPrimary)
                        }

                        OutlinedButton(
                            enabled = stopwatchElapsedMs > 0L || stopwatchLaps.isNotEmpty(),
                            onClick = {
                                stopwatchRunning = false
                                stopwatchAccumulatedMs = 0L
                                stopwatchStartElapsedMs = 0L
                                stopwatchElapsedMs = 0L
                                stopwatchLaps = emptyList()
                            },
                            border = BorderStroke(1.dp, HairlineBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(stringResource(R.string.btn_reset), color = TextSecondary)
                        }
                    }
                }
            }

            if (stopwatchLaps.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    LazyColumn(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        itemsIndexed(stopwatchLaps) { idx, totalMs ->
                            val lapNumber = stopwatchLaps.size - idx
                            val previousTotal = stopwatchLaps.getOrNull(idx + 1) ?: 0L
                            val splitMs = (totalMs - previousTotal).coerceAtLeast(0L)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.lap_label_fmt, lapNumber), color = TextSecondary, fontSize = 13.sp)
                                Text("+${formatStopwatchMs(splitMs)}", color = AccentBlue, fontSize = 13.sp)
                                Text(formatStopwatchMs(totalMs), color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                            if (idx < stopwatchLaps.lastIndex) {
                                HorizontalDivider(color = HairlineBorder)
                            }
                        }
                    }
                }
            }
        } else {
            // MEDITATION & YOGA MINDFUL MODES
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(5, 10, 15, 20).forEach { mins ->
                    val active = mindfulMinutes == mins
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) TextPrimary else SurfaceDark)
                            .border(1.dp, if (active) TextPrimary else HairlineBorder, RoundedCornerShape(12.dp))
                            .clickable(enabled = !mindfulRunning) {
                                mindfulMinutes = mins
                                mindfulRemainingSeconds = mins * 60
                                mindfulHasStarted = false
                                breathCycleSeconds = 0
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${mins}m",
                            color = if (active) AmoledBlack else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 28.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (toolMode == FocusToolMode.MEDITATION) {
                        val breathPhase = when {
                            breathCycleSeconds < 4 -> "Inhale"
                            breathCycleSeconds < 8 -> "Hold"
                            else -> "Exhale"
                        }
                        val targetScale = when {
                            !mindfulRunning -> 0.78f
                            breathCycleSeconds < 4 -> 1.0f
                            breathCycleSeconds < 8 -> 1.0f
                            else -> 0.65f
                        }
                        val animScale by animateFloatAsState(
                            targetValue = targetScale,
                            animationSpec = tween(durationMillis = 900, easing = LinearEasing),
                            label = "breathScale"
                        )

                        Box(
                            modifier = Modifier
                                .height(132.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(112.dp)
                                    .scale(animScale)
                                    .clip(CircleShape)
                                    .background(AccentBlue.copy(alpha = 0.16f))
                                    .border(1.dp, AccentBlue.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = breathPhase,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Inhale · Hold · Exhale",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    } else {
                        val elapsed = (mindfulMinutes * 60) - mindfulRemainingSeconds
                        val transitionIdx = elapsed / yogaIntervalSec
                        val currentCue = yogaFlowCues[transitionIdx % yogaFlowCues.size]
                        val secsToNext = if (mindfulRemainingSeconds <= 0) 0 else yogaIntervalSec - (elapsed % yogaIntervalSec)

                        Text(
                            text = currentCue,
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Next posture chime in ${secsToNext}s · Interval ${yogaIntervalSec}s",
                            color = AccentBlue,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(45, 60, 90, 120).forEach { sec ->
                                val active = yogaIntervalSec == sec
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) TextPrimary else AmoledBlack)
                                        .border(1.dp, if (active) TextPrimary else HairlineBorder, RoundedCornerShape(8.dp))
                                        .clickable(enabled = !mindfulRunning) { yogaIntervalSec = sec }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "${sec}s",
                                        color = if (active) AmoledBlack else TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", mindfulRemainingSeconds / 60, mindfulRemainingSeconds % 60),
                        fontSize = 44.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.height(20.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                if (mindfulRunning) {
                                    mindfulRunning = false
                                } else {
                                    if (mindfulRemainingSeconds <= 0) {
                                        mindfulRemainingSeconds = mindfulMinutes * 60
                                        breathCycleSeconds = 0
                                    }
                                    if (!mindfulHasStarted) {
                                        playAndroidSoftBell(toneGenerator, ToneGenerator.TONE_PROP_BEEP, 220)
                                    }
                                    mindfulHasStarted = true
                                    mindfulRunning = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TextPrimary,
                                contentColor = AmoledBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    when {
                                        mindfulRunning -> R.string.btn_pause
                                        mindfulHasStarted && mindfulRemainingSeconds > 0 -> R.string.btn_resume
                                        else -> R.string.btn_start
                                    }
                                ),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                mindfulRunning = false
                                mindfulHasStarted = false
                                mindfulRemainingSeconds = mindfulMinutes * 60
                                breathCycleSeconds = 0
                            },
                            border = BorderStroke(1.dp, HairlineBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(stringResource(R.string.btn_reset), color = TextSecondary)
                        }
                    }
                }
            }
        }
    }

    if (showAppsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAppsSheet = false },
            containerColor = SurfaceDark,
            contentColor = TextPrimary
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(stringResource(R.string.apps_sheet_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.apps_sheet_desc),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))

                LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    items(installedApps, key = { it.packageName }) { app ->
                        val isAllowed = app.isYouTube || app.packageName in allowedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, color = TextPrimary, fontSize = 14.sp)
                                val noteRes = when {
                                    app.isYouTube -> R.string.app_youtube_note
                                    app.isSocialDistraction && !isAllowed -> R.string.app_social_blocked_note
                                    isAllowed -> R.string.app_allowed_note
                                    else -> R.string.app_blocked_note
                                }
                                Text(stringResource(noteRes), color = TextSecondary, fontSize = 12.sp)
                            }
                            Switch(
                                checked = isAllowed,
                                enabled = !app.isYouTube,
                                onCheckedChange = { checked ->
                                    val updated = allowedPackages.toMutableSet()
                                    if (checked) updated.add(app.packageName)
                                    else updated.remove(app.packageName)
                                    allowedPackages = updated
                                    prefs.allowedFocusPackages = updated
                                }
                            )
                        }
                        HorizontalDivider(color = HairlineBorder)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

private fun loadInstalledApps(pm: PackageManager, selfPkg: String): List<InstalledAppItem> {
    return pm.getInstalledApplications(PackageManager.GET_META_DATA)
        .filter { app ->
            app.packageName != selfPkg &&
                (app.flags and ApplicationInfo.FLAG_SYSTEM == 0 ||
                    app.packageName == ShieldAccessibilityService.YOUTUBE_PACKAGE)
        }
        .map { app ->
            InstalledAppItem(
                packageName = app.packageName,
                label = pm.getApplicationLabel(app).toString(),
                isSocialDistraction = app.packageName in ShieldAccessibilityService.DISTRACTING_SOCIAL_PACKAGES,
                isYouTube = app.packageName == ShieldAccessibilityService.YOUTUBE_PACKAGE
            )
        }
        .sortedBy { it.label }
}

private fun formatStopwatchMs(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalTenths = safe / 100L
    val tenths = (totalTenths % 10L).toInt()
    val totalSeconds = (totalTenths / 10L).toInt()
    val hours = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d.%d", hours, mins, secs, tenths)
    } else {
        String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
    }
}

private fun playAndroidSoftBell(toneGenerator: ToneGenerator?, toneType: Int, durationMs: Int) {
    runCatching {
        toneGenerator?.startTone(toneType, durationMs)
    }
}

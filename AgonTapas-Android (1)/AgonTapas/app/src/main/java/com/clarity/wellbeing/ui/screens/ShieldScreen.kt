package com.clarity.wellbeing.ui.screens

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.clarity.wellbeing.R
import com.clarity.wellbeing.data.local.PrefsManager
import com.clarity.wellbeing.data.local.SolidPalette
import com.clarity.wellbeing.data.local.UninstallGuardMode
import com.clarity.wellbeing.data.local.WallpaperMode
import com.clarity.wellbeing.system.AdultShieldVpnService
import com.clarity.wellbeing.system.InstalledAppInfo
import com.clarity.wellbeing.system.InstalledAppsHelper
import com.clarity.wellbeing.system.ShieldAccessibilityService
import com.clarity.wellbeing.system.ShieldDeviceAdminReceiver
import com.clarity.wellbeing.system.ShieldForegroundService
import com.clarity.wellbeing.system.UsageStatsHelper
import com.clarity.wellbeing.ui.launcher.MinimalistHomeActivity
import com.clarity.wellbeing.ui.launcher.descRes
import com.clarity.wellbeing.ui.launcher.swatchColor
import com.clarity.wellbeing.ui.launcher.titleRes
import com.clarity.wellbeing.ui.theme.AccentBlue
import com.clarity.wellbeing.ui.theme.AmoledBlack
import com.clarity.wellbeing.ui.theme.HairlineBorder
import com.clarity.wellbeing.ui.theme.SurfaceDark
import com.clarity.wellbeing.ui.theme.SurfaceElevated
import com.clarity.wellbeing.ui.theme.TextPrimary
import com.clarity.wellbeing.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

private enum class DelayTarget {
    SHORTS,
    CUSTOM_WEB,
    BACKGROUND,
    ADULT_18,
    UNINSTALL
}

@Composable
fun ShieldScreen(prefs: PrefsManager) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var blockShortsReels by remember { mutableStateOf(prefs.blockShortsReels) }
    var blockCustomWebsites by remember { mutableStateOf(prefs.blockCustomWebsites) }
    var runInBackground by remember { mutableStateOf(prefs.runProtectionInBackground) }
    var blockAdultDeviceWide by remember { mutableStateOf(prefs.blockAdultContentDeviceWide) }
    var adultSectionOpen by remember { mutableStateOf(false) }
    var settingsChangeDelay by remember { mutableStateOf(prefs.settingsChangeDelayEnabled) }
    var delayMinutes by remember { mutableIntStateOf(prefs.settingsDelayMinutes) }
    var customDelayMode by remember {
        mutableStateOf(prefs.settingsDelayMinutes !in listOf(10, 30, 60))
    }
    var minimalistLauncher by remember { mutableStateOf(prefs.minimalistLauncherEnabled) }
    var wallpaperMode by remember { mutableStateOf(prefs.wallpaperMode) }
    var solidPalette by remember { mutableStateOf(prefs.solidPalette) }
    var installedApps by remember {
        mutableStateOf(InstalledAppsHelper.queryAllLaunchableApps(context))
    }
    var pinnedPackages by remember {
        mutableStateOf(InstalledAppsHelper.resolveOrInitPinnedPackages(context, prefs, installedApps))
    }
    var showPinnedAppsPicker by remember { mutableStateOf(false) }
    var showWallpaperPickerSheet by remember { mutableStateOf(false) }
    var uninstallProtected by remember { mutableStateOf(prefs.uninstallProtectionEnabled) }
    var uninstallGuardMode by remember { mutableStateOf(prefs.uninstallGuardMode) }
    var hasUninstallPassword by remember { mutableStateOf(prefs.hasUninstallPassword()) }
    var showPasswordSetupDialog by remember { mutableStateOf(false) }
    var pendingModeAfterPasswordSetup by remember { mutableStateOf(false) }
    var pendingEnableAfterPasswordSetup by remember { mutableStateOf(false) }
    var showPasswordVerifyDialog by remember { mutableStateOf(false) }
    var pendingVerifyAction by remember { mutableStateOf<String?>(null) }
    var blockedDomains by remember { mutableStateOf(prefs.blockedCustomDomains.sorted()) }
    var newDomainInput by remember { mutableStateOf("") }

    // Default to false ("Required") until Lifecycle.Event.ON_RESUME verifies real OS permission state.
    var accessibilityActive by remember { mutableStateOf(false) }
    var overlayActive by remember { mutableStateOf(false) }
    var usageStatsActive by remember { mutableStateOf(false) }
    var deviceAdminActive by remember { mutableStateOf(false) }
    var vpnActive by remember { mutableStateOf(AdultShieldVpnService.isVpnRunning) }

    var showAdultVpnConfirmDialog by remember { mutableStateOf(false) }
    var awaitingVpnPermissionResult by remember { mutableStateOf(false) }

    var infoTooltipRes by remember { mutableStateOf<Int?>(null) }
    var permissionNeededNotice by remember { mutableStateOf(false) }

    var pendingShortsUnlockAtMs by remember { mutableLongStateOf(prefs.pendingShortsUnlockAtMs) }
    var pendingCustomWebUnlockAtMs by remember { mutableLongStateOf(prefs.pendingCustomWebUnlockAtMs) }
    var pendingBackgroundUnlockAtMs by remember { mutableLongStateOf(prefs.pendingBackgroundUnlockAtMs) }
    var pendingAdultUnlockAtMs by remember { mutableLongStateOf(prefs.pendingAdultUnlockAtMs) }
    var pendingUninstallUnlockAtMs by remember { mutableLongStateOf(prefs.pendingUninstallUnlockAtMs) }
    var pendingDomainRemoval by remember { mutableStateOf<String?>(null) }
    var activeDelayModalTarget by remember { mutableStateOf<DelayTarget?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var remainingUninstallMs by remember { mutableLongStateOf(prefs.remainingUninstallLockMs()) }
    var showMotivationalDialog by remember { mutableStateOf(false) }

    // Launches Android's official Device Admin confirmation popup; actual status updates in ON_RESUME.
    val deviceAdminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        // No direct state flip here; ON_RESUME queries DevicePolicyManager.isAdminActive().
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        awaitingVpnPermissionResult = false
        if (result.resultCode == Activity.RESULT_OK) {
            blockAdultDeviceWide = true
            prefs.blockAdultContentDeviceWide = true
            prefs.clearAdultUnlockDelay()
            pendingAdultUnlockAtMs = 0L
            AdultShieldVpnService.start(context)
            vpnActive = true
        } else {
            blockAdultDeviceWide = false
            prefs.blockAdultContentDeviceWide = false
            AdultShieldVpnService.stop(context)
            vpnActive = false
            Toast.makeText(
                context,
                context.getString(R.string.adult_vpn_permission_denied_toast),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val refreshPermissions: () -> Unit = {
        accessibilityActive = isAccessibilityServiceEnabled(context)
        overlayActive = Settings.canDrawOverlays(context)
        usageStatsActive = UsageStatsHelper.hasUsageAccessPermission(context)
        deviceAdminActive = isDeviceAdminActive(context)
        vpnActive = AdultShieldVpnService.isVpnRunning
    }

    // Check real Android OS permission status ONLY on ON_RESUME when returning from System Settings.
    // Note: Does NOT call VpnService.prepare() during startup or ON_RESUME.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
                blockShortsReels = prefs.blockShortsReels
                blockCustomWebsites = prefs.blockCustomWebsites
                runInBackground = prefs.runProtectionInBackground
                blockAdultDeviceWide = prefs.blockAdultContentDeviceWide
                settingsChangeDelay = prefs.settingsChangeDelayEnabled
                minimalistLauncher = prefs.minimalistLauncherEnabled
                wallpaperMode = prefs.wallpaperMode
                solidPalette = prefs.solidPalette
                uninstallProtected = prefs.uninstallProtectionEnabled
                val refreshedInstalled = InstalledAppsHelper.queryAllLaunchableApps(context)
                installedApps = refreshedInstalled
                pinnedPackages = InstalledAppsHelper.resolveOrInitPinnedPackages(
                    context,
                    prefs,
                    refreshedInstalled
                )
                if (accessibilityActive && overlayActive && usageStatsActive && deviceAdminActive) {
                    permissionNeededNotice = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            uninstallProtected = prefs.uninstallProtectionEnabled
            remainingUninstallMs = if (uninstallProtected && uninstallGuardMode == UninstallGuardMode.ONE_DAY_DELAY) {
                prefs.remainingUninstallLockMs(nowMs)
            } else {
                0L
            }
            delay(1000L)
        }
    }

    // Strict effective toggle state: ON only when user explicitly enabled AND required Android permission/service is active
    val effectiveShortsChecked = blockShortsReels && accessibilityActive
    val effectiveWebChecked = blockCustomWebsites && accessibilityActive
    val effectiveBgChecked = runInBackground && accessibilityActive && overlayActive
    val effectiveUninstallChecked = uninstallProtected && accessibilityActive && deviceAdminActive
    val effectiveAdultChecked = blockAdultDeviceWide && vpnActive
    val adultSwitchChecked = effectiveAdultChecked || showAdultVpnConfirmDialog || awaitingVpnPermissionResult

    val remainingShortsDelayMs = if (pendingShortsUnlockAtMs > 0L) {
        (pendingShortsUnlockAtMs - nowMs).coerceAtLeast(0L)
    } else 0L

    val remainingCustomWebDelayMs = if (pendingCustomWebUnlockAtMs > 0L) {
        (pendingCustomWebUnlockAtMs - nowMs).coerceAtLeast(0L)
    } else 0L

    val remainingBackgroundDelayMs = if (pendingBackgroundUnlockAtMs > 0L) {
        (pendingBackgroundUnlockAtMs - nowMs).coerceAtLeast(0L)
    } else 0L

    val remainingAdultDelayMs = if (pendingAdultUnlockAtMs > 0L) {
        (pendingAdultUnlockAtMs - nowMs).coerceAtLeast(0L)
    } else 0L

    val remainingUninstallDelayMs = if (pendingUninstallUnlockAtMs > 0L) {
        (pendingUninstallUnlockAtMs - nowMs).coerceAtLeast(0L)
    } else 0L

    val pwErrShort = stringResource(R.string.pw_err_short)
    val pwErrMismatch = stringResource(R.string.pw_err_mismatch)
    val pwErrWrong = stringResource(R.string.pw_err_wrong)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(stringResource(R.string.shield_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.shield_subtitle), style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(16.dp))

        // Live Android System Permissions Card (Checked on ON_RESUME)
        ShieldCard {
            Text(
                text = stringResource(R.string.permissions_header),
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PermissionStatusChip(
                    label = stringResource(R.string.perm_accessibility),
                    granted = accessibilityActive,
                    modifier = Modifier.weight(1f),
                    onClick = { openAccessibilitySettings(context) }
                )
                PermissionStatusChip(
                    label = stringResource(R.string.perm_overlay),
                    granted = overlayActive,
                    modifier = Modifier.weight(1f),
                    onClick = { openOverlaySettings(context) }
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PermissionStatusChip(
                    label = stringResource(R.string.perm_usage),
                    granted = usageStatsActive,
                    modifier = Modifier.weight(1f),
                    onClick = { UsageStatsHelper.openUsageAccessSettings(context) }
                )
                PermissionStatusChip(
                    label = stringResource(R.string.perm_device_admin),
                    granted = deviceAdminActive,
                    modifier = Modifier.weight(1f),
                    onClick = { requestDeviceAdmin(context, deviceAdminLauncher) }
                )
            }
            if (permissionNeededNotice) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.perm_needed_banner),
                    color = Color(0xFFF59E0B),
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Core Blocker Toggles
        ShieldCard {
            ToggleRow(
                title = stringResource(R.string.toggle_shorts_title),
                subtitle = stringResource(R.string.toggle_shorts_sub),
                checked = effectiveShortsChecked,
                onInfoClick = { infoTooltipRes = R.string.info_shorts },
                onCheckedChange = { next ->
                    if (next) {
                        if (!accessibilityActive) {
                            permissionNeededNotice = true
                            openAccessibilitySettings(context)
                        } else {
                            permissionNeededNotice = false
                            blockShortsReels = true
                            prefs.blockShortsReels = true
                            prefs.clearShortsUnlockDelay()
                            pendingShortsUnlockAtMs = 0L
                        }
                    } else if (!settingsChangeDelay || (pendingShortsUnlockAtMs > 0L && remainingShortsDelayMs == 0L)) {
                        blockShortsReels = false
                        prefs.blockShortsReels = false
                        prefs.clearShortsUnlockDelay()
                        pendingShortsUnlockAtMs = 0L
                    } else {
                        if (pendingShortsUnlockAtMs <= 0L) {
                            prefs.beginShortsUnlockDelay()
                            pendingShortsUnlockAtMs = prefs.pendingShortsUnlockAtMs
                        }
                        activeDelayModalTarget = DelayTarget.SHORTS
                    }
                }
            )
            if (effectiveShortsChecked && pendingShortsUnlockAtMs > 0L) {
                Spacer(Modifier.height(6.dp))
                DelayInlineRow(
                    remainingMs = remainingShortsDelayMs,
                    confirmLabel = stringResource(R.string.btn_confirm_disable),
                    onConfirm = {
                        blockShortsReels = false
                        prefs.blockShortsReels = false
                        prefs.clearShortsUnlockDelay()
                        pendingShortsUnlockAtMs = 0L
                    },
                    onCancel = {
                        prefs.clearShortsUnlockDelay()
                        pendingShortsUnlockAtMs = 0L
                    }
                )
            }

            Spacer(Modifier.height(4.dp))
            HorizontalDivider(color = HairlineBorder)

            ToggleRow(
                title = stringResource(R.string.toggle_web_title),
                subtitle = stringResource(R.string.toggle_web_sub),
                checked = effectiveWebChecked,
                onInfoClick = { infoTooltipRes = R.string.info_web },
                onCheckedChange = { next ->
                    if (next) {
                        if (!accessibilityActive) {
                            permissionNeededNotice = true
                            openAccessibilitySettings(context)
                        } else {
                            permissionNeededNotice = false
                            blockCustomWebsites = true
                            prefs.blockCustomWebsites = true
                            prefs.clearCustomWebUnlockDelay()
                            pendingCustomWebUnlockAtMs = 0L
                            pendingDomainRemoval = null
                        }
                    } else if (!settingsChangeDelay || (pendingCustomWebUnlockAtMs > 0L && remainingCustomWebDelayMs == 0L)) {
                        blockCustomWebsites = false
                        prefs.blockCustomWebsites = false
                        prefs.clearCustomWebUnlockDelay()
                        pendingCustomWebUnlockAtMs = 0L
                        pendingDomainRemoval = null
                    } else {
                        pendingDomainRemoval = null
                        if (pendingCustomWebUnlockAtMs <= 0L) {
                            prefs.beginCustomWebUnlockDelay()
                            pendingCustomWebUnlockAtMs = prefs.pendingCustomWebUnlockAtMs
                        }
                        activeDelayModalTarget = DelayTarget.CUSTOM_WEB
                    }
                }
            )
            if (effectiveWebChecked && pendingCustomWebUnlockAtMs > 0L) {
                Spacer(Modifier.height(6.dp))
                DelayInlineRow(
                    remainingMs = remainingCustomWebDelayMs,
                    confirmLabel = stringResource(
                        if (pendingDomainRemoval != null) R.string.btn_confirm_remove else R.string.btn_confirm_disable
                    ),
                    onConfirm = {
                        val domainToRemove = pendingDomainRemoval
                        if (domainToRemove != null) {
                            val next = blockedDomains.filterNot { it == domainToRemove }
                            blockedDomains = next
                            prefs.blockedCustomDomains = next.toSet()
                        } else {
                            blockCustomWebsites = false
                            prefs.blockCustomWebsites = false
                        }
                        prefs.clearCustomWebUnlockDelay()
                        pendingCustomWebUnlockAtMs = 0L
                        pendingDomainRemoval = null
                    },
                    onCancel = {
                        prefs.clearCustomWebUnlockDelay()
                        pendingCustomWebUnlockAtMs = 0L
                        pendingDomainRemoval = null
                    }
                )
            }
            if (effectiveWebChecked) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newDomainInput,
                        onValueChange = { newDomainInput = it },
                        placeholder = { Text(stringResource(R.string.domain_placeholder), fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = newDomainInput.trim().lowercase()
                            if (clean.isNotEmpty()) {
                                val next = (blockedDomains + clean).distinct().sorted()
                                blockedDomains = next
                                prefs.blockedCustomDomains = next.toSet()
                                newDomainInput = ""
                            }
                        }
                    ) { Text(stringResource(R.string.btn_add)) }
                }
                Spacer(Modifier.height(8.dp))
                blockedDomains.forEach { domain ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(domain, color = TextPrimary, fontSize = 13.sp)
                        Text(
                            text = stringResource(R.string.btn_remove),
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                if (!settingsChangeDelay || (pendingCustomWebUnlockAtMs > 0L && remainingCustomWebDelayMs == 0L)) {
                                    val next = blockedDomains.filterNot { it == domain }
                                    blockedDomains = next
                                    prefs.blockedCustomDomains = next.toSet()
                                    prefs.clearCustomWebUnlockDelay()
                                    pendingCustomWebUnlockAtMs = 0L
                                    pendingDomainRemoval = null
                                } else {
                                    pendingDomainRemoval = domain
                                    if (pendingCustomWebUnlockAtMs <= 0L) {
                                        prefs.beginCustomWebUnlockDelay()
                                        pendingCustomWebUnlockAtMs = prefs.pendingCustomWebUnlockAtMs
                                    }
                                    activeDelayModalTarget = DelayTarget.CUSTOM_WEB
                                }
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Background Permissions & Foreground Service
        ShieldCard {
            ToggleRow(
                title = stringResource(R.string.toggle_bg_title),
                subtitle = stringResource(R.string.toggle_bg_sub),
                checked = effectiveBgChecked,
                onInfoClick = { infoTooltipRes = R.string.info_bg },
                onCheckedChange = { next ->
                    if (next) {
                        when {
                            !accessibilityActive -> {
                                permissionNeededNotice = true
                                openAccessibilitySettings(context)
                            }
                            !overlayActive -> {
                                permissionNeededNotice = true
                                openOverlaySettings(context)
                            }
                            else -> {
                                permissionNeededNotice = false
                                runInBackground = true
                                prefs.runProtectionInBackground = true
                                ShieldForegroundService.start(context)
                                prefs.clearBackgroundUnlockDelay()
                                pendingBackgroundUnlockAtMs = 0L
                            }
                        }
                    } else if (!settingsChangeDelay || (pendingBackgroundUnlockAtMs > 0L && remainingBackgroundDelayMs == 0L)) {
                        runInBackground = false
                        prefs.runProtectionInBackground = false
                        ShieldForegroundService.stop(context)
                        prefs.clearBackgroundUnlockDelay()
                        pendingBackgroundUnlockAtMs = 0L
                    } else {
                        if (pendingBackgroundUnlockAtMs <= 0L) {
                            prefs.beginBackgroundUnlockDelay()
                            pendingBackgroundUnlockAtMs = prefs.pendingBackgroundUnlockAtMs
                        }
                        activeDelayModalTarget = DelayTarget.BACKGROUND
                    }
                }
            )
            if (effectiveBgChecked && pendingBackgroundUnlockAtMs > 0L) {
                Spacer(Modifier.height(6.dp))
                DelayInlineRow(
                    remainingMs = remainingBackgroundDelayMs,
                    confirmLabel = stringResource(R.string.btn_confirm_disable),
                    onConfirm = {
                        runInBackground = false
                        prefs.runProtectionInBackground = false
                        ShieldForegroundService.stop(context)
                        prefs.clearBackgroundUnlockDelay()
                        pendingBackgroundUnlockAtMs = 0L
                    },
                    onCancel = {
                        prefs.clearBackgroundUnlockDelay()
                        pendingBackgroundUnlockAtMs = 0L
                    }
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { openAccessibilitySettings(context) },
                    border = BorderStroke(1.dp, if (accessibilityActive) AccentBlue else HairlineBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(
                            if (accessibilityActive) R.string.btn_accessibility_on else R.string.btn_enable_accessibility
                        ),
                        color = if (accessibilityActive) AccentBlue else TextPrimary,
                        fontSize = 11.sp
                    )
                }
                OutlinedButton(
                    onClick = { openOverlaySettings(context) },
                    border = BorderStroke(1.dp, if (overlayActive) AccentBlue else HairlineBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(
                            if (overlayActive) R.string.btn_overlay_on else R.string.btn_enable_overlay
                        ),
                        color = if (overlayActive) AccentBlue else TextPrimary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Settings Change Delay
        ShieldCard {
            ToggleRow(
                title = stringResource(R.string.toggle_delay_title),
                subtitle = stringResource(R.string.toggle_delay_sub_fmt, formatDelayMinutes(delayMinutes)),
                checked = settingsChangeDelay,
                onInfoClick = { infoTooltipRes = R.string.info_delay },
                onCheckedChange = { next ->
                    settingsChangeDelay = next
                    prefs.settingsChangeDelayEnabled = next
                    if (!next) {
                        prefs.clearAllPendingDelays()
                        pendingShortsUnlockAtMs = 0L
                        pendingCustomWebUnlockAtMs = 0L
                        pendingBackgroundUnlockAtMs = 0L
                        pendingAdultUnlockAtMs = 0L
                        pendingUninstallUnlockAtMs = 0L
                        pendingDomainRemoval = null
                    }
                }
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    10 to R.string.delay_10m,
                    30 to R.string.delay_30m,
                    60 to R.string.delay_1h
                ).forEach { (mins, labelRes) ->
                    val selected = !customDelayMode && delayMinutes == mins
                    DelayPresetChip(
                        label = stringResource(labelRes),
                        selected = selected,
                        modifier = Modifier.weight(1f)
                    ) {
                        customDelayMode = false
                        delayMinutes = mins
                        prefs.settingsDelayMinutes = mins
                    }
                }
                DelayPresetChip(
                    label = stringResource(R.string.delay_custom),
                    selected = customDelayMode,
                    modifier = Modifier.weight(1f)
                ) {
                    customDelayMode = true
                    val clamped = if (delayMinutes < PrefsManager.MIN_CUSTOM_DELAY_MINUTES) 45 else delayMinutes
                    delayMinutes = clamped
                    prefs.settingsDelayMinutes = clamped
                }
            }
            if (customDelayMode) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.custom_delay_range), color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = formatDelayMinutes(delayMinutes),
                        color = AccentBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = delayMinutes.coerceIn(
                        PrefsManager.MIN_CUSTOM_DELAY_MINUTES,
                        PrefsManager.MAX_CUSTOM_DELAY_MINUTES
                    ).toFloat(),
                    onValueChange = { raw ->
                        val snapped = raw.roundToInt().coerceIn(
                            PrefsManager.MIN_CUSTOM_DELAY_MINUTES,
                            PrefsManager.MAX_CUSTOM_DELAY_MINUTES
                        )
                        delayMinutes = snapped
                        prefs.settingsDelayMinutes = snapped
                    },
                    valueRange = PrefsManager.MIN_CUSTOM_DELAY_MINUTES.toFloat()..PrefsManager.MAX_CUSTOM_DELAY_MINUTES.toFloat()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.min_25), color = TextSecondary, fontSize = 11.sp)
                    Text(stringResource(R.string.hrs_6), color = TextSecondary, fontSize = 11.sp)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Minimalist Home Launcher
        ShieldCard {
            ToggleRow(
                title = stringResource(R.string.toggle_launcher_title),
                subtitle = stringResource(R.string.toggle_launcher_sub),
                checked = minimalistLauncher,
                onInfoClick = { infoTooltipRes = R.string.info_launcher },
                onCheckedChange = { next ->
                    minimalistLauncher = next
                    prefs.minimalistLauncherEnabled = next
                    setLauncherEnabled(context, next)
                }
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        setLauncherEnabled(context, true)
                        minimalistLauncher = true
                        prefs.minimalistLauncherEnabled = true
                        context.startActivity(
                            Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated, contentColor = TextPrimary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.btn_set_default_home), fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        context.startActivity(
                            Intent(context, MinimalistHomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = AmoledBlack),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.btn_open_launcher), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.pinned_apps_fmt, pinnedPackages.size),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                TextButton(
                    onClick = { showPinnedAppsPicker = true }
                ) {
                    Text(
                        text = stringResource(R.string.btn_customize_apps),
                        color = AccentBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
            val currentPinnedInfos = remember(pinnedPackages, appsByPkg) {
                pinnedPackages.mapNotNull { pkg -> appsByPkg[pkg] }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                currentPinnedInfos.forEach { appInfo ->
                    PinnedAppRowItem(
                        app = appInfo,
                        canRemove = pinnedPackages.size > InstalledAppsHelper.MIN_PINNED_APPS,
                        onRemove = {
                            val updated = togglePinnedApp(pinnedPackages, appInfo.packageName)
                            pinnedPackages = updated
                            prefs.pinnedLauncherPackages = updated
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showPinnedAppsPicker = true },
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.btn_customize_apps),
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (showPinnedAppsPicker) {
                CustomizePinnedAppsSheet(
                    installedApps = installedApps,
                    selectedPackages = pinnedPackages,
                    onTogglePackage = { pkg ->
                        val updated = togglePinnedApp(pinnedPackages, pkg)
                        pinnedPackages = updated
                        prefs.pinnedLauncherPackages = updated
                    },
                    onDismiss = { showPinnedAppsPicker = false }
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.wallpaper_section_title), color = TextSecondary, fontSize = 12.sp)
                Text(
                    text = stringResource(R.string.wall_browse_all_fmt, WallpaperMode.entries.size),
                    color = AccentBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceElevated)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                        .clickable { showWallpaperPickerSheet = true }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))

            // Active wallpaper summary card (opens full gallery sheet)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceElevated)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                    .clickable { showWallpaperPickerSheet = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(wallpaperMode.swatchColor())
                        .border(1.dp, TextPrimary.copy(alpha = 0.4f), CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(wallpaperMode.titleRes()),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(wallpaperMode.descRes()),
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Horizontal quick-select strip across all 14 live & AMOLED wallpapers
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WallpaperMode.entries, key = { it.id }) { mode ->
                    val selected = wallpaperMode == mode
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) TextPrimary else SurfaceElevated)
                            .border(
                                1.dp,
                                if (selected) TextPrimary else HairlineBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                wallpaperMode = mode
                                prefs.wallpaperMode = mode
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(mode.swatchColor())
                                .border(
                                    0.75.dp,
                                    if (selected) AmoledBlack.copy(alpha = 0.45f) else TextPrimary.copy(alpha = 0.35f),
                                    CircleShape
                                )
                        )
                        Text(
                            text = stringResource(mode.titleRes()),
                            color = if (selected) AmoledBlack else TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            if (wallpaperMode == WallpaperMode.SOLID) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SolidPalette.entries.forEach { palette ->
                        val active = solidPalette == palette
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, if (active) AccentBlue else HairlineBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    solidPalette = palette
                                    prefs.solidPalette = palette
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(palette.label.substringBefore(" "), color = TextPrimary, fontSize = 11.sp)
                        }
                    }
                }
            }

            if (showWallpaperPickerSheet) {
                WallpaperPickerBottomSheet(
                    activeMode = wallpaperMode,
                    solidPalette = solidPalette,
                    onSelectMode = { mode ->
                        wallpaperMode = mode
                        prefs.wallpaperMode = mode
                    },
                    onSelectSolidPalette = { palette ->
                        solidPalette = palette
                        prefs.solidPalette = palette
                    },
                    onDismiss = { showWallpaperPickerSheet = false }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Uninstall Protection (1-Day Delay OR Password Lock)
        ShieldCard {
            ToggleRow(
                title = stringResource(R.string.toggle_uninstall_title),
                subtitle = stringResource(
                    when {
                        uninstallGuardMode == UninstallGuardMode.PASSWORD && hasUninstallPassword ->
                            R.string.sub_uninstall_pw_set
                        uninstallGuardMode == UninstallGuardMode.PASSWORD ->
                            R.string.sub_uninstall_pw_unset
                        deviceAdminActive ->
                            R.string.sub_uninstall_delay_active
                        else ->
                            R.string.sub_uninstall_delay_default
                    }
                ),
                checked = effectiveUninstallChecked,
                onInfoClick = { infoTooltipRes = R.string.info_uninstall },
                onCheckedChange = { next ->
                    if (next) {
                        when {
                            !accessibilityActive -> {
                                permissionNeededNotice = true
                                openAccessibilitySettings(context)
                            }
                            !deviceAdminActive -> {
                                permissionNeededNotice = true
                                requestDeviceAdmin(context, deviceAdminLauncher)
                            }
                            uninstallGuardMode == UninstallGuardMode.PASSWORD && !hasUninstallPassword -> {
                                pendingEnableAfterPasswordSetup = true
                                showPasswordSetupDialog = true
                            }
                            else -> {
                                permissionNeededNotice = false
                                uninstallProtected = true
                                prefs.uninstallProtectionEnabled = true
                                if (uninstallGuardMode == UninstallGuardMode.ONE_DAY_DELAY) {
                                    prefs.beginUninstallCoolingOff()
                                } else {
                                    prefs.uninstallUnlockTimestampMs = 0L
                                }
                                prefs.clearUninstallUnlockDelay()
                                pendingUninstallUnlockAtMs = 0L
                            }
                        }
                    } else {
                        if (uninstallGuardMode == UninstallGuardMode.PASSWORD && hasUninstallPassword) {
                            pendingVerifyAction = "DISABLE"
                            showPasswordVerifyDialog = true
                        } else {
                            if (settingsChangeDelay && pendingUninstallUnlockAtMs <= 0L) {
                                prefs.beginUninstallUnlockDelay()
                                pendingUninstallUnlockAtMs = prefs.pendingUninstallUnlockAtMs
                            }
                            if (prefs.remainingUninstallLockMs() > 0L) {
                                showMotivationalDialog = true
                            } else if (settingsChangeDelay) {
                                if (remainingUninstallDelayMs > 0L) {
                                    activeDelayModalTarget = DelayTarget.UNINSTALL
                                } else {
                                    uninstallProtected = false
                                    prefs.uninstallProtectionEnabled = false
                                    prefs.uninstallUnlockTimestampMs = 0L
                                    prefs.clearUninstallUnlockDelay()
                                    pendingUninstallUnlockAtMs = 0L
                                }
                            } else {
                                uninstallProtected = false
                                prefs.uninstallProtectionEnabled = false
                                prefs.uninstallUnlockTimestampMs = 0L
                                prefs.clearUninstallUnlockDelay()
                                pendingUninstallUnlockAtMs = 0L
                            }
                        }
                    }
                }
            )

            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.protection_method_label), color = TextSecondary, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DelayPresetChip(
                    label = stringResource(R.string.method_1day),
                    selected = uninstallGuardMode == UninstallGuardMode.ONE_DAY_DELAY,
                    modifier = Modifier.weight(1f)
                ) {
                    if (effectiveUninstallChecked && uninstallGuardMode == UninstallGuardMode.PASSWORD && hasUninstallPassword) {
                        pendingVerifyAction = "SWITCH_DELAY"
                        showPasswordVerifyDialog = true
                    } else {
                        uninstallGuardMode = UninstallGuardMode.ONE_DAY_DELAY
                        prefs.uninstallGuardMode = UninstallGuardMode.ONE_DAY_DELAY
                        if (effectiveUninstallChecked && prefs.uninstallUnlockTimestampMs <= 0L) {
                            prefs.beginUninstallCoolingOff()
                        }
                    }
                }
                DelayPresetChip(
                    label = stringResource(R.string.method_password),
                    selected = uninstallGuardMode == UninstallGuardMode.PASSWORD,
                    modifier = Modifier.weight(1f)
                ) {
                    if (effectiveUninstallChecked && uninstallGuardMode == UninstallGuardMode.ONE_DAY_DELAY && prefs.remainingUninstallLockMs() > 0L) {
                        showMotivationalDialog = true
                    } else if (!hasUninstallPassword) {
                        pendingModeAfterPasswordSetup = true
                        showPasswordSetupDialog = true
                    } else {
                        uninstallGuardMode = UninstallGuardMode.PASSWORD
                        prefs.uninstallGuardMode = UninstallGuardMode.PASSWORD
                    }
                }
            }

            if (uninstallGuardMode == UninstallGuardMode.PASSWORD) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        if (hasUninstallPassword) {
                            pendingVerifyAction = "CHANGE_PW"
                            showPasswordVerifyDialog = true
                        } else {
                            pendingModeAfterPasswordSetup = true
                            showPasswordSetupDialog = true
                        }
                    },
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(if (hasUninstallPassword) R.string.btn_change_pw else R.string.btn_set_pw),
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                }
            }

            if (effectiveUninstallChecked && uninstallGuardMode == UninstallGuardMode.ONE_DAY_DELAY && remainingUninstallMs > 0L) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.cooling_off_fmt, formatCountdownHMS(remainingUninstallMs)),
                    color = AccentBlue,
                    fontSize = 12.sp
                )
            }
            if (effectiveUninstallChecked && uninstallGuardMode == UninstallGuardMode.ONE_DAY_DELAY && pendingUninstallUnlockAtMs > 0L) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            remainingUninstallDelayMs > 0L ->
                                stringResource(R.string.delay_unlock_in_fmt, formatCountdownHMS(remainingUninstallDelayMs))
                            remainingUninstallMs > 0L ->
                                stringResource(R.string.delay_done_waiting_24h)
                            else ->
                                stringResource(R.string.delay_complete_ready)
                        },
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (remainingUninstallDelayMs == 0L && remainingUninstallMs == 0L) {
                            Text(
                                text = stringResource(R.string.btn_confirm_disable),
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    uninstallProtected = false
                                    prefs.uninstallProtectionEnabled = false
                                    prefs.uninstallUnlockTimestampMs = 0L
                                    prefs.clearUninstallUnlockDelay()
                                    pendingUninstallUnlockAtMs = 0L
                                }
                            )
                        }
                        Text(
                            text = stringResource(R.string.btn_cancel),
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                prefs.clearUninstallUnlockDelay()
                                pendingUninstallUnlockAtMs = 0L
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Device-Wide 18+ Content Blocker (Open / Hide section at bottom of Shield)
        ShieldCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { adultSectionOpen = !adultSectionOpen },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = stringResource(R.string.adult_blocker_title),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            if (effectiveAdultChecked) R.string.adult_blocker_active_sub else R.string.adult_blocker_off_sub
                        ),
                        color = if (effectiveAdultChecked) AccentBlue else TextSecondary,
                        fontSize = 12.sp
                    )
                }
                IconButton(
                    onClick = { infoTooltipRes = R.string.info_adult },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = stringResource(R.string.info_tooltip_title),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(if (adultSectionOpen) R.string.btn_hide else R.string.btn_open),
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceElevated)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            if (adultSectionOpen) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = HairlineBorder)
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = stringResource(R.string.toggle_adult_title),
                    subtitle = stringResource(R.string.toggle_adult_sub),
                    checked = adultSwitchChecked,
                    onInfoClick = { infoTooltipRes = R.string.info_adult },
                    onCheckedChange = { next ->
                        if (next) {
                            // Strictly on-demand: show local filter explanation dialog first
                            showAdultVpnConfirmDialog = true
                        } else if (showAdultVpnConfirmDialog || awaitingVpnPermissionResult) {
                            showAdultVpnConfirmDialog = false
                            awaitingVpnPermissionResult = false
                            blockAdultDeviceWide = false
                            prefs.blockAdultContentDeviceWide = false
                        } else if (!settingsChangeDelay || (pendingAdultUnlockAtMs > 0L && remainingAdultDelayMs == 0L)) {
                            blockAdultDeviceWide = false
                            prefs.blockAdultContentDeviceWide = false
                            AdultShieldVpnService.stop(context)
                            vpnActive = false
                            prefs.clearAdultUnlockDelay()
                            pendingAdultUnlockAtMs = 0L
                        } else {
                            if (pendingAdultUnlockAtMs <= 0L) {
                                prefs.beginAdultUnlockDelay()
                                pendingAdultUnlockAtMs = prefs.pendingAdultUnlockAtMs
                            }
                            activeDelayModalTarget = DelayTarget.ADULT_18
                        }
                    }
                )
                if (effectiveAdultChecked && pendingAdultUnlockAtMs > 0L) {
                    Spacer(Modifier.height(6.dp))
                    DelayInlineRow(
                        remainingMs = remainingAdultDelayMs,
                        confirmLabel = stringResource(R.string.btn_confirm_disable),
                        onConfirm = {
                            blockAdultDeviceWide = false
                            prefs.blockAdultContentDeviceWide = false
                            AdultShieldVpnService.stop(context)
                            vpnActive = false
                            prefs.clearAdultUnlockDelay()
                            pendingAdultUnlockAtMs = 0L
                        },
                        onCancel = {
                            prefs.clearAdultUnlockDelay()
                            pendingAdultUnlockAtMs = 0L
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.btn_private_dns),
                        color = TextPrimary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }

    // On-Demand 18+ Shield VPN Confirmation Dialog
    if (showAdultVpnConfirmDialog) {
        AlertDialog(
            onDismissRequest = {
                showAdultVpnConfirmDialog = false
                blockAdultDeviceWide = false
                prefs.blockAdultContentDeviceWide = false
            },
            containerColor = SurfaceDark,
            title = {
                Text(stringResource(R.string.adult_vpn_confirm_title), color = TextPrimary)
            },
            text = {
                Text(
                    stringResource(R.string.adult_vpn_confirm_message),
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAdultVpnConfirmDialog = false
                        val prepareIntent = VpnService.prepare(context)
                        if (prepareIntent != null) {
                            awaitingVpnPermissionResult = true
                            vpnPermissionLauncher.launch(prepareIntent)
                        } else {
                            blockAdultDeviceWide = true
                            prefs.blockAdultContentDeviceWide = true
                            prefs.clearAdultUnlockDelay()
                            pendingAdultUnlockAtMs = 0L
                            AdultShieldVpnService.start(context)
                            vpnActive = true
                        }
                    }
                ) {
                    Text(stringResource(R.string.adult_vpn_confirm_enable))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAdultVpnConfirmDialog = false
                        blockAdultDeviceWide = false
                        prefs.blockAdultContentDeviceWide = false
                    }
                ) {
                    Text(stringResource(R.string.btn_cancel), color = TextSecondary)
                }
            }
        )
    }

    // Setting Info Tooltip Dialog
    infoTooltipRes?.let { resId ->
        AlertDialog(
            onDismissRequest = { infoTooltipRes = null },
            containerColor = SurfaceDark,
            title = {
                Text(stringResource(R.string.info_tooltip_title), color = TextPrimary)
            },
            text = {
                Text(stringResource(resId), color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
            },
            confirmButton = {
                Button(onClick = { infoTooltipRes = null }) {
                    Text(stringResource(R.string.btn_got_it))
                }
            }
        )
    }

    if (activeDelayModalTarget != null) {
        val target = activeDelayModalTarget!!
        val remainingTargetMs = when (target) {
            DelayTarget.SHORTS -> remainingShortsDelayMs
            DelayTarget.CUSTOM_WEB -> remainingCustomWebDelayMs
            DelayTarget.BACKGROUND -> remainingBackgroundDelayMs
            DelayTarget.ADULT_18 -> remainingAdultDelayMs
            DelayTarget.UNINSTALL -> remainingUninstallDelayMs
        }
        val targetLabel = when (target) {
            DelayTarget.SHORTS -> stringResource(R.string.toggle_shorts_title)
            DelayTarget.CUSTOM_WEB -> pendingDomainRemoval?.let {
                "${stringResource(R.string.btn_remove)} $it"
            } ?: stringResource(R.string.toggle_web_title)
            DelayTarget.BACKGROUND -> stringResource(R.string.toggle_bg_title)
            DelayTarget.ADULT_18 -> stringResource(R.string.adult_blocker_title)
            DelayTarget.UNINSTALL -> stringResource(R.string.toggle_uninstall_title)
        }
        AlertDialog(
            onDismissRequest = { activeDelayModalTarget = null },
            containerColor = SurfaceDark,
            title = {
                Text(
                    text = if (remainingTargetMs > 0L) {
                        stringResource(R.string.delay_dialog_title_fmt, formatCountdownHMS(remainingTargetMs))
                    } else {
                        stringResource(R.string.delay_dialog_complete)
                    },
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.delay_dialog_body_fmt,
                        formatDelayMinutes(delayMinutes),
                        targetLabel
                    ),
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    enabled = remainingTargetMs == 0L,
                    onClick = {
                        when (target) {
                            DelayTarget.SHORTS -> {
                                blockShortsReels = false
                                prefs.blockShortsReels = false
                                prefs.clearShortsUnlockDelay()
                                pendingShortsUnlockAtMs = 0L
                            }
                            DelayTarget.CUSTOM_WEB -> {
                                val domainToRemove = pendingDomainRemoval
                                if (domainToRemove != null) {
                                    val next = blockedDomains.filterNot { it == domainToRemove }
                                    blockedDomains = next
                                    prefs.blockedCustomDomains = next.toSet()
                                } else {
                                    blockCustomWebsites = false
                                    prefs.blockCustomWebsites = false
                                }
                                prefs.clearCustomWebUnlockDelay()
                                pendingCustomWebUnlockAtMs = 0L
                                pendingDomainRemoval = null
                            }
                            DelayTarget.BACKGROUND -> {
                                runInBackground = false
                                prefs.runProtectionInBackground = false
                                ShieldForegroundService.stop(context)
                                prefs.clearBackgroundUnlockDelay()
                                pendingBackgroundUnlockAtMs = 0L
                            }
                            DelayTarget.ADULT_18 -> {
                                blockAdultDeviceWide = false
                                prefs.blockAdultContentDeviceWide = false
                                AdultShieldVpnService.stop(context)
                                vpnActive = false
                                prefs.clearAdultUnlockDelay()
                                pendingAdultUnlockAtMs = 0L
                            }
                            DelayTarget.UNINSTALL -> {
                                uninstallProtected = false
                                prefs.uninstallProtectionEnabled = false
                                prefs.uninstallUnlockTimestampMs = 0L
                                prefs.clearUninstallUnlockDelay()
                                pendingUninstallUnlockAtMs = 0L
                            }
                        }
                        activeDelayModalTarget = null
                    }
                ) { Text(stringResource(R.string.btn_confirm_disable)) }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            when (target) {
                                DelayTarget.SHORTS -> {
                                    prefs.clearShortsUnlockDelay()
                                    pendingShortsUnlockAtMs = 0L
                                }
                                DelayTarget.CUSTOM_WEB -> {
                                    prefs.clearCustomWebUnlockDelay()
                                    pendingCustomWebUnlockAtMs = 0L
                                    pendingDomainRemoval = null
                                }
                                DelayTarget.BACKGROUND -> {
                                    prefs.clearBackgroundUnlockDelay()
                                    pendingBackgroundUnlockAtMs = 0L
                                }
                                DelayTarget.ADULT_18 -> {
                                    prefs.clearAdultUnlockDelay()
                                    pendingAdultUnlockAtMs = 0L
                                }
                                DelayTarget.UNINSTALL -> {
                                    prefs.clearUninstallUnlockDelay()
                                    pendingUninstallUnlockAtMs = 0L
                                }
                            }
                            activeDelayModalTarget = null
                        }
                    ) {
                        Text(stringResource(R.string.btn_keep_active), color = TextPrimary)
                    }
                    TextButton(onClick = { activeDelayModalTarget = null }) {
                        Text(stringResource(R.string.btn_close), color = TextSecondary)
                    }
                }
            }
        )
    }

    if (showMotivationalDialog) {
        val remHrs = (remainingUninstallMs / 3_600_000L).toInt()
        val remMins = ((remainingUninstallMs % 3_600_000L) / 60_000L).toInt()
        AlertDialog(
            onDismissRequest = { showMotivationalDialog = false },
            containerColor = SurfaceDark,
            title = { Text(stringResource(R.string.uninstall_guard_title), color = TextPrimary) },
            text = {
                Text(
                    stringResource(R.string.uninstall_guard_body_fmt, remHrs, remMins),
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(onClick = { showMotivationalDialog = false }) {
                    Text(stringResource(R.string.btn_stay_focused))
                }
            }
        )
    }

    if (showPasswordSetupDialog) {
        var newPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        var setupError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = {
                showPasswordSetupDialog = false
                pendingModeAfterPasswordSetup = false
                pendingEnableAfterPasswordSetup = false
            },
            containerColor = SurfaceDark,
            title = { Text(stringResource(R.string.pw_setup_title), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.pw_setup_desc),
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = {
                            newPass = it
                            setupError = null
                        },
                        label = { Text(stringResource(R.string.pw_new_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = {
                            confirmPass = it
                            setupError = null
                        },
                        label = { Text(stringResource(R.string.pw_confirm_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    if (setupError != null) {
                        Text(setupError!!, color = Color(0xFFF87171), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            newPass.trim().length < 4 -> setupError = pwErrShort
                            newPass.trim() != confirmPass.trim() -> setupError = pwErrMismatch
                            else -> {
                                prefs.setUninstallPassword(newPass)
                                hasUninstallPassword = true
                                if (pendingModeAfterPasswordSetup || pendingEnableAfterPasswordSetup) {
                                    uninstallGuardMode = UninstallGuardMode.PASSWORD
                                    prefs.uninstallGuardMode = UninstallGuardMode.PASSWORD
                                }
                                if (pendingEnableAfterPasswordSetup) {
                                    uninstallProtected = true
                                    prefs.uninstallProtectionEnabled = true
                                    prefs.uninstallUnlockTimestampMs = 0L
                                }
                                pendingModeAfterPasswordSetup = false
                                pendingEnableAfterPasswordSetup = false
                                showPasswordSetupDialog = false
                            }
                        }
                    }
                ) { Text(stringResource(R.string.btn_save_pw)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPasswordSetupDialog = false
                        pendingModeAfterPasswordSetup = false
                        pendingEnableAfterPasswordSetup = false
                    }
                ) { Text(stringResource(R.string.btn_cancel), color = TextSecondary) }
            }
        )
    }

    if (showPasswordVerifyDialog) {
        var verifyInput by remember { mutableStateOf("") }
        var verifyError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = {
                showPasswordVerifyDialog = false
                pendingVerifyAction = null
            },
            containerColor = SurfaceDark,
            title = { Text(stringResource(R.string.pw_verify_title), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(
                            when (pendingVerifyAction) {
                                "SWITCH_DELAY" -> R.string.pw_verify_desc_switch
                                "CHANGE_PW" -> R.string.pw_verify_desc_change
                                else -> R.string.pw_verify_desc_disable
                            }
                        ),
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = verifyInput,
                        onValueChange = {
                            verifyInput = it
                            verifyError = null
                        },
                        label = { Text(stringResource(R.string.pw_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    if (verifyError != null) {
                        Text(verifyError!!, color = Color(0xFFF87171), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!prefs.verifyUninstallPassword(verifyInput)) {
                            verifyError = pwErrWrong
                        } else {
                            when (pendingVerifyAction) {
                                "DISABLE" -> {
                                    uninstallProtected = false
                                    prefs.uninstallProtectionEnabled = false
                                    prefs.uninstallUnlockTimestampMs = 0L
                                    prefs.clearUninstallUnlockDelay()
                                    pendingUninstallUnlockAtMs = 0L
                                }
                                "SWITCH_DELAY" -> {
                                    uninstallGuardMode = UninstallGuardMode.ONE_DAY_DELAY
                                    prefs.uninstallGuardMode = UninstallGuardMode.ONE_DAY_DELAY
                                    if (uninstallProtected && prefs.uninstallUnlockTimestampMs <= 0L) {
                                        prefs.beginUninstallCoolingOff()
                                    }
                                }
                                "CHANGE_PW" -> {
                                    showPasswordSetupDialog = true
                                }
                            }
                            showPasswordVerifyDialog = false
                            pendingVerifyAction = null
                        }
                    }
                ) { Text(stringResource(R.string.btn_verify)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPasswordVerifyDialog = false
                        pendingVerifyAction = null
                    }
                ) { Text(stringResource(R.string.btn_cancel), color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun PermissionStatusChip(
    label: String,
    granted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceElevated)
            .border(1.dp, if (granted) AccentBlue else HairlineBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextPrimary, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Text(
            text = stringResource(if (granted) R.string.perm_granted else R.string.perm_required),
            color = if (granted) AccentBlue else TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DelayInlineRow(
    remainingMs: Long,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (remainingMs > 0L) {
                stringResource(R.string.delay_unlock_in_fmt, formatCountdownHMS(remainingMs))
            } else {
                stringResource(R.string.delay_complete_ready)
            },
            color = AccentBlue,
            fontSize = 12.sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (remainingMs == 0L) {
                Text(
                    text = confirmLabel,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onConfirm)
                )
            }
            Text(
                text = stringResource(R.string.btn_cancel),
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.clickable(onClick = onCancel)
            )
        }
    }
}

@Composable
private fun DelayPresetChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) TextPrimary else SurfaceElevated)
            .border(1.dp, if (selected) TextPrimary else HairlineBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) AmoledBlack else TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun formatDelayMinutes(minutes: Int): String {
    if (minutes < 60) return "${minutes}m"
    val hrs = minutes / 60
    val remMins = minutes % 60
    return if (remMins == 0) "${hrs}h" else "${hrs}h ${remMins}m"
}

private fun formatCountdownHMS(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3_600L
    val mins = (totalSec % 3_600L) / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02dh %02dm %02ds", hrs, mins, secs)
}

@Composable
private fun PinnedAppRowItem(
    app: InstalledAppInfo,
    canRemove: Boolean,
    onRemove: () -> Unit
) {
    val iconBitmap = remember(app.packageName) {
        InstalledAppsHelper.drawableToImageBitmap(app.icon, sizePx = 64)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceElevated)
            .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(SurfaceDark)
                        .border(1.dp, HairlineBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.label.take(1).uppercase(),
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    color = TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            enabled = canRemove,
            onClick = onRemove,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.btn_remove),
                tint = if (canRemove) TextSecondary else TextSecondary.copy(alpha = 0.25f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizePinnedAppsSheet(
    installedApps: List<InstalledAppInfo>,
    selectedPackages: List<String>,
    onTogglePackage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    val selectedSet = remember(selectedPackages) { selectedPackages.toSet() }
    val canAddMore = selectedPackages.size < InstalledAppsHelper.MAX_PINNED_APPS
    val atMinimum = selectedPackages.size <= InstalledAppsHelper.MIN_PINNED_APPS

    val filteredApps = remember(installedApps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) installedApps
        else installedApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.customize_pinned_title),
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceElevated)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = stringResource(R.string.selected_apps_fmt, selectedPackages.size),
                        color = if (!canAddMore) AccentBlue else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!canAddMore) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.max_pinned_reached),
                    color = AccentBlue,
                    fontSize = 11.sp
                )
            } else if (atMinimum) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.min_pinned_required),
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(stringResource(R.string.search_installed_apps), color = TextSecondary, fontSize = 13.sp)
                },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = TextSecondary)
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (filteredApps.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.no_installed_apps_match),
                            color = TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                } else {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isSelected = app.packageName in selectedSet
                        val checkboxEnabled = if (isSelected) !atMinimum else canAddMore
                        val iconBitmap = remember(app.packageName) {
                            InstalledAppsHelper.drawableToImageBitmap(app.icon, sizePx = 84)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .alpha(if (!isSelected && !canAddMore) 0.45f else 1f)
                                .clickable(enabled = checkboxEnabled) {
                                    onTogglePackage(app.packageName)
                                }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (iconBitmap != null) {
                                Image(
                                    bitmap = iconBitmap,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceElevated)
                                        .border(1.dp, HairlineBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = app.label.take(1).uppercase(),
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = if (checkboxEnabled) {
                                    { onTogglePackage(app.packageName) }
                                } else null,
                                enabled = checkboxEnabled,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = TextPrimary,
                                    checkmarkColor = AmoledBlack,
                                    uncheckedColor = TextSecondary,
                                    disabledUncheckedColor = TextSecondary.copy(alpha = 0.35f)
                                )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = AmoledBlack),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.btn_done), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun togglePinnedApp(current: List<String>, pkg: String): List<String> {
    return if (pkg in current) {
        if (current.size > InstalledAppsHelper.MIN_PINNED_APPS) current.filterNot { it == pkg } else current
    } else {
        if (current.size < InstalledAppsHelper.MAX_PINNED_APPS) current + pkg else current
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WallpaperPickerBottomSheet(
    activeMode: WallpaperMode,
    solidPalette: SolidPalette,
    onSelectMode: (WallpaperMode) -> Unit,
    onSelectSolidPalette: (SolidPalette) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.wall_picker_title),
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${WallpaperMode.entries.size}",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceElevated)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(WallpaperMode.entries, key = { it.id }) { mode ->
                    val selected = mode == activeMode
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) SurfaceElevated else AmoledBlack)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) AccentBlue else HairlineBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectMode(mode) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(mode.swatchColor())
                                    .border(1.dp, TextPrimary.copy(alpha = 0.45f), CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(mode.titleRes()),
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(mode.descRes()),
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(AccentBlue)
                                )
                            }
                        }

                        if (mode == WallpaperMode.SOLID && selected) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SolidPalette.entries.forEach { palette ->
                                    val paletteActive = solidPalette == palette
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(
                                                1.dp,
                                                if (paletteActive) AccentBlue else HairlineBorder,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { onSelectSolidPalette(palette) }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = palette.label.substringBefore(" "),
                                            color = TextPrimary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = AmoledBlack),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.btn_done), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ShieldCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onInfoClick: (() -> Unit)? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    title,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (onInfoClick != null) {
                    IconButton(
                        onClick = onInfoClick,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.info_tooltip_title),
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = TextSecondary, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun openAccessibilitySettings(context: Context) {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun openOverlaySettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}")
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

private fun requestDeviceAdmin(
    context: Context,
    launcher: ActivityResultLauncher<Intent>
) {
    val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
        putExtra(
            DevicePolicyManager.EXTRA_DEVICE_ADMIN,
            ShieldDeviceAdminReceiver.componentName(context)
        )
        putExtra(
            DevicePolicyManager.EXTRA_ADD_EXPLANATION,
            context.getString(R.string.device_admin_description)
        )
    }
    runCatching { launcher.launch(intent) }.onFailure {
        runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

private fun setLauncherEnabled(context: Context, enabled: Boolean) {
    val component = ComponentName(context, MinimalistHomeActivity::class.java)
    val state = if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    context.packageManager.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
}

private fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expected = ComponentName(context, ShieldAccessibilityService::class.java)
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    val activeViaManager = am
        ?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        ?.any { info ->
            val si = info.resolveInfo?.serviceInfo ?: return@any false
            si.packageName == expected.packageName && si.name == expected.className
        } ?: false
    if (activeViaManager) return true

    val expectedFlat = expected.flattenToString()
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    return enabledServices.split(':').any { it.equals(expectedFlat, ignoreCase = true) }
}

private fun isDeviceAdminActive(context: Context): Boolean {
    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    return dpm.isAdminActive(ShieldDeviceAdminReceiver.componentName(context))
}

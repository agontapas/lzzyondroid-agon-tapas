package com.clarity.wellbeing

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.clarity.wellbeing.data.local.GlobalFocusRepository
import com.clarity.wellbeing.data.local.LocalUserProfile
import com.clarity.wellbeing.data.local.LocaleHelper
import com.clarity.wellbeing.data.local.PrefsManager
import com.clarity.wellbeing.ui.components.CountrySetupDialog
import com.clarity.wellbeing.ui.components.LanguagePickerDialog
import com.clarity.wellbeing.ui.components.OnboardingCarouselScreen
import com.clarity.wellbeing.ui.screens.ClarityScreen
import com.clarity.wellbeing.ui.screens.FocusScreen
import com.clarity.wellbeing.ui.screens.ShieldScreen
import com.clarity.wellbeing.ui.theme.AmoledBlack
import com.clarity.wellbeing.ui.theme.AppDotLineWallpaper
import com.clarity.wellbeing.ui.theme.ClarityTheme
import com.clarity.wellbeing.ui.theme.SurfaceElevated
import com.clarity.wellbeing.ui.theme.TextPrimary
import com.clarity.wellbeing.ui.theme.TextSecondary
import kotlinx.coroutines.launch

enum class ClarityTab(@StringRes val labelRes: Int, val icon: ImageVector) {
    CLARITY(R.string.tab_clarity, Icons.Outlined.Insights),
    FOCUS(R.string.tab_focus, Icons.Outlined.CenterFocusStrong),
    SHIELD(R.string.tab_shield, Icons.Outlined.Shield)
}

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = PrefsManager(this)

        setContent {
            ClarityTheme {
                var onboardingDone by remember { mutableStateOf(prefs.onboardingCompleted) }
                var selectedTab by remember { mutableStateOf(ClarityTab.CLARITY) }
                var appWallpaperIndex by remember { mutableIntStateOf(prefs.appWallpaperIndex) }
                var showLanguagePicker by remember { mutableStateOf(false) }
                var currentLanguageTag by remember { mutableStateOf(prefs.appLanguageTag) }
                var showFirstLaunchCountryModal by remember {
                    mutableStateOf(
                        prefs.onboardingCompleted &&
                            !prefs.countryPromptShown &&
                            GlobalFocusRepository.loadLocalUserProfile(prefs) == null
                    )
                }
                val appScope = rememberCoroutineScope()

                LaunchedEffect(onboardingDone) {
                    if (onboardingDone && !prefs.countryPromptShown &&
                        GlobalFocusRepository.loadLocalUserProfile(prefs) == null
                    ) {
                        showFirstLaunchCountryModal = true
                    }
                }

                if (!onboardingDone) {
                    OnboardingCarouselScreen(
                        currentLanguageTag = currentLanguageTag,
                        onOpenLanguagePicker = { showLanguagePicker = true },
                        onFinish = {
                            prefs.onboardingCompleted = true
                            onboardingDone = true
                            if (!prefs.countryPromptShown &&
                                GlobalFocusRepository.loadLocalUserProfile(prefs) == null
                            ) {
                                showFirstLaunchCountryModal = true
                            }
                        }
                    )
                } else {
                    Scaffold(
                        containerColor = AmoledBlack,
                        bottomBar = {
                            NavigationBar(
                                containerColor = AmoledBlack,
                                contentColor = TextPrimary
                            ) {
                                ClarityTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    val label = stringResource(tab.labelRes)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { selectedTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = TextPrimary,
                                            selectedTextColor = TextPrimary,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary,
                                            indicatorColor = SurfaceElevated
                                        )
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            AppDotLineWallpaper(styleIndex = appWallpaperIndex)
                            when (selectedTab) {
                                ClarityTab.CLARITY -> ClarityScreen(
                                    prefs = prefs,
                                    appWallpaperIndex = appWallpaperIndex,
                                    onAppWallpaperChange = { idx ->
                                        appWallpaperIndex = idx
                                        prefs.appWallpaperIndex = idx
                                    },
                                    currentLanguageTag = currentLanguageTag,
                                    onOpenLanguagePicker = { showLanguagePicker = true }
                                )
                                ClarityTab.FOCUS -> FocusScreen(prefs = prefs)
                                ClarityTab.SHIELD -> ShieldScreen(prefs = prefs)
                            }
                        }
                    }
                }

                if (showFirstLaunchCountryModal && onboardingDone) {
                    CountrySetupDialog(
                        initialProfile = GlobalFocusRepository.loadLocalUserProfile(prefs),
                        onDismiss = {
                            prefs.countryPromptShown = true
                            showFirstLaunchCountryModal = false
                        },
                        onSave = { selectedCountry, nickname ->
                            val existingUid = GlobalFocusRepository.loadLocalUserProfile(prefs)?.uid
                                ?: GlobalFocusRepository.generateUniqueUid()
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
                            showFirstLaunchCountryModal = false
                            val streakDays = GlobalFocusRepository.loadBurnStreak(prefs).streakDays
                            appScope.launch {
                                GlobalFocusRepository.syncWithNpoint(prefs, newProfile, streakDays)
                            }
                        }
                    )
                }

                if (showLanguagePicker) {
                    LanguagePickerDialog(
                        currentLanguageTag = currentLanguageTag,
                        onSelectLanguage = { newTag ->
                            if (newTag != currentLanguageTag) {
                                prefs.appLanguageTag = newTag
                                currentLanguageTag = newTag
                                showLanguagePicker = false
                                recreate()
                            } else {
                                showLanguagePicker = false
                            }
                        },
                        onDismiss = { showLanguagePicker = false }
                    )
                }
            }
        }
    }
}

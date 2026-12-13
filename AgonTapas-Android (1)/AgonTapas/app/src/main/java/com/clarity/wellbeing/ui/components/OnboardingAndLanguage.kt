package com.clarity.wellbeing.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clarity.wellbeing.R
import com.clarity.wellbeing.data.local.CountryCoord
import com.clarity.wellbeing.data.local.GlobalFocusRepository
import com.clarity.wellbeing.data.local.LocalUserProfile
import com.clarity.wellbeing.data.local.LocaleHelper
import com.clarity.wellbeing.ui.theme.AccentBlue
import com.clarity.wellbeing.ui.theme.AmoledBlack
import com.clarity.wellbeing.ui.theme.EmeraldAccent
import com.clarity.wellbeing.ui.theme.HairlineBorder
import com.clarity.wellbeing.ui.theme.SoftCard
import com.clarity.wellbeing.ui.theme.SurfaceDark
import com.clarity.wellbeing.ui.theme.TextMuted
import com.clarity.wellbeing.ui.theme.TextPrimary
import com.clarity.wellbeing.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val icon: ImageVector,
    val accent: Color,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingCarouselScreen(
    currentLanguageTag: String,
    onOpenLanguagePicker: () -> Unit,
    onFinish: () -> Unit
) {
    val pages = listOf(
        OnboardingPage(
            icon = Icons.Outlined.Home,
            accent = TextPrimary,
            titleRes = R.string.onboard_home_title,
            descRes = R.string.onboard_home_desc
        ),
        OnboardingPage(
            icon = Icons.Outlined.Timer,
            accent = EmeraldAccent,
            titleRes = R.string.onboard_focus_title,
            descRes = R.string.onboard_focus_desc
        ),
        OnboardingPage(
            icon = Icons.Outlined.Shield,
            accent = Color(0xFFF59E0B),
            titleRes = R.string.onboard_shield_title,
            descRes = R.string.onboard_shield_desc
        )
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = AmoledBlack
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenLanguagePicker,
                    border = BorderStroke(1.dp, HairlineBorder),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Language,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = LocaleHelper.findLabel(currentLanguageTag),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                TextButton(onClick = onFinish) {
                    Text(
                        text = stringResource(R.string.onboard_skip),
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { pageIndex ->
                val item = pages[pageIndex]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(SoftCard)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(24.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = item.accent,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    Text(
                        text = stringResource(R.string.onboard_step_fmt, pageIndex + 1),
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = stringResource(item.titleRes),
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = stringResource(item.descRes),
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pages.size) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 24.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) TextPrimary else TextMuted)
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                val isLast = pagerState.currentPage == pages.lastIndex
                Button(
                    onClick = {
                        if (isLast) {
                            onFinish()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TextPrimary,
                        contentColor = AmoledBlack
                    )
                ) {
                    Text(
                        text = if (isLast) {
                            stringResource(R.string.onboard_get_started)
                        } else {
                            stringResource(R.string.onboard_next)
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun LanguagePickerDialog(
    currentLanguageTag: String,
    onSelectLanguage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SoftCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = null,
                    tint = EmeraldAccent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.language_picker_title),
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LocaleHelper.regionGroups.forEach { group ->
                    item(key = "hdr_${group.regionTitleRes}") {
                        Text(
                            text = stringResource(group.regionTitleRes).uppercase(),
                            color = EmeraldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                        )
                        HorizontalDivider(color = HairlineBorder)
                    }
                    items(
                        items = group.languages,
                        key = { "${group.regionTitleRes}_${it.tag}" }
                    ) { lang ->
                        val selected = currentLanguageTag == lang.tag
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(0xFF1A2A22) else Color.Transparent)
                                .clickable { onSelectLanguage(lang.tag) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lang.nativeLabel,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                Text(
                                    text = "${lang.englishName} (${lang.tag})",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = stringResource(R.string.selected_label),
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_close), color = TextPrimary)
            }
        }
    )
}

@Composable
fun CountrySetupDialog(
    initialProfile: LocalUserProfile?,
    onDismiss: () -> Unit,
    onSave: (CountryCoord, String) -> Unit
) {
    var filterText by remember { mutableStateOf("") }
    var nicknameText by remember { mutableStateOf(initialProfile?.n ?: "") }
    var selectedCountry by remember {
        mutableStateOf(
            GlobalFocusRepository.COUNTRIES_LIST.firstOrNull {
                it.code.equals(initialProfile?.c, ignoreCase = true)
            } ?: GlobalFocusRepository.COUNTRIES_LIST.first()
        )
    }

    val filteredCountries = remember(filterText) {
        val q = filterText.trim().lowercase()
        if (q.isEmpty()) GlobalFocusRepository.COUNTRIES_LIST
        else GlobalFocusRepository.COUNTRIES_LIST.filter {
            it.name.lowercase().contains(q) || it.code.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Text(
                text = stringResource(R.string.country_setup_title),
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.country_setup_desc),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = nicknameText,
                    onValueChange = { if (it.length <= 24) nicknameText = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.nickname_label), fontSize = 12.sp) },
                    placeholder = { Text(stringResource(R.string.nickname_hint), fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = filterText,
                    onValueChange = { filterText = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.country_search_hint), fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredCountries, key = { it.code }) { country ->
                        val selected = selectedCountry.code == country.code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) AccentBlue.copy(alpha = 0.16f) else AmoledBlack)
                                .border(
                                    1.dp,
                                    if (selected) AccentBlue else HairlineBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedCountry = country }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(country.name, color = TextPrimary, fontSize = 13.sp)
                            Text(country.code, color = if (selected) AccentBlue else TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedCountry, nicknameText) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TextPrimary,
                    contentColor = AmoledBlack
                )
            ) {
                Text(stringResource(R.string.btn_save_sync), fontSize = 13.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = TextSecondary)
            }
        }
    )
}

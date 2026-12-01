package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.model.UserSession
import com.example.domain.UiState
import com.example.ui.components.CategoryFilterPill
import com.example.ui.components.CinemaErrorView
import com.example.ui.components.CinemaLoadingView
import com.example.ui.components.Cinematic3DBackground
import com.example.ui.components.GlassCard3D
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.PrimaryCinemaButton
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassElevatedSurface
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RubyDanger
import com.example.ui.theme.SilverText
import com.example.ui.viewmodel.AccountViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.utils.DateUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountScreen(
    session: UserSession?,
    accountViewModel: AccountViewModel,
    authViewModel: AuthViewModel,
    onOpenNotifications: () -> Unit,
    bottomBarContentPadding: PaddingValues = PaddingValues(bottom = 96.dp)
) {
    val strings = LocalAppStrings.current
    val state by accountViewModel.state.collectAsStateWithLifecycle()
    val language by accountViewModel.language.collectAsStateWithLifecycle()
    val playerPrefs by accountViewModel.playerPreferences.collectAsStateWithLifecycle()

    var showAppInfoDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    Cinematic3DBackground {
        when (val s = state) {
            is UiState.Loading -> CinemaLoadingView()
            is UiState.Error -> CinemaErrorView(
                message = s.message,
                isNoInternet = s.isNoInternet,
                onRetry = accountViewModel::refresh
            )
            is UiState.Success -> {
                val data = s.data
                val profile = data.profile
                val isActive = profile?.isActive ?: session?.isActive ?: true
                val expiresAt = profile?.expiresAt ?: session?.expiresAt
                val isExpired = DateUtils.isExpired(expiresAt)

                val (statusText, statusColor) = when {
                    !isActive -> strings.accountSuspendedText to RubyDanger
                    isExpired -> strings.accountExpiredText to AmberWarning
                    else -> strings.accountActiveText to EmeraldActive
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .testTag("account_lazy_column"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = bottomBarContentPadding.calculateBottomPadding() + 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header
                    item {
                        Text(
                            text = strings.accountTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                    }

                    // Top: ONLY Account Status (from real Supabase profile)
                    item {
                        GlassCard3D(
                            modifier = Modifier.testTag("account_status_card"),
                            cornerRadius = 22.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(statusColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = strings.accountStatusLabel,
                                        tint = statusColor,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.accountStatusLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MutedGray
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    StatusPillBadge(
                                        text = statusText,
                                        color = statusColor,
                                        modifier = Modifier.testTag("account_status_badge")
                                    )
                                }
                            }
                        }
                    }

                    // Unified Account Settings Section Title
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.accountSettingsSectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = LuxuryGold
                        )
                    }

                    // 1. Change Language
                    item {
                        GlassCard3D(
                            modifier = Modifier.testTag("setting_item_language"),
                            cornerRadius = 18.dp
                        ) {
                            Text(
                                text = strings.languageSetting,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LanguageTogglePill(
                                currentLanguage = language,
                                onSelectLanguage = accountViewModel::setLanguage
                            )
                        }
                    }

                    // 2. Video Quality
                    item {
                        GlassCard3D(
                            modifier = Modifier.testTag("setting_item_quality"),
                            cornerRadius = 18.dp
                        ) {
                            Text(
                                text = strings.videoQualitySetting,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val qualities = listOf("Auto", "4K", "1080p", "720p", "480p")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                qualities.forEach { q ->
                                    CategoryFilterPill(
                                        label = q,
                                        selected = playerPrefs.defaultQuality == q,
                                        onClick = { accountViewModel.setDefaultQuality(q) }
                                    )
                                }
                            }
                        }
                    }

                    // 3. Subtitle & Audio
                    item {
                        GlassCard3D(
                            modifier = Modifier.testTag("setting_item_subtitle_audio"),
                            cornerRadius = 18.dp
                        ) {
                            Text(
                                text = strings.subtitleAndAudioSetting,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = LuxuryGold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = strings.defaultSubtitleSetting,
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val subs = listOf("کوردی", "العربية", "English", strings.offLabel)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                subs.forEach { sub ->
                                    CategoryFilterPill(
                                        label = sub,
                                        selected = playerPrefs.defaultSubtitle == sub,
                                        onClick = { accountViewModel.setDefaultSubtitle(sub) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = strings.defaultAudioSetting,
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val audios = listOf("کوردی", "ئینگلیزی", "عەرەبی")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                audios.forEach { a ->
                                    CategoryFilterPill(
                                        label = a,
                                        selected = playerPrefs.defaultAudioLanguage == a,
                                        onClick = { accountViewModel.setDefaultAudio(a) }
                                    )
                                }
                            }
                        }
                    }

                    // 4. Autoplay
                    item {
                        GlassCard3D(
                            modifier = Modifier.testTag("setting_item_autoplay"),
                            cornerRadius = 18.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.autoPlaySetting,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = playerPrefs.autoPlayNext,
                                    onCheckedChange = accountViewModel::setAutoPlay,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = PureWhite,
                                        checkedTrackColor = CinemaRed
                                    ),
                                    modifier = Modifier.testTag("settings_autoplay_switch")
                                )
                            }
                        }
                    }

                    // 5. Notifications
                    item {
                        GlassCard3D(
                            modifier = Modifier.testTag("setting_item_notifications"),
                            cornerRadius = 18.dp
                        ) {
                            Text(
                                text = strings.notificationsSetting,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.notificationsEnabledToggle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverText,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = playerPrefs.notificationsEnabled,
                                    onCheckedChange = accountViewModel::setNotificationsEnabled,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = PureWhite,
                                        checkedTrackColor = CinemaRed
                                    ),
                                    modifier = Modifier.testTag("settings_notifications_switch")
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            SecondaryGlassButton(
                                text = strings.openNotificationsAction,
                                icon = Icons.Default.Notifications,
                                onClick = onOpenNotifications,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "settings_open_notifications"
                            )
                        }
                    }

                    // 6. App Info
                    item {
                        SecondaryGlassButton(
                            text = strings.appInfoTitle,
                            icon = Icons.Default.Info,
                            onClick = { showAppInfoDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "setting_item_app_info"
                        )
                    }

                    // 7. Logout
                    item {
                        SecondaryGlassButton(
                            text = strings.logout,
                            icon = Icons.AutoMirrored.Filled.Logout,
                            onClick = { showLogoutConfirm = true },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "setting_item_logout"
                        )
                    }
                }
            }
        }
    }

    if (showAppInfoDialog) {
        AlertDialog(
            onDismissRequest = { showAppInfoDialog = false },
            containerColor = GlassElevatedSurface,
            titleContentColor = PureWhite,
            textContentColor = SilverText,
            title = { Text(strings.appInfoTitle, fontWeight = FontWeight.Bold) },
            text = {
                Text("${strings.appInfoBody}\n\n${strings.appVersionPrefix} ${BuildConfig.VERSION_NAME}")
            },
            confirmButton = {
                TextButton(onClick = { showAppInfoDialog = false }) {
                    Text(strings.confirm, color = LuxuryGold)
                }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = GlassElevatedSurface,
            titleContentColor = PureWhite,
            textContentColor = SilverText,
            title = { Text(strings.logout, fontWeight = FontWeight.Bold) },
            text = { Text(strings.logoutConfirm) },
            confirmButton = {
                PrimaryCinemaButton(
                    text = strings.confirm,
                    onClick = {
                        showLogoutConfirm = false
                        authViewModel.signOut()
                    },
                    modifier = Modifier.height(42.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(strings.cancel, color = MutedGray)
                }
            }
        )
    }
}

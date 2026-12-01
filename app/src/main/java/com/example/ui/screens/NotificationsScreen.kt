package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.UiState
import com.example.ui.components.CinemaEmptyView
import com.example.ui.components.CinemaErrorView
import com.example.ui.components.CinemaLoadingView
import com.example.ui.components.Cinematic3DBackground
import com.example.ui.components.GlassCard3D
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverText
import com.example.ui.viewmodel.AccountViewModel
import com.example.utils.DateUtils

@Composable
fun NotificationsScreen(
    viewModel: AccountViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    Cinematic3DBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("notif_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancel, tint = PureWhite)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.notificationsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                )
            }

            when (val s = state) {
                is UiState.Loading -> CinemaLoadingView()
                is UiState.Error -> CinemaErrorView(
                    message = s.message,
                    isNoInternet = s.isNoInternet,
                    onRetry = viewModel::refresh
                )
                is UiState.Success -> {
                    val notifs = s.data.notifications
                    if (notifs.isEmpty()) {
                        CinemaEmptyView(
                            title = strings.noNotificationsMsg,
                            icon = Icons.Default.Notifications
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(notifs, key = { it.id }) { notif ->
                                val (icon, tint) = when (notif.category) {
                                    "expiry" -> Icons.Default.WarningAmber to AmberWarning
                                    "new_content" -> Icons.Default.Movie to LuxuryGold
                                    else -> Icons.Default.Campaign to CyanInfo
                                }
                                GlassCard3D(cornerRadius = 18.dp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(icon, contentDescription = null, tint = tint)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = notif.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = PureWhite
                                            )
                                        }
                                        StatusPillBadge(
                                            text = if (notif.targetUserId == null) strings.broadcastBadge else strings.personalBadge,
                                            color = tint
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = notif.body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SilverText
                                    )
                                    if (!notif.createdAt.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = DateUtils.formatReadableDate(notif.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedGray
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
}

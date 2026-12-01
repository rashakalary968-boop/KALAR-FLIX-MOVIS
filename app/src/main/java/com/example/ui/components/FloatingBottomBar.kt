package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.navigation.MainTab
import com.example.ui.theme.GlassDarkSurface
import com.example.ui.theme.GlassElevatedSurface
import com.example.ui.theme.GoldSubtleTint
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SpecularWhite
import com.example.ui.theme.SubtleBorder

private data class BottomTabSpec(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun FloatingGlassBottomBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val items = listOf(
        BottomTabSpec(MainTab.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
        BottomTabSpec(MainTab.MOVIES, strings.navMovies, Icons.Filled.Videocam, Icons.Outlined.Videocam),
        BottomTabSpec(MainTab.SERIES, strings.navSeries, Icons.Filled.LiveTv, Icons.Outlined.LiveTv),
        BottomTabSpec(MainTab.FAVORITES, strings.navFavorites, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
        BottomTabSpec(MainTab.ACCOUNT, strings.navAccount, Icons.Filled.Person, Icons.Outlined.Person)
    )

    val shape = RoundedCornerShape(30.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(20.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            GlassElevatedSurface.copy(alpha = 0.95f),
                            GlassDarkSurface.copy(alpha = 0.98f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            com.example.ui.theme.GoldBorderGlow.copy(alpha = 0.48f),
                            com.example.ui.theme.DarkBurgundy.copy(alpha = 0.55f)
                        )
                    ),
                    shape = shape
                )
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item.tab == currentTab
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (selected) {
                                Brush.radialGradient(
                                    colors = listOf(
                                        com.example.ui.theme.BrightBurgundy.copy(alpha = 0.34f),
                                        LuxuryGold.copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                )
                            } else {
                                Brush.radialGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = LuxuryGold, bounded = true),
                            onClick = { onSelectTab(item.tab) }
                        )
                        .padding(vertical = 4.dp)
                        .testTag("nav_tab_${item.tab.route}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = if (selected) LuxuryGold else MutedGray,
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) LuxuryGold else MutedGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KalarNavigationRail(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val items = listOf(
        BottomTabSpec(MainTab.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
        BottomTabSpec(MainTab.MOVIES, strings.navMovies, Icons.Filled.Videocam, Icons.Outlined.Videocam),
        BottomTabSpec(MainTab.SERIES, strings.navSeries, Icons.Filled.LiveTv, Icons.Outlined.LiveTv),
        BottomTabSpec(MainTab.FAVORITES, strings.navFavorites, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
        BottomTabSpec(MainTab.ACCOUNT, strings.navAccount, Icons.Filled.Person, Icons.Outlined.Person)
    )

    NavigationRail(
        modifier = modifier,
        containerColor = ObsidianBlack.copy(alpha = 0.92f),
        contentColor = LuxuryGold
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        items.forEach { item ->
            val selected = item.tab == currentTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(item.tab) },
                modifier = Modifier.testTag("rail_tab_${item.tab.route}"),
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = LuxuryGold,
                    selectedTextColor = LuxuryGold,
                    indicatorColor = GoldSubtleTint,
                    unselectedIconColor = MutedGray,
                    unselectedTextColor = MutedGray
                )
            )
        }
    }
}

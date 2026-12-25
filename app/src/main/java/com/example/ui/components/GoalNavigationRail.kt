package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.Screen
import com.example.ui.theme.*

@Composable
fun GoalNavigationRail(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationRail(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding(),
        containerColor = GoalDarkSurface,
        contentColor = TextPrimary,
        header = {
            Box(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(listOf(GoalEmeraldPrimary, GoalCyanAccent))
                    )
                    .clickable { onNavigate(Screen.Create) }
                    .testTag("rail_create"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create",
                    tint = GoalObsidian,
                    modifier = Modifier.size(26.dp),
                )
            }
        },
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        NavigationRailItem(
            selected = currentScreen is Screen.Home,
            onClick = { onNavigate(Screen.Home) },
            icon = {
                Icon(
                    imageVector = if (currentScreen is Screen.Home) Icons.Filled.Home else Icons.Outlined.Home,
                    contentDescription = "Home",
                )
            },
            label = { Text("Home", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
            colors = goalRailColors(),
            modifier = Modifier.testTag("rail_home"),
        )

        NavigationRailItem(
            selected = currentScreen is Screen.Shorts,
            onClick = { onNavigate(Screen.Shorts()) },
            icon = {
                Icon(
                    imageVector = if (currentScreen is Screen.Shorts) Icons.Filled.Bolt else Icons.Outlined.Bolt,
                    contentDescription = "Shorts",
                )
            },
            label = { Text("Shorts", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
            colors = goalRailColors(),
            modifier = Modifier.testTag("rail_shorts"),
        )

        NavigationRailItem(
            selected = currentScreen is Screen.Live || currentScreen is Screen.LiveRoom,
            onClick = { onNavigate(Screen.Live) },
            icon = {
                Icon(
                    imageVector = if (currentScreen is Screen.Live || currentScreen is Screen.LiveRoom) Icons.Filled.Sensors else Icons.Outlined.Sensors,
                    contentDescription = "Live",
                )
            },
            label = { Text("Live", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
            colors = goalRailColors(),
            modifier = Modifier.testTag("rail_live"),
        )

        NavigationRailItem(
            selected = currentScreen is Screen.Conduct,
            onClick = { onNavigate(Screen.Conduct) },
            icon = {
                Icon(
                    imageVector = if (currentScreen is Screen.Conduct) Icons.Filled.Shield else Icons.Outlined.Shield,
                    contentDescription = "Conduct",
                )
            },
            label = { Text("Conduct", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
            colors = goalRailColors(),
            modifier = Modifier.testTag("rail_conduct"),
        )

        NavigationRailItem(
            selected = currentScreen is Screen.Reports,
            onClick = { onNavigate(Screen.Reports()) },
            icon = {
                Icon(
                    imageVector = if (currentScreen is Screen.Reports) Icons.Filled.Flag else Icons.Outlined.Flag,
                    contentDescription = "Reports",
                )
            },
            label = { Text("Reports", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
            colors = goalRailColors(),
            modifier = Modifier.testTag("rail_reports"),
        )

        NavigationRailItem(
            selected = currentScreen is Screen.Profile,
            onClick = { onNavigate(Screen.Profile) },
            icon = {
                Icon(
                    imageVector = if (currentScreen is Screen.Profile) Icons.Filled.Person else Icons.Outlined.Person,
                    contentDescription = "Profile",
                )
            },
            label = { Text("Profile", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
            colors = goalRailColors(),
            modifier = Modifier.testTag("rail_profile"),
        )
    }
}

@Composable
private fun goalRailColors() = NavigationRailItemDefaults.colors(
    selectedIconColor = GoalEmeraldPrimary,
    selectedTextColor = GoalEmeraldPrimary,
    indicatorColor = GoalCardElevated,
    unselectedIconColor = TextSecondary,
    unselectedTextColor = TextSecondary,
)

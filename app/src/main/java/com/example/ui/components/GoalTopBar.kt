package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.Screen
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalTopBar(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit,
    onBack: () -> Unit,
    unreadNotifCount: Int = 0,
    unreadMsgCount: Int = 0,
    isProUser: Boolean = false
) {
    val isSecondaryScreen = currentScreen !is Screen.Home &&
        currentScreen !is Screen.Shorts &&
        currentScreen !is Screen.Live &&
        currentScreen !is Screen.Profile

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = GoalObsidian,
            titleContentColor = TextPrimary
        ),
        title = {
            if (isSecondaryScreen) {
                val titleText = when (currentScreen) {
                    is Screen.Videos -> "Videos"
                    is Screen.VideoDetail -> "Now Playing"
                    is Screen.LiveRoom -> "Live Stream"
                    is Screen.Messages -> "Direct Messages"
                    is Screen.ChatDetail -> "Chat"
                    is Screen.Notifications -> "Notifications"
                    is Screen.Search -> "Search GOAL"
                    is Screen.CreatorStudio -> "Creator Studio"
                    is Screen.Premium -> "GOAL Premium"
                    is Screen.Wallet -> "Wallet & Earnings"
                    is Screen.Create -> "Create Content"
                    is Screen.Conduct -> "Code of Conduct"
                    is Screen.Reports -> "Reports & Safety"
                    is Screen.CloudLiveRoom -> "Live Stream"
                    is Screen.AiAssistant -> "GOAL AI"
                    else -> "GOAL"
                }
                Text(
                    text = titleText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextPrimary
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clickable { onNavigate(Screen.Home) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Brush.linearGradient(listOf(GoalEmeraldPrimary, GoalCyanAccent))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "G",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = GoalObsidian
                        )
                    }
                    Text(
                        text = "GOAL",
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        letterSpacing = 1.5.sp,
                        color = TextPrimary
                    )
                    if (isProUser) {
                        PremiumBadge()
                    }
                }
            }
        },
        navigationIcon = {
            if (isSecondaryScreen) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("topbar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
            }
        },
        actions = {
            if (currentScreen !is Screen.AiAssistant) {
                IconButton(
                    onClick = { onNavigate(Screen.AiAssistant) },
                    modifier = Modifier.testTag("topbar_ai_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "GOAL AI Assistant",
                        tint = GoalEmeraldPrimary
                    )
                }
            }
            if (currentScreen !is Screen.Conduct) {
                IconButton(
                    onClick = { onNavigate(Screen.Conduct) },
                    modifier = Modifier.testTag("topbar_conduct_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Code of Conduct",
                        tint = GoalCyanAccent
                    )
                }
            }
            if (currentScreen !is Screen.Search) {
                IconButton(
                    onClick = { onNavigate(Screen.Search) },
                    modifier = Modifier.testTag("topbar_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = TextPrimary
                    )
                }
            }
            if (currentScreen !is Screen.Messages) {
                Box {
                    IconButton(
                        onClick = { onNavigate(Screen.Messages) },
                        modifier = Modifier.testTag("topbar_messages_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = "Messages",
                            tint = TextPrimary
                        )
                    }
                    if (unreadMsgCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-4).dp, y = 4.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(GoalEmeraldPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$unreadMsgCount",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoalObsidian
                            )
                        }
                    }
                }
            }
            if (currentScreen !is Screen.Notifications) {
                Box {
                    IconButton(
                        onClick = { onNavigate(Screen.Notifications) },
                        modifier = Modifier.testTag("topbar_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsNone,
                            contentDescription = "Notifications",
                            tint = TextPrimary
                        )
                    }
                    if (unreadNotifCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-4).dp, y = 4.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(GoalCoralRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$unreadNotifCount",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    )
}

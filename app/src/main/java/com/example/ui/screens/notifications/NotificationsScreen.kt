package com.example.ui.screens.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NotificationEntity
import com.example.ui.Screen
import com.example.ui.theme.*

@Composable
fun NotificationsScreen(
    notifications: List<NotificationEntity>,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Milestones", "Likes", "Live", "Wallet")

    val filtered = when (selectedFilter) {
        "Milestones" -> notifications.filter { it.type == "MILESTONE" }
        "Likes" -> notifications.filter { it.type == "LIKE" }
        "Live" -> notifications.filter { it.type == "LIVE" }
        "Wallet" -> notifications.filter { it.type == "WALLET" }
        else -> notifications
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ACTIVITY NOTIFICATIONS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = TextMuted
                )

                Text(
                    text = "Mark all read",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoalEmeraldPrimary,
                    modifier = Modifier
                        .clickable { onMarkAllRead() }
                        .testTag("mark_all_read_btn")
                )
            }
        }

        // Filter chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                items(filters) { f ->
                    val isSel = f == selectedFilter
                    FilterChip(
                        selected = isSel,
                        onClick = { selectedFilter = f },
                        label = { Text(f, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = GoalCardSurface,
                            labelColor = TextSecondary,
                            selectedContainerColor = GoalEmeraldPrimary,
                            selectedLabelColor = GoalObsidian
                        ),
                        border = null,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        }

        items(filtered) { notif ->
            val icon = when (notif.type) {
                "MILESTONE" -> Icons.Default.EmojiEvents
                "LIKE" -> Icons.Filled.Favorite
                "LIVE" -> Icons.Default.Sensors
                "WALLET" -> Icons.Default.MonetizationOn
                else -> Icons.Default.Notifications
            }
            val iconTint = when (notif.type) {
                "MILESTONE" -> GoalGoldAccent
                "LIKE" -> GoalCoralRed
                "LIVE" -> GoalLiveBadge
                "WALLET" -> GoalEmeraldPrimary
                else -> GoalCyanAccent
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (!notif.isRead) GoalCardElevated else GoalCardSurface
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onMarkRead(notif.id)
                        when (notif.type) {
                            "WALLET" -> onNavigate(Screen.Wallet)
                            "LIVE" -> onNavigate(Screen.Live)
                            "LIKE", "MILESTONE" -> onNavigate(Screen.Shorts(notif.targetId.ifBlank { null }))
                        }
                    }
                    .testTag("notification_item_${notif.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(iconTint.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = notif.title,
                            fontWeight = if (!notif.isRead) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = notif.body,
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }

                    if (!notif.isRead) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(GoalEmeraldPrimary)
                        )
                    }
                }
            }
        }
    }
}

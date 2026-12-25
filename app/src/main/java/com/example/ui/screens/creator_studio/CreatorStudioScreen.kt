package com.example.ui.screens.creator_studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CreatorStatsEntity
import com.example.data.model.VideoEntity
import com.example.ui.Screen
import com.example.ui.screens.home.HomeVideoCard
import com.example.ui.screens.home.formatCompactCount
import com.example.ui.theme.*

@Composable
fun CreatorStudioScreen(
    stats: CreatorStatsEntity?,
    videos: List<VideoEntity>,
    onVideoClick: (String) -> Unit,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentStats = stats ?: CreatorStatsEntity()
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Overview, 1: Content

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Studio Header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GoalCardElevated),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "GOAL CREATOR STUDIO",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp,
                                color = GoalEmeraldPrimary
                            )
                            Text(
                                text = "Channel Performance",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = TextPrimary
                            )
                        }

                        Surface(
                            color = GoalEmeraldPrimary.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                text = "MONETIZED",
                                color = GoalEmeraldPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 4 Key Metric Cards Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioMetricCard(
                            label = "Total Views",
                            value = formatCompactCount(currentStats.totalViews),
                            change = "+18.4%",
                            color = GoalEmeraldPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        StudioMetricCard(
                            label = "Watch Time",
                            value = "${currentStats.watchTimeHours.toInt()}h",
                            change = "+12.1%",
                            color = GoalCyanAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioMetricCard(
                            label = "Subscribers",
                            value = formatCompactCount(currentStats.subscribersCount.toLong()),
                            change = "+2.4K",
                            color = GoalGoldAccent,
                            modifier = Modifier.weight(1f)
                        )
                        StudioMetricCard(
                            label = "Est. Revenue",
                            value = "$${String.format("%.2f", currentStats.estimatedEarningsUsd)}",
                            change = "+24.8%",
                            color = GoalEmeraldPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Analytics Performance Bar Chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GoalCardSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Views (Last 7 Days)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "Total 94.2K",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = GoalCyanAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Canvas Bar Chart
                    val dailyData = listOf(0.45f, 0.65f, 0.50f, 0.85f, 0.70f, 0.95f, 0.80f)
                    val days = listOf("M", "T", "W", "T", "F", "S", "S")

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val barWidth = w / (dailyData.size * 2f)

                            dailyData.forEachIndexed { i, ratio ->
                                val barHeight = h * ratio * 0.8f
                                val x = (i * 2f + 0.5f) * barWidth
                                val y = h - barHeight

                                drawRoundRect(
                                    color = if (i == dailyData.size - 2) GoalEmeraldPrimary else GoalCardElevated,
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        days.forEach { day ->
                            Text(text = day, color = TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Quick Monetization / Payout CTA
        item {
            Surface(
                color = GoalCardElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(Screen.Wallet) }
                    .testTag("studio_wallet_cta")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.AccountBalanceWallet, contentDescription = null, tint = GoalGoldAccent)
                        Column {
                            Text("Available Creator Balance", fontSize = 12.sp, color = TextSecondary)
                            Text("$${String.format("%.2f", currentStats.balanceUsd)} USD (${currentStats.balanceCoins} Coins)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                    }
                    Button(
                        onClick = { onNavigate(Screen.Wallet) },
                        colors = ButtonDefaults.buttonColors(containerColor = GoalEmeraldPrimary),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("Withdraw", color = GoalObsidian, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // Top Performing Content Shelf
        item {
            Text(
                text = "TOP PERFORMING VIDEOS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextMuted
            )
        }

        items(videos.take(3)) { video ->
            HomeVideoCard(
                video = video,
                onVideoClick = { onVideoClick(video.id) },
                onLikeClick = {},
                onSaveClick = {},
                onCreatorClick = {}
            )
        }
    }
}

@Composable
private fun StudioMetricCard(
    label: String,
    value: String,
    change: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GoalCardSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = label, color = TextSecondary, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = change, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

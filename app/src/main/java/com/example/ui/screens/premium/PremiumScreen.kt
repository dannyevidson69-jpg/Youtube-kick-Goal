package com.example.ui.screens.premium

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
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
import com.example.data.model.UserEntity
import com.example.ui.theme.*

@Composable
fun PremiumScreen(
    user: UserEntity?,
    onTogglePro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPro = user?.isProMember == true

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF3E2723), Color(0xFF1A1A2E), Color(0xFFFFD600).copy(alpha = 0.35f))
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(GoalGoldAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.WorkspacePremium, contentDescription = null, tint = GoalObsidian)
                        }
                        Text(
                            text = "GOAL PRO PASS",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            letterSpacing = 1.sp,
                            color = GoalGoldAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (isPro) "You Are a GOAL Pro Member! 🌟" else "Elevate Your Football Experience",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Stream in crystal-clear 4K 60FPS UHD, enjoy completely ad-free match highlights, and get exclusive access to creator masterclasses.",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Active Status & Toggle Button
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
                        Column {
                            Text("Current Membership Status", fontSize = 12.sp, color = TextSecondary)
                            Text(
                                text = if (isPro) "PRO ACTIVE ($4.99/mo)" else "Free Standard Fan",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPro) GoalGoldAccent else TextPrimary
                            )
                        }

                        Button(
                            onClick = onTogglePro,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPro) GoalCardElevated else GoalGoldAccent
                            ),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("toggle_pro_membership_btn")
                        ) {
                            Text(
                                text = if (isPro) "Cancel Pro" else "Upgrade to Pro",
                                color = if (isPro) TextPrimary else GoalObsidian,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // Benefits Checklist
        item {
            Text(
                text = "PRO MEMBERSHIP PERKS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextMuted
            )
        }

        val perks = listOf(
            "Ultra HD 4K 60FPS Streaming & Bitrate Boost",
            "Zero Commercial Video & In-Feed Ads",
            "Exclusive Dressing Room & VIP Creator Masterclasses",
            "Golden Verified Pro Badge beside your username",
            "Priority Comment Highlight in Live Streams",
            "Offline Video & Short Downloads"
        )

        items(perks) { perk ->
            Surface(
                color = GoalCardSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(GoalEmeraldPrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = GoalEmeraldPrimary, modifier = Modifier.size(16.dp))
                    }
                    Text(text = perk, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

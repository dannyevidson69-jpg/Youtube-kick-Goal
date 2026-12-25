package com.example.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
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
import com.example.data.model.VideoEntity
import com.example.ui.Screen
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.PremiumBadge
import com.example.ui.screens.conduct.ladderRungColor
import com.example.ui.screens.conduct.ladderRungLabel
import com.example.ui.screens.home.HomeVideoCard
import com.example.ui.screens.home.formatCompactCount
import com.example.ui.theme.*

@Composable
fun ProfileScreen(
    user: UserEntity?,
    myVideos: List<VideoEntity>,
    likedVideos: List<VideoEntity>,
    savedVideos: List<VideoEntity>,
    onVideoClick: (String) -> Unit,
    onLikeClick: (String) -> Unit,
    onSaveClick: (String) -> Unit,
    onNavigate: (Screen) -> Unit,
    googleDisplayName: String? = null,
    googleEmail: String? = null,
    googlePhotoUrl: String? = null,
    activeRung: Int = 0,
    onSignOut: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Videos, 1: Liked, 2: Saved

    val currentUser = (user ?: UserEntity(
        id = "user_me",
        username = "alex_striker",
        displayName = "Alex Striker",
        avatarUrl = "",
        bio = "Football Enthusiast | Uploading daily bangers & trickshots",
        followersCount = 12480,
        followingCount = 184,
        totalLikesCount = 98400,
        isVerified = true,
        isProMember = false
    )).let { base ->
        base.copy(
            displayName = googleDisplayName?.takeIf { it.isNotBlank() } ?: base.displayName,
            avatarUrl = googlePhotoUrl?.takeIf { it.isNotBlank() } ?: base.avatarUrl,
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Cover Banner & Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0F2027), Color(0xFF2C5364), Color(0xFF00E676).copy(alpha = 0.4f))
                        )
                    )
            )
        }

        // 2. Profile Details & Stats
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .offset(y = (-40).dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    ChannelAvatar(
                        avatarUrl = currentUser.avatarUrl,
                        displayName = currentUser.displayName,
                        size = 80.dp,
                        isVerified = currentUser.isVerified
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onNavigate(Screen.CreatorStudio) },
                            colors = ButtonDefaults.buttonColors(containerColor = GoalCardElevated),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("profile_creator_studio_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Analytics, contentDescription = null, tint = GoalEmeraldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Studio", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { onNavigate(Screen.Wallet) },
                            colors = ButtonDefaults.buttonColors(containerColor = GoalCardElevated),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("profile_wallet_btn")
                        ) {
                            Icon(imageVector = Icons.Default.AccountBalanceWallet, contentDescription = null, tint = GoalGoldAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Wallet", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = currentUser.displayName,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        color = TextPrimary
                    )
                    if (currentUser.isProMember) {
                        PremiumBadge()
                    }
                }

                Text(
                    text = if (!googleEmail.isNullOrBlank()) "@${currentUser.username} • $googleEmail" else "@${currentUser.username}",
                    color = TextSecondary,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = currentUser.bio,
                    color = TextPrimary,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Stats Row (Followers, Following, Likes)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(GoalCardSurface)
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    ProfileStatItem(label = "Followers", value = formatCompactCount(currentUser.followersCount.toLong()))
                    ProfileStatItem(label = "Following", value = formatCompactCount(currentUser.followingCount.toLong()))
                    ProfileStatItem(label = "Likes", value = formatCompactCount(currentUser.totalLikesCount.toLong()))
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Community Safety & 4-Rung Ladder Banner
                val standingColor = ladderRungColor(activeRung)
                Surface(
                    color = GoalCardSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(Screen.Conduct) }
                        .testTag("profile_conduct_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Shield, contentDescription = "Conduct", tint = standingColor)
                            Column {
                                Text("Code of Conduct & Ladder", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                Text(ladderRungLabel(activeRung), fontSize = 11.sp, color = standingColor, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Reports & Account Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onNavigate(Screen.Reports()) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("profile_reports_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = "Reports",
                            tint = GoalCoralRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("My Reports", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    if (onSignOut != null) {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_sign_out_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Logout,
                                contentDescription = "Sign Out",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Premium membership banner
                Surface(
                    color = GoalCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(Screen.Premium) }
                        .testTag("profile_premium_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.WorkspacePremium, contentDescription = null, tint = GoalGoldAccent)
                            Column {
                                Text("GOAL Premium & Pro Tier", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                Text("Unlock 4K streaming, Ad-free & VIP badges", fontSize = 11.sp, color = TextSecondary)
                            }
                        }
                        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                    }
                }
            }
        }

        // 3. Tab Switcher (My Content, Liked, Saved)
        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = GoalObsidian,
                contentColor = GoalEmeraldPrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = GoalEmeraldPrimary
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("My Videos (${myVideos.size})", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Liked (${likedVideos.size})", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Saved (${savedVideos.size})", fontWeight = FontWeight.Bold) }
                )
            }
        }

        // 4. Tab List Content
        val currentList = when (selectedTab) {
            0 -> myVideos
            1 -> likedVideos
            else -> savedVideos
        }

        if (currentList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No items in this section yet.", color = TextMuted, fontSize = 13.sp)
                }
            }
        } else {
            items(currentList) { video ->
                HomeVideoCard(
                    video = video,
                    onVideoClick = { onVideoClick(video.id) },
                    onLikeClick = { onLikeClick(video.id) },
                    onSaveClick = { onSaveClick(video.id) },
                    onCreatorClick = {}
                )
            }
        }
    }
}

@Composable
private fun ProfileStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontWeight = FontWeight.Black,
            fontSize = 17.sp,
            color = TextPrimary
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = TextSecondary
        )
    }
}

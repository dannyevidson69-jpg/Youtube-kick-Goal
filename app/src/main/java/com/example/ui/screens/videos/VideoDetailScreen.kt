package com.example.ui.screens.videos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CommentEntity
import com.example.data.model.VideoEntity
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.GoalVideoPlayer
import com.example.ui.components.PremiumBadge
import com.example.ui.components.VideoScaleMode
import com.example.ui.screens.home.HomeVideoCard
import com.example.ui.screens.home.formatCompactCount
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun VideoDetailScreen(
    video: VideoEntity?,
    relatedVideos: List<VideoEntity>,
    comments: List<CommentEntity>,
    onLikeClick: () -> Unit,
    onSaveClick: () -> Unit,
    onFollowClick: () -> Unit,
    onPostComment: (String) -> Unit,
    onCommentLike: (Long, Boolean) -> Unit,
    onRelatedVideoClick: (String) -> Unit,
    onBack: () -> Unit,
    onReportClick: ((String, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (video == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(GoalObsidian),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = GoalEmeraldPrimary)
        }
        return
    }

    var isPlaying by remember(video.id) { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isExpandedPlayer by remember { mutableStateOf(false) }
    var showControls by remember(video.id) { mutableStateOf(true) }
    var currentPositionMs by remember(video.id) { mutableLongStateOf(0L) }
    var durationMs by remember(video.id) { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekPreviewMs by remember { mutableFloatStateOf(0f) }
    var seekNonce by remember { mutableIntStateOf(0) }
    var seekRequest by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var selectedResolution by remember(video.id) { mutableStateOf(video.resolution) }
    var showResolutionMenu by remember { mutableStateOf(false) }
    var commentInput by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Related, 1: Comments

    // Auto-hide controls after 3.5s while playing
    LaunchedEffect(showControls, isPlaying, isSeeking, showResolutionMenu) {
        if (showControls && isPlaying && !isSeeking && !showResolutionMenu) {
            delay(3500)
            showControls = false
        }
    }

    fun formatMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val m = totalSec / 60L
        val s = totalSec % 60L
        return String.format("%02d:%02d", m, s)
    }

    val effectiveDurationMs = durationMs.coerceAtLeast(1L)
    val displayedPositionMs = if (isSeeking) seekPreviewMs.toLong() else currentPositionMs.coerceIn(0L, effectiveDurationMs)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian)
    ) {
        // 1. Real Media3 ExoPlayer Video Player
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isExpandedPlayer) 420.dp else 236.dp)
                    .background(Color.Black)
                    .clickable { showControls = !showControls }
            ) {
                GoalVideoPlayer(
                    videoUrl = video.videoUrl,
                    thumbnailUrl = video.thumbnailUrl.ifBlank { video.videoUrl },
                    fallbackGradientIndex = video.thumbnailGradientIndex,
                    isPlaying = isPlaying,
                    isActive = true,
                    isMuted = isMuted,
                    isLooping = false,
                    scaleMode = VideoScaleMode.FIT,
                    seekRequest = seekRequest,
                    onPositionChanged = { pos, dur ->
                        if (!isSeeking) {
                            currentPositionMs = pos
                        }
                        if (dur > 0L) {
                            durationMs = dur
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Player Controls Overlay
                AnimatedVisibility(
                    visible = showControls || !isPlaying,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f))
                    ) {
                        // Top Controls: Back, Mute, Resolution picker, Expand
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("player_close_button")
                            ) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { isMuted = !isMuted },
                                    modifier = Modifier.testTag("player_mute_button")
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                        contentDescription = if (isMuted) "Unmute" else "Mute",
                                        tint = Color.White
                                    )
                                }

                                Box {
                                    TextButton(
                                        onClick = { showResolutionMenu = true },
                                        modifier = Modifier.testTag("player_resolution_button")
                                    ) {
                                        Text(
                                            selectedResolution,
                                            color = GoalCyanAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showResolutionMenu,
                                        onDismissRequest = { showResolutionMenu = false },
                                        modifier = Modifier.background(GoalCardSurface)
                                    ) {
                                        listOf("4K UHD", "1080p 60fps", "720p HD", "480p", "360p").forEach { res ->
                                            DropdownMenuItem(
                                                text = { Text(res, color = if (res == selectedResolution) GoalEmeraldPrimary else TextPrimary) },
                                                onClick = {
                                                    selectedResolution = res
                                                    showResolutionMenu = false
                                                }
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { isExpandedPlayer = !isExpandedPlayer },
                                    modifier = Modifier.testTag("player_expand_button")
                                ) {
                                    Icon(
                                        imageVector = if (isExpandedPlayer) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                        contentDescription = if (isExpandedPlayer) "Collapse player" else "Expand player",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        // Center Play/Pause button
                        IconButton(
                            onClick = { isPlaying = !isPlaying },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .testTag("player_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        // Bottom Scrubber Bar & Timers
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${formatMs(displayedPositionMs)} / ${if (durationMs > 0L) formatMs(durationMs) else video.durationText}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (video.videoUrl.startsWith("file://") || video.videoUrl.startsWith("content://")) {
                                        "Local Device Video"
                                    } else {
                                        "HD Stream"
                                    },
                                    color = GoalEmeraldPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Slider(
                                value = if (durationMs > 0L) displayedPositionMs.toFloat() else 0f,
                                onValueChange = {
                                    isSeeking = true
                                    seekPreviewMs = it
                                },
                                onValueChangeFinished = {
                                    if (durationMs > 0L) {
                                        val target = seekPreviewMs.toLong().coerceIn(0L, durationMs)
                                        currentPositionMs = target
                                        seekNonce++
                                        seekRequest = seekNonce to target
                                    }
                                    isSeeking = false
                                },
                                valueRange = 0f..effectiveDurationMs.toFloat(),
                                enabled = durationMs > 0L,
                                colors = SliderDefaults.colors(
                                    thumbColor = GoalEmeraldPrimary,
                                    activeTrackColor = GoalEmeraldPrimary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Video Title & Metadata
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                if (video.isPremium) {
                    PremiumBadge(modifier = Modifier.padding(bottom = 6.dp))
                }

                Text(
                    text = video.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${formatCompactCount(video.viewsCount)} views • ${video.tags}",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Action Pills (Like, Save, Share, Download)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Like Button
                    ActionPill(
                        icon = if (video.isLikedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        label = formatCompactCount(video.likesCount),
                        tint = if (video.isLikedByMe) GoalCoralRed else TextPrimary,
                        testTag = "detail_like_btn",
                        onClick = onLikeClick
                    )

                    // Save Button
                    ActionPill(
                        icon = if (video.isSavedByMe) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        label = if (video.isSavedByMe) "Saved" else "Save",
                        tint = if (video.isSavedByMe) GoalEmeraldPrimary else TextPrimary,
                        testTag = "detail_save_btn",
                        onClick = onSaveClick
                    )

                    // Share Button
                    ActionPill(
                        icon = Icons.Outlined.Share,
                        label = "Share",
                        tint = TextPrimary,
                        testTag = "detail_share_btn",
                        onClick = {}
                    )

                    // Resolution/Quality Pill
                    ActionPill(
                        icon = Icons.Default.HighQuality,
                        label = selectedResolution,
                        tint = GoalCyanAccent,
                        testTag = "detail_quality_btn",
                        onClick = { showResolutionMenu = true }
                    )

                    if (onReportClick != null) {
                        ActionPill(
                            icon = Icons.Outlined.Flag,
                            label = "Report",
                            tint = GoalCoralRed,
                            testTag = "detail_report_btn",
                            onClick = { onReportClick(video.id, video.title) }
                        )
                    }
                }

                Divider(color = GoalBorder, modifier = Modifier.padding(vertical = 14.dp))

                // Creator Channel Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ChannelAvatar(
                            avatarUrl = video.creatorAvatar,
                            displayName = video.creatorName,
                            size = 44.dp,
                            isVerified = true
                        )
                        Column {
                            Text(
                                text = video.creatorName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = video.creatorHandle,
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    Button(
                        onClick = onFollowClick,
                        colors = ButtonDefaults.buttonColors(containerColor = GoalEmeraldPrimary),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Subscribe", color = GoalObsidian, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Description box
                Surface(
                    color = GoalCardSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = video.description,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // 3. Tab Navigation (Related Videos vs Comments)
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
                    text = { Text("Related (${relatedVideos.size})", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Comments (${comments.size})", fontWeight = FontWeight.Bold) }
                )
            }
        }

        // 4. Tab Content
        if (selectedTab == 0) {
            items(relatedVideos.filter { it.id != video.id }) { related ->
                HomeVideoCard(
                    video = related,
                    onVideoClick = { onRelatedVideoClick(related.id) },
                    onLikeClick = onLikeClick,
                    onSaveClick = onSaveClick,
                    onCreatorClick = onFollowClick
                )
            }
        } else {
            // Comments Tab Content
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = commentInput,
                        onValueChange = { commentInput = it },
                        placeholder = { Text("Add a comment on GOAL...", color = TextMuted, fontSize = 13.sp) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = GoalCardSurface,
                            unfocusedContainerColor = GoalCardSurface,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_comment_input")
                    )

                    IconButton(
                        onClick = {
                            if (commentInput.isNotBlank()) {
                                onPostComment(commentInput)
                                commentInput = ""
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(GoalEmeraldPrimary)
                            .testTag("detail_send_comment_btn")
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = "Send", tint = GoalObsidian)
                    }
                }
            }

            items(comments) { comment ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChannelAvatar(
                        avatarUrl = comment.userAvatar,
                        displayName = comment.userName,
                        size = 36.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = comment.userName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = comment.text,
                            fontSize = 13.sp,
                            color = TextPrimary
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            onCommentLike(comment.id, comment.isLikedByMe)
                        }
                    ) {
                        Icon(
                            imageVector = if (comment.isLikedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (comment.isLikedByMe) GoalCoralRed else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        if (comment.likesCount > 0) {
                            Text(
                                text = "${comment.likesCount}",
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = GoalCardSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Text(text = label, color = tint, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

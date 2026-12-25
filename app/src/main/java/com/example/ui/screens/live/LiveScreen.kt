package com.example.ui.screens.live

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.StreamDoc
import com.example.data.cloud.UiState
import com.example.data.local.SampleMedia
import com.example.data.model.LiveStreamEntity
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.LivePulsingBadge
import com.example.ui.components.VideoThumbnailBackdrop
import com.example.ui.components.ViewerCountPill
import com.example.ui.screens.home.formatCompactCount
import com.example.ui.theme.*

@Composable
fun LiveScreen(
    liveStreams: List<LiveStreamEntity>,
    onStreamClick: (String) -> Unit,
    cloudStreamsState: UiState<List<StreamDoc>> = UiState.Success(emptyList()),
    likedCloudIds: Set<String> = emptySet(),
    isPublishingStream: Boolean = false,
    onCloudStreamClick: (String) -> Unit = {},
    onCloudLikeClick: (String, Boolean) -> Unit = { _, _ -> },
    onPublishCloudStream: ((String, String, String) -> Unit)? = null,
    onReportStream: ((String, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showGoLiveDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Kick-style Broadcast Banner
        item {
            Box(
                modifier = Modifier
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF102A24), Color(0xFF0E1B2B))
                        )
                    )
                    .border(1.dp, GoalEmeraldPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LivePulsingBadge(label = "GOAL LIVE")
                            Text(
                                text = "CLOUD BROADCAST",
                                color = GoalEmeraldPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Go Live To The Community",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Real-time cloud chat, likes & safe moderation.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    if (onPublishCloudStream != null) {
                        Button(
                            onClick = { showGoLiveDialog = true },
                            enabled = !isPublishingStream,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoalEmeraldPrimary,
                                contentColor = GoalObsidian,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("go_live_cloud_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPublishingStream) "Starting" else "Go Live",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(GoalEmeraldPrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sensors,
                                contentDescription = "Live",
                                tint = GoalEmeraldPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }

        // Cloud Live Streams Section
        when (cloudStreamsState) {
            is UiState.Loading -> {
                item {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = GoalEmeraldPrimary,
                            strokeWidth = 2.dp,
                        )
                        Text("Syncing cloud live streams...", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = GoalCardSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .fillMaxWidth()
                            .border(1.dp, GoalCoralRed.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                    ) {
                        Text(
                            text = "Cloud streams unavailable: ${cloudStreamsState.message}",
                            color = GoalCoralRed,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
            is UiState.Success -> {
                val cloudStreams = cloudStreamsState.data
                if (cloudStreams.isNotEmpty()) {
                    item {
                        Text(
                            text = "LIVE ON GOAL CLOUD (${cloudStreams.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = GoalEmeraldPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                    }
                    items(cloudStreams, key = { "cloud_${it.id}" }) { stream ->
                        val isLiked = stream.id in likedCloudIds
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCloudStreamClick(stream.id) }
                                .testTag("cloud_live_card_${stream.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .border(
                                        width = 1.5.dp,
                                        color = GoalEmeraldPrimary.copy(alpha = 0.65f)
                                    )
                            ) {
                                VideoThumbnailBackdrop(
                                    gradientIndex = 1,
                                    thumbnailUrl = stream.thumbnailUrl.ifBlank { stream.streamUrl },
                                    contentId = stream.id,
                                    category = stream.category,
                                    showPlayIcon = false,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LivePulsingBadge(label = "LIVE • CLOUD")
                                    ViewerCountPill(
                                        formattedCount = formatCompactCount(stream.viewerCount),
                                        suffix = "watching"
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ChannelAvatar(
                                    avatarUrl = stream.hostAvatar,
                                    displayName = stream.hostName,
                                    size = 40.dp,
                                    isLive = true
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stream.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${stream.hostName} • ${stream.category}",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onCloudLikeClick(stream.id, isLiked) },
                                    modifier = Modifier.testTag("cloud_like_btn_${stream.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = if (isLiked) "Unlike stream" else "Like stream",
                                        tint = if (isLiked) GoalCoralRed else TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                if (onReportStream != null) {
                                    IconButton(
                                        onClick = { onReportStream(stream.id, stream.title) },
                                        modifier = Modifier.testTag("cloud_report_btn_${stream.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Flag,
                                            contentDescription = "Report stream",
                                            tint = TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = GoalBorder.copy(alpha = 0.25f))
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "FEATURED LIVE CHANNELS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = TextSecondary,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp)
            )
        }

        items(liveStreams, key = { it.id }) { stream ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStreamClick(stream.id) }
                    .testTag("live_card_${stream.id}")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                ) {
                    VideoThumbnailBackdrop(
                        gradientIndex = stream.gradientColorIndex,
                        thumbnailUrl = stream.thumbnailUrl.ifBlank { stream.streamUrl },
                        contentId = stream.id,
                        category = stream.category,
                        showPlayIcon = false,
                        modifier = Modifier.fillMaxSize()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LivePulsingBadge()
                        ViewerCountPill(
                            formattedCount = formatCompactCount(stream.viewerCount.toLong()),
                            suffix = "watching"
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stream.category,
                            color = GoalEmeraldPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChannelAvatar(
                        avatarUrl = stream.hostAvatar,
                        displayName = stream.hostName,
                        size = 40.dp,
                        isLive = true
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stream.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${stream.hostName} • ${formatCompactCount(stream.viewerCount.toLong())} watching",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (onReportStream != null) {
                        IconButton(
                            onClick = { onReportStream(stream.id, stream.title) },
                            modifier = Modifier.testTag("live_report_btn_${stream.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = "Report stream",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = GoalBorder.copy(alpha = 0.25f))
            }
        }
    }

    if (showGoLiveDialog && onPublishCloudStream != null) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Football") }
        var streamUrl by remember { mutableStateOf(SampleMedia.SHORT_BLAZES) }

        AlertDialog(
            onDismissRequest = { showGoLiveDialog = false },
            containerColor = GoalCardSurface,
            title = {
                Text("Go Live on GOAL Cloud", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 120) title = it },
                        label = { Text("Stream title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("go_live_title_input"),
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { if (it.length <= 40) category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = streamUrl,
                        onValueChange = { streamUrl = it },
                        label = { Text("HTTPS Stream URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && streamUrl.startsWith("https://")) {
                            onPublishCloudStream(title, category, streamUrl)
                            showGoLiveDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoalEmeraldPrimary, contentColor = GoalObsidian),
                    modifier = Modifier.testTag("go_live_confirm_button"),
                ) {
                    Text("Start Stream", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoLiveDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

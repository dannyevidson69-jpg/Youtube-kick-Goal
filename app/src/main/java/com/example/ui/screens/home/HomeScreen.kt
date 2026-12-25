package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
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
import com.example.data.model.LiveStreamEntity
import com.example.data.model.VideoEntity
import com.example.data.model.VideoType
import com.example.ui.Screen
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.DurationPill
import com.example.ui.components.GoalVideoPlayer
import com.example.ui.components.LivePulsingBadge
import com.example.ui.components.PremiumBadge
import com.example.ui.components.QualityPill
import com.example.ui.components.VideoScaleMode
import com.example.ui.components.VideoThumbnailBackdrop
import com.example.ui.components.ViewerCountPill
import com.example.ui.theme.*
import java.util.Locale

private data class HomeLiveCardItem(
    val id: String,
    val title: String,
    val hostName: String,
    val hostAvatar: String,
    val category: String,
    val viewerCount: Long,
    val streamUrl: String,
    val thumbnailUrl: String,
    val gradientIndex: Int,
    val isCloud: Boolean
)

@Composable
fun HomeScreen(
    videos: List<VideoEntity>,
    shorts: List<VideoEntity>,
    liveStreams: List<LiveStreamEntity>,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit,
    onVideoClick: (String) -> Unit,
    onShortClick: (String) -> Unit,
    onLiveClick: (String) -> Unit,
    onLikeClick: (String) -> Unit,
    onSaveClick: (String) -> Unit,
    onCreatorClick: (String) -> Unit,
    onNavigate: (Screen) -> Unit,
    cloudStreams: List<StreamDoc> = emptyList(),
    onCloudLiveClick: (String) -> Unit = {},
    onReportVideo: ((String, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val categories = listOf("All", "Live", "Highlights", "Gaming", "Soccer", "Esports")
    val listState = rememberLazyListState()
    var isHeroMuted by remember { mutableStateOf(true) }

    val mergedLiveItems = remember(cloudStreams, liveStreams) {
        val cloudItems = cloudStreams.map {
            HomeLiveCardItem(
                id = it.id,
                title = it.title,
                hostName = it.hostName,
                hostAvatar = it.hostAvatar,
                category = it.category,
                viewerCount = it.viewerCount,
                streamUrl = it.streamUrl,
                thumbnailUrl = it.thumbnailUrl,
                gradientIndex = 1,
                isCloud = true
            )
        }
        val featuredItems = liveStreams.map {
            HomeLiveCardItem(
                id = it.id,
                title = it.title,
                hostName = it.hostName,
                hostAvatar = it.hostAvatar,
                category = it.category,
                viewerCount = it.viewerCount.toLong(),
                streamUrl = it.streamUrl,
                thumbnailUrl = it.thumbnailUrl,
                gradientIndex = it.gradientColorIndex,
                isCloud = false
            )
        }
        cloudItems + featuredItems
    }

    // Hero picks top cloud stream first, else highest-viewer featured live stream
    val heroLiveItem = remember(mergedLiveItems) {
        mergedLiveItems.firstOrNull { it.isCloud }
            ?: mergedLiveItems.maxByOrNull { it.viewerCount }
    }

    val carouselLiveItems = remember(mergedLiveItems, heroLiveItem) {
        val others = mergedLiveItems.filterNot { heroLiveItem != null && it.id == heroLiveItem.id && it.isCloud == heroLiveItem.isCloud }
        if (others.isNotEmpty()) others else mergedLiveItems
    }

    val filteredVideos = remember(videos, selectedCategory) {
        when (selectedCategory) {
            "All" -> videos.filter { it.videoType == VideoType.VIDEO }
            "Live" -> emptyList()
            else -> videos.filter {
                it.videoType == VideoType.VIDEO &&
                    (it.category.equals(selectedCategory, ignoreCase = true) ||
                        it.tags.contains(selectedCategory, ignoreCase = true))
            }
        }
    }

    val isHeroActive by remember {
        derivedStateOf { listState.firstVisibleItemIndex <= 1 }
    }

    val firstVideoBatch = filteredVideos.take(2)
    val remainingVideos = filteredVideos.drop(2)

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian)
            .testTag("home_feed_list"),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // 1. Compact Category Filter Chips
        item(key = "category_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { cat ->
                    val isSelected = cat == selectedCategory
                    FilterChip(
                        selected = isSelected,
                        onClick = { onCategorySelect(cat) },
                        label = {
                            Text(
                                text = cat,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = GoalCardSurface,
                            labelColor = TextPrimary,
                            selectedContainerColor = GoalEmeraldPrimary,
                            selectedLabelColor = GoalObsidian
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = GoalBorder.copy(alpha = 0.6f),
                            selectedBorderColor = GoalEmeraldPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("filter_chip_$cat")
                    )
                }
            }
        }

        // 2. Hero Featured Live Stage with Muted Autoplay Preview
        if (heroLiveItem != null && (selectedCategory == "All" || selectedCategory == "Live")) {
            item(key = "hero_live_stage") {
                HeroLiveStageCard(
                    item = heroLiveItem,
                    isActive = isHeroActive,
                    isMuted = isHeroMuted,
                    onToggleMute = { isHeroMuted = !isHeroMuted },
                    onClick = {
                        if (heroLiveItem.isCloud) onCloudLiveClick(heroLiveItem.id)
                        else onLiveClick(heroLiveItem.id)
                    }
                )
            }
        }

        // 3. Kick-Style Live Channels Carousel
        if (carouselLiveItems.isNotEmpty() && selectedCategory != "Live") {
            item(key = "live_channels_carousel") {
                Column(modifier = Modifier.padding(top = 18.dp, bottom = 6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(GoalEmeraldPrimary)
                            )
                            Text(
                                text = "LIVE CHANNELS",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.9.sp,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "See all",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoalEmeraldPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigate(Screen.Live) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("home_live_see_all")
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        items(carouselLiveItems, key = { "${if (it.isCloud) "c" else "f"}_${it.id}" }) { stream ->
                            KickLiveCarouselCard(
                                item = stream,
                                onClick = {
                                    if (stream.isCloud) onCloudLiveClick(stream.id)
                                    else onLiveClick(stream.id)
                                }
                            )
                        }
                    }
                }
            }
        }

        // 4. Live-only Full-Width Feed Mode
        if (selectedCategory == "Live") {
            item(key = "live_only_header") {
                Text(
                    text = "LIVE NOW",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.9.sp,
                    color = GoalEmeraldPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                )
            }
            items(mergedLiveItems, key = { "livefull_${if (it.isCloud) "c" else "f"}_${it.id}" }) { stream ->
                EdgeToEdgeLiveCard(
                    item = stream,
                    onClick = {
                        if (stream.isCloud) onCloudLiveClick(stream.id)
                        else onLiveClick(stream.id)
                    }
                )
            }
        } else {
            // 5. YouTube-Style Edge-to-Edge 16:9 Videos (Batch 1)
            if (firstVideoBatch.isNotEmpty()) {
                item(key = "videos_header") {
                    Text(
                        text = if (selectedCategory == "All") "RECOMMENDED FOR YOU" else selectedCategory.uppercase(Locale.getDefault()),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.9.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 18.dp, bottom = 8.dp)
                    )
                }

                items(firstVideoBatch, key = { it.id }) { video ->
                    HomeVideoCard(
                        video = video,
                        onVideoClick = { onVideoClick(video.id) },
                        onLikeClick = { onLikeClick(video.id) },
                        onSaveClick = { onSaveClick(video.id) },
                        onCreatorClick = { onCreatorClick(video.creatorId) },
                        onReportClick = onReportVideo?.let { report -> { report(video.id, video.title) } }
                    )
                }
            } else if (filteredVideos.isEmpty()) {
                item(key = "empty_category") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "No $selectedCategory videos yet",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap All to explore live channels, highlights, and Shorts.",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // 6. YouTube Shorts / Kick Clips Vertical Shelf
            if (shorts.isNotEmpty()) {
                item(key = "shorts_shelf") {
                    ShortsShelfSection(
                        shorts = shorts,
                        onShortClick = onShortClick,
                        onViewAll = { onNavigate(Screen.Shorts()) }
                    )
                }
            }

            // 7. Remaining YouTube-Style 16:9 Videos
            items(remainingVideos, key = { it.id }) { video ->
                HomeVideoCard(
                    video = video,
                    onVideoClick = { onVideoClick(video.id) },
                    onLikeClick = { onLikeClick(video.id) },
                    onSaveClick = { onSaveClick(video.id) },
                    onCreatorClick = { onCreatorClick(video.creatorId) },
                    onReportClick = onReportVideo?.let { report -> { report(video.id, video.title) } }
                )
            }

            // 8. Compact Creator Studio Promo Card (Moved below video discovery)
            item(key = "creator_studio_promo") {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0D253F), Color(0xFF134E4A))
                            )
                        )
                        .border(1.dp, GoalEmeraldPrimary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                        .clickable { onNavigate(Screen.CreatorStudio) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("home_creator_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GOAL CREATOR STUDIO",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp,
                                color = GoalEmeraldPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Upload HD highlights & go live",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Track analytics, Shorts reach & tips.",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = { onNavigate(Screen.CreatorStudio) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoalEmeraldPrimary,
                                contentColor = GoalObsidian
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Text(
                                text = "Studio",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroLiveStageCard(
    item: HomeLiveCardItem,
    isActive: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("hero_live_card_${item.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(GoalDarkSurface)
        ) {
            GoalVideoPlayer(
                videoUrl = item.streamUrl,
                thumbnailUrl = item.thumbnailUrl,
                contentId = item.id,
                category = item.category,
                fallbackGradientIndex = item.gradientIndex,
                isPlaying = true,
                isActive = isActive,
                isMuted = isMuted,
                isLooping = true,
                scaleMode = VideoScaleMode.ZOOM,
                modifier = Modifier.fillMaxSize()
            )

            // Bottom readability gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    )
            )

            // Subtle Kick-style emerald edge line along bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.horizontalGradient(
                            listOf(GoalEmeraldPrimary, GoalCyanAccent, GoalEmeraldPrimary.copy(alpha = 0.2f))
                        )
                    )
            )

            // Top row: LIVE pill + viewer count + Mute/Unmute button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LivePulsingBadge(label = if (item.isCloud) "LIVE • CLOUD" else "LIVE")
                    ViewerCountPill(formattedCount = formatCompactCount(item.viewerCount))
                }

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("hero_mute_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isMuted) "Unmute preview" else "Mute preview",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Bottom featured live info bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChannelAvatar(
                    avatarUrl = item.hostAvatar,
                    displayName = item.hostName,
                    size = 38.dp,
                    isLive = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.hostName} • ${item.category}",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(GoalEmeraldPrimary)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = GoalObsidian,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "WATCH",
                        color = GoalObsidian,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun KickLiveCarouselCard(
    item: HomeLiveCardItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(236.dp)
            .clickable { onClick() }
            .testTag("home_live_carousel_${item.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(10.dp))
                .border(
                    width = if (item.isCloud) 1.5.dp else 1.dp,
                    color = if (item.isCloud) GoalEmeraldPrimary.copy(alpha = 0.7f) else GoalBorder.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp)
                )
        ) {
            VideoThumbnailBackdrop(
                gradientIndex = item.gradientIndex,
                thumbnailUrl = item.thumbnailUrl,
                contentId = item.id,
                category = item.category,
                showPlayIcon = false,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LivePulsingBadge()
                ViewerCountPill(formattedCount = formatCompactCount(item.viewerCount))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = item.category,
                    color = GoalEmeraldPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChannelAvatar(
                avatarUrl = item.hostAvatar,
                displayName = item.hostName,
                size = 32.dp,
                isLive = true
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.hostName,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EdgeToEdgeLiveCard(
    item: HomeLiveCardItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(bottom = 16.dp)
            .testTag("home_live_full_${item.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            VideoThumbnailBackdrop(
                gradientIndex = item.gradientIndex,
                thumbnailUrl = item.thumbnailUrl,
                contentId = item.id,
                category = item.category,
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
                LivePulsingBadge(label = if (item.isCloud) "LIVE • CLOUD" else "LIVE")
                ViewerCountPill(formattedCount = formatCompactCount(item.viewerCount), suffix = "watching")
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ChannelAvatar(
                avatarUrl = item.hostAvatar,
                displayName = item.hostName,
                size = 40.dp,
                isLive = true
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.hostName} • ${item.category} • ${formatCompactCount(item.viewerCount)} watching",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ShortsShelfSection(
    shorts: List<VideoEntity>,
    onShortClick: (String) -> Unit,
    onViewAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 14.dp)
            .background(GoalDarkSurface.copy(alpha = 0.7f))
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(GoalLiveBadge),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = "Shorts",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = "GOAL Shorts",
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = TextPrimary
                )
            }
            Text(
                text = "View All",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = GoalEmeraldPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onViewAll() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            items(shorts, key = { it.id }) { shortItem ->
                Box(
                    modifier = Modifier
                        .width(146.dp)
                        .height(242.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onShortClick(shortItem.id) }
                        .testTag("short_card_${shortItem.id}")
                ) {
                    VideoThumbnailBackdrop(
                        gradientIndex = shortItem.thumbnailGradientIndex,
                        thumbnailUrl = shortItem.thumbnailUrl.ifBlank { shortItem.videoUrl },
                        contentId = shortItem.id,
                        modifier = Modifier.fillMaxSize(),
                        isShort = true,
                        category = shortItem.category,
                        showPlayIcon = false
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.52f to Color.Transparent,
                                        1.0f to Color.Black.copy(alpha = 0.9f)
                                    )
                                )
                            )
                    )

                    DurationPill(
                        durationText = shortItem.durationText,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = shortItem.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${formatCompactCount(shortItem.viewsCount)} views",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeVideoCard(
    video: VideoEntity,
    onVideoClick: () -> Unit,
    onLikeClick: () -> Unit,
    onSaveClick: () -> Unit,
    onCreatorClick: () -> Unit,
    onReportClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onVideoClick() }
            .padding(bottom = 12.dp)
            .testTag("video_card_${video.id}")
    ) {
        // Edge-to-edge 16:9 YouTube thumbnail — clean artwork, corner pills only
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(GoalDarkSurface)
        ) {
            VideoThumbnailBackdrop(
                gradientIndex = video.thumbnailGradientIndex,
                thumbnailUrl = video.thumbnailUrl.ifBlank { video.videoUrl },
                contentId = video.id,
                modifier = Modifier.fillMaxSize(),
                category = video.category,
                showPlayIcon = false
            )

            // Top-left PRO or quality tag
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                if (video.isPremium) {
                    PremiumBadge()
                } else {
                    QualityPill(text = video.resolution)
                }
            }

            // Bottom-right duration pill (classic YouTube placement)
            DurationPill(
                durationText = video.durationText,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            )
        }

        // Clean 2-row YouTube metadata + accessible overflow menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ChannelAvatar(
                avatarUrl = video.creatorAvatar,
                displayName = video.creatorName,
                size = 40.dp,
                modifier = Modifier.clickable { onCreatorClick() }
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${video.creatorName} • ${formatCompactCount(video.viewsCount)} views • ${formatRelativeTime(video.createdAt)}",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("video_menu_button_${video.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More options",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(GoalCardElevated)
                ) {
                    DropdownMenuItem(
                        text = { Text(if (video.isLikedByMe) "Remove Like" else "Like Video", color = TextPrimary) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (video.isLikedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = null,
                                tint = if (video.isLikedByMe) GoalCoralRed else TextSecondary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onLikeClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (video.isSavedByMe) "Remove Bookmark" else "Save for Later", color = TextPrimary) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (video.isSavedByMe) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = null,
                                tint = if (video.isSavedByMe) GoalEmeraldPrimary else TextSecondary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onSaveClick()
                        }
                    )
                    if (onReportClick != null) {
                        DropdownMenuItem(
                            text = { Text("Report Video", color = GoalCoralRed) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = null,
                                    tint = GoalCoralRed
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onReportClick()
                            }
                        )
                    }
                }
            }
        }

        // Compact accessible quick-action strip (all targets >= 48.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 52.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onLikeClick() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("like_button_${video.id}")
                ) {
                    Icon(
                        imageVector = if (video.isLikedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (video.isLikedByMe) GoalCoralRed else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = formatCompactCount(video.likesCount),
                        fontSize = 12.sp,
                        color = if (video.isLikedByMe) GoalCoralRed else TextSecondary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onVideoClick() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = formatCompactCount(video.commentsCount),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            IconButton(
                onClick = onSaveClick,
                modifier = Modifier.testTag("save_button_${video.id}")
            ) {
                Icon(
                    imageVector = if (video.isSavedByMe) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (video.isSavedByMe) "Remove bookmark" else "Save video",
                    tint = if (video.isSavedByMe) GoalEmeraldPrimary else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(color = GoalBorder.copy(alpha = 0.25f), thickness = 1.dp)
    }
}

fun formatCompactCount(count: Long): String {
    return when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}

private fun formatRelativeTime(createdAtMs: Long): String {
    val diffMs = (System.currentTimeMillis() - createdAtMs).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> "${days / 7}w ago"
    }
}

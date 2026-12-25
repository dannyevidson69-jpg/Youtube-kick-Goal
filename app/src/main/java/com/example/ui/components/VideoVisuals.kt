package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.*
import kotlin.math.abs

@DrawableRes
fun resolveBundledThumbnail(
    contentId: String = "",
    category: String = "",
    thumbnailUrl: String = "",
    isShort: Boolean = false,
    gradientIndex: Int = 0
): Int {
    when (contentId) {
        "vid_1", "stream_3", "short_3" -> return R.drawable.img_thumb_ucl_live
        "vid_2", "stream_1", "short_2" -> return R.drawable.img_thumb_fifa_esports
        "vid_3", "stream_2", "short_4" -> return R.drawable.img_thumb_street_skills
        "vid_4" -> return R.drawable.img_thumb_locker_pro
        "short_1" -> return R.drawable.img_thumb_short_bicycle
    }

    if (thumbnailUrl.isNotBlank()) {
        when {
            thumbnailUrl.contains("BigBuckBunny", ignoreCase = true) ||
                thumbnailUrl.contains("ForBiggerFun", ignoreCase = true) -> return R.drawable.img_thumb_ucl_live
            thumbnailUrl.contains("ElephantsDream", ignoreCase = true) ||
                thumbnailUrl.contains("ForBiggerEscapes", ignoreCase = true) -> return R.drawable.img_thumb_fifa_esports
            thumbnailUrl.contains("Sintel", ignoreCase = true) ||
                thumbnailUrl.contains("ForBiggerJoyrides", ignoreCase = true) -> return R.drawable.img_thumb_street_skills
            thumbnailUrl.contains("SubaruOutbackOnStreetAndDirt", ignoreCase = true) -> return R.drawable.img_thumb_locker_pro
            thumbnailUrl.contains("ForBiggerBlazes", ignoreCase = true) -> {
                return if (isShort) R.drawable.img_thumb_short_bicycle else R.drawable.img_thumb_fifa_esports
            }
        }
    }

    when {
        category.contains("Gaming", ignoreCase = true) ||
            category.contains("Esports", ignoreCase = true) -> return R.drawable.img_thumb_fifa_esports
        category.contains("Soccer", ignoreCase = true) ||
            category.contains("Skill", ignoreCase = true) ||
            category.contains("Street", ignoreCase = true) -> return R.drawable.img_thumb_street_skills
        category.contains("Pro", ignoreCase = true) ||
            category.contains("Locker", ignoreCase = true) -> return R.drawable.img_thumb_locker_pro
        isShort -> return R.drawable.img_thumb_short_bicycle
    }

    val widePool = listOf(
        R.drawable.img_thumb_ucl_live,
        R.drawable.img_thumb_fifa_esports,
        R.drawable.img_thumb_street_skills,
        R.drawable.img_thumb_locker_pro
    )
    val shortPool = listOf(
        R.drawable.img_thumb_short_bicycle,
        R.drawable.img_thumb_fifa_esports,
        R.drawable.img_thumb_ucl_live,
        R.drawable.img_thumb_street_skills
    )
    val pool = if (isShort) shortPool else widePool
    return pool[abs(gradientIndex) % pool.size]
}

@Composable
fun ChannelAvatar(
    avatarUrl: String,
    displayName: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    isLive: Boolean = false,
    isVerified: Boolean = false
) {
    Box(
        modifier = modifier.size(size + if (isLive) 4.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLive) {
            val infiniteTransition = rememberInfiniteTransition(label = "live_ring")
            val ringAlpha by infiniteTransition.animateFloat(
                initialValue = 0.5f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(750, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "live_alpha"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(2.dp, GoalEmeraldPrimary.copy(alpha = ringAlpha), CircleShape)
            )
        }

        if (avatarUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(GoalCardElevated)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(GoalEmeraldPrimary.copy(alpha = 0.9f), GoalCyanAccent.copy(alpha = 0.85f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayName.take(1).uppercase(),
                    color = GoalObsidian,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.45f).sp
                )
            }
        }

        if (isVerified) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.36f)
                    .clip(CircleShape)
                    .background(GoalCyanAccent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Verified",
                    tint = GoalObsidian,
                    modifier = Modifier.size(size * 0.22f)
                )
            }
        }
    }
}

@Composable
fun VideoThumbnailBackdrop(
    gradientIndex: Int,
    modifier: Modifier = Modifier,
    thumbnailUrl: String = "",
    contentId: String = "",
    isShort: Boolean = false,
    category: String = "",
    showPlayIcon: Boolean = false
) {
    val context = LocalContext.current
    val bundledRes = remember(contentId, category, thumbnailUrl, isShort, gradientIndex) {
        resolveBundledThumbnail(
            contentId = contentId,
            category = category,
            thumbnailUrl = thumbnailUrl,
            isShort = isShort,
            gradientIndex = gradientIndex
        )
    }

    val isCustomLocalMedia = thumbnailUrl.startsWith("content://") || thumbnailUrl.startsWith("file://")
    val isKnownSampleUrl = thumbnailUrl.contains("commondatastorage.googleapis.com/gtv-videos-bucket/sample/", ignoreCase = true)
    val shouldLoadRemoteOverlay = thumbnailUrl.isNotBlank() && (isCustomLocalMedia || !isKnownSampleUrl)

    Box(modifier = modifier.background(GoalObsidian)) {
        // Layer 1: Instant bundled HD artwork — zero blank frames or slow sample posters
        Image(
            painter = painterResource(id = bundledRes),
            contentDescription = category.ifBlank { "Video thumbnail" },
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Layer 2: Real uploaded local video frame or custom cloud stream poster
        if (shouldLoadRemoteOverlay) {
            val looksLikeVideo = isCustomLocalMedia || thumbnailUrl.endsWith(".mp4", ignoreCase = true)
            val imageRequest = remember(thumbnailUrl) {
                ImageRequest.Builder(context)
                    .data(thumbnailUrl)
                    .crossfade(true)
                    .apply {
                        if (looksLikeVideo) {
                            decoderFactory(VideoFrameDecoder.Factory())
                        }
                    }
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = category.ifBlank { "Video thumbnail" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showPlayIcon) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun LivePulsingBadge(
    modifier: Modifier = Modifier,
    label: String = "LIVE"
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(GoalLiveBadge.copy(alpha = alpha))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
        Text(
            text = label,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
fun ViewerCountPill(
    formattedCount: String,
    modifier: Modifier = Modifier,
    suffix: String = ""
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(GoalEmeraldPrimary)
        )
        Text(
            text = if (suffix.isBlank()) formattedCount else "$formattedCount $suffix",
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun DurationPill(
    durationText: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.82f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = durationText,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun QualityPill(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .border(1.dp, GoalCyanAccent.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            color = GoalCyanAccent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun PremiumBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(GoalGoldAccent)
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = "PRO",
            tint = GoalObsidian,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = "PRO",
            color = GoalObsidian,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black
        )
    }
}

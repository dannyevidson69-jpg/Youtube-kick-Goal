package com.example.ui.screens.shorts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CommentEntity
import com.example.data.model.VideoEntity
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.GoalVideoPlayer
import com.example.ui.components.VideoScaleMode
import com.example.ui.components.VideoThumbnailBackdrop
import com.example.ui.screens.home.formatCompactCount
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortsScreen(
    shorts: List<VideoEntity>,
    initialShortId: String? = null,
    onLikeClick: (String) -> Unit,
    onSaveClick: (String) -> Unit,
    onFollowClick: (String) -> Unit,
    onGetComments: (String) -> kotlinx.coroutines.flow.Flow<List<CommentEntity>>,
    onPostComment: (String, String) -> Unit,
    onCommentLike: (Long, Boolean) -> Unit,
    onReportClick: ((String, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (shorts.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(GoalObsidian),
            contentAlignment = Alignment.Center
        ) {
            Text("No GOAL Shorts available", color = TextSecondary)
        }
        return
    }

    val initialIndex = remember(initialShortId, shorts) {
        val found = shorts.indexOfFirst { it.id == initialShortId }
        if (found >= 0) found else 0
    }

    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { shorts.size }
    )

    LaunchedEffect(initialShortId, shorts) {
        if (initialShortId != null) {
            val found = shorts.indexOfFirst { it.id == initialShortId }
            if (found >= 0 && found != pagerState.currentPage) {
                pagerState.scrollToPage(found)
            }
        }
    }

    var isMuted by remember { mutableStateOf(false) }
    var showCommentsForVideoId by remember { mutableStateOf<String?>(null) }
    var shareDialogVideoTitle by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val short = shorts[page]
            ShortItemPage(
                short = short,
                isCurrentPage = pagerState.settledPage == page,
                isMuted = isMuted,
                onToggleMute = { isMuted = !isMuted },
                onLike = { onLikeClick(short.id) },
                onSave = { onSaveClick(short.id) },
                onFollow = { onFollowClick(short.creatorId) },
                onOpenComments = { showCommentsForVideoId = short.id },
                onShare = { shareDialogVideoTitle = short.title },
                onReport = onReportClick?.let { cb -> { cb(short.id, short.title) } }
            )
        }

        // Comments Bottom Sheet
        showCommentsForVideoId?.let { videoId ->
            val commentsFlow = remember(videoId) { onGetComments(videoId) }
            val comments by commentsFlow.collectAsState(initial = emptyList())

            ModalBottomSheet(
                onDismissRequest = { showCommentsForVideoId = null },
                containerColor = GoalDarkSurface,
                scrimColor = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            ) {
                ShortsCommentsDrawer(
                    videoId = videoId,
                    comments = comments,
                    onPostComment = { text -> onPostComment(videoId, text) },
                    onLikeComment = onCommentLike,
                    onClose = { showCommentsForVideoId = null }
                )
            }
        }

        // Share Alert Dialog
        shareDialogVideoTitle?.let { title ->
            AlertDialog(
                onDismissRequest = { shareDialogVideoTitle = null },
                containerColor = GoalCardSurface,
                title = {
                    Text("Share GOAL Short", fontWeight = FontWeight.Bold, color = TextPrimary)
                },
                text = {
                    Column {
                        Text(title, color = TextSecondary, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Link copied: https://goal.social/s/${title.take(10).replace(" ", "_")}",
                            color = GoalCyanAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { shareDialogVideoTitle = null },
                        colors = ButtonDefaults.buttonColors(containerColor = GoalEmeraldPrimary)
                    ) {
                        Text("Done", color = GoalObsidian, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }
}

@Composable
private fun ShortItemPage(
    short: VideoEntity,
    isCurrentPage: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onLike: () -> Unit,
    onSave: () -> Unit,
    onFollow: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onReport: (() -> Unit)? = null,
) {
    var isPlaying by remember(short.id) { mutableStateOf(true) }
    var showBigHeart by remember { mutableStateOf(false) }
    var positionMs by remember(short.id) { mutableLongStateOf(0L) }
    var durationMs by remember(short.id) { mutableLongStateOf(0L) }
    val coroutineScope = rememberCoroutineScope()

    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    // Reset play state when user swipes away so returning starts cleanly
    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage) {
            isPlaying = true
        }
    }

    // Sound record rotation animation
    val infiniteTransition = rememberInfiniteTransition(label = "disc_spin")
    val discRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        isPlaying = !isPlaying
                    },
                    onDoubleTap = {
                        if (!short.isLikedByMe) {
                            onLike()
                        }
                        showBigHeart = true
                        coroutineScope.launch {
                            delay(700)
                            showBigHeart = false
                        }
                    }
                )
            }
    ) {
        // Real looping video on active page; crisp poster frame on offscreen pages
        if (isCurrentPage) {
            GoalVideoPlayer(
                videoUrl = short.videoUrl,
                thumbnailUrl = short.thumbnailUrl.ifBlank { short.videoUrl },
                contentId = short.id,
                category = short.category,
                fallbackGradientIndex = short.thumbnailGradientIndex,
                isPlaying = isPlaying,
                isActive = true,
                isMuted = isMuted,
                isLooping = true,
                scaleMode = VideoScaleMode.ZOOM,
                onPositionChanged = { pos, dur ->
                    positionMs = pos
                    if (dur > 0L) durationMs = dur
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            VideoThumbnailBackdrop(
                gradientIndex = short.thumbnailGradientIndex,
                thumbnailUrl = short.thumbnailUrl.ifBlank { short.videoUrl },
                contentId = short.id,
                isShort = true,
                category = short.category,
                showPlayIcon = false,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Mute toggle button (top right safe area)
        IconButton(
            onClick = onToggleMute,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 12.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .testTag("shorts_mute_btn_${short.id}")
        ) {
            Icon(
                imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                contentDescription = if (isMuted) "Unmute" else "Mute",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }

        // Gradient Scrims for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.4f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.75f)
                        ),
                        startY = 0f,
                        endY = Float.POSITIVE_INFINITY
                    )
                )
        )

        // Play/Pause indicator icon when paused
        if (!isPlaying) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Paused",
                    tint = Color.White,
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        // Double tap floating heart
        AnimatedVisibility(
            visible = showBigHeart,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = GoalCoralRed,
                modifier = Modifier.size(96.dp)
            )
        }

        // Floating Right Action Column (Matches user diagram ♡, 💬, ↗, 🔖)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Like Button
            ShortActionItem(
                icon = if (short.isLikedByMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                label = formatCompactCount(short.likesCount),
                tint = if (short.isLikedByMe) GoalCoralRed else Color.White,
                testTag = "shorts_like_btn_${short.id}",
                onClick = onLike
            )

            // Comments Button
            ShortActionItem(
                icon = Icons.Outlined.ChatBubbleOutline,
                label = formatCompactCount(short.commentsCount),
                tint = Color.White,
                testTag = "shorts_comment_btn_${short.id}",
                onClick = onOpenComments
            )

            // Share Button
            ShortActionItem(
                icon = Icons.Outlined.Share,
                label = formatCompactCount(short.sharesCount),
                tint = Color.White,
                testTag = "shorts_share_btn_${short.id}",
                onClick = onShare
            )

            // Save / Bookmark Button
            ShortActionItem(
                icon = if (short.isSavedByMe) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                label = "Save",
                tint = if (short.isSavedByMe) GoalEmeraldPrimary else Color.White,
                testTag = "shorts_save_btn_${short.id}",
                onClick = onSave
            )

            if (onReport != null) {
                ShortActionItem(
                    icon = Icons.Outlined.Flag,
                    label = "Report",
                    tint = GoalCoralRed,
                    testTag = "shorts_report_btn_${short.id}",
                    onClick = onReport
                )
            }

            // Spinning Vinyl Sound Disc
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(GoalCardSurface)
                    .rotate(if (isPlaying) discRotation else 0f),
                contentAlignment = Alignment.Center
            ) {
                ChannelAvatar(
                    avatarUrl = short.creatorAvatar,
                    displayName = short.creatorName,
                    size = 30.dp
                )
            }
        }

        // Bottom Left Metadata (@username, description, tags, sound)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 80.dp, bottom = 28.dp)
        ) {
            // Creator Handle & Follow button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChannelAvatar(
                    avatarUrl = short.creatorAvatar,
                    displayName = short.creatorName,
                    size = 36.dp
                )
                Text(
                    text = short.creatorHandle,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Button(
                    onClick = onFollow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoalEmeraldPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text("Follow", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoalObsidian)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Title & Description
            Text(
                text = short.title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Tags
            Text(
                text = short.tags,
                color = GoalCyanAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Sound Track info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "Soundtrack",
                    tint = TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = short.soundTrackTitle,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Bottom playback progress bar
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .height(2.dp),
            color = GoalEmeraldPrimary,
            trackColor = Color.White.copy(alpha = 0.2f)
        )
    }
}

@Composable
private fun ShortActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ShortsVideoCanvas(
    gradientIndex: Int,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "shorts_canvas")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val gradients = listOf(
        listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF1B4D3E)),
        listOf(Color(0xFF141E30), Color(0xFF243B55), Color(0xFF0D324D)),
        listOf(Color(0xFF2C3E50), Color(0xFF000000), Color(0xFF16A085)),
        listOf(Color(0xFF1A1A2E), Color(0xFF16213E), Color(0xFF0F3460))
    )
    val currentGrad = gradients[gradientIndex % gradients.size]

    Box(
        modifier = modifier.background(Brush.verticalGradient(currentGrad))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Center football / action ring
            drawCircle(
                color = GoalEmeraldPrimary.copy(alpha = if (isPlaying) 0.12f else 0.05f),
                radius = (width * 0.45f) * if (isPlaying) pulse else 1f,
                center = Offset(width * 0.5f, height * 0.45f)
            )

            // Dynamic diagonal light beams
            drawLine(
                brush = Brush.linearGradient(
                    listOf(GoalCyanAccent.copy(alpha = 0.2f), Color.Transparent)
                ),
                start = Offset(0f, height * 0.2f),
                end = Offset(width, height * 0.7f),
                strokeWidth = 6f
            )
        }
    }
}

@Composable
fun ShortsCommentsDrawer(
    videoId: String,
    comments: List<CommentEntity>,
    onPostComment: (String) -> Unit,
    onLikeComment: (Long, Boolean) -> Unit,
    onClose: () -> Unit
) {
    var commentInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 350.dp, max = 520.dp)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${comments.size} Comments",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = TextPrimary
            )
            IconButton(onClick = onClose) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
            }
        }

        Divider(color = GoalBorder, modifier = Modifier.padding(vertical = 8.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (comments.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No comments yet. Be the first to comment!", color = TextMuted, fontSize = 13.sp)
                    }
                }
            } else {
                items(comments) { comment ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ChannelAvatar(
                            avatarUrl = comment.userAvatar,
                            displayName = comment.userName,
                            size = 32.dp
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
                                onLikeComment(comment.id, comment.isLikedByMe)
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

        Spacer(modifier = Modifier.height(8.dp))

        // Comment Input
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextField(
                value = commentInput,
                onValueChange = { commentInput = it },
                placeholder = { Text("Add a comment...", color = TextMuted, fontSize = 13.sp) },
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
                    .testTag("comment_input_field")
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
                    .testTag("send_comment_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send",
                    tint = GoalObsidian,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

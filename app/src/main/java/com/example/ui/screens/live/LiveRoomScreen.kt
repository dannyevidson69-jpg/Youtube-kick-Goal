package com.example.ui.screens.live

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LiveChatEntity
import com.example.data.model.LiveStreamEntity
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.GoalVideoPlayer
import com.example.ui.components.LivePulsingBadge
import com.example.ui.components.VideoScaleMode
import com.example.ui.screens.home.formatCompactCount
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class FloatingReaction(
    val id: Long,
    val xOffset: Float,
    val color: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveRoomScreen(
    stream: LiveStreamEntity?,
    chatMessages: List<LiveChatEntity>,
    onSendMessage: (String) -> Unit,
    onSendGift: (String, Int) -> Unit,
    onBack: () -> Unit,
    onReportStream: ((String, String) -> Unit)? = null,
    isLiked: Boolean = false,
    onToggleLike: (() -> Unit)? = null,
    chatErrorNotice: String? = null,
    modifier: Modifier = Modifier
) {
    if (stream == null) {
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

    var messageText by remember { mutableStateOf("") }
    var showGiftSheet by remember { mutableStateOf(false) }
    var giftCelebrationText by remember { mutableStateOf<String?>(null) }
    var isMuted by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // Floating heart reactions
    val reactions = remember { mutableStateListOf<FloatingReaction>() }

    fun triggerHeart() {
        val newReaction = FloatingReaction(
            id = System.currentTimeMillis(),
            xOffset = (0.2f + Math.random().toFloat() * 0.6f),
            color = listOf(GoalCoralRed, GoalGoldAccent, GoalEmeraldPrimary, GoalCyanAccent).random()
        )
        reactions.add(newReaction)
        coroutineScope.launch {
            delay(1600)
            reactions.remove(newReaction)
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { triggerHeart() }
    ) {
        // 1. Real Live Stream Video Playback
        GoalVideoPlayer(
            videoUrl = stream.streamUrl,
            thumbnailUrl = stream.thumbnailUrl.ifBlank { stream.streamUrl },
            fallbackGradientIndex = stream.gradientColorIndex,
            isPlaying = true,
            isActive = true,
            isMuted = isMuted,
            isLooping = true,
            scaleMode = VideoScaleMode.ZOOM,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle scrim so overlays and chat stay crisp over bright video frames
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.65f)
                        )
                    )
                )
        )

        // 2. Top Stream Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChannelAvatar(
                            avatarUrl = stream.hostAvatar,
                            displayName = stream.hostName,
                            size = 32.dp
                        )
                        Column {
                            Text(
                                text = stream.hostName,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stream.category,
                                color = GoalEmeraldPrimary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onReportStream != null) {
                    IconButton(
                        onClick = { onReportStream(stream.id, stream.title) },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .testTag("live_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = "Report stream",
                            tint = GoalCoralRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { isMuted = !isMuted },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("live_mute_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Unmute" else "Mute",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                LivePulsingBadge()

                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "${formatCompactCount(stream.viewerCount.toLong())}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 3. Floating Hearts Animations Canvas
        reactions.forEach { reaction ->
            val transition = rememberInfiniteTransition(label = "heart")
            val yOffset by transition.animateFloat(
                initialValue = 0f,
                targetValue = -350f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1400, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "y"
            )

            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = reaction.color,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-60).dp, y = yOffset.dp)
                    .size(28.dp)
            )
        }

        // 4. Gift Banner Notification overlay
        giftCelebrationText?.let { banner ->
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 80.dp)
            ) {
                Surface(
                    color = GoalGoldAccent,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.EmojiEvents, contentDescription = null, tint = GoalObsidian)
                        Text(
                            text = banner,
                            color = GoalObsidian,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // 5. Live Chat Ticker (Bottom Left, semi-transparent)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.85f)
                .padding(start = 12.dp, bottom = 78.dp)
                .heightIn(max = 240.dp)
        ) {
            chatErrorNotice?.let { notice ->
                Surface(
                    color = GoalCoralRed.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = notice,
                        color = Color.White,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(chatMessages) { chat ->
                    Surface(
                        color = if (chat.isGift) GoalGoldAccent.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = chat.userName,
                                color = if (chat.isGift) GoalGoldAccent else GoalCyanAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = chat.message,
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 6. Bottom Input & Gift Bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextField(
                value = messageText,
                onValueChange = { messageText = it },
                placeholder = { Text("Say something in live chat...", color = TextMuted, fontSize = 12.sp) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = GoalCardSurface.copy(alpha = 0.85f),
                    unfocusedContainerColor = GoalCardSurface.copy(alpha = 0.85f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("live_chat_input")
            )

            // Send Chat Button
            IconButton(
                onClick = {
                    if (messageText.isNotBlank()) {
                        onSendMessage(messageText)
                        messageText = ""
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(GoalEmeraldPrimary)
                    .testTag("live_chat_send_button")
            ) {
                Icon(imageVector = Icons.Default.Send, contentDescription = "Send", tint = GoalObsidian, modifier = Modifier.size(18.dp))
            }

            // Gift Button
            IconButton(
                onClick = { showGiftSheet = true },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(GoalGoldAccent)
                    .testTag("live_gift_button")
            ) {
                Icon(imageVector = Icons.Default.CardGiftcard, contentDescription = "Send Gift", tint = GoalObsidian, modifier = Modifier.size(20.dp))
            }

            // Floating Heart / Cloud Like Button
            IconButton(
                onClick = {
                    triggerHeart()
                    onToggleLike?.invoke()
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isLiked) GoalCoralRed else GoalCardElevated)
                    .testTag("live_heart_button")
            ) {
                Icon(imageVector = Icons.Filled.Favorite, contentDescription = "Like", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }

        // 7. Send Gift Bottom Sheet
        if (showGiftSheet) {
            ModalBottomSheet(
                onDismissRequest = { showGiftSheet = false },
                containerColor = GoalDarkSurface,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Send Creator Gift / Tip",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = "Tips support creator broadcasts & unlock animated badges!",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    val gifts = listOf(
                        Triple("Goal Trophy 🏆", 50, GoalGoldAccent),
                        Triple("Super Flame 🔥", 20, GoalCoralRed),
                        Triple("Golden Ball ⚽", 100, GoalEmeraldPrimary),
                        Triple("MVP Crown 👑", 250, GoalCyanAccent)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        gifts.forEach { (name, coins, color) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GoalCardSurface)
                                    .clickable {
                                        onSendGift(name, coins)
                                        showGiftSheet = false
                                        giftCelebrationText = "You sent $name!"
                                        coroutineScope.launch {
                                            delay(3000)
                                            giftCelebrationText = null
                                        }
                                    }
                                    .padding(12.dp)
                                    .testTag("gift_$coins")
                            ) {
                                Text(name.takeLast(2), fontSize = 28.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(name.dropLast(2).trim(), color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("$coins Coins", color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

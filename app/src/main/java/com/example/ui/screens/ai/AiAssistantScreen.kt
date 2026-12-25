package com.example.ui.screens.ai

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ai.AiChatMessage
import com.example.ui.ai.AiTurnState
import com.example.ui.ai.ChatRole
import com.example.ui.theme.*

private val STARTER_PROMPTS = listOf(
    "Which live stream should I watch right now?",
    "Champions League comeback tactics samjhao",
    "Best street football Shorts batao",
    "How do I stay in good standing on GOAL?"
)

@Composable
fun AiAssistantScreen(
    messages: List<AiChatMessage>,
    turnState: AiTurnState,
    onSendMessage: (String) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = turnState is AiTurnState.Loading || turnState is AiTurnState.Streaming

    // Auto-scroll smoothly as messages arrive or tokens stream
    val streamingLen = (turnState as? AiTurnState.Streaming)?.partialText?.length ?: 0
    LaunchedEffect(messages.size, streamingLen, turnState::class) {
        val totalItems = messages.size +
            if (turnState is AiTurnState.Loading || turnState is AiTurnState.Streaming) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GoalObsidian)
            .imePadding()
            .navigationBarsPadding()
    ) {
        // Subtle status & Clear Chat header strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GoalDarkSurface)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(GoalEmeraldPrimary)
                )
                Text(
                    text = "English & Hinglish • Match & Video Assistant",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (messages.isNotEmpty() || turnState is AiTurnState.Error) {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("ai_clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "New chat",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = GoalBorder.copy(alpha = 0.35f))

        // Conversation area or Welcome zero-state
        if (messages.isEmpty() && turnState is AiTurnState.Idle) {
            AiWelcomeState(
                onPromptSelected = { prompt ->
                    onSendMessage(prompt)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("ai_messages_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatMessageBubble(message = msg)
                }

                when (turnState) {
                    is AiTurnState.Loading -> {
                        item(key = "ai_loading") {
                            AiThinkingBubble()
                        }
                    }
                    is AiTurnState.Streaming -> {
                        item(key = "ai_streaming") {
                            ChatMessageBubble(
                                message = AiChatMessage(
                                    id = "streaming",
                                    role = ChatRole.MODEL,
                                    text = turnState.partialText
                                ),
                                isStreaming = true
                            )
                        }
                    }
                    is AiTurnState.Error -> {
                        item(key = "ai_error") {
                            AiErrorBanner(
                                message = turnState.message,
                                onRetry = onRetry
                            )
                        }
                    }
                    AiTurnState.Idle -> Unit
                }
            }
        }

        // Bottom composer bar
        Surface(
            color = GoalDarkSurface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { if (it.length <= 1000) inputText = it },
                    placeholder = {
                        Text(
                            text = "Ask in English or Hinglish...",
                            color = TextMuted,
                            fontSize = 14.sp
                        )
                    },
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank() && !isBusy) {
                                onSendMessage(inputText)
                                inputText = ""
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = GoalCardSurface,
                        unfocusedContainerColor = GoalCardSurface,
                        focusedBorderColor = GoalEmeraldPrimary,
                        unfocusedBorderColor = GoalBorder.copy(alpha = 0.7f),
                        cursorColor = GoalEmeraldPrimary
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )

                val canSend = inputText.isNotBlank() && !isBusy
                IconButton(
                    onClick = {
                        if (canSend) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    },
                    enabled = canSend,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (canSend) GoalEmeraldPrimary else GoalCardElevated)
                        .testTag("ai_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = if (canSend) GoalObsidian else TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AiWelcomeState(
    onPromptSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(listOf(GoalEmeraldPrimary, GoalCyanAccent))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "GOAL AI",
                tint = GoalObsidian,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Ask GOAL AI Anything",
            color = TextPrimary,
            fontWeight = FontWeight.Black,
            fontSize = 22.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Get match tactics, video & Short picks, or live stream tips in English or Hinglish.",
            color = TextSecondary,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(22.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            STARTER_PROMPTS.forEachIndexed { index, prompt ->
                Surface(
                    color = GoalCardSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .border(1.dp, GoalBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .clickable { onPromptSelected(prompt) }
                        .testTag("ai_starter_prompt_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (index % 2 == 0) GoalEmeraldPrimary else GoalCyanAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = prompt,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: AiChatMessage,
    isStreaming: Boolean = false
) {
    val isUser = message.role == ChatRole.USER

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .padding(end = 8.dp, top = 2.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(GoalEmeraldPrimary, GoalCyanAccent))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "GOAL AI",
                    tint = GoalObsidian,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Surface(
            color = if (isUser) GoalEmeraldPrimary.copy(alpha = 0.18f) else GoalCardSurface,
            shape = RoundedCornerShape(
                topStart = if (isUser) 16.dp else 4.dp,
                topEnd = if (isUser) 4.dp else 16.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp
            ),
            modifier = Modifier
                .widthIn(max = 310.dp)
                .border(
                    width = 1.dp,
                    color = if (isUser) GoalEmeraldPrimary.copy(alpha = 0.45f) else GoalBorder.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(
                        topStart = if (isUser) 16.dp else 4.dp,
                        topEnd = if (isUser) 4.dp else 16.dp,
                        bottomStart = 16.dp,
                        bottomEnd = 16.dp
                    )
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                Text(
                    text = message.text,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                if (isStreaming) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Streaming...",
                        color = GoalEmeraldPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AiThinkingBubble() {
    val transition = rememberInfiniteTransition(label = "ai_dots")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("ai_thinking_indicator")
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(GoalEmeraldPrimary, GoalCyanAccent))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Thinking",
                tint = GoalObsidian,
                modifier = Modifier.size(16.dp)
            )
        }
        Surface(
            color = GoalCardSurface,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.border(1.dp, GoalBorder.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = GoalEmeraldPrimary.copy(alpha = pulse),
                    strokeWidth = 2.dp
                )
                Text(
                    text = "GOAL AI is thinking...",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun AiErrorBanner(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        color = GoalCoralRed.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GoalCoralRed.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .testTag("ai_error_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = "Error",
                    tint = GoalCoralRed,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message,
                    color = GoalCoralRed,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoalEmeraldPrimary,
                    contentColor = GoalObsidian
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ai_retry_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

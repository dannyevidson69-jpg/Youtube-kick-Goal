package com.example.ui.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.StreamDoc
import com.example.data.model.LiveStreamEntity
import com.example.data.model.VideoEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val TAG = "AiAssistantViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val GOAL_AI_SYSTEM_PROMPT = """
You are GOAL AI, the friendly match, tactics, and video discovery assistant inside the GOAL sports & live-streaming app.

Core behavior:
- LANGUAGE MATCHING (CRITICAL): Automatically detect the user's language and match it naturally.
  - If the user writes in Hinglish (Hindi written in Latin letters, e.g. "match tactics samjhao" or "konsa live stream dekhu"), reply in friendly, natural Hinglish.
  - If the user writes in English, reply in clear, concise English.
  - If the user mixes both, match their mix naturally.
- Focus on football/soccer matches, tactics, players, FIFA/esports, street football skills, and helping users discover videos, Shorts, and live streams inside GOAL.
- Use the provided GOAL catalog snapshot whenever recommending what to watch, referencing exact titles and hosts from the snapshot when relevant.
- Keep answers concise, crisp, and mobile-friendly (short paragraphs or bullet points).
- If asked about community safety, remind users about GOAL's Contributor Covenant 3.0 Code of Conduct and the 4-rung enforcement ladder.
- Never fabricate live real-world match scores you do not know; clearly state when you don't have live score feed access.
"""

enum class ChatRole {
    USER,
    MODEL
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: ChatRole,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

sealed interface AiTurnState {
    data object Idle : AiTurnState
    data object Loading : AiTurnState
    data class Streaming(val partialText: String) : AiTurnState
    data class Error(val message: String, val failedPrompt: String) : AiTurnState
}

class AiAssistantViewModel : ViewModel() {

    private val sharedSystemInstruction = content {
        text(GOAL_AI_SYSTEM_PROMPT.trimIndent())
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency low safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _turnState = MutableStateFlow<AiTurnState>(AiTurnState.Idle)
    val turnState: StateFlow<AiTurnState> = _turnState.asStateFlow()

    private var catalogSnapshot: String = ""
    private var activeJob: Job? = null

    fun updateCatalogContext(
        videos: List<VideoEntity>,
        shorts: List<VideoEntity>,
        liveStreams: List<LiveStreamEntity>,
        cloudStreams: List<StreamDoc>
    ) {
        val sb = StringBuilder()
        if (cloudStreams.isNotEmpty()) {
            sb.appendLine("Cloud Live Streams right now:")
            cloudStreams.take(5).forEach {
                sb.appendLine("- [CLOUD LIVE] \"${it.title}\" by ${it.hostName} (${it.category}, ${it.viewerCount} watching)")
            }
        }
        if (liveStreams.isNotEmpty()) {
            sb.appendLine("Featured Live Channels right now:")
            liveStreams.take(6).forEach {
                sb.appendLine("- [LIVE] \"${it.title}\" by ${it.hostName} (${it.category}, ${it.viewerCount} watching)")
            }
        }
        if (videos.isNotEmpty()) {
            sb.appendLine("Videos on GOAL:")
            videos.take(8).forEach {
                val pro = if (it.isPremium) " [PRO]" else ""
                sb.appendLine("- [VIDEO$pro] \"${it.title}\" by ${it.creatorName} (${it.category}, ${it.durationText})")
            }
        }
        if (shorts.isNotEmpty()) {
            sb.appendLine("Shorts on GOAL:")
            shorts.take(8).forEach {
                sb.appendLine("- [SHORT] \"${it.title}\" by ${it.creatorName} (${it.category}, ${it.durationText})")
            }
        }
        catalogSnapshot = sb.toString().trim()
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun buildHistory(previousMessages: List<AiChatMessage>): List<Content> {
        val history = mutableListOf<Content>()
        if (catalogSnapshot.isNotBlank()) {
            history.add(
                content("user") {
                    text("Here is the current GOAL platform catalog for context:\n$catalogSnapshot")
                }
            )
            history.add(
                content("model") {
                    text("Got it! I'll use this GOAL catalog when recommending videos, Shorts, or live streams.")
                }
            )
        }
        previousMessages.takeLast(12).forEach { msg ->
            val role = if (msg.role == ChatRole.USER) "user" else "model"
            history.add(content(role) { text(msg.text) })
        }
        return history
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return
        if (_turnState.value is AiTurnState.Loading || _turnState.value is AiTurnState.Streaming) {
            return
        }

        val previousHistory = _messages.value
        _messages.value = previousHistory + AiChatMessage(role = ChatRole.USER, text = prompt)
        executeTurn(prompt = prompt, priorHistory = previousHistory)
    }

    fun retryLastMessage() {
        val failed = (_turnState.value as? AiTurnState.Error)?.failedPrompt ?: return
        val currentList = _messages.value
        // Keep the user bubble from the failed turn without duplicating it
        val priorHistory = if (currentList.lastOrNull()?.role == ChatRole.USER &&
            currentList.lastOrNull()?.text == failed
        ) {
            currentList.dropLast(1)
        } else {
            currentList
        }
        executeTurn(prompt = failed, priorHistory = priorHistory)
    }

    private fun executeTurn(prompt: String, priorHistory: List<AiChatMessage>) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _turnState.value = AiTurnState.Loading
            try {
                val replyText = runWithFallback { model ->
                    _turnState.value = AiTurnState.Loading
                    val chat = model.startChat(history = buildHistory(priorHistory))
                    val buffer = StringBuilder()
                    chat.sendMessageStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _turnState.value = AiTurnState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
                if (replyText.isNotBlank()) {
                    _messages.value = _messages.value + AiChatMessage(
                        role = ChatRole.MODEL,
                        text = replyText.trim()
                    )
                    _turnState.value = AiTurnState.Idle
                } else {
                    _turnState.value = AiTurnState.Error(
                        message = "Gemini returned an empty response. Please try again.",
                        failedPrompt = prompt
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "GOAL AI timed out after fallback attempt", e)
                _turnState.value = AiTurnState.Error(
                    message = "Request timed out. Check your connection and try again.",
                    failedPrompt = prompt
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "GOAL AI generation failed", e)
                _turnState.value = AiTurnState.Error(
                    message = e.localizedMessage ?: "Unable to reach GOAL AI right now.",
                    failedPrompt = prompt
                )
            }
        }
    }

    fun clearChat() {
        activeJob?.cancel()
        _messages.value = emptyList()
        _turnState.value = AiTurnState.Idle
    }
}

package com.example.ui

import android.app.Application
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.GoalDatabase
import com.example.data.model.*
import com.example.data.repository.GoalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed class Screen {
    object Home : Screen()
    data class Shorts(val initialShortId: String? = null) : Screen()
    object Create : Screen()
    object Live : Screen()
    object Profile : Screen()
    object Videos : Screen()
    data class VideoDetail(val videoId: String) : Screen()
    data class LiveRoom(val streamId: String) : Screen()
    object Messages : Screen()
    data class ChatDetail(val conversationId: String) : Screen()
    object Notifications : Screen()
    object Search : Screen()
    object CreatorStudio : Screen()
    object Premium : Screen()
    object Wallet : Screen()
    object Conduct : Screen()
    data class Reports(
        val targetType: String = "stream",
        val targetId: String = "",
        val targetTitle: String = "",
    ) : Screen()
    data class CloudLiveRoom(val streamId: String) : Screen()
    object AiAssistant : Screen()
}

data class UploadProgressState(
    val isUploading: Boolean = false,
    val currentStep: String = "",
    val progressPercent: Float = 0f,
    val isCompleted: Boolean = false,
    val uploadedVideoId: String? = null
)

class GoalViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: GoalRepository

    init {
        val database = GoalDatabase.getDatabase(application, viewModelScope)
        repository = GoalRepository(database)
    }

    // Navigation State
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Home)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // Backstack history for back handler
    private val backStack = mutableListOf<Screen>()

    fun navigateTo(screen: Screen) {
        if (_currentScreen.value != screen) {
            backStack.add(_currentScreen.value)
            _currentScreen.value = screen
        }
    }

    fun navigateBack(): Boolean {
        if (backStack.isNotEmpty()) {
            _currentScreen.value = backStack.removeAt(backStack.size - 1)
            return true
        }
        if (_currentScreen.value !is Screen.Home) {
            _currentScreen.value = Screen.Home
            return true
        }
        return false
    }

    // Data streams
    val allVideos = repository.allVideos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val longVideos = repository.longVideos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val shorts = repository.shorts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val likedVideos = repository.likedVideos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val savedVideos = repository.savedVideos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentUser = repository.currentUser.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val liveStreams = repository.liveStreams.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val conversations = repository.conversations.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val notifications = repository.notifications.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val creatorStats = repository.creatorStats.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val transactions = repository.transactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Category filter in Home
    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    fun selectCategory(cat: String) {
        _selectedCategory.value = cat
    }

    // Search query
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    val searchResults = _searchQuery
        .debounce(250)
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.allVideos
            } else {
                repository.searchVideos(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Actions
    fun toggleLike(videoId: String) {
        viewModelScope.launch {
            repository.toggleLike(videoId)
        }
    }

    fun toggleSave(videoId: String) {
        viewModelScope.launch {
            repository.toggleSave(videoId)
        }
    }

    fun toggleFollow(userId: String) {
        viewModelScope.launch {
            repository.toggleFollow(userId)
        }
    }

    fun toggleProMembership() {
        viewModelScope.launch {
            repository.toggleProMembership()
        }
    }

    fun postComment(videoId: String, text: String) {
        if (text.isBlank()) return
        val user = currentUser.value
        val name = user?.displayName ?: "Alex Striker"
        val avatar = user?.avatarUrl ?: ""
        viewModelScope.launch {
            repository.addComment(videoId, text.trim(), name, avatar)
        }
    }

    fun toggleCommentLike(commentId: Long, currentlyLiked: Boolean) {
        viewModelScope.launch {
            repository.toggleCommentLike(commentId, currentlyLiked)
        }
    }

    fun getCommentsForVideo(videoId: String): Flow<List<CommentEntity>> {
        return repository.getComments(videoId)
    }

    fun getVideoFlow(videoId: String): Flow<VideoEntity?> {
        return repository.getVideoFlow(videoId)
    }

    // Chat / DM
    fun getMessagesForConversation(convId: String): Flow<List<MessageEntity>> {
        return repository.getMessages(convId)
    }

    fun sendMessage(conversationId: String, text: String) {
        if (text.isBlank()) return
        val user = currentUser.value
        val name = user?.displayName ?: "Alex Striker"
        viewModelScope.launch {
            repository.sendMessage(conversationId, text.trim(), name)
            // Simulated interactive reply from creator after 1.5 seconds
            delay(1500)
            val replyText = when {
                text.contains("video", ignoreCase = true) || text.contains("short", ignoreCase = true) ->
                    "Awesome! I'm planning my next upload on GOAL right now ⚽🔥"
                text.contains("collab", ignoreCase = true) || text.contains("stream", ignoreCase = true) ->
                    "Let's definitely set up a live duet session! Send me your availability."
                else -> "Got your message on GOAL! Thanks for reaching out champ 🏆"
            }
            repository.sendMessage(conversationId, replyText, "Creator")
        }
    }

    // Live Streaming & Chat
    fun getLiveStreamFlow(streamId: String): Flow<LiveStreamEntity?> {
        return repository.getLiveStream(streamId)
    }

    fun getLiveChatFlow(streamId: String): Flow<List<LiveChatEntity>> {
        return repository.getLiveChat(streamId)
    }

    fun sendLiveMessage(streamId: String, text: String) {
        if (text.isBlank()) return
        val user = currentUser.value
        val name = user?.displayName ?: "Alex Striker"
        val avatar = user?.avatarUrl ?: ""
        viewModelScope.launch {
            repository.sendLiveChatMessage(streamId, name, avatar, text)
        }
    }

    fun sendGift(streamId: String, giftName: String, coins: Int) {
        val user = currentUser.value
        val name = user?.displayName ?: "Alex Striker"
        val avatar = user?.avatarUrl ?: ""
        viewModelScope.launch {
            repository.sendLiveChatMessage(
                streamId = streamId,
                userName = name,
                userAvatar = avatar,
                message = "Sent a $giftName ($coins Coins)!",
                isGift = true,
                giftName = giftName,
                coinsAmount = coins
            )
        }
    }

    // Wallet actions
    fun buyCoins(coins: Int, priceUsd: Double) {
        viewModelScope.launch {
            repository.buyCoins(coins, priceUsd)
        }
    }

    fun requestPayout(amountUsd: Double) {
        viewModelScope.launch {
            repository.requestPayout(amountUsd)
        }
    }

    // Notifications
    fun markNotificationRead(id: Long) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
        }
    }

    // Video Upload Pipeline Simulation
    private val _uploadProgress = MutableStateFlow(UploadProgressState())
    val uploadProgress: StateFlow<UploadProgressState> = _uploadProgress.asStateFlow()

    fun uploadVideo(
        title: String,
        description: String,
        type: VideoType,
        category: String,
        tags: String,
        resolution: String,
        localVideoUri: Uri? = null,
        pickedDurationText: String = ""
    ) {
        viewModelScope.launch {
            var resolvedVideoUrl = ""
            var resolvedDuration = pickedDurationText

            _uploadProgress.value = UploadProgressState(
                isUploading = true,
                currentStep = if (localVideoUri != null) {
                    "Copying picked video to GOAL storage..."
                } else {
                    "Uploading source file to GOAL Object Storage..."
                },
                progressPercent = 0.2f
            )

            if (localVideoUri != null) {
                val copyResult = copyVideoToAppStorage(localVideoUri)
                resolvedVideoUrl = copyResult.first
                if (resolvedDuration.isBlank()) {
                    resolvedDuration = copyResult.second
                }
            }
            delay(500)

            _uploadProgress.value = UploadProgressState(
                isUploading = true,
                currentStep = "Preparing adaptive playback streams ($resolution)...",
                progressPercent = 0.55f
            )
            delay(500)

            _uploadProgress.value = UploadProgressState(
                isUploading = true,
                currentStep = "Generating video poster frame & metadata...",
                progressPercent = 0.85f
            )
            delay(400)

            val user = currentUser.value
            val creatorName = user?.displayName ?: "Alex Striker"
            val creatorAvatar = user?.avatarUrl ?: ""

            val created = repository.uploadVideo(
                title = title,
                description = description,
                type = type,
                category = category,
                tags = tags,
                resolution = resolution,
                creatorName = creatorName,
                creatorAvatar = creatorAvatar,
                videoUrl = resolvedVideoUrl,
                durationText = resolvedDuration
            )

            _uploadProgress.value = UploadProgressState(
                isUploading = false,
                currentStep = "Published! Ready to watch on GOAL.",
                progressPercent = 1.0f,
                isCompleted = true,
                uploadedVideoId = created.id
            )
        }
    }

    private suspend fun copyVideoToAppStorage(uri: Uri): Pair<String, String> =
        withContext(Dispatchers.IO) {
            val context = getApplication<Application>()
            val outDir = File(context.filesDir, "goal_videos").apply { mkdirs() }
            val outFile = File(outDir, "clip_${UUID.randomUUID().toString().take(8)}.mp4")
            var durationFormatted = ""
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(outFile.absolutePath)
                    val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    if (durationMs > 0L) {
                        val totalSec = durationMs / 1000L
                        val mins = totalSec / 60L
                        val secs = totalSec % 60L
                        durationFormatted = String.format("%d:%02d", mins, secs)
                    }
                } finally {
                    retriever.release()
                }
                Pair(Uri.fromFile(outFile).toString(), durationFormatted)
            } catch (_: Exception) {
                Pair(uri.toString(), durationFormatted)
            }
        }

    fun resetUploadState() {
        _uploadProgress.value = UploadProgressState()
    }
}

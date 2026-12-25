package com.example.ui.cloud

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.ChatMessageDoc
import com.example.data.cloud.ChatRepository
import com.example.data.cloud.EnforcementRecordDoc
import com.example.data.cloud.ReportCategory
import com.example.data.cloud.ReportRepository
import com.example.data.cloud.ReportTargetType
import com.example.data.cloud.StreamDoc
import com.example.data.cloud.StreamRepository
import com.example.data.cloud.UiState
import com.example.data.cloud.ViolationReportDoc
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private fun <T> Flow<T>.toUiStateFlow(
    viewModel: ViewModel,
    tag: String,
    fallbackError: String,
    stopTimeoutMs: Long = 5000L,
): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(tag, fallbackError, rootError)
            emit(UiState.Error(rootError.message ?: fallbackError))
        }
        .stateIn(
            scope = viewModel.viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMs),
            initialValue = UiState.Loading,
        )

class FeedViewModel(
    private val streamRepository: StreamRepository,
    private val currentUserId: String,
) : ViewModel() {

    val streamsState: StateFlow<UiState<List<StreamDoc>>> =
        streamRepository.observeLiveStreams()
            .toUiStateFlow(this, "FeedVM", "Failed to load live streams")

    val likedTargetIdsState: StateFlow<UiState<Set<String>>> =
        streamRepository.observeMyLikes(currentUserId)
            .toUiStateFlow(this, "FeedVM", "Failed to load likes")

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isPublishingStream = MutableStateFlow(false)
    val isPublishingStream: StateFlow<Boolean> = _isPublishingStream.asStateFlow()

    fun syncUser(user: FirebaseUser) {
        viewModelScope.launch {
            streamRepository.syncUserProfile(user)
        }
    }

    fun toggleStreamLike(streamId: String, currentlyLiked: Boolean) {
        viewModelScope.launch {
            streamRepository.toggleStreamLike(streamId, currentlyLiked)
                .onFailure { _actionMessage.value = it.message ?: "Unable to update like right now." }
        }
    }

    fun toggleSimpleLike(targetId: String, targetType: String, currentlyLiked: Boolean) {
        viewModelScope.launch {
            streamRepository.toggleSimpleTargetLike(targetId, targetType, currentlyLiked)
                .onFailure { _actionMessage.value = it.message ?: "Unable to update like right now." }
        }
    }

    fun createStream(
        title: String,
        category: String,
        streamUrl: String,
        thumbnailUrl: String?,
        hostName: String,
        hostAvatar: String?,
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            _isPublishingStream.value = true
            streamRepository.createLiveStream(
                title = title,
                category = category,
                streamUrl = streamUrl,
                thumbnailUrl = thumbnailUrl,
                hostName = hostName,
                hostAvatar = hostAvatar,
            ).onSuccess { newId ->
                _isPublishingStream.value = false
                _actionMessage.value = "Live stream published to GOAL Cloud!"
                onCreated(newId)
            }.onFailure { err ->
                _isPublishingStream.value = false
                _actionMessage.value = err.message ?: "Could not publish live stream."
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }
}

class WatchViewModel(
    private val chatRepository: ChatRepository,
    private val streamRepository: StreamRepository,
) : ViewModel() {

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    fun observeMessages(streamId: String): Flow<UiState<List<ChatMessageDoc>>> =
        chatRepository.observeStreamMessages(streamId)
            .map<List<ChatMessageDoc>, UiState<List<ChatMessageDoc>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("WatchVM", "Failed to observe live chat", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load live chat"))
            }

    fun sendCloudMessage(
        streamId: String,
        senderName: String,
        senderAvatar: String?,
        text: String,
        giftBadge: String? = null,
    ) {
        viewModelScope.launch {
            _chatError.value = null
            chatRepository.sendMessage(
                streamId = streamId,
                senderName = senderName,
                senderAvatar = senderAvatar,
                text = text,
                giftBadge = giftBadge,
            ).onFailure { err ->
                _chatError.value = err.message ?: "Could not send message."
            }
        }
    }

    fun toggleStreamLike(streamId: String, currentlyLiked: Boolean) {
        viewModelScope.launch {
            streamRepository.toggleStreamLike(streamId, currentlyLiked)
                .onFailure { err ->
                    _chatError.value = err.message ?: "Could not update like."
                }
        }
    }

    fun clearError() {
        _chatError.value = null
    }
}

sealed interface ReportSubmitState {
    data object Idle : ReportSubmitState
    data object Submitting : ReportSubmitState
    data class Success(val reportId: String) : ReportSubmitState
    data class Error(val message: String) : ReportSubmitState
}

class ReportsViewModel(
    private val reportRepository: ReportRepository,
    currentUserId: String,
) : ViewModel() {

    val reportsState: StateFlow<UiState<List<ViolationReportDoc>>> =
        reportRepository.observeMyReports(currentUserId)
            .toUiStateFlow(this, "ReportsVM", "Failed to load your reports")

    val enforcementState: StateFlow<UiState<List<EnforcementRecordDoc>>> =
        reportRepository.observeMyEnforcementRecords(currentUserId)
            .toUiStateFlow(this, "ReportsVM", "Failed to load account standing")

    val activeRung: StateFlow<Int> = enforcementState
        .map { state ->
            when (state) {
                is UiState.Success -> state.data
                    .filter { it.active }
                    .maxOfOrNull { it.rung.toInt() } ?: 0
                else -> 0
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = 0,
        )

    private val _submitState = MutableStateFlow<ReportSubmitState>(ReportSubmitState.Idle)
    val submitState: StateFlow<ReportSubmitState> = _submitState.asStateFlow()

    fun submitReport(
        targetType: ReportTargetType,
        targetId: String,
        targetTitle: String,
        category: ReportCategory,
        description: String,
        suggestedRung: Int,
    ) {
        if (targetTitle.trim().isEmpty()) {
            _submitState.value = ReportSubmitState.Error("Please enter a target title or handle.")
            return
        }
        if (description.trim().length < 10) {
            _submitState.value = ReportSubmitState.Error("Please describe the issue in at least 10 characters.")
            return
        }
        viewModelScope.launch {
            _submitState.value = ReportSubmitState.Submitting
            reportRepository.submitReport(
                targetType = targetType,
                targetId = targetId.ifBlank { "general_report" },
                targetTitle = targetTitle,
                category = category,
                description = description,
                suggestedRung = suggestedRung,
            ).onSuccess { reportId ->
                _submitState.value = ReportSubmitState.Success(reportId)
            }.onFailure { err ->
                _submitState.value = ReportSubmitState.Error(err.message ?: "Could not submit report.")
            }
        }
    }

    fun resetSubmitState() {
        _submitState.value = ReportSubmitState.Idle
    }
}

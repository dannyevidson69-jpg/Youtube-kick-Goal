package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.cloud.ChatRepository
import com.example.data.cloud.ReportRepository
import com.example.data.cloud.ReportTargetType
import com.example.data.cloud.StreamRepository
import com.example.data.cloud.UiState
import com.example.data.cloud.authStateFlow
import com.example.data.local.SampleMedia
import com.example.data.model.LiveChatEntity
import com.example.data.model.LiveStreamEntity
import com.example.ui.ai.AiAssistantViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutWithCredentialClear
import com.example.ui.cloud.FeedViewModel
import com.example.ui.cloud.ReportsViewModel
import com.example.ui.cloud.WatchViewModel
import com.example.ui.components.GoalBottomBar
import com.example.ui.components.GoalNavigationRail
import com.example.ui.components.GoalTopBar
import com.example.ui.screens.ai.AiAssistantScreen
import com.example.ui.screens.conduct.ConductScreen
import com.example.ui.screens.create.CreateVideoScreen
import com.example.ui.screens.creator_studio.CreatorStudioScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.live.LiveRoomScreen
import com.example.ui.screens.live.LiveScreen
import com.example.ui.screens.messages.ChatDetailScreen
import com.example.ui.screens.messages.MessagesScreen
import com.example.ui.screens.notifications.NotificationsScreen
import com.example.ui.screens.premium.PremiumScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.reports.ReportsScreen
import com.example.ui.screens.search.SearchScreen
import com.example.ui.screens.shorts.ShortsScreen
import com.example.ui.screens.videos.VideoDetailScreen
import com.example.ui.screens.wallet.WalletScreen
import com.example.ui.theme.GoalObsidian
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun GoalAppRoot(
    auth: FirebaseAuth = Firebase.auth,
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser */ })
    } else {
        key(user.uid) {
            AuthenticatedGoalApp(user = user)
        }
    }
}

@Composable
private fun AuthenticatedGoalApp(
    user: FirebaseUser,
    viewModel: GoalViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val uid = user.uid

    val feedViewModel: FeedViewModel = viewModel(
        key = "feed_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                FeedViewModel(StreamRepository(db), uid)
            }
        }
    )

    val watchViewModel: WatchViewModel = viewModel(
        key = "watch_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                WatchViewModel(ChatRepository(db), StreamRepository(db))
            }
        }
    )

    val reportsViewModel: ReportsViewModel = viewModel(
        key = "reports_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                ReportsViewModel(ReportRepository(db), uid)
            }
        }
    )

    val aiViewModel: AiAssistantViewModel = viewModel(key = "ai_$uid")

    LaunchedEffect(uid) {
        feedViewModel.syncUser(user)
    }

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val allVideos by viewModel.allVideos.collectAsStateWithLifecycle()
    val longVideos by viewModel.longVideos.collectAsStateWithLifecycle()
    val shorts by viewModel.shorts.collectAsStateWithLifecycle()
    val likedVideos by viewModel.likedVideos.collectAsStateWithLifecycle()
    val savedVideos by viewModel.savedVideos.collectAsStateWithLifecycle()
    val localUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val liveStreams by viewModel.liveStreams.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val creatorStats by viewModel.creatorStats.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()

    val cloudStreamsState by feedViewModel.streamsState.collectAsStateWithLifecycle()
    val likedCloudIdsState by feedViewModel.likedTargetIdsState.collectAsStateWithLifecycle()
    val isPublishingStream by feedViewModel.isPublishingStream.collectAsStateWithLifecycle()
    val watchChatError by watchViewModel.chatError.collectAsStateWithLifecycle()

    val reportsState by reportsViewModel.reportsState.collectAsStateWithLifecycle()
    val enforcementState by reportsViewModel.enforcementState.collectAsStateWithLifecycle()
    val activeRung by reportsViewModel.activeRung.collectAsStateWithLifecycle()
    val reportSubmitState by reportsViewModel.submitState.collectAsStateWithLifecycle()

    val likedCloudIds = (likedCloudIdsState as? UiState.Success)?.data ?: emptySet()
    val cloudStreamsList = (cloudStreamsState as? UiState.Success)?.data.orEmpty()
    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiTurnState by aiViewModel.turnState.collectAsStateWithLifecycle()

    LaunchedEffect(longVideos, shorts, liveStreams, cloudStreamsList) {
        aiViewModel.updateCatalogContext(
            videos = longVideos,
            shorts = shorts,
            liveStreams = liveStreams,
            cloudStreams = cloudStreamsList
        )
    }

    val unreadNotifs = notifications.count { !it.isRead }
    val unreadMessages = conversations.sumOf { it.unreadCount }
    val isProUser = localUser?.isProMember == true
    val hostDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: localUser?.displayName ?: "GOAL Creator"
    val hostAvatarUrl = user.photoUrl?.toString()?.takeIf { it.isNotBlank() } ?: localUser?.avatarUrl ?: ""

    BackHandler(enabled = true) {
        viewModel.navigateBack()
    }

    val isFullscreenShorts = currentScreen is Screen.Shorts
    val isLiveRoom = currentScreen is Screen.LiveRoom || currentScreen is Screen.CloudLiveRoom

    val showTopBar = !isFullscreenShorts && !isLiveRoom
    val showBottomBar = currentScreen is Screen.Home ||
        currentScreen is Screen.Shorts ||
        currentScreen is Screen.Create ||
        currentScreen is Screen.Live ||
        currentScreen is Screen.Profile

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(GoalObsidian)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && !isLiveRoom) {
                GoalNavigationRail(
                    currentScreen = currentScreen,
                    onNavigate = { viewModel.navigateTo(it) },
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = GoalObsidian,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    if (showTopBar) {
                        GoalTopBar(
                            currentScreen = currentScreen,
                            onNavigate = { viewModel.navigateTo(it) },
                            onBack = { viewModel.navigateBack() },
                            unreadNotifCount = unreadNotifs,
                            unreadMsgCount = unreadMessages,
                            isProUser = isProUser
                        )
                    }
                },
                bottomBar = {
                    if (!useNavigationRail && showBottomBar) {
                        GoalBottomBar(
                            currentScreen = currentScreen,
                            onNavigate = { viewModel.navigateTo(it) }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(GoalObsidian)
                        .padding(innerPadding)
                ) {
                    Crossfade(targetState = currentScreen, label = "screen_crossfade") { screen ->
                        when (screen) {
                            is Screen.Home -> {
                                HomeScreen(
                                    videos = longVideos,
                                    shorts = shorts,
                                    liveStreams = liveStreams,
                                    selectedCategory = selectedCategory,
                                    onCategorySelect = { viewModel.selectCategory(it) },
                                    onVideoClick = { viewModel.navigateTo(Screen.VideoDetail(it)) },
                                    onShortClick = { shortId -> viewModel.navigateTo(Screen.Shorts(shortId)) },
                                    onLiveClick = { viewModel.navigateTo(Screen.LiveRoom(it)) },
                                    onLikeClick = { viewModel.toggleLike(it) },
                                    onSaveClick = { viewModel.toggleSave(it) },
                                    onCreatorClick = { viewModel.navigateTo(Screen.Profile) },
                                    onNavigate = { viewModel.navigateTo(it) },
                                    cloudStreams = (cloudStreamsState as? UiState.Success)?.data.orEmpty(),
                                    onCloudLiveClick = { viewModel.navigateTo(Screen.CloudLiveRoom(it)) },
                                    onReportVideo = { id, title ->
                                        viewModel.navigateTo(Screen.Reports(ReportTargetType.VIDEO.key, id, title))
                                    }
                                )
                            }

                            is Screen.Shorts -> {
                                ShortsScreen(
                                    shorts = shorts,
                                    initialShortId = screen.initialShortId,
                                    onLikeClick = { viewModel.toggleLike(it) },
                                    onSaveClick = { viewModel.toggleSave(it) },
                                    onFollowClick = { viewModel.toggleFollow(it) },
                                    onGetComments = { viewModel.getCommentsForVideo(it) },
                                    onPostComment = { id, text -> viewModel.postComment(id, text) },
                                    onCommentLike = { id, liked -> viewModel.toggleCommentLike(id, liked) },
                                    onReportClick = { id, title ->
                                        viewModel.navigateTo(Screen.Reports(ReportTargetType.SHORT.key, id, title))
                                    }
                                )
                            }

                            is Screen.Create -> {
                                CreateVideoScreen(
                                    uploadState = uploadProgress,
                                    onUploadVideo = { title, desc, type, cat, tags, res, localUri, durationText ->
                                        viewModel.uploadVideo(title, desc, type, cat, tags, res, localUri, durationText)
                                    },
                                    onResetUpload = { viewModel.resetUploadState() },
                                    onViewVideo = { id -> viewModel.navigateTo(Screen.VideoDetail(id)) }
                                )
                            }

                            is Screen.Live -> {
                                LiveScreen(
                                    liveStreams = liveStreams,
                                    onStreamClick = { viewModel.navigateTo(Screen.LiveRoom(it)) },
                                    cloudStreamsState = cloudStreamsState,
                                    likedCloudIds = likedCloudIds,
                                    isPublishingStream = isPublishingStream,
                                    onCloudStreamClick = { viewModel.navigateTo(Screen.CloudLiveRoom(it)) },
                                    onCloudLikeClick = { streamId, currentlyLiked ->
                                        feedViewModel.toggleStreamLike(streamId, currentlyLiked)
                                    },
                                    onPublishCloudStream = { title, category, streamUrl ->
                                        feedViewModel.createStream(
                                            title = title,
                                            category = category,
                                            streamUrl = streamUrl,
                                            thumbnailUrl = SampleMedia.THUMB_BLAZES,
                                            hostName = hostDisplayName,
                                            hostAvatar = hostAvatarUrl,
                                            onCreated = { newId ->
                                                viewModel.navigateTo(Screen.CloudLiveRoom(newId))
                                            }
                                        )
                                    },
                                    onReportStream = { id, title ->
                                        viewModel.navigateTo(Screen.Reports(ReportTargetType.STREAM.key, id, title))
                                    }
                                )
                            }

                            is Screen.LiveRoom -> {
                                val streamFlow = viewModel.getLiveStreamFlow(screen.streamId)
                                val stream by streamFlow.collectAsStateWithLifecycle(initialValue = null)
                                val chatFlow = viewModel.getLiveChatFlow(screen.streamId)
                                val chatMessages by chatFlow.collectAsStateWithLifecycle(initialValue = emptyList())

                                LiveRoomScreen(
                                    stream = stream,
                                    chatMessages = chatMessages,
                                    onSendMessage = { text -> viewModel.sendLiveMessage(screen.streamId, text) },
                                    onSendGift = { name, coins -> viewModel.sendGift(screen.streamId, name, coins) },
                                    onBack = { viewModel.navigateBack() },
                                    onReportStream = { id, title ->
                                        viewModel.navigateTo(Screen.Reports(ReportTargetType.STREAM.key, id, title))
                                    }
                                )
                            }

                            is Screen.CloudLiveRoom -> {
                                val cloudStreams = (cloudStreamsState as? UiState.Success)?.data.orEmpty()
                                val cloudStream = cloudStreams.find { it.id == screen.streamId }
                                val messagesFlow = remember(screen.streamId) {
                                    watchViewModel.observeMessages(screen.streamId)
                                }
                                val messagesState by messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
                                val mappedStream = cloudStream?.let {
                                    LiveStreamEntity(
                                        id = it.id,
                                        hostName = it.hostName,
                                        hostHandle = "@${it.hostName.lowercase().replace(Regex("[^a-z0-9_]+"), "_").trim('_').ifBlank { "goal_host" }}",
                                        hostAvatar = it.hostAvatar,
                                        title = it.title,
                                        category = it.category,
                                        viewerCount = it.viewerCount.toInt(),
                                        streamUrl = it.streamUrl,
                                        thumbnailUrl = it.thumbnailUrl,
                                    )
                                }
                                val mappedChat = when (val state = messagesState) {
                                    is UiState.Success -> state.data.mapIndexed { idx, msg ->
                                        LiveChatEntity(
                                            id = idx.toLong() + 1L,
                                            streamId = msg.streamId,
                                            userName = msg.senderName,
                                            userAvatar = msg.senderAvatar,
                                            message = msg.text,
                                            isGift = msg.giftBadge.isNotBlank(),
                                            giftName = msg.giftBadge,
                                            timestamp = msg.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                                        )
                                    }
                                    else -> emptyList()
                                }
                                val isLiked = screen.streamId in likedCloudIds
                                val errorNotice = (messagesState as? UiState.Error)?.message ?: watchChatError

                                LiveRoomScreen(
                                    stream = mappedStream,
                                    chatMessages = mappedChat,
                                    onSendMessage = { text ->
                                        watchViewModel.sendCloudMessage(
                                            streamId = screen.streamId,
                                            senderName = hostDisplayName,
                                            senderAvatar = hostAvatarUrl,
                                            text = text,
                                        )
                                    },
                                    onSendGift = { name, coins ->
                                        watchViewModel.sendCloudMessage(
                                            streamId = screen.streamId,
                                            senderName = hostDisplayName,
                                            senderAvatar = hostAvatarUrl,
                                            text = "Sent a $name ($coins Coins)!",
                                            giftBadge = name,
                                        )
                                    },
                                    onBack = { viewModel.navigateBack() },
                                    onReportStream = { id, title ->
                                        viewModel.navigateTo(Screen.Reports(ReportTargetType.STREAM.key, id, title))
                                    },
                                    isLiked = isLiked,
                                    onToggleLike = {
                                        watchViewModel.toggleStreamLike(screen.streamId, isLiked)
                                    },
                                    chatErrorNotice = errorNotice,
                                )
                            }

                            is Screen.Conduct -> {
                                ConductScreen(
                                    enforcementState = enforcementState,
                                    activeRung = activeRung,
                                    onOpenReportForm = { viewModel.navigateTo(Screen.Reports()) }
                                )
                            }

                            is Screen.AiAssistant -> {
                                AiAssistantScreen(
                                    messages = aiMessages,
                                    turnState = aiTurnState,
                                    onSendMessage = { aiViewModel.sendMessage(it) },
                                    onRetry = { aiViewModel.retryLastMessage() },
                                    onClearChat = { aiViewModel.clearChat() }
                                )
                            }

                            is Screen.Reports -> {
                                ReportsScreen(
                                    initialTargetType = ReportTargetType.fromKey(screen.targetType),
                                    initialTargetId = screen.targetId,
                                    initialTargetTitle = screen.targetTitle,
                                    reportsState = reportsState,
                                    submitState = reportSubmitState,
                                    onSubmitReport = { type, id, title, cat, desc, rung ->
                                        reportsViewModel.submitReport(type, id, title, cat, desc, rung)
                                    },
                                    onResetSubmitState = { reportsViewModel.resetSubmitState() },
                                    onOpenConduct = { viewModel.navigateTo(Screen.Conduct) }
                                )
                            }

                            is Screen.Profile -> {
                                ProfileScreen(
                                    user = localUser,
                                    myVideos = allVideos.filter { it.creatorId == "user_me" },
                                    likedVideos = likedVideos,
                                    savedVideos = savedVideos,
                                    onVideoClick = { viewModel.navigateTo(Screen.VideoDetail(it)) },
                                    onLikeClick = { viewModel.toggleLike(it) },
                                    onSaveClick = { viewModel.toggleSave(it) },
                                    onNavigate = { viewModel.navigateTo(it) },
                                    googleDisplayName = user.displayName,
                                    googleEmail = user.email,
                                    googlePhotoUrl = user.photoUrl?.toString(),
                                    activeRung = activeRung,
                                    onSignOut = {
                                        signOutWithCredentialClear(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                        )
                                    }
                                )
                            }

                            is Screen.VideoDetail -> {
                                val videoFlow = viewModel.getVideoFlow(screen.videoId)
                                val video by videoFlow.collectAsStateWithLifecycle(initialValue = null)
                                val commentsFlow = viewModel.getCommentsForVideo(screen.videoId)
                                val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

                                VideoDetailScreen(
                                    video = video,
                                    relatedVideos = longVideos,
                                    comments = comments,
                                    onLikeClick = { viewModel.toggleLike(screen.videoId) },
                                    onSaveClick = { viewModel.toggleSave(screen.videoId) },
                                    onFollowClick = { video?.creatorId?.let { viewModel.toggleFollow(it) } },
                                    onPostComment = { text -> viewModel.postComment(screen.videoId, text) },
                                    onCommentLike = { id, liked -> viewModel.toggleCommentLike(id, liked) },
                                    onRelatedVideoClick = { viewModel.navigateTo(Screen.VideoDetail(it)) },
                                    onBack = { viewModel.navigateBack() },
                                    onReportClick = { id, title ->
                                        viewModel.navigateTo(Screen.Reports(ReportTargetType.VIDEO.key, id, title))
                                    }
                                )
                            }

                            is Screen.Videos -> {
                                HomeScreen(
                                    videos = longVideos,
                                    shorts = shorts,
                                    liveStreams = liveStreams,
                                    selectedCategory = selectedCategory,
                                    onCategorySelect = { viewModel.selectCategory(it) },
                                    onVideoClick = { viewModel.navigateTo(Screen.VideoDetail(it)) },
                                    onShortClick = { shortId -> viewModel.navigateTo(Screen.Shorts(shortId)) },
                                    onLiveClick = { viewModel.navigateTo(Screen.LiveRoom(it)) },
                                    onLikeClick = { viewModel.toggleLike(it) },
                                    onSaveClick = { viewModel.toggleSave(it) },
                                    onCreatorClick = { viewModel.navigateTo(Screen.Profile) },
                                    onNavigate = { viewModel.navigateTo(it) },
                                    cloudStreams = (cloudStreamsState as? UiState.Success)?.data.orEmpty(),
                                    onCloudLiveClick = { viewModel.navigateTo(Screen.CloudLiveRoom(it)) },
                                    onReportVideo = { id, title ->
                                        viewModel.navigateTo(Screen.Reports(ReportTargetType.VIDEO.key, id, title))
                                    }
                                )
                            }

                            is Screen.Messages -> {
                                MessagesScreen(
                                    conversations = conversations,
                                    onConversationClick = { viewModel.navigateTo(Screen.ChatDetail(it)) }
                                )
                            }

                            is Screen.ChatDetail -> {
                                val conversation = conversations.find { it.id == screen.conversationId }
                                val messagesFlow = viewModel.getMessagesForConversation(screen.conversationId)
                                val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

                                ChatDetailScreen(
                                    conversation = conversation,
                                    messages = messages,
                                    onSendMessage = { text -> viewModel.sendMessage(screen.conversationId, text) },
                                    onBack = { viewModel.navigateBack() }
                                )
                            }

                            is Screen.Notifications -> {
                                NotificationsScreen(
                                    notifications = notifications,
                                    onMarkRead = { viewModel.markNotificationRead(it) },
                                    onMarkAllRead = { viewModel.markAllNotificationsRead() },
                                    onNavigate = { viewModel.navigateTo(it) }
                                )
                            }

                            is Screen.Search -> {
                                SearchScreen(
                                    query = searchQuery,
                                    onQueryChange = { viewModel.updateSearchQuery(it) },
                                    searchResults = searchResults,
                                    onVideoClick = { viewModel.navigateTo(Screen.VideoDetail(it)) },
                                    onShortClick = { shortId -> viewModel.navigateTo(Screen.Shorts(shortId)) },
                                    onLikeClick = { viewModel.toggleLike(it) },
                                    onSaveClick = { viewModel.toggleSave(it) }
                                )
                            }

                            is Screen.CreatorStudio -> {
                                CreatorStudioScreen(
                                    stats = creatorStats,
                                    videos = allVideos,
                                    onVideoClick = { viewModel.navigateTo(Screen.VideoDetail(it)) },
                                    onNavigate = { viewModel.navigateTo(it) }
                                )
                            }

                            is Screen.Premium -> {
                                PremiumScreen(
                                    user = localUser,
                                    onTogglePro = { viewModel.toggleProMembership() }
                                )
                            }

                            is Screen.Wallet -> {
                                WalletScreen(
                                    stats = creatorStats,
                                    transactions = transactions,
                                    onBuyCoins = { coins, price -> viewModel.buyCoins(coins, price) },
                                    onRequestPayout = { amount -> viewModel.requestPayout(amount) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

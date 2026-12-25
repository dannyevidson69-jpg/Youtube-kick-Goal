package com.example.data.repository

import com.example.data.local.GoalDatabase
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class GoalRepository(private val database: GoalDatabase) {
    private val videoDao = database.videoDao()
    private val userDao = database.userDao()
    private val commentDao = database.commentDao()
    private val messageDao = database.messageDao()
    private val notificationDao = database.notificationDao()
    private val liveDao = database.liveDao()
    private val walletDao = database.walletDao()

    val allVideos: Flow<List<VideoEntity>> = videoDao.getAllVideosFlow()
    val longVideos: Flow<List<VideoEntity>> = videoDao.getLongVideosFlow()
    val shorts: Flow<List<VideoEntity>> = videoDao.getShortsFlow()
    val likedVideos: Flow<List<VideoEntity>> = videoDao.getLikedVideosFlow()
    val savedVideos: Flow<List<VideoEntity>> = videoDao.getSavedVideosFlow()

    val currentUser: Flow<UserEntity?> = userDao.getUserFlow("user_me")
    val followingUsers: Flow<List<UserEntity>> = userDao.getFollowingUsersFlow()

    val liveStreams: Flow<List<LiveStreamEntity>> = liveDao.getLiveStreamsFlow()
    val conversations: Flow<List<ConversationEntity>> = messageDao.getConversationsFlow()
    val notifications: Flow<List<NotificationEntity>> = notificationDao.getNotificationsFlow()
    val creatorStats: Flow<CreatorStatsEntity?> = walletDao.getCreatorStatsFlow()
    val transactions: Flow<List<WalletTransactionEntity>> = walletDao.getTransactionsFlow()

    fun getVideoFlow(id: String): Flow<VideoEntity?> = videoDao.getVideoFlowById(id)
    suspend fun getVideo(id: String): VideoEntity? = videoDao.getVideoById(id)

    fun getComments(videoId: String): Flow<List<CommentEntity>> =
        commentDao.getCommentsForVideoFlow(videoId)

    fun getMessages(conversationId: String): Flow<List<MessageEntity>> =
        messageDao.getMessagesForConversationFlow(conversationId)

    fun getLiveStream(streamId: String): Flow<LiveStreamEntity?> =
        liveDao.getLiveStreamFlow(streamId)

    fun getLiveChat(streamId: String): Flow<List<LiveChatEntity>> =
        liveDao.getLiveChatFlow(streamId)

    fun searchVideos(query: String): Flow<List<VideoEntity>> =
        videoDao.searchVideosFlow(query)

    suspend fun toggleLike(videoId: String) {
        val video = videoDao.getVideoById(videoId) ?: return
        val newLiked = !video.isLikedByMe
        val delta = if (newLiked) 1L else -1L
        videoDao.updateLike(videoId, delta, newLiked)
    }

    suspend fun toggleSave(videoId: String) {
        val video = videoDao.getVideoById(videoId) ?: return
        val newSaved = !video.isSavedByMe
        val delta = if (newSaved) 1L else -1L
        videoDao.updateSave(videoId, delta, newSaved)
    }

    suspend fun toggleFollow(userId: String) {
        val user = userDao.getUserById(userId) ?: return
        val newFollow = !user.isFollowing
        val delta = if (newFollow) 1 else -1
        userDao.updateFollowing(userId, newFollow, delta)
    }

    suspend fun toggleProMembership() {
        val user = userDao.getUserById("user_me") ?: return
        val nextState = !user.isProMember
        userDao.updateProMembership("user_me", nextState)
        
        if (nextState) {
            walletDao.insertTransaction(
                WalletTransactionEntity(
                    title = "GOAL Pro Membership Activated",
                    type = "SUBSCRIPTION",
                    amountUsd = -4.99,
                    coins = 100,
                    status = "Completed"
                )
            )
            notificationDao.insertNotification(
                NotificationEntity(
                    title = "Welcome to GOAL Pro! 🌟",
                    body = "You unlocked 4K UHD streaming, exclusive creator masterclasses & zero ads.",
                    type = "SUBSCRIBE",
                    avatarUrl = ""
                )
            )
        }
    }

    suspend fun addComment(videoId: String, text: String, userName: String, userAvatar: String) {
        val comment = CommentEntity(
            videoId = videoId,
            userId = "user_me",
            userName = userName,
            userAvatar = userAvatar,
            text = text,
            timestamp = System.currentTimeMillis(),
            likesCount = 0,
            isLikedByMe = false
        )
        commentDao.insertComment(comment)
        videoDao.incrementCommentsCount(videoId)
    }

    suspend fun toggleCommentLike(commentId: Long, currentlyLiked: Boolean) {
        val nextLiked = !currentlyLiked
        val delta = if (nextLiked) 1 else -1
        commentDao.updateCommentLike(commentId, delta, nextLiked)
    }

    suspend fun sendMessage(conversationId: String, text: String, senderName: String) {
        val message = MessageEntity(
            conversationId = conversationId,
            senderId = "user_me",
            senderName = senderName,
            text = text,
            timestamp = System.currentTimeMillis(),
            isMine = true
        )
        messageDao.insertMessage(message)
        messageDao.updateLastMessage(conversationId, text, System.currentTimeMillis())
    }

    suspend fun sendLiveChatMessage(
        streamId: String,
        userName: String,
        userAvatar: String,
        message: String,
        isGift: Boolean = false,
        giftName: String = "",
        coinsAmount: Int = 0
    ) {
        val chat = LiveChatEntity(
            streamId = streamId,
            userName = userName,
            userAvatar = userAvatar,
            message = message,
            isGift = isGift,
            giftName = giftName,
            coinsAmount = coinsAmount,
            timestamp = System.currentTimeMillis()
        )
        liveDao.insertChatMessage(chat)
        if (isGift && coinsAmount > 0) {
            walletDao.insertTransaction(
                WalletTransactionEntity(
                    title = "Gift Sent: $giftName ($coinsAmount Coins)",
                    type = "GIFT_SENT",
                    amountUsd = 0.0,
                    coins = -coinsAmount,
                    status = "Completed"
                )
            )
        }
    }

    suspend fun markNotificationRead(id: Long) {
        notificationDao.markAsRead(id)
    }

    suspend fun markAllNotificationsRead() {
        notificationDao.markAllAsRead()
    }

    suspend fun buyCoins(coins: Int, priceUsd: Double) {
        walletDao.insertTransaction(
            WalletTransactionEntity(
                title = "Purchased $coins GOAL Coins",
                type = "TOPUP",
                amountUsd = -priceUsd,
                coins = coins,
                status = "Completed"
            )
        )
    }

    suspend fun requestPayout(amountUsd: Double) {
        walletDao.insertTransaction(
            WalletTransactionEntity(
                title = "Direct Payout to Bank Account",
                type = "WITHDRAWAL",
                amountUsd = -amountUsd,
                coins = 0,
                status = "Processing"
            )
        )
    }

    suspend fun uploadVideo(
        title: String,
        description: String,
        type: VideoType,
        category: String,
        tags: String,
        resolution: String,
        creatorName: String,
        creatorAvatar: String,
        videoUrl: String = "",
        thumbnailUrl: String = "",
        durationText: String = ""
    ): VideoEntity {
        val defaultVideoUrl = if (type == VideoType.SHORT) {
            com.example.data.local.SampleMedia.SHORT_BLAZES
        } else {
            com.example.data.local.SampleMedia.VIDEO_BIG_BUCK_BUNNY
        }
        val defaultThumbUrl = if (type == VideoType.SHORT) {
            com.example.data.local.SampleMedia.THUMB_BLAZES
        } else {
            com.example.data.local.SampleMedia.THUMB_BIG_BUCK_BUNNY
        }
        val resolvedVideoUrl = videoUrl.ifBlank { defaultVideoUrl }
        val resolvedThumbUrl = thumbnailUrl.ifBlank {
            if (videoUrl.isNotBlank() && (videoUrl.startsWith("file://") || videoUrl.startsWith("content://"))) {
                videoUrl
            } else {
                defaultThumbUrl
            }
        }
        val newVideo = VideoEntity(
            id = "vid_${UUID.randomUUID().toString().take(8)}",
            title = title,
            description = description,
            videoType = type,
            creatorId = "user_me",
            creatorName = creatorName,
            creatorHandle = "@alex_striker",
            creatorAvatar = creatorAvatar,
            durationText = durationText.ifBlank { if (type == VideoType.SHORT) "0:30" else "08:15" },
            viewsCount = 1,
            likesCount = 0,
            commentsCount = 0,
            sharesCount = 0,
            savesCount = 0,
            tags = tags,
            category = category,
            resolution = resolution,
            thumbnailGradientIndex = (0..3).random(),
            soundTrackTitle = "Original Audio - $creatorName",
            isPremium = false,
            isLikedByMe = false,
            isSavedByMe = false,
            createdAt = System.currentTimeMillis(),
            videoUrl = resolvedVideoUrl,
            thumbnailUrl = resolvedThumbUrl
        )
        videoDao.insertVideo(newVideo)
        notificationDao.insertNotification(
            NotificationEntity(
                title = "Video Published! 🚀",
                body = "\"$title\" is now live on GOAL CDN!",
                type = "PUBLISH",
                avatarUrl = creatorAvatar,
                targetId = newVideo.id
            )
        )
        return newVideo
    }
}

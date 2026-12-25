package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class VideoType {
    VIDEO,
    SHORT
}

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val avatarUrl: String,
    val bio: String = "",
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val totalLikesCount: Int = 0,
    val isVerified: Boolean = false,
    val isProMember: Boolean = false,
    val isFollowing: Boolean = false
)

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val videoType: VideoType,
    val creatorId: String,
    val creatorName: String,
    val creatorHandle: String,
    val creatorAvatar: String,
    val durationText: String, // e.g. "12:45" or "0:45"
    val viewsCount: Long = 0,
    val likesCount: Long = 0,
    val commentsCount: Long = 0,
    val sharesCount: Long = 0,
    val savesCount: Long = 0,
    val tags: String = "", // Comma-separated or hashtag string
    val category: String = "All", // "Gaming", "Soccer", "Esports", "Highlights"
    val resolution: String = "1080p",
    val thumbnailGradientIndex: Int = 0, // Visual theme gradient index
    val soundTrackTitle: String = "Original Sound - GOAL Hits",
    val isPremium: Boolean = false,
    val isLikedByMe: Boolean = false,
    val isSavedByMe: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val videoUrl: String = "",
    val thumbnailUrl: String = ""
)

@Entity(tableName = "likes", primaryKeys = ["userId", "videoId"])
data class LikeEntity(
    val userId: String,
    val videoId: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "saves", primaryKeys = ["userId", "videoId"])
data class SaveEntity(
    val userId: String,
    val videoId: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val videoId: String,
    val userId: String,
    val userName: String,
    val userAvatar: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val likesCount: Int = 0,
    val isLikedByMe: Boolean = false
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val peerId: String,
    val peerName: String,
    val peerAvatar: String,
    val peerHandle: String,
    val lastMessage: String,
    val lastTimestamp: Long,
    val unreadCount: Int = 0,
    val isVerified: Boolean = false
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isMine: Boolean = true
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val type: String, // "LIKE", "COMMENT", "SUBSCRIBE", "LIVE", "WALLET"
    val avatarUrl: String,
    val targetId: String = "", // e.g. videoId or streamId
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(tableName = "live_streams")
data class LiveStreamEntity(
    @PrimaryKey val id: String,
    val hostName: String,
    val hostHandle: String,
    val hostAvatar: String,
    val title: String,
    val category: String,
    val viewerCount: Int,
    val isLive: Boolean = true,
    val tags: String = "#Live #GOAL",
    val gradientColorIndex: Int = 0,
    val streamUrl: String = "",
    val thumbnailUrl: String = ""
)

@Entity(tableName = "live_chat")
data class LiveChatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val streamId: String,
    val userName: String,
    val userAvatar: String,
    val message: String,
    val isGift: Boolean = false,
    val giftName: String = "",
    val coinsAmount: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String, // "EARNING", "GIFT_SENT", "WITHDRAWAL", "SUBSCRIPTION", "TOPUP"
    val amountUsd: Double,
    val coins: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "Completed"
)

@Entity(tableName = "creator_stats")
data class CreatorStatsEntity(
    @PrimaryKey val id: Int = 1,
    val totalViews: Long = 348290,
    val watchTimeHours: Double = 1420.5,
    val subscribersCount: Int = 48200,
    val estimatedEarningsUsd: Double = 3120.45,
    val balanceCoins: Int = 24500,
    val balanceUsd: Double = 245.00,
    val monetizationStatus: String = "ACTIVE"
)

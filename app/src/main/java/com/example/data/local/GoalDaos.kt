package com.example.data.local

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {
    @Query("SELECT * FROM videos ORDER BY createdAt DESC")
    fun getAllVideosFlow(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE videoType = 'VIDEO' ORDER BY createdAt DESC")
    fun getLongVideosFlow(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE videoType = 'SHORT' ORDER BY createdAt DESC")
    fun getShortsFlow(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE id = :id")
    suspend fun getVideoById(id: String): VideoEntity?

    @Query("SELECT * FROM videos WHERE id = :id")
    fun getVideoFlowById(id: String): Flow<VideoEntity?>

    @Query("SELECT * FROM videos WHERE isLikedByMe = 1 ORDER BY createdAt DESC")
    fun getLikedVideosFlow(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE isSavedByMe = 1 ORDER BY createdAt DESC")
    fun getSavedVideosFlow(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE creatorId = :creatorId ORDER BY createdAt DESC")
    fun getVideosByCreatorFlow(creatorId: String): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE title LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' OR creatorName LIKE '%' || :query || '%'")
    fun searchVideosFlow(query: String): Flow<List<VideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideo(video: VideoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideos(videos: List<VideoEntity>)

    @Update
    suspend fun updateVideo(video: VideoEntity)

    @Query("UPDATE videos SET likesCount = likesCount + :delta, isLikedByMe = :isLiked WHERE id = :videoId")
    suspend fun updateLike(videoId: String, delta: Long, isLiked: Boolean)

    @Query("UPDATE videos SET savesCount = savesCount + :delta, isSavedByMe = :isSaved WHERE id = :videoId")
    suspend fun updateSave(videoId: String, delta: Long, isSaved: Boolean)

    @Query("UPDATE videos SET viewsCount = viewsCount + 1 WHERE id = :videoId")
    suspend fun incrementViews(videoId: String)

    @Query("UPDATE videos SET commentsCount = commentsCount + 1 WHERE id = :videoId")
    suspend fun incrementCommentsCount(videoId: String)

    @Query("DELETE FROM videos WHERE id = :id")
    suspend fun deleteVideo(id: String)

    @Query("SELECT COUNT(*) FROM videos")
    suspend fun getVideoCount(): Int
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :id")
    fun getUserFlow(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE isFollowing = 1")
    fun getFollowingUsersFlow(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserEntity>)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET isFollowing = :isFollowing, followersCount = followersCount + :delta WHERE id = :userId")
    suspend fun updateFollowing(userId: String, isFollowing: Boolean, delta: Int)

    @Query("UPDATE users SET isProMember = :isPro WHERE id = :userId")
    suspend fun updateProMembership(userId: String, isPro: Boolean)
}

@Dao
interface CommentDao {
    @Query("SELECT * FROM comments WHERE videoId = :videoId ORDER BY timestamp DESC")
    fun getCommentsForVideoFlow(videoId: String): Flow<List<CommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: CommentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComments(comments: List<CommentEntity>)

    @Query("UPDATE comments SET likesCount = likesCount + :delta, isLikedByMe = :isLiked WHERE id = :commentId")
    suspend fun updateCommentLike(commentId: Long, delta: Int, isLiked: Boolean)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM conversations ORDER BY lastTimestamp DESC")
    fun getConversationsFlow(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :convId ORDER BY timestamp ASC")
    fun getMessagesForConversationFlow(convId: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conv: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversations(convs: List<ConversationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: MessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(msgs: List<MessageEntity>)

    @Query("UPDATE conversations SET lastMessage = :text, lastTimestamp = :timestamp, unreadCount = 0 WHERE id = :convId")
    suspend fun updateLastMessage(convId: String, text: String, timestamp: Long)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun getNotificationsFlow(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notif: NotificationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(notifs: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllAsRead()
}

@Dao
interface LiveDao {
    @Query("SELECT * FROM live_streams WHERE isLive = 1")
    fun getLiveStreamsFlow(): Flow<List<LiveStreamEntity>>

    @Query("SELECT * FROM live_streams WHERE id = :id")
    fun getLiveStreamFlow(id: String): Flow<LiveStreamEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiveStreams(streams: List<LiveStreamEntity>)

    @Query("SELECT * FROM live_chat WHERE streamId = :streamId ORDER BY timestamp ASC")
    fun getLiveChatFlow(streamId: String): Flow<List<LiveChatEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(msg: LiveChatEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessages(msgs: List<LiveChatEntity>)
}

@Dao
interface WalletDao {
    @Query("SELECT * FROM creator_stats WHERE id = 1")
    fun getCreatorStatsFlow(): Flow<CreatorStatsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreatorStats(stats: CreatorStatsEntity)

    @Update
    suspend fun updateCreatorStats(stats: CreatorStatsEntity)

    @Query("SELECT * FROM wallet_transactions ORDER BY timestamp DESC")
    fun getTransactionsFlow(): Flow<List<WalletTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: WalletTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txs: List<WalletTransactionEntity>)
}

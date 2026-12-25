package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        VideoEntity::class,
        LikeEntity::class,
        SaveEntity::class,
        CommentEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        NotificationEntity::class,
        LiveStreamEntity::class,
        LiveChatEntity::class,
        WalletTransactionEntity::class,
        CreatorStatsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class GoalDatabase : RoomDatabase() {
    abstract fun videoDao(): VideoDao
    abstract fun userDao(): UserDao
    abstract fun commentDao(): CommentDao
    abstract fun messageDao(): MessageDao
    abstract fun notificationDao(): NotificationDao
    abstract fun liveDao(): LiveDao
    abstract fun walletDao(): WalletDao

    companion object {
        @Volatile
        private var INSTANCE: GoalDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): GoalDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GoalDatabase::class.java,
                    "goal_production_database"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(GoalDatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class GoalDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateInitialData(database)
                }
            }
        }

        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    if (database.videoDao().getVideoCount() == 0) {
                        populateInitialData(database)
                    }
                }
            }
        }
    }
}

object SampleMedia {
    private const val BASE = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample"

    const val VIDEO_BIG_BUCK_BUNNY = "$BASE/BigBuckBunny.mp4"
    const val THUMB_BIG_BUCK_BUNNY = "$BASE/images/BigBuckBunny.jpg"

    const val VIDEO_ELEPHANTS_DREAM = "$BASE/ElephantsDream.mp4"
    const val THUMB_ELEPHANTS_DREAM = "$BASE/images/ElephantsDream.jpg"

    const val VIDEO_SINTEL = "$BASE/Sintel.mp4"
    const val THUMB_SINTEL = "$BASE/images/Sintel.jpg"

    const val VIDEO_SUBARU = "$BASE/SubaruOutbackOnStreetAndDirt.mp4"
    const val THUMB_SUBARU = "$BASE/images/SubaruOutbackOnStreetAndDirt.jpg"

    const val SHORT_BLAZES = "$BASE/ForBiggerBlazes.mp4"
    const val THUMB_BLAZES = "$BASE/images/ForBiggerBlazes.jpg"

    const val SHORT_ESCAPES = "$BASE/ForBiggerEscapes.mp4"
    const val THUMB_ESCAPES = "$BASE/images/ForBiggerEscapes.jpg"

    const val SHORT_FUN = "$BASE/ForBiggerFun.mp4"
    const val THUMB_FUN = "$BASE/images/ForBiggerFun.jpg"

    const val SHORT_JOYRIDES = "$BASE/ForBiggerJoyrides.mp4"
    const val THUMB_JOYRIDES = "$BASE/images/ForBiggerJoyrides.jpg"
}

suspend fun populateInitialData(db: GoalDatabase) {
    // Current User
    val currentUser = UserEntity(
        id = "user_me",
        username = "alex_striker",
        displayName = "Alex Striker",
        avatarUrl = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=200",
        bio = "Football Enthusiast | FIFA 26 Esports Player | Uploading daily bangers & trickshots ⚽🔥",
        followersCount = 12480,
        followingCount = 184,
        totalLikesCount = 98400,
        isVerified = true,
        isProMember = false
    )

    // Notable Creators
    val creators = listOf(
        currentUser,
        UserEntity(
            id = "creator_cristiano",
            username = "cristiano_studio",
            displayName = "CR7 Highlights HD",
            avatarUrl = "https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=200",
            bio = "Official GOAL Partner • Daily training drills, UCL goals, match analysis",
            followersCount = 1250000,
            followingCount = 20,
            totalLikesCount = 8900000,
            isVerified = true,
            isFollowing = true
        ),
        UserEntity(
            id = "creator_neongamer",
            username = "neongamer_live",
            displayName = "Neon Gamer 🎮",
            avatarUrl = "https://images.unsplash.com/photo-1566492031773-4f4e44671857?w=200",
            bio = "Top 100 FIFA Global Series • Live every day at 8PM GMT!",
            followersCount = 420000,
            followingCount = 89,
            totalLikesCount = 2300000,
            isVerified = true,
            isFollowing = false
        ),
        UserEntity(
            id = "creator_sophia",
            username = "sophia_skills",
            displayName = "Sophia Freestyle",
            avatarUrl = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=200",
            bio = "World Freestyle Champion • Street football tutorials & trickshots 💫",
            followersCount = 890000,
            followingCount = 112,
            totalLikesCount = 5600000,
            isVerified = true,
            isFollowing = true
        )
    )
    db.userDao().insertUsers(creators)

    // Seed Videos (Long form & Shorts)
    val videos = listOf(
        // Long Videos
        VideoEntity(
            id = "vid_1",
            title = "Top 10 Unbelievable Champions League Comebacks Of All Time (4K 60FPS)",
            description = "Relive the greatest football dramas in European history! From Istanbul 2005 to Barcelona vs PSG. Which was the most shocking moment?",
            videoType = VideoType.VIDEO,
            creatorId = "creator_cristiano",
            creatorName = "CR7 Highlights HD",
            creatorHandle = "@cristiano_studio",
            creatorAvatar = "https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=200",
            durationText = "14:28",
            viewsCount = 542000,
            likesCount = 38400,
            commentsCount = 1420,
            sharesCount = 6800,
            savesCount = 3200,
            tags = "#championsleague #comeback #football #goal",
            category = "Highlights",
            resolution = "1080p 60fps",
            thumbnailGradientIndex = 0,
            soundTrackTitle = "Epic Stadium Orchestral Mix - GOAL Audio",
            isPremium = false,
            isLikedByMe = true,
            createdAt = System.currentTimeMillis() - 3600000 * 2,
            videoUrl = SampleMedia.VIDEO_BIG_BUCK_BUNNY,
            thumbnailUrl = SampleMedia.THUMB_BIG_BUCK_BUNNY
        ),
        VideoEntity(
            id = "vid_2",
            title = "FIFA 26 World Cup Final Match Live Reaction & Tactical Breakdown",
            description = "Breaking down every goal, tactical substitution, and penalty shootout drama with our pro coaching staff.",
            videoType = VideoType.VIDEO,
            creatorId = "creator_neongamer",
            creatorName = "Neon Gamer 🎮",
            creatorHandle = "@neongamer_live",
            creatorAvatar = "https://images.unsplash.com/photo-1566492031773-4f4e44671857?w=200",
            durationText = "22:15",
            viewsCount = 189000,
            likesCount = 14200,
            commentsCount = 620,
            sharesCount = 1200,
            savesCount = 890,
            tags = "#fifa26 #gaming #tactics #worldcup",
            category = "Gaming",
            resolution = "1080p",
            thumbnailGradientIndex = 1,
            soundTrackTitle = "Electronic Stadium Bass - Neon Beats",
            isPremium = false,
            isLikedByMe = false,
            createdAt = System.currentTimeMillis() - 3600000 * 8,
            videoUrl = SampleMedia.VIDEO_ELEPHANTS_DREAM,
            thumbnailUrl = SampleMedia.THUMB_ELEPHANTS_DREAM
        ),
        VideoEntity(
            id = "vid_3",
            title = "Mastering The 5 Deadliest Street Football Skills (Step-By-Step Tutorial)",
            description = "Learn the elastico, rainbow flick, and rabona turn with slow-motion breakdowns and practical training drills for your next match.",
            videoType = VideoType.VIDEO,
            creatorId = "creator_sophia",
            creatorName = "Sophia Freestyle",
            creatorHandle = "@sophia_skills",
            creatorAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=200",
            durationText = "09:40",
            viewsCount = 310000,
            likesCount = 28900,
            commentsCount = 840,
            sharesCount = 4500,
            savesCount = 7200,
            tags = "#freestyle #skills #footballtraining #tutorial",
            category = "Soccer",
            resolution = "1080p",
            thumbnailGradientIndex = 2,
            soundTrackTitle = "Street Rhythm Beat - Urban Kick",
            isPremium = false,
            isLikedByMe = false,
            createdAt = System.currentTimeMillis() - 3600000 * 20,
            videoUrl = SampleMedia.VIDEO_SINTEL,
            thumbnailUrl = SampleMedia.THUMB_SINTEL
        ),
        VideoEntity(
            id = "vid_4",
            title = "VIP Locker Room Masterclass: Pro Pre-Match Mindset & Nutrition Secrets",
            description = "Exclusive GOAL Pro access: Step inside the dressing room of elite football stars preparing for matchday.",
            videoType = VideoType.VIDEO,
            creatorId = "creator_cristiano",
            creatorName = "CR7 Highlights HD",
            creatorHandle = "@cristiano_studio",
            creatorAvatar = "https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=200",
            durationText = "28:10",
            viewsCount = 84000,
            likesCount = 9800,
            commentsCount = 410,
            sharesCount = 890,
            savesCount = 1400,
            tags = "#pro #exclusive #masterclass #nutrition",
            category = "Highlights",
            resolution = "4K UHD",
            thumbnailGradientIndex = 3,
            soundTrackTitle = "Focus Mindset Ambience",
            isPremium = true,
            isLikedByMe = false,
            createdAt = System.currentTimeMillis() - 3600000 * 36,
            videoUrl = SampleMedia.VIDEO_SUBARU,
            thumbnailUrl = SampleMedia.THUMB_SUBARU
        ),

        // GOAL Shorts
        VideoEntity(
            id = "short_1",
            title = "INSANE 90th-minute bicycle kick goal from outside the box! 🤯⚽",
            description = "Can you believe this technique?! Tag a friend who needs to see this! #goal #bicyclekick #insanegoal #football",
            videoType = VideoType.SHORT,
            creatorId = "creator_sophia",
            creatorName = "Sophia Freestyle",
            creatorHandle = "@sophia_skills",
            creatorAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=200",
            durationText = "0:32",
            viewsCount = 1480000,
            likesCount = 124000,
            commentsCount = 3800,
            sharesCount = 18900,
            savesCount = 12400,
            tags = "#goal #bicyclekick #viral #skills",
            category = "Shorts",
            resolution = "1080p",
            thumbnailGradientIndex = 0,
            soundTrackTitle = "Brazilian Phonk Remix 2026 - DJ Silva",
            isPremium = false,
            isLikedByMe = true,
            createdAt = System.currentTimeMillis() - 3600000,
            videoUrl = SampleMedia.SHORT_BLAZES,
            thumbnailUrl = SampleMedia.THUMB_BLAZES
        ),
        VideoEntity(
            id = "short_2",
            title = "When you hit the 119th minute freekick right into the top bin! 🎯",
            description = "Unstoppable curve! The goalkeeper couldn't even move. #gaming #fifa26 #freekick #goal",
            videoType = VideoType.SHORT,
            creatorId = "creator_neongamer",
            creatorName = "Neon Gamer 🎮",
            creatorHandle = "@neongamer_live",
            creatorAvatar = "https://images.unsplash.com/photo-1566492031773-4f4e44671857?w=200",
            durationText = "0:24",
            viewsCount = 890000,
            likesCount = 76000,
            commentsCount = 1940,
            sharesCount = 9200,
            savesCount = 5600,
            tags = "#gaming #goal #curler #clutch",
            category = "Gaming",
            resolution = "1080p",
            thumbnailGradientIndex = 1,
            soundTrackTitle = "Victory Lap Speed Up - Neon Beats",
            isPremium = false,
            isLikedByMe = false,
            createdAt = System.currentTimeMillis() - 3600000 * 3,
            videoUrl = SampleMedia.SHORT_ESCAPES,
            thumbnailUrl = SampleMedia.THUMB_ESCAPES
        ),
        VideoEntity(
            id = "short_3",
            title = "Coldest celebration in football history? 🥶🧊",
            description = "Walking away without looking back at the net. Pure confidence! #football #celebration #aura #goal",
            videoType = VideoType.SHORT,
            creatorId = "creator_cristiano",
            creatorName = "CR7 Highlights HD",
            creatorHandle = "@cristiano_studio",
            creatorAvatar = "https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=200",
            durationText = "0:18",
            viewsCount = 2300000,
            likesCount = 210000,
            commentsCount = 5400,
            sharesCount = 31000,
            savesCount = 19000,
            tags = "#aura #celebration #cold #goal",
            category = "Highlights",
            resolution = "1080p",
            thumbnailGradientIndex = 2,
            soundTrackTitle = "Epic Cinematic Brass Drop - GOAL Sound",
            isPremium = false,
            isLikedByMe = false,
            createdAt = System.currentTimeMillis() - 3600000 * 5,
            videoUrl = SampleMedia.SHORT_FUN,
            thumbnailUrl = SampleMedia.THUMB_FUN
        ),
        VideoEntity(
            id = "short_4",
            title = "Triple nutmeg combo into bottom corner finish! 🔥",
            description = "Street cage match in Paris. Look at the defenders! #freestyle #nutmeg #streetball #goal",
            videoType = VideoType.SHORT,
            creatorId = "creator_sophia",
            creatorName = "Sophia Freestyle",
            creatorHandle = "@sophia_skills",
            creatorAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=200",
            durationText = "0:29",
            viewsCount = 670000,
            likesCount = 58000,
            commentsCount = 1120,
            sharesCount = 7400,
            savesCount = 4200,
            tags = "#nutmeg #street #goal #footballskills",
            category = "Soccer",
            resolution = "1080p",
            thumbnailGradientIndex = 3,
            soundTrackTitle = "Drill Samba Instrumental - Beats By Rio",
            isPremium = false,
            isLikedByMe = false,
            createdAt = System.currentTimeMillis() - 3600000 * 12,
            videoUrl = SampleMedia.SHORT_JOYRIDES,
            thumbnailUrl = SampleMedia.THUMB_JOYRIDES
        )
    )
    db.videoDao().insertVideos(videos)

    // Comments
    val comments = listOf(
        CommentEntity(
            videoId = "short_1",
            userId = "creator_cristiano",
            userName = "CR7 Highlights HD",
            userAvatar = "https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=200",
            text = "Pure world-class technique! The dip on that ball was unreal 🔥⚽",
            timestamp = System.currentTimeMillis() - 1800000,
            likesCount = 342,
            isLikedByMe = true
        ),
        CommentEntity(
            videoId = "short_1",
            userId = "creator_neongamer",
            userName = "Neon Gamer 🎮",
            userAvatar = "https://images.unsplash.com/photo-1566492031773-4f4e44671857?w=200",
            text = "Bro recreated FIFA physics in real life haha, insane clip!",
            timestamp = System.currentTimeMillis() - 900000,
            likesCount = 128,
            isLikedByMe = false
        ),
        CommentEntity(
            videoId = "vid_1",
            userId = "user_me",
            userName = "Alex Striker",
            userAvatar = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=200",
            text = "Nothing will ever top the 2005 Istanbul final! Goosebumps every time.",
            timestamp = System.currentTimeMillis() - 3600000,
            likesCount = 54,
            isLikedByMe = false
        )
    )
    db.commentDao().insertComments(comments)

    // Conversations & Messages
    val conversations = listOf(
        ConversationEntity(
            id = "conv_cristiano",
            peerId = "creator_cristiano",
            peerName = "CR7 Highlights HD",
            peerAvatar = "https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=200",
            peerHandle = "@cristiano_studio",
            lastMessage = "Loved your latest short! We should do a duet on GOAL next week.",
            lastTimestamp = System.currentTimeMillis() - 600000,
            unreadCount = 1,
            isVerified = true
        ),
        ConversationEntity(
            id = "conv_neongamer",
            peerId = "creator_neongamer",
            peerName = "Neon Gamer 🎮",
            peerAvatar = "https://images.unsplash.com/photo-1566492031773-4f4e44671857?w=200",
            peerHandle = "@neongamer_live",
            lastMessage = "Join our custom lobby stream tonight at 8PM GMT!",
            lastTimestamp = System.currentTimeMillis() - 3600000 * 4,
            unreadCount = 0,
            isVerified = true
        ),
        ConversationEntity(
            id = "conv_sophia",
            peerId = "creator_sophia",
            peerName = "Sophia Freestyle",
            peerAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=200",
            peerHandle = "@sophia_skills",
            lastMessage = "Thanks for the gift support during the live stream! 🙌",
            lastTimestamp = System.currentTimeMillis() - 3600000 * 24,
            unreadCount = 0,
            isVerified = false
        )
    )
    db.messageDao().insertConversations(conversations)

    val messages = listOf(
        MessageEntity(
            conversationId = "conv_cristiano",
            senderId = "creator_cristiano",
            senderName = "CR7 Highlights HD",
            text = "Hey Alex! Saw your bicycle kick clip on the For You feed.",
            timestamp = System.currentTimeMillis() - 1200000,
            isMine = false
        ),
        MessageEntity(
            conversationId = "conv_cristiano",
            senderId = "user_me",
            senderName = "Alex Striker",
            text = "Thank you so much! Really appreciate you watching!",
            timestamp = System.currentTimeMillis() - 900000,
            isMine = true
        ),
        MessageEntity(
            conversationId = "conv_cristiano",
            senderId = "creator_cristiano",
            senderName = "CR7 Highlights HD",
            text = "Loved your latest short! We should do a duet on GOAL next week.",
            timestamp = System.currentTimeMillis() - 600000,
            isMine = false
        )
    )
    db.messageDao().insertMessages(messages)

    // Notifications
    val notifications = listOf(
        NotificationEntity(
            title = "New Viral Milestone! 🚀",
            body = "Your short reached 50,000 views on GOAL!",
            type = "MILESTONE",
            avatarUrl = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=200",
            targetId = "short_1",
            timestamp = System.currentTimeMillis() - 1800000,
            isRead = false
        ),
        NotificationEntity(
            title = "CR7 Highlights HD liked your video",
            body = "CR7 Highlights HD liked \"INSANE 90th-minute bicycle kick\"",
            type = "LIKE",
            avatarUrl = "https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=200",
            targetId = "short_1",
            timestamp = System.currentTimeMillis() - 3600000 * 2,
            isRead = false
        ),
        NotificationEntity(
            title = "Neon Gamer is LIVE NOW 🔴",
            body = "FIFA 26 Championship Finals - Exclusive watch party!",
            type = "LIVE",
            avatarUrl = "https://images.unsplash.com/photo-1566492031773-4f4e44671857?w=200",
            targetId = "stream_1",
            timestamp = System.currentTimeMillis() - 3600000 * 3,
            isRead = true
        ),
        NotificationEntity(
            title = "Creator Studio Revenue Alert 💰",
            body = "You earned $42.50 from your videos and live stream tips today!",
            type = "WALLET",
            avatarUrl = "",
            targetId = "wallet",
            timestamp = System.currentTimeMillis() - 3600000 * 12,
            isRead = true
        )
    )
    db.notificationDao().insertNotifications(notifications)

    // Live Streams
    val liveStreams = listOf(
        LiveStreamEntity(
            id = "stream_1",
            hostName = "Neon Gamer 🎮",
            hostHandle = "@neongamer_live",
            hostAvatar = "https://images.unsplash.com/photo-1566492031773-4f4e44671857?w=200",
            title = "🔴 FIFA 26 Global Championship Grand Final | Live Watchparty & Reactions",
            category = "Gaming",
            viewerCount = 18450,
            isLive = true,
            tags = "#FIFA26 #GrandFinal #LiveStream",
            gradientColorIndex = 1,
            streamUrl = SampleMedia.SHORT_BLAZES,
            thumbnailUrl = SampleMedia.THUMB_BLAZES
        ),
        LiveStreamEntity(
            id = "stream_2",
            hostName = "Sophia Freestyle",
            hostHandle = "@sophia_skills",
            hostAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=200",
            title = "⚡ Live Street Skills Challenge: Trying viewer trick requests!",
            category = "Skills",
            viewerCount = 9230,
            isLive = true,
            tags = "#Freestyle #LiveQnA #Skills",
            gradientColorIndex = 0,
            streamUrl = SampleMedia.VIDEO_SUBARU,
            thumbnailUrl = SampleMedia.THUMB_SUBARU
        ),
        LiveStreamEntity(
            id = "stream_3",
            hostName = "GOAL Match Center",
            hostHandle = "@goal_official",
            hostAvatar = "https://images.unsplash.com/photo-1508098682722-e99c43a406b2?w=200",
            title = "🎙️ Champions League Post-Match Breakdown & Press Conference Reactions",
            category = "Discussion",
            viewerCount = 31200,
            isLive = true,
            tags = "#UCL #Tactics #GOALRadio",
            gradientColorIndex = 2,
            streamUrl = SampleMedia.VIDEO_BIG_BUCK_BUNNY,
            thumbnailUrl = SampleMedia.THUMB_BIG_BUCK_BUNNY
        )
    )
    db.liveDao().insertLiveStreams(liveStreams)

    // Live Chat for stream_1
    val liveChats = listOf(
        LiveChatEntity(
            streamId = "stream_1",
            userName = "Marcus Rashford Fan",
            userAvatar = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=200",
            message = "That pass was pure magic! What a game!",
            timestamp = System.currentTimeMillis() - 25000
        ),
        LiveChatEntity(
            streamId = "stream_1",
            userName = "LeoMadrid99",
            userAvatar = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=200",
            message = "Sent a GOAL Trophy 🏆! GG Neon!",
            isGift = true,
            giftName = "GOAL Trophy",
            coinsAmount = 50,
            timestamp = System.currentTimeMillis() - 15000
        ),
        LiveChatEntity(
            streamId = "stream_1",
            userName = "Sarah_Kicks",
            userAvatar = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=200",
            message = "Can he score from this angle?! Let's goooo ⚽🔥",
            timestamp = System.currentTimeMillis() - 5000
        )
    )
    db.liveDao().insertChatMessages(liveChats)

    // Creator Stats & Transactions
    val stats = CreatorStatsEntity(
        id = 1,
        totalViews = 348290,
        watchTimeHours = 1420.5,
        subscribersCount = 48200,
        estimatedEarningsUsd = 3120.45,
        balanceCoins = 1450,
        balanceUsd = 345.80,
        monetizationStatus = "ACTIVE"
    )
    db.walletDao().insertCreatorStats(stats)

    val txs = listOf(
        WalletTransactionEntity(
            title = "Shorts Ad Revenue Share (Sep)",
            type = "EARNING",
            amountUsd = 184.20,
            coins = 0,
            timestamp = System.currentTimeMillis() - 86400000 * 2,
            status = "Completed"
        ),
        WalletTransactionEntity(
            title = "Live Stream Tips & Gifts",
            type = "EARNING",
            amountUsd = 45.00,
            coins = 450,
            timestamp = System.currentTimeMillis() - 86400000 * 3,
            status = "Completed"
        ),
        WalletTransactionEntity(
            title = "Bank Payout to Account ****3921",
            type = "WITHDRAWAL",
            amountUsd = -250.00,
            coins = 0,
            timestamp = System.currentTimeMillis() - 86400000 * 7,
            status = "Completed"
        ),
        WalletTransactionEntity(
            title = "Coin Package Top-up (+500 Coins)",
            type = "TOPUP",
            amountUsd = -4.99,
            coins = 500,
            timestamp = System.currentTimeMillis() - 86400000 * 10,
            status = "Completed"
        )
    )
    db.walletDao().insertTransactions(txs)
}

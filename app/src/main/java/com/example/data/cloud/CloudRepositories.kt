package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private fun buildSafeUsername(user: FirebaseUser): String {
    val raw = user.displayName
        ?.lowercase()
        ?.replace(Regex("[^a-z0-9_]+"), "_")
        ?.trim('_')
        .orEmpty()
    if (raw.isNotBlank()) return raw.take(36)
    val prefix = user.email?.substringBefore('@')
        ?.lowercase()
        ?.replace(Regex("[^a-z0-9_]+"), "_")
        ?.trim('_')
        .orEmpty()
    if (prefix.isNotBlank()) return prefix.take(36)
    return "player_${user.uid.take(6)}"
}

class StreamRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    suspend fun syncUserProfile(user: FirebaseUser): Result<Unit> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Signed-in user changed during profile sync." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val displayName = user.displayName?.takeIf { it.isNotBlank() }?.take(80) ?: "GOAL Player"
            val username = buildSafeUsername(user).take(40)
            val email = user.email?.takeIf { it.isNotBlank() }?.take(160)
            val photoUrl = user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.take(500)

            if (existing.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "displayName" to displayName,
                    "username" to username,
                    "email" to email,
                    "photoUrl" to photoUrl,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to displayName,
                    "username" to username,
                    "email" to email,
                    "photoUrl" to photoUrl,
                    "bio" to "GOAL creator & community member.",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeLiveStreams(): Flow<List<StreamDoc>> = flow {
        val uid = requireUserId()
        val path = "streams"
        emitAll(
            db.collection(path)
                .whereEqualTo("liveActive", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StreamDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyLikes(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "likes"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LikeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .mapNotNull { it.targetId.takeIf(String::isNotBlank) }
                        .toSet()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createLiveStream(
        title: String,
        category: String,
        streamUrl: String,
        thumbnailUrl: String?,
        hostName: String,
        hostAvatar: String?,
    ): Result<String> {
        val path = "streams"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanCategory = category.trim().ifBlank { "Football" }.take(40)
            val cleanUrl = streamUrl.trim().take(500)
            require(cleanTitle.length in 1..120) { "Stream title must be 1 to 120 characters." }
            require(cleanUrl.startsWith("https://")) { "Stream URL must use https://." }

            val docRef = db.collection(path).document()
            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "hostName" to hostName.trim().ifBlank { "GOAL Host" }.take(80),
                "hostAvatar" to hostAvatar?.takeIf { it.isNotBlank() }?.take(500),
                "title" to cleanTitle,
                "category" to cleanCategory,
                "streamUrl" to cleanUrl,
                "thumbnailUrl" to thumbnailUrl?.takeIf { it.isNotBlank() }?.take(500),
                "viewerCount" to 1L,
                "likesCount" to 0L,
                "liveActive" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStreamLike(
        streamId: String,
        currentlyLiked: Boolean,
    ): Result<Unit> {
        var path = "streams/$streamId"
        return try {
            val uid = requireUserId()
            require(streamId.isNotBlank()) { "Stream ID must not be blank." }
            val likeDocId = "${uid}_$streamId"
            val streamRef = db.collection("streams").document(streamId)
            val likeRef = db.collection("likes").document(likeDocId)
            path = streamRef.path

            val delta = if (currentlyLiked) -1L else 1L
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "targetId" to streamId,
                        "targetType" to "stream",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.update(
                streamRef,
                mapOf(
                    "likesCount" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSimpleTargetLike(
        targetId: String,
        targetType: String,
        currentlyLiked: Boolean,
    ): Result<Unit> {
        var path = "likes"
        return try {
            val uid = requireUserId()
            require(targetId.isNotBlank()) { "Target ID must not be blank." }
            val safeType = if (targetType in setOf("stream", "video", "short")) targetType else "video"
            val likeRef = db.collection("likes").document("${uid}_$targetId")
            path = likeRef.path
            if (currentlyLiked) {
                likeRef.delete().await()
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "targetId" to targetId,
                        "targetType" to safeType,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}

class ChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeStreamMessages(streamId: String): Flow<List<ChatMessageDoc>> = flow {
        val uid = requireUserId()
        val path = "streams/$streamId/messages"
        emitAll(
            db.collection("streams")
                .document(streamId)
                .collection("messages")
                .whereEqualTo("streamId", streamId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendMessage(
        streamId: String,
        senderName: String,
        senderAvatar: String?,
        text: String,
        giftBadge: String? = null,
    ): Result<Unit> {
        var path = "streams/$streamId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(streamId.isNotBlank()) { "Stream ID must not be blank." }
            require(cleanText.length in 1..400) { "Message must be between 1 and 400 characters." }

            val docRef = db.collection("streams").document(streamId).collection("messages").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "streamId" to streamId,
                "userId" to uid,
                "senderName" to senderName.trim().ifBlank { "GOAL Viewer" }.take(80),
                "senderAvatar" to senderAvatar?.takeIf { it.isNotBlank() }?.take(500),
                "text" to cleanText,
                "giftBadge" to giftBadge?.takeIf { it.isNotBlank() }?.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}

class ReportRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeMyReports(userId: String): Flow<List<ViolationReportDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "reports"
        emitAll(
            db.collection(path)
                .whereEqualTo("reporterId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ViolationReportDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyEnforcementRecords(userId: String): Flow<List<EnforcementRecordDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "enforcement_records"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(EnforcementRecordDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitReport(
        targetType: ReportTargetType,
        targetId: String,
        targetTitle: String,
        category: ReportCategory,
        description: String,
        suggestedRung: Int,
    ): Result<String> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val cleanTargetId = targetId.trim().take(128)
            val cleanTargetTitle = targetTitle.trim().take(140)
            val cleanDesc = description.trim()
            require(cleanTargetId.isNotBlank()) { "Please enter a target ID or handle." }
            require(cleanTargetTitle.isNotBlank()) { "Please provide a target title or name." }
            require(cleanDesc.length in 10..1500) { "Description must be between 10 and 1500 characters." }
            val safeRung = suggestedRung.coerceIn(1, 4)

            val docRef = db.collection("reports").document()
            path = docRef.path
            val payload = mapOf(
                "reporterId" to uid,
                "targetType" to targetType.key,
                "targetId" to cleanTargetId,
                "targetTitle" to cleanTargetTitle,
                "category" to category.key,
                "description" to cleanDesc,
                "suggestedRung" to safeRung,
                "status" to ReportStatus.SUBMITTED.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}

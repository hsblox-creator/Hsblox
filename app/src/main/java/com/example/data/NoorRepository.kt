package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AvatarOption
import com.example.model.CircleMembership
import com.example.model.CircleTopic
import com.example.model.CommunityPost
import com.example.model.FaithCircle
import com.example.model.PostCategory
import com.example.model.PostComment
import com.example.model.PublicProfile
import com.example.model.UserAmeen
import com.example.model.UserBookmark
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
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

class NoorRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun unwrapFirestoreError(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    suspend fun ensureUserProfiles(): Result<Unit> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = currentUser.uid
        val userDocRef = db.collection("users").document(uid)
        val publicDocRef = db.collection("publicProfiles").document(uid)
        return try {
            val existingUser = userDocRef.get().await()
            val existingPublic = publicDocRef.get().await()
            if (existingUser.exists() && existingPublic.exists()) {
                return Result.success(Unit)
            }

            val rawName = currentUser.displayName?.trim().orEmpty()
                .ifBlank { currentUser.email?.substringBefore("@").orEmpty() }
                .ifBlank { "Community Member" }
                .take(50)
            val cleanHandle = rawName.lowercase()
                .replace(Regex("[^a-z0-9_]"), "_")
                .trim('_')
                .ifBlank { "member" }
                .take(22) + "_" + uid.take(4).lowercase()
            val finalHandle = cleanHandle.take(30).let { if (it.length < 2) "member_01" else it }

            val batch = db.batch()
            if (!existingUser.exists()) {
                val userMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", rawName)
                    put("handle", finalHandle)
                    put("bio", "May Allah place barakah in our gatherings and reflections.")
                    put("avatarKey", AvatarOption.CRESCENT.key)
                    currentUser.email?.take(120)?.takeIf { it.isNotBlank() }?.let { put("email", it) }
                    put("dhikrCount", 0L)
                    put("dailyGoal", 100L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(userDocRef, userMap)
            }
            if (!existingPublic.exists()) {
                val publicMap = mapOf(
                    "userId" to uid,
                    "displayName" to rawName,
                    "handle" to finalHandle,
                    "bio" to "May Allah place barakah in our gatherings and reflections.",
                    "avatarKey" to AvatarOption.CRESCENT.key,
                    "badge" to "Ummah Member",
                    "publicProfile" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(publicDocRef, publicMap)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocRef.path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && rootError is Exception) {
                        handleFirestoreError(rootError, OperationType.GET, path)
                    }
                    throw rootError
                }
        )
    }

    fun observePublicProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        val path = "publicProfiles"
        emitAll(
            db.collection("publicProfiles")
                .whereEqualTo("publicProfile", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PublicProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid && rootError is Exception) {
                        handleFirestoreError(rootError, OperationType.LIST, path)
                    }
                    throw rootError
                }
        )
    }

    fun observeCommunityPosts(): Flow<List<CommunityPost>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "community")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommunityPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid && rootError is Exception) {
                        handleFirestoreError(rootError, OperationType.LIST, path)
                    }
                    throw rootError
                }
        )
    }

    fun observeMyPosts(userId: String): Flow<List<CommunityPost>> = flow {
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("authorId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommunityPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && rootError is Exception) {
                        handleFirestoreError(rootError, OperationType.LIST, path)
                    }
                    throw rootError
                }
        )
    }

    fun observePostComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("visibility", "community")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PostComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid && rootError is Exception) {
                        handleFirestoreError(rootError, OperationType.LIST, path)
                    }
                    throw rootError
                }
        )
    }

    fun observeCircles(): Flow<List<FaithCircle>> = flow {
        val uid = requireUserId()
        val path = "circles"
        emitAll(
            db.collection("circles")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FaithCircle::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.memberCount }
                }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid && rootError is Exception) {
                        handleFirestoreError(rootError, OperationType.LIST, path)
                    }
                    throw rootError
                }
        )
    }

    fun observeMyAmeens(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/ameens"
        emitAll(
            db.collection("users").document(userId).collection("ameens")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserAmeen::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.postId }.toSet()
                }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && rootError is Exception) {
                        handleFirestoreError(rootError, OperationType.LIST, path)
                    }
                    throw rootError
                }
        )
    }

    fun observeMyBookmarks(userId: String): Flow<List<UserBookmark>> = flow {
        val path = "users/$userId/bookmarks"
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserBookmark::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && rootError is Exception) {
                        handleFirestoreError(rootError, OperationType.LIST, path)
                    }
                    throw rootError
                }
        )
    }

    fun observeMyMemberships(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/memberships"
        emitAll(
            db.collection("users").document(userId).collection("memberships")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CircleMembership::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.circleId }.toSet()
                }
                .catch { error ->
                    val rootError = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && rootError is Exception) {
                        handleFirestoreError(rootError, OperationType.LIST, path)
                    }
                    throw rootError
                }
        )
    }

    suspend fun createPost(
        userId: String,
        authorName: String,
        authorHandle: String,
        authorAvatarKey: String,
        circleId: String,
        circleName: String,
        category: PostCategory,
        body: String,
        arabicSnippet: String?,
        sourceRef: String?,
        visibility: String = "community"
    ): Result<Unit> {
        var docPath = "posts"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val trimmedBody = body.trim()
            require(trimmedBody.isNotEmpty() && trimmedBody.length <= 1000) {
                "Post text must be between 1 and 1000 characters."
            }
            val cleanArabic = arabicSnippet?.trim()?.take(300)?.takeIf { it.isNotEmpty() }
            val cleanSource = sourceRef?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
            val safeName = authorName.trim().ifBlank { "Community Member" }.take(50)
            val safeHandle = authorHandle.trim().ifBlank { "member" }.take(30)
            val safeCircleName = circleName.trim().ifBlank { "Ummah Commons" }.take(60)
            val safeVisibility = if (visibility == "private") "private" else "community"

            val docRef = db.collection("posts").document()
            docPath = docRef.path

            val payload = mapOf(
                "authorId" to uid,
                "authorName" to safeName,
                "authorHandle" to safeHandle,
                "authorAvatarKey" to authorAvatarKey.ifBlank { AvatarOption.CRESCENT.key },
                "circleId" to circleId.ifBlank { "general" },
                "circleName" to safeCircleName,
                "category" to category.name,
                "body" to trimmedBody,
                "arabicSnippet" to cleanArabic,
                "sourceRef" to cleanSource,
                "visibility" to safeVisibility,
                "ameenCount" to 0L,
                "commentCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePost(
        userId: String,
        postId: String,
        category: PostCategory,
        body: String,
        arabicSnippet: String?,
        sourceRef: String?,
        visibility: String
    ): Result<Unit> {
        val docPath = "posts/$postId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(postId.isNotBlank()) { "Post ID required" }
            val trimmedBody = body.trim()
            require(trimmedBody.isNotEmpty() && trimmedBody.length <= 1000) {
                "Post text must be between 1 and 1000 characters."
            }
            val updates = mutableMapOf<String, Any>(
                "category" to category.name,
                "body" to trimmedBody,
                "visibility" to if (visibility == "private") "private" else "community",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanArabic = arabicSnippet?.trim()?.take(300)
            if (cleanArabic.isNullOrEmpty()) {
                updates["arabicSnippet"] = FieldValue.delete()
            } else {
                updates["arabicSnippet"] = cleanArabic
            }
            val cleanSource = sourceRef?.trim()?.take(120)
            if (cleanSource.isNullOrEmpty()) {
                updates["sourceRef"] = FieldValue.delete()
            } else {
                updates["sourceRef"] = cleanSource
            }

            db.collection("posts").document(postId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePost(userId: String, postId: String): Result<Unit> {
        val docPath = "posts/$postId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(postId.isNotBlank()) { "Post ID required" }
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleAmeen(
        userId: String,
        post: CommunityPost,
        currentlyAmeened: Boolean
    ): Result<Unit> {
        val docPath = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(post.id.isNotBlank()) { "Post ID required" }

            val postRef = db.collection("posts").document(post.id)
            val ameenRef = db.collection("users").document(uid).collection("ameens").document(post.id)
            val batch = db.batch()
            if (currentlyAmeened) {
                batch.delete(ameenRef)
                batch.update(
                    postRef,
                    mapOf(
                        "ameenCount" to FieldValue.increment(-1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    ameenRef,
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "ameenCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(
        userId: String,
        post: CommunityPost,
        currentlyBookmarked: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/bookmarks/${post.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(post.id.isNotBlank()) { "Post ID required" }

            val bookmarkRef = db.collection("users").document(uid)
                .collection("bookmarks").document(post.id)
            if (currentlyBookmarked) {
                bookmarkRef.delete().await()
            } else {
                val preview = post.body.trim().take(240).ifBlank { "Saved reflection" }
                val payload = mapOf(
                    "userId" to uid,
                    "postId" to post.id,
                    "postAuthorName" to post.authorName.ifBlank { "Community Member" }.take(50),
                    "postBodyPreview" to preview,
                    "sourceRef" to post.sourceRef?.take(120)?.takeIf { it.isNotBlank() },
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                bookmarkRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeBookmark(userId: String, postId: String): Result<Unit> {
        val docPath = "users/$userId/bookmarks/$postId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(postId.isNotBlank()) { "Post ID required" }
            db.collection("users").document(uid).collection("bookmarks").document(postId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        userId: String,
        post: CommunityPost,
        authorName: String,
        authorAvatarKey: String,
        body: String
    ): Result<Unit> {
        val docPath = "posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val trimmed = body.trim()
            require(trimmed.isNotEmpty() && trimmed.length <= 500) {
                "Reply must be between 1 and 500 characters."
            }

            val postRef = db.collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document()
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to post.id,
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Community Member" }.take(50),
                    "authorAvatarKey" to authorAvatarKey.ifBlank { AvatarOption.CRESCENT.key },
                    "visibility" to post.visibility,
                    "body" to trimmed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (post.visibility == "community") {
                batch.update(
                    postRef,
                    mapOf(
                        "commentCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(
        userId: String,
        post: CommunityPost,
        commentId: String
    ): Result<Unit> {
        val docPath = "posts/${post.id}/comments/$commentId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val postRef = db.collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document(commentId)
            val batch = db.batch()
            batch.delete(commentRef)
            if (post.visibility == "community" && post.commentCount > 0) {
                batch.update(
                    postRef,
                    mapOf(
                        "commentCount" to FieldValue.increment(-1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createCircleAndJoin(
        userId: String,
        name: String,
        arabicSubtitle: String?,
        description: String,
        topic: CircleTopic,
        coverKey: String = "lantern"
    ): Result<Unit> {
        var docPath = "circles"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanName = name.trim()
            val cleanDesc = description.trim()
            require(cleanName.length in 2..60) { "Circle name must be 2 to 60 characters." }
            require(cleanDesc.isNotEmpty() && cleanDesc.length <= 300) {
                "Circle description must be 1 to 300 characters."
            }
            val cleanArabic = arabicSubtitle?.trim()?.take(60)?.takeIf { it.isNotEmpty() }

            val circleRef = db.collection("circles").document()
            docPath = circleRef.path
            val membershipRef = db.collection("users").document(uid)
                .collection("memberships").document(circleRef.id)

            val circlePayload = mapOf(
                "name" to cleanName,
                "arabicSubtitle" to cleanArabic,
                "description" to cleanDesc,
                "topic" to topic.name,
                "visibility" to "public",
                "creatorId" to uid,
                "memberCount" to 1L,
                "coverKey" to coverKey.ifBlank { "lantern" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val membershipPayload = mapOf(
                "userId" to uid,
                "circleId" to circleRef.id,
                "circleName" to cleanName,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(circleRef, circlePayload)
            batch.set(membershipRef, membershipPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCircleMembership(
        userId: String,
        circle: FaithCircle,
        currentlyMember: Boolean
    ): Result<Unit> {
        val docPath = "circles/${circle.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(circle.id.isNotBlank()) { "Circle ID required" }

            val circleRef = db.collection("circles").document(circle.id)
            val membershipRef = db.collection("users").document(uid)
                .collection("memberships").document(circle.id)
            val batch = db.batch()
            if (currentlyMember) {
                batch.delete(membershipRef)
                batch.update(
                    circleRef,
                    mapOf(
                        "memberCount" to FieldValue.increment(-1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    membershipRef,
                    mapOf(
                        "userId" to uid,
                        "circleId" to circle.id,
                        "circleName" to circle.name.take(60),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    circleRef,
                    mapOf(
                        "memberCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDhikrCount(userId: String, delta: Long): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(delta > 0L) { "Dhikr increment must be positive" }
            db.collection("users").document(uid).update(
                mapOf(
                    "dhikrCount" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        handle: String,
        bio: String,
        city: String,
        avatarKey: String,
        dailyGoal: Long
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanName = displayName.trim()
            val cleanHandle = handle.trim().replace(" ", "_")
            require(cleanName.length in 1..50) { "Display name must be 1 to 50 characters." }
            require(cleanHandle.length in 2..30) { "Handle must be 2 to 30 characters." }
            require(dailyGoal in 1L..10000L) { "Daily goal must be between 1 and 10,000." }

            val cleanBio = bio.trim().take(220)
            val cleanCity = city.trim().take(60)
            val safeAvatar = avatarKey.ifBlank { AvatarOption.CRESCENT.key }

            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("publicProfiles").document(uid)

            val userUpdates = mapOf(
                "displayName" to cleanName,
                "handle" to cleanHandle,
                "bio" to cleanBio,
                "city" to cleanCity,
                "avatarKey" to safeAvatar,
                "dailyGoal" to dailyGoal,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val publicUpdates = mapOf(
                "displayName" to cleanName,
                "handle" to cleanHandle,
                "bio" to cleanBio,
                "avatarKey" to safeAvatar,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.update(userRef, userUpdates)
            batch.update(publicRef, publicUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}

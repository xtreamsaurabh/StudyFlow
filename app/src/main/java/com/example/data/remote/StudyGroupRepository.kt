package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StudyGroupRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Study Groups.")
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }

    fun observeMyGroups(userId: String): Flow<List<FsStudyGroup>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "studyGroups"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap -> snap.toObjects(FsStudyGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePublicGroups(): Flow<List<FsStudyGroup>> = flow {
        val uid = auth.currentUser?.uid ?: return@flow
        val path = "studyGroups"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap -> snap.toObjects(FsStudyGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGroupMembers(group: FsStudyGroup, userId: String): Flow<List<FsGroupMember>> = flow {
        if (group.id.isBlank() || userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "studyGroups/${group.id}/members"
        val query = if (group.visibility == "PUBLIC") {
            db.collection("studyGroups").document(group.id).collection("members")
                .whereEqualTo("groupVisibility", "PUBLIC")
        } else {
            db.collection("studyGroups").document(group.id).collection("members")
                .whereArrayContains("memberUids", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(FsGroupMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.todayMinutes }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGroupMessages(group: FsStudyGroup, userId: String): Flow<List<FsGroupMessage>> = flow {
        if (group.id.isBlank() || userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "studyGroups/${group.id}/messages"
        val query = if (group.visibility == "PUBLIC") {
            db.collection("studyGroups").document(group.id).collection("messages")
                .whereEqualTo("groupVisibility", "PUBLIC")
        } else {
            db.collection("studyGroups").document(group.id).collection("messages")
                .whereArrayContains("memberUids", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(FsGroupMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createGroup(
        name: String,
        description: String,
        educationLevel: String,
        classOrBoard: String,
        subjectTag: String,
        examTag: String,
        visibility: String,
        dailyTargetMinutes: Int,
        creatorDisplayName: String
    ): Result<String> {
        val groupId = "grp_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "studyGroups/$groupId"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.length >= 2) { "Group name must be at least 2 characters." }
            val vis = if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC"
            val code = generateInviteCode()
            val payload = mapOf(
                "name" to cleanName,
                "description" to description.trim().take(500),
                "creatorId" to uid,
                "educationLevel" to educationLevel.take(60),
                "classOrBoard" to classOrBoard.take(80),
                "subjectTag" to subjectTag.take(80),
                "examTag" to examTag.take(80),
                "inviteCode" to code,
                "visibility" to vis,
                "dailyTargetMinutes" to dailyTargetMinutes.coerceIn(15, 1200).toLong(),
                "memberUids" to listOf(uid),
                "memberCount" to 1L,
                "announcement" to "Welcome to $cleanName! Stay consistent and support each other.",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("studyGroups").document(groupId).set(payload).await()

            // Register invite code lookup
            db.collection("groupInvites").document(code).set(
                mapOf(
                    "groupId" to groupId,
                    "groupName" to cleanName,
                    "creatorId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Add creator as first member
            db.collection("studyGroups").document(groupId)
                .collection("members").document(uid)
                .set(
                    mapOf(
                        "groupId" to groupId,
                        "userId" to uid,
                        "displayName" to creatorDisplayName.trim().ifBlank { "Student" }.take(80),
                        "groupVisibility" to vis,
                        "memberUids" to listOf(uid),
                        "todayMinutes" to 0L,
                        "totalMinutes" to 0L,
                        "attendanceDays" to 0L,
                        "lastCheckInDate" to "",
                        "role" to "CREATOR",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinGroup(group: FsStudyGroup, displayName: String, todayMinutes: Int, totalMinutes: Int): Result<Unit> {
        val path = "studyGroups/${group.id}"
        return try {
            val uid = requireUserId()
            if (uid in group.memberUids) return Result.success(Unit)
            val newMembers = (group.memberUids + uid).distinct().take(50)
            db.collection("studyGroups").document(group.id).update(
                mapOf(
                    "memberUids" to newMembers,
                    "memberCount" to newMembers.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("studyGroups").document(group.id)
                .collection("members").document(uid)
                .set(
                    mapOf(
                        "groupId" to group.id,
                        "userId" to uid,
                        "displayName" to displayName.trim().ifBlank { "Student" }.take(80),
                        "groupVisibility" to group.visibility,
                        "memberUids" to newMembers,
                        "todayMinutes" to todayMinutes.coerceIn(0, 1440).toLong(),
                        "totalMinutes" to totalMinutes.coerceAtLeast(0).toLong(),
                        "attendanceDays" to 1L,
                        "lastCheckInDate" to "",
                        "role" to "MEMBER",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinByInviteCode(
        code: String,
        displayName: String,
        todayMinutes: Int,
        totalMinutes: Int
    ): Result<String> {
        val cleanCode = code.trim().uppercase()
        val invitePath = "groupInvites/$cleanCode"
        return try {
            val uid = requireUserId()
            require(cleanCode.matches(Regex("^[A-Z0-9]{4,16}$"))) { "Please enter a valid invite code." }
            val inviteSnap = db.collection("groupInvites").document(cleanCode).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("No study group found for code $cleanCode."))
            }
            val groupId = inviteSnap.getString("groupId")
                ?: return Result.failure(IllegalStateException("Invalid invite record."))
            val groupName = inviteSnap.getString("groupName") ?: "Study Group"

            // Join the group via Action 2 update (or fetch if already accessible)
            val groupRef = db.collection("studyGroups").document(groupId)
            val existingGroup = try {
                groupRef.get().await().toObject(FsStudyGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } catch (_: Exception) {
                null
            }
            if (existingGroup != null) {
                joinGroup(existingGroup, displayName, todayMinutes, totalMinutes).getOrThrow()
            } else {
                // Private group where we aren't a member yet: arrayUnion + increment!
                groupRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "memberCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val joinedGroup = groupRef.get().await()
                    .toObject(FsStudyGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val membersList = joinedGroup?.memberUids ?: listOf(uid)
                val vis = joinedGroup?.visibility ?: "PRIVATE"
                groupRef.collection("members").document(uid).set(
                    mapOf(
                        "groupId" to groupId,
                        "userId" to uid,
                        "displayName" to displayName.trim().ifBlank { "Student" }.take(80),
                        "groupVisibility" to vis,
                        "memberUids" to membersList,
                        "todayMinutes" to todayMinutes.coerceIn(0, 1440).toLong(),
                        "totalMinutes" to totalMinutes.coerceAtLeast(0).toLong(),
                        "attendanceDays" to 1L,
                        "lastCheckInDate" to "",
                        "role" to "MEMBER",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(groupName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, invitePath)
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(group: FsStudyGroup): Result<Unit> {
        val path = "studyGroups/${group.id}"
        return try {
            val uid = requireUserId()
            if (group.creatorId == uid) {
                return Result.failure(IllegalStateException("Group creators can delete the group instead of leaving."))
            }
            val remaining = group.memberUids.filter { it != uid }
            db.collection("studyGroups").document(group.id).update(
                mapOf(
                    "memberUids" to remaining,
                    "memberCount" to remaining.size.toLong().coerceAtLeast(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("studyGroups").document(group.id).collection("members").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun checkInAttendance(
        group: FsStudyGroup,
        displayName: String,
        todayMinutes: Int,
        totalMinutes: Int,
        dateKey: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val path = "studyGroups/${group.id}/members/$uid"
        return try {
            val docRef = db.collection("studyGroups").document(group.id).collection("members").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val prevDate = snap.getString("lastCheckInDate").orEmpty()
                val prevDays = snap.getLong("attendanceDays") ?: 0L
                val newDays = if (prevDate == dateKey) prevDays else prevDays + 1L
                docRef.update(
                    mapOf(
                        "displayName" to displayName.trim().ifBlank { "Student" }.take(80),
                        "memberUids" to group.memberUids.take(50),
                        "todayMinutes" to todayMinutes.coerceIn(0, 1440).toLong(),
                        "totalMinutes" to totalMinutes.coerceAtLeast(0).toLong(),
                        "attendanceDays" to newDays,
                        "lastCheckInDate" to dateKey.take(16),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "groupId" to group.id,
                        "userId" to uid,
                        "displayName" to displayName.trim().ifBlank { "Student" }.take(80),
                        "groupVisibility" to group.visibility,
                        "memberUids" to group.memberUids.take(50),
                        "todayMinutes" to todayMinutes.coerceIn(0, 1440).toLong(),
                        "totalMinutes" to totalMinutes.coerceAtLeast(0).toLong(),
                        "attendanceDays" to 1L,
                        "lastCheckInDate" to dateKey.take(16),
                        "role" to if (group.creatorId == uid) "CREATOR" else "MEMBER",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateAnnouncement(group: FsStudyGroup, announcement: String): Result<Unit> {
        val path = "studyGroups/${group.id}"
        return try {
            val uid = requireUserId()
            check(group.creatorId == uid) { "Only the group creator can update announcements." }
            db.collection("studyGroups").document(group.id).update(
                mapOf(
                    "announcement" to announcement.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(group: FsStudyGroup, senderName: String, text: String): Result<Unit> {
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "studyGroups/${group.id}/messages/$msgId"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Message cannot be empty." }
            db.collection("studyGroups").document(group.id)
                .collection("messages").document(msgId)
                .set(
                    mapOf(
                        "groupId" to group.id,
                        "senderId" to uid,
                        "senderName" to senderName.trim().ifBlank { "Student" }.take(80),
                        "groupVisibility" to group.visibility,
                        "memberUids" to group.memberUids.take(50),
                        "text" to cleanText,
                        "flagged" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun flagMessage(groupId: String, messageId: String): Result<Unit> {
        val path = "studyGroups/$groupId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("studyGroups").document(groupId)
                .collection("messages").document(messageId)
                .update(mapOf("flagged" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}

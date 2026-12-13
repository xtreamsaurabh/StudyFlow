package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.ChapterEntity
import com.example.data.local.ExamGoalEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.StudyFlowDatabase
import com.example.data.local.StudyNoteEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.TimetableSlotEntity
import com.example.data.local.UserProfileEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val SYNC_TAG = "StudyFlowSyncRepo"

class StudyFlowSyncRepository(
    private val db: FirebaseFirestore,
    private val room: StudyFlowDatabase,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        room = StudyFlowDatabase.getInstance(context.applicationContext)
    )

    private val activeListeners = mutableListOf<ListenerRegistration>()
    private val _syncStatus = MutableStateFlow("Synced")
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    private val _profileSyncedFromCloud = MutableStateFlow(false)
    val profileSyncedFromCloud: StateFlow<Boolean> = _profileSyncedFromCloud.asStateFlow()

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun newValidId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    // --- ROOM OBSERVABLES (OFFLINE-FIRST) ---

    fun observeProfile(userId: String): Flow<UserProfileEntity?> = room.userProfileDao().observeProfile(userId)
    fun observeSubjects(userId: String): Flow<List<SubjectEntity>> = room.subjectDao().observeSubjects(userId)
    fun observeChapters(userId: String): Flow<List<ChapterEntity>> = room.chapterDao().observeChapters(userId)
    fun observeSessions(userId: String): Flow<List<StudySessionEntity>> = room.studySessionDao().observeSessions(userId)
    fun observeTasks(userId: String): Flow<List<StudyTaskEntity>> = room.studyTaskDao().observeTasks(userId)
    fun observeTimetable(userId: String): Flow<List<TimetableSlotEntity>> = room.timetableDao().observeSlots(userId)
    fun observeNotes(userId: String): Flow<List<StudyNoteEntity>> = room.studyNoteDao().observeNotes(userId)
    fun observeExamGoals(userId: String): Flow<List<ExamGoalEntity>> = room.examGoalDao().observeExamGoals(userId)
    fun observeQuizAttempts(userId: String): Flow<List<QuizAttemptEntity>> = room.quizAttemptDao().observeAttempts(userId)

    // --- CLOUD SNAPSHOT SYNC INTO ROOM ---

    fun startCloudSync(userId: String, scope: CoroutineScope) {
        stopCloudSync()
        if (userId.isBlank() || auth.currentUser?.uid != userId) return
        _syncStatus.value = "Syncing..."

        val userDocRef = db.collection("users").document(userId)

        activeListeners += userDocRef.addSnapshotListener { snap, err ->
            if (err != null) {
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(err, OperationType.GET, userDocRef.path)
                    _syncStatus.value = "Offline mode"
                }
                _profileSyncedFromCloud.value = true
                return@addSnapshotListener
            }
            if (snap != null && snap.exists()) {
                val fs = snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (fs != null) {
                    scope.launch(Dispatchers.IO) {
                        room.userProfileDao().upsert(
                            UserProfileEntity(
                                userId = userId,
                                displayName = fs.displayName,
                                educationLevel = fs.educationLevel,
                                classOrCourse = fs.classOrCourse,
                                board = fs.board,
                                stream = fs.stream,
                                degreeCourse = fs.degreeCourse,
                                semester = fs.semester,
                                targetExams = fs.targetExams,
                                targetExamYear = fs.targetExamYear,
                                dailyGoalMinutes = fs.dailyGoalMinutes.toInt(),
                                language = fs.language,
                                studySchedule = fs.studySchedule,
                                weakSubjects = fs.weakSubjects,
                                strongSubjects = fs.strongSubjects,
                                darkTheme = fs.darkTheme,
                                notificationsEnabled = fs.notificationsEnabled,
                                aiDataPermission = fs.aiDataPermission,
                                pomodoroWorkMinutes = fs.pomodoroWorkMinutes.toInt(),
                                pomodoroBreakMinutes = fs.pomodoroBreakMinutes.toInt(),
                                onboardingCompleted = fs.onboardingCompleted,
                                publicProfileEnabled = fs.publicProfileEnabled,
                                updatedAtMillis = fs.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
            _profileSyncedFromCloud.value = true
            _syncStatus.value = "Synced"
        }

        // Subjects listener
        activeListeners += userDocRef.collection("subjects").addSnapshotListener { snap, err ->
            if (err != null) {
                if (auth.currentUser?.uid == userId) handleFirestoreError(err, OperationType.LIST, "users/$userId/subjects")
                return@addSnapshotListener
            }
            val list = snap?.toObjects(FsSubject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty()
            scope.launch(Dispatchers.IO) {
                room.subjectDao().upsertAll(list.map {
                    SubjectEntity(
                        id = it.id,
                        userId = userId,
                        name = it.name,
                        examTag = it.examTag,
                        colorHex = it.colorHex,
                        targetHours = it.targetHours.toInt(),
                        customSubject = it.customSubject,
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                })
            }
        }

        // Chapters listener
        activeListeners += userDocRef.collection("chapters").addSnapshotListener { snap, err ->
            if (err != null) {
                if (auth.currentUser?.uid == userId) handleFirestoreError(err, OperationType.LIST, "users/$userId/chapters")
                return@addSnapshotListener
            }
            val list = snap?.toObjects(FsChapter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty()
            scope.launch(Dispatchers.IO) {
                room.chapterDao().upsertAll(list.map {
                    ChapterEntity(
                        id = it.id,
                        userId = userId,
                        subjectId = it.subjectId,
                        examTag = it.examTag,
                        title = it.title,
                        syllabusSource = it.syllabusSource,
                        academicYear = it.academicYear,
                        status = it.status,
                        completionPercent = it.completionPercent.toInt(),
                        practiceCount = it.practiceCount.toInt(),
                        revisionCount = it.revisionCount.toInt(),
                        notesSummary = it.notesSummary,
                        topics = it.topics,
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                })
            }
        }

        // Sessions listener
        activeListeners += userDocRef.collection("sessions").addSnapshotListener { snap, err ->
            if (err != null) {
                if (auth.currentUser?.uid == userId) handleFirestoreError(err, OperationType.LIST, "users/$userId/sessions")
                return@addSnapshotListener
            }
            val list = snap?.toObjects(FsStudySession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty()
            scope.launch(Dispatchers.IO) {
                room.studySessionDao().upsertAll(list.map {
                    StudySessionEntity(
                        id = it.id,
                        userId = userId,
                        subjectId = it.subjectId,
                        subjectName = it.subjectName,
                        chapterName = it.chapterName,
                        topicName = it.topicName,
                        studyMode = it.studyMode,
                        startTimeMillis = it.startTimeMillis,
                        endTimeMillis = it.endTimeMillis,
                        durationSeconds = it.durationSeconds,
                        pausedSeconds = it.pausedSeconds,
                        goalMinutes = it.goalMinutes.toInt(),
                        dateKey = it.dateKey,
                        manualEntry = it.manualEntry,
                        pomodoroCount = it.pomodoroCount.toInt(),
                        notes = it.notes,
                        syncedToCloud = true
                    )
                })
            }
        }

        // Tasks listener
        activeListeners += userDocRef.collection("tasks").addSnapshotListener { snap, err ->
            if (err != null) {
                if (auth.currentUser?.uid == userId) handleFirestoreError(err, OperationType.LIST, "users/$userId/tasks")
                return@addSnapshotListener
            }
            val list = snap?.toObjects(FsStudyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty()
            scope.launch(Dispatchers.IO) {
                room.studyTaskDao().upsertAll(list.map {
                    StudyTaskEntity(
                        id = it.id,
                        userId = userId,
                        title = it.title,
                        description = it.description,
                        taskType = it.taskType,
                        subjectId = it.subjectId,
                        subjectName = it.subjectName,
                        examTag = it.examTag,
                        priority = it.priority,
                        dueDateMillis = it.dueDateMillis,
                        completed = it.completed,
                        reminderEnabled = it.reminderEnabled,
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                })
            }
        }

        // Timetable listener
        activeListeners += userDocRef.collection("timetable").addSnapshotListener { snap, err ->
            if (err != null) {
                if (auth.currentUser?.uid == userId) handleFirestoreError(err, OperationType.LIST, "users/$userId/timetable")
                return@addSnapshotListener
            }
            val list = snap?.toObjects(FsTimetableSlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty()
            scope.launch(Dispatchers.IO) {
                room.timetableDao().upsertAll(list.map {
                    TimetableSlotEntity(
                        id = it.id,
                        userId = userId,
                        title = it.title,
                        slotType = it.slotType,
                        subjectName = it.subjectName,
                        examTag = it.examTag,
                        dayOfWeek = it.dayOfWeek.toInt(),
                        startMinuteOfDay = it.startMinuteOfDay.toInt(),
                        endMinuteOfDay = it.endMinuteOfDay.toInt(),
                        repeatWeekly = it.repeatWeekly,
                        reminderEnabled = it.reminderEnabled,
                        colorHex = it.colorHex,
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                })
            }
        }

        // Notes listener
        activeListeners += userDocRef.collection("notes").addSnapshotListener { snap, err ->
            if (err != null) {
                if (auth.currentUser?.uid == userId) handleFirestoreError(err, OperationType.LIST, "users/$userId/notes")
                return@addSnapshotListener
            }
            val list = snap?.toObjects(FsStudyNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty()
            scope.launch(Dispatchers.IO) {
                room.studyNoteDao().upsertAll(list.map {
                    StudyNoteEntity(
                        id = it.id,
                        userId = userId,
                        title = it.title,
                        content = it.content,
                        subjectName = it.subjectName,
                        chapterName = it.chapterName,
                        noteType = it.noteType,
                        tags = it.tags,
                        pinned = it.pinned,
                        imageUri = it.imageUri,
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                })
            }
        }

        // Exams listener
        activeListeners += userDocRef.collection("exams").addSnapshotListener { snap, err ->
            if (err != null) {
                if (auth.currentUser?.uid == userId) handleFirestoreError(err, OperationType.LIST, "users/$userId/exams")
                return@addSnapshotListener
            }
            val list = snap?.toObjects(FsExamGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty()
            scope.launch(Dispatchers.IO) {
                room.examGoalDao().upsertAll(list.map {
                    ExamGoalEntity(
                        id = it.id,
                        userId = userId,
                        examName = it.examName,
                        targetYear = it.targetYear,
                        syllabusSource = it.syllabusSource,
                        academicYear = it.academicYear,
                        subjects = it.subjects,
                        mockTestsTaken = it.mockTestsTaken.toInt(),
                        avgMockScore = it.avgMockScore.toInt(),
                        pyqSolved = it.pyqSolved.toInt(),
                        pyqTotal = it.pyqTotal.toInt(),
                        customExam = it.customExam,
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                })
            }
        }

        // Quizzes listener
        activeListeners += userDocRef.collection("quizzes").addSnapshotListener { snap, err ->
            if (err != null) {
                if (auth.currentUser?.uid == userId) handleFirestoreError(err, OperationType.LIST, "users/$userId/quizzes")
                return@addSnapshotListener
            }
            val list = snap?.toObjects(FsQuizAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty()
            scope.launch(Dispatchers.IO) {
                room.quizAttemptDao().upsertAll(list.map {
                    QuizAttemptEntity(
                        id = it.id,
                        userId = userId,
                        title = it.title,
                        subjectName = it.subjectName,
                        chapterName = it.chapterName,
                        topicName = it.topicName,
                        totalQuestions = it.totalQuestions.toInt(),
                        correctAnswers = it.correctAnswers.toInt(),
                        incorrectAnswers = it.incorrectAnswers.toInt(),
                        accuracyPercent = it.accuracyPercent.toInt(),
                        timeTakenSeconds = it.timeTakenSeconds.toInt(),
                        aiGenerated = it.aiGenerated,
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                })
            }
        }
    }

    fun stopCloudSync() {
        activeListeners.forEach { it.remove() }
        activeListeners.clear()
    }

    // --- PROFILE SAVE (OFFLINE-FIRST + FIRESTORE) ---

    suspend fun saveProfile(profile: UserProfileEntity): Result<Unit> {
        val path = "users/${profile.userId}"
        room.userProfileDao().upsert(profile)
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Cross-user write blocked." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val updateFields = mutableMapOf<String, Any>(
                "displayName" to profile.displayName.trim().ifBlank { "Student" }.take(80),
                "educationLevel" to profile.educationLevel.take(60),
                "classOrCourse" to profile.classOrCourse.take(80),
                "board" to profile.board.take(80),
                "stream" to profile.stream.take(80),
                "degreeCourse" to profile.degreeCourse.take(100),
                "semester" to profile.semester.take(40),
                "targetExams" to profile.targetExams.take(25),
                "targetExamYear" to profile.targetExamYear.take(20),
                "dailyGoalMinutes" to profile.dailyGoalMinutes.coerceIn(15, 1200).toLong(),
                "language" to if (profile.language == "hi") "hi" else "en",
                "studySchedule" to profile.studySchedule.take(100),
                "weakSubjects" to profile.weakSubjects.take(25),
                "strongSubjects" to profile.strongSubjects.take(25),
                "darkTheme" to profile.darkTheme,
                "notificationsEnabled" to profile.notificationsEnabled,
                "aiDataPermission" to profile.aiDataPermission,
                "pomodoroWorkMinutes" to profile.pomodoroWorkMinutes.coerceIn(5, 180).toLong(),
                "pomodoroBreakMinutes" to profile.pomodoroBreakMinutes.coerceIn(1, 60).toLong(),
                "onboardingCompleted" to profile.onboardingCompleted,
                "publicProfileEnabled" to profile.publicProfileEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(updateFields).await()
            } else {
                updateFields["userId"] = uid
                updateFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(updateFields).await()
            }
            _syncStatus.value = "Synced"
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            _syncStatus.value = "Saved offline"
            Result.failure(e)
        }
    }

    // --- SUBJECTS ---

    suspend fun saveSubject(subject: SubjectEntity): Result<Unit> {
        val path = "users/${subject.userId}/subjects/${subject.id}"
        room.subjectDao().upsert(subject)
        return try {
            val uid = requireUserId()
            check(uid == subject.userId)
            val docRef = db.collection("users").document(uid).collection("subjects").document(subject.id)
            val existing = docRef.get().await()
            val data = mutableMapOf<String, Any>(
                "name" to subject.name.trim().take(100),
                "examTag" to subject.examTag.take(80),
                "colorHex" to subject.colorHex.take(16),
                "targetHours" to subject.targetHours.coerceIn(0, 5000).toLong(),
                "customSubject" to subject.customSubject,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(data).await()
            } else {
                data["userId"] = uid
                data["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(userId: String, subjectId: String): Result<Unit> {
        val path = "users/$userId/subjects/$subjectId"
        room.subjectDao().deleteById(subjectId, userId)
        room.chapterDao().deleteBySubject(subjectId, userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("subjects").document(subjectId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CHAPTERS ---

    suspend fun saveChapter(chapter: ChapterEntity): Result<Unit> {
        val path = "users/${chapter.userId}/chapters/${chapter.id}"
        room.chapterDao().upsert(chapter)
        return try {
            val uid = requireUserId()
            check(uid == chapter.userId)
            val docRef = db.collection("users").document(uid).collection("chapters").document(chapter.id)
            val existing = docRef.get().await()
            val validStatus = if (chapter.status in listOf("NOT_STARTED", "IN_PROGRESS", "COMPLETED", "NEEDS_REVISION")) {
                chapter.status
            } else "NOT_STARTED"
            val data = mutableMapOf<String, Any>(
                "subjectId" to chapter.subjectId.take(128),
                "examTag" to chapter.examTag.take(80),
                "title" to chapter.title.trim().take(150),
                "syllabusSource" to chapter.syllabusSource.take(120),
                "academicYear" to chapter.academicYear.take(30),
                "status" to validStatus,
                "completionPercent" to chapter.completionPercent.coerceIn(0, 100).toLong(),
                "practiceCount" to chapter.practiceCount.coerceIn(0, 100000).toLong(),
                "revisionCount" to chapter.revisionCount.coerceIn(0, 1000).toLong(),
                "notesSummary" to chapter.notesSummary.take(2000),
                "topics" to chapter.topics.take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(data).await()
            } else {
                data["userId"] = uid
                data["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChapter(userId: String, chapterId: String): Result<Unit> {
        val path = "users/$userId/chapters/$chapterId"
        room.chapterDao().deleteById(chapterId, userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("chapters").document(chapterId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- STUDY SESSIONS (DEDUPED BY UNIQUE SESSION ID) ---

    suspend fun saveSession(session: StudySessionEntity): Result<Unit> {
        // Prevent duplicate session writes if already saved
        val existingLocal = room.studySessionDao().getById(session.id)
        if (existingLocal != null && existingLocal.syncedToCloud) {
            return Result.success(Unit)
        }
        val safeDuration = session.durationSeconds.coerceIn(1L, 86400L)
        val safeEnd = maxOf(session.endTimeMillis, session.startTimeMillis)
        val normalized = session.copy(durationSeconds = safeDuration, endTimeMillis = safeEnd)
        room.studySessionDao().upsert(normalized)

        val path = "users/${normalized.userId}/sessions/${normalized.id}"
        return try {
            val uid = requireUserId()
            check(uid == normalized.userId)
            val docRef = db.collection("users").document(uid).collection("sessions").document(normalized.id)
            val payload = mapOf(
                "userId" to uid,
                "subjectId" to normalized.subjectId.ifBlank { "general" }.take(128),
                "subjectName" to normalized.subjectName.ifBlank { "General Study" }.take(100),
                "chapterName" to normalized.chapterName.take(150),
                "topicName" to normalized.topicName.take(150),
                "studyMode" to normalized.studyMode.ifBlank { "Self Study" }.take(50),
                "startTimeMillis" to normalized.startTimeMillis.coerceAtLeast(0L),
                "endTimeMillis" to normalized.endTimeMillis,
                "durationSeconds" to normalized.durationSeconds,
                "pausedSeconds" to normalized.pausedSeconds.coerceIn(0L, 86400L),
                "goalMinutes" to normalized.goalMinutes.coerceIn(0, 1440).toLong(),
                "dateKey" to normalized.dateKey.take(10),
                "manualEntry" to normalized.manualEntry,
                "pomodoroCount" to normalized.pomodoroCount.coerceIn(0, 100).toLong(),
                "notes" to normalized.notes.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            room.studySessionDao().upsert(normalized.copy(syncedToCloud = true))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        val path = "users/$userId/sessions/$sessionId"
        room.studySessionDao().deleteById(sessionId, userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("sessions").document(sessionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- TASKS & HOMEWORK ---

    suspend fun saveTask(task: StudyTaskEntity): Result<Unit> {
        val path = "users/${task.userId}/tasks/${task.id}"
        room.studyTaskDao().upsert(task)
        return try {
            val uid = requireUserId()
            check(uid == task.userId)
            val docRef = db.collection("users").document(uid).collection("tasks").document(task.id)
            val existing = docRef.get().await()
            val validPriority = if (task.priority in listOf("LOW", "MEDIUM", "HIGH", "URGENT")) task.priority else "MEDIUM"
            val data = mutableMapOf<String, Any>(
                "title" to task.title.trim().take(160),
                "description" to task.description.take(1500),
                "taskType" to task.taskType.ifBlank { "Homework" }.take(50),
                "subjectId" to task.subjectId.take(128),
                "subjectName" to task.subjectName.take(100),
                "examTag" to task.examTag.take(80),
                "priority" to validPriority,
                "dueDateMillis" to task.dueDateMillis.coerceAtLeast(0L),
                "completed" to task.completed,
                "reminderEnabled" to task.reminderEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(data).await()
            } else {
                data["userId"] = uid
                data["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val path = "users/$userId/tasks/$taskId"
        room.studyTaskDao().deleteById(taskId, userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- TIMETABLE ---

    suspend fun saveTimetableSlot(slot: TimetableSlotEntity): Result<Unit> {
        val path = "users/${slot.userId}/timetable/${slot.id}"
        val safeStart = slot.startMinuteOfDay.coerceIn(0, 1438)
        val safeEnd = slot.endMinuteOfDay.coerceIn(safeStart + 1, 1440)
        val normalized = slot.copy(startMinuteOfDay = safeStart, endMinuteOfDay = safeEnd)
        room.timetableDao().upsert(normalized)
        return try {
            val uid = requireUserId()
            check(uid == normalized.userId)
            val docRef = db.collection("users").document(uid).collection("timetable").document(normalized.id)
            val existing = docRef.get().await()
            val data = mutableMapOf<String, Any>(
                "title" to normalized.title.trim().take(120),
                "slotType" to normalized.slotType.ifBlank { "STUDY" }.take(40),
                "subjectName" to normalized.subjectName.take(100),
                "examTag" to normalized.examTag.take(80),
                "dayOfWeek" to normalized.dayOfWeek.coerceIn(0, 7).toLong(),
                "startMinuteOfDay" to normalized.startMinuteOfDay.toLong(),
                "endMinuteOfDay" to normalized.endMinuteOfDay.toLong(),
                "repeatWeekly" to normalized.repeatWeekly,
                "reminderEnabled" to normalized.reminderEnabled,
                "colorHex" to normalized.colorHex.take(16),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(data).await()
            } else {
                data["userId"] = uid
                data["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTimetableSlot(userId: String, slotId: String): Result<Unit> {
        val path = "users/$userId/timetable/$slotId"
        room.timetableDao().deleteById(slotId, userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("timetable").document(slotId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- NOTES ---

    suspend fun saveNote(note: StudyNoteEntity): Result<Unit> {
        val path = "users/${note.userId}/notes/${note.id}"
        room.studyNoteDao().upsert(note)
        return try {
            val uid = requireUserId()
            check(uid == note.userId)
            val docRef = db.collection("users").document(uid).collection("notes").document(note.id)
            val existing = docRef.get().await()
            val data = mutableMapOf<String, Any>(
                "title" to note.title.trim().take(160),
                "content" to note.content.take(20000),
                "subjectName" to note.subjectName.ifBlank { "General" }.take(100),
                "chapterName" to note.chapterName.take(150),
                "noteType" to note.noteType.ifBlank { "PERSONAL" }.take(40),
                "tags" to note.tags.take(10),
                "pinned" to note.pinned,
                "imageUri" to note.imageUri.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(data).await()
            } else {
                data["userId"] = uid
                data["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(userId: String, noteId: String): Result<Unit> {
        val path = "users/$userId/notes/$noteId"
        room.studyNoteDao().deleteById(noteId, userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("notes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- EXAM GOALS ---

    suspend fun saveExamGoal(goal: ExamGoalEntity): Result<Unit> {
        val path = "users/${goal.userId}/exams/${goal.id}"
        room.examGoalDao().upsert(goal)
        return try {
            val uid = requireUserId()
            check(uid == goal.userId)
            val docRef = db.collection("users").document(uid).collection("exams").document(goal.id)
            val existing = docRef.get().await()
            val data = mutableMapOf<String, Any>(
                "examName" to goal.examName.trim().take(100),
                "targetYear" to goal.targetYear.take(20),
                "syllabusSource" to goal.syllabusSource.take(120),
                "academicYear" to goal.academicYear.take(30),
                "subjects" to goal.subjects.take(20),
                "mockTestsTaken" to goal.mockTestsTaken.coerceIn(0, 10000).toLong(),
                "avgMockScore" to goal.avgMockScore.coerceIn(0, 100).toLong(),
                "pyqSolved" to goal.pyqSolved.coerceIn(0, 100000).toLong(),
                "pyqTotal" to goal.pyqTotal.coerceIn(0, 100000).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(data).await()
            } else {
                data["userId"] = uid
                data["customExam"] = goal.customExam
                data["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExamGoal(userId: String, examId: String): Result<Unit> {
        val path = "users/$userId/exams/$examId"
        room.examGoalDao().deleteById(examId, userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("exams").document(examId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- QUIZ ATTEMPTS ---

    suspend fun saveQuizAttempt(attempt: QuizAttemptEntity): Result<Unit> {
        val path = "users/${attempt.userId}/quizzes/${attempt.id}"
        room.quizAttemptDao().upsert(attempt)
        return try {
            val uid = requireUserId()
            check(uid == attempt.userId)
            val total = attempt.totalQuestions.coerceIn(1, 200)
            val correct = attempt.correctAnswers.coerceIn(0, total)
            val incorrect = attempt.incorrectAnswers.coerceIn(0, total)
            val payload = mapOf(
                "userId" to uid,
                "title" to attempt.title.trim().take(160),
                "subjectName" to attempt.subjectName.ifBlank { "General" }.take(100),
                "chapterName" to attempt.chapterName.take(150),
                "topicName" to attempt.topicName.take(150),
                "totalQuestions" to total.toLong(),
                "correctAnswers" to correct.toLong(),
                "incorrectAnswers" to incorrect.toLong(),
                "accuracyPercent" to attempt.accuracyPercent.coerceIn(0, 100).toLong(),
                "timeTakenSeconds" to attempt.timeTakenSeconds.coerceIn(0, 86400).toLong(),
                "aiGenerated" to attempt.aiGenerated,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("quizzes").document(attempt.id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- DATA EXPORT & ACCOUNT DELETION ---

    suspend fun exportUserDataJson(
        profile: UserProfileEntity?,
        subjects: List<SubjectEntity>,
        sessions: List<StudySessionEntity>,
        tasks: List<StudyTaskEntity>,
        notes: List<StudyNoteEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "StudyFlow")
        root.put("exportedAtMillis", System.currentTimeMillis())
        profile?.let {
            root.put("profile", JSONObject().apply {
                put("displayName", it.displayName)
                put("educationLevel", it.educationLevel)
                put("classOrCourse", it.classOrCourse)
                put("board", it.board)
                put("stream", it.stream)
                put("targetExams", JSONArray(it.targetExams))
                put("dailyGoalMinutes", it.dailyGoalMinutes)
            })
        }
        root.put("subjectsCount", subjects.size)
        root.put("sessionsCount", sessions.size)
        root.put("totalStudySeconds", sessions.sumOf { it.durationSeconds })
        root.put("tasksCount", tasks.size)
        root.put("notesCount", notes.size)
        return root.toString(2)
    }

    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        stopCloudSync()
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            val subCollections = listOf("subjects", "chapters", "sessions", "tasks", "timetable", "notes", "exams", "quizzes")
            for (sub in subCollections) {
                val docs = userRef.collection(sub).get().await()
                for (doc in docs.documents) {
                    doc.reference.delete().await()
                }
            }
            userRef.delete().await()

            room.userProfileDao().deleteForUser(userId)
            room.subjectDao().deleteForUser(userId)
            room.chapterDao().deleteForUser(userId)
            room.studySessionDao().deleteForUser(userId)
            room.studyTaskDao().deleteForUser(userId)
            room.timetableDao().deleteForUser(userId)
            room.studyNoteDao().deleteForUser(userId)
            room.examGoalDao().deleteForUser(userId)
            room.quizAttemptDao().deleteForUser(userId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(SYNC_TAG, "Failed to delete user data", e)
            handleFirestoreError(e, OperationType.DELETE, "users/$userId")
            Result.failure(e)
        }
    }
}

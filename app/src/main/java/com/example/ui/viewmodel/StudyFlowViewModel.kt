package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeneratedQuizPayload
import com.example.data.ai.StudyFlowAiRepository
import com.example.data.catalog.EducationCatalog
import com.example.data.local.ActiveTimerSnapshot
import com.example.data.local.ChapterEntity
import com.example.data.local.ExamGoalEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.TimerPrefsStore
import com.example.data.local.TimetableSlotEntity
import com.example.data.local.UserProfileEntity
import com.example.data.remote.FsGroupMember
import com.example.data.remote.FsGroupMessage
import com.example.data.remote.FsStudyGroup
import com.example.data.remote.StudyFlowSyncRepository
import com.example.data.remote.StudyGroupRepository
import com.example.service.StudyTimerService
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "StudyFlowVM"

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

sealed interface AiGenerationState {
    data object Idle : AiGenerationState
    data object Loading : AiGenerationState
    data class Streaming(val partialText: String) : AiGenerationState
    data class Error(val message: String) : AiGenerationState
}

sealed interface QuizGeneratorState {
    data object Idle : QuizGeneratorState
    data object Loading : QuizGeneratorState
    data class Ready(val payload: GeneratedQuizPayload) : QuizGeneratorState
    data class Error(val message: String) : QuizGeneratorState
}

sealed interface GroupsUiState<out T> {
    data object Loading : GroupsUiState<Nothing>
    data class Success<T>(val data: T) : GroupsUiState<T>
    data class Error(val message: String) : GroupsUiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class StudyFlowViewModel(
    private val syncRepo: StudyFlowSyncRepository,
    private val groupRepo: StudyGroupRepository,
    private val aiRepo: StudyFlowAiRepository,
    private val timerPrefs: TimerPrefsStore,
    val currentUserId: String,
    val defaultDisplayName: String
) : ViewModel() {

    // Core offline-first StateFlows
    val profile: StateFlow<UserProfileEntity?> = syncRepo.observeProfile(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val profileSyncedFromCloud: StateFlow<Boolean> = syncRepo.profileSyncedFromCloud
    val syncStatus: StateFlow<String> = syncRepo.syncStatus

    val subjects: StateFlow<List<SubjectEntity>> = syncRepo.observeSubjects(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chapters: StateFlow<List<ChapterEntity>> = syncRepo.observeChapters(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<StudySessionEntity>> = syncRepo.observeSessions(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<StudyTaskEntity>> = syncRepo.observeTasks(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timetableSlots: StateFlow<List<TimetableSlotEntity>> = syncRepo.observeTimetable(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<StudyNoteEntity>> = syncRepo.observeNotes(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val examGoals: StateFlow<List<ExamGoalEntity>> = syncRepo.observeExamGoals(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizAttempts: StateFlow<List<QuizAttemptEntity>> = syncRepo.observeQuizAttempts(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // 100% Real Calculated Analytics
    val analytics: StateFlow<RealStudyAnalytics> = combine(sessions, tasks, profile) { sess, tks, prof ->
        StudyAnalyticsCalculator.calculate(
            sessions = sess,
            tasks = tks,
            dailyGoalMinutes = prof?.dailyGoalMinutes ?: 180
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RealStudyAnalytics())

    // Timer state
    val activeTimerState: StateFlow<ActiveTimerSnapshot> = StudyTimerService.liveTimerState
    val liveElapsedSeconds: StateFlow<Long> = StudyTimerService.liveElapsedSeconds

    // Study Groups (with two-tier CancellationException unwrapping)
    val myGroups: StateFlow<GroupsUiState<List<FsStudyGroup>>> = groupRepo.observeMyGroups(currentUserId)
        .map<List<FsStudyGroup>, GroupsUiState<List<FsStudyGroup>>> { GroupsUiState.Success(it) }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            emit(GroupsUiState.Error((fsErr ?: err).message ?: "Failed to load your study groups"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GroupsUiState.Loading)

    val publicGroups: StateFlow<GroupsUiState<List<FsStudyGroup>>> = groupRepo.observePublicGroups()
        .map<List<FsStudyGroup>, GroupsUiState<List<FsStudyGroup>>> { GroupsUiState.Success(it) }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            emit(GroupsUiState.Error((fsErr ?: err).message ?: "Failed to load public study groups"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GroupsUiState.Loading)

    private val _selectedGroup = MutableStateFlow<FsStudyGroup?>(null)
    val selectedGroup: StateFlow<FsStudyGroup?> = _selectedGroup.asStateFlow()

    val selectedGroupMembers: StateFlow<List<FsGroupMember>> = _selectedGroup
        .flatMapLatest { grp ->
            if (grp == null) flowOf(emptyList())
            else groupRepo.observeGroupMembers(grp, currentUserId).catch { err ->
                val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && err is CancellationException) throw err
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedGroupMessages: StateFlow<List<FsGroupMessage>> = _selectedGroup
        .flatMapLatest { grp ->
            if (grp == null) flowOf(emptyList())
            else groupRepo.observeGroupMessages(grp, currentUserId).catch { err ->
                val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && err is CancellationException) throw err
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // StudyFlow AI Assistant state
    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _aiState = MutableStateFlow<AiGenerationState>(AiGenerationState.Idle)
    val aiState: StateFlow<AiGenerationState> = _aiState.asStateFlow()

    private val chatHistory = mutableListOf<Content>()

    // AI Quiz Generator state
    private val _quizGeneratorState = MutableStateFlow<QuizGeneratorState>(QuizGeneratorState.Idle)
    val quizGeneratorState: StateFlow<QuizGeneratorState> = _quizGeneratorState.asStateFlow()

    // Snackbar / Status feedback
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _editingOnboarding = MutableStateFlow(false)
    val editingOnboarding: StateFlow<Boolean> = _editingOnboarding.asStateFlow()

    init {
        syncRepo.startCloudSync(currentUserId, viewModelScope)
        restoreTimerFromPrefs()
    }

    private fun restoreTimerFromPrefs() {
        viewModelScope.launch {
            val saved = timerPrefs.getSnapshot()
            if (saved.active) {
                StudyTimerService.hydrateFromStore(saved)
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun postMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun openOnboardingEditor(open: Boolean) {
        _editingOnboarding.value = open
    }

    fun prepareForSignOut() {
        syncRepo.stopCloudSync()
    }

    // --- ONBOARDING & PROFILE ---

    fun completeOnboarding(
        displayName: String,
        educationLevel: String,
        classOrCourse: String,
        board: String,
        stream: String,
        degreeCourse: String,
        semester: String,
        targetExams: List<String>,
        targetExamYear: String,
        dailyGoalMinutes: Int,
        language: String,
        studySchedule: String,
        selectedSubjectNames: List<String>,
        weakSubjects: List<String>,
        strongSubjects: List<String>,
        aiDataPermission: Boolean
    ) {
        viewModelScope.launch {
            val existing = profile.value
            val updatedProfile = UserProfileEntity(
                userId = currentUserId,
                displayName = displayName.trim().ifBlank { defaultDisplayName.ifBlank { "Student" } },
                educationLevel = educationLevel,
                classOrCourse = classOrCourse,
                board = board,
                stream = stream,
                degreeCourse = degreeCourse,
                semester = semester,
                targetExams = targetExams,
                targetExamYear = targetExamYear.ifBlank { "2027" },
                dailyGoalMinutes = dailyGoalMinutes.coerceIn(15, 1200),
                language = language,
                studySchedule = studySchedule,
                weakSubjects = weakSubjects,
                strongSubjects = strongSubjects,
                darkTheme = existing?.darkTheme ?: true,
                notificationsEnabled = existing?.notificationsEnabled ?: true,
                aiDataPermission = aiDataPermission,
                pomodoroWorkMinutes = existing?.pomodoroWorkMinutes ?: 25,
                pomodoroBreakMinutes = existing?.pomodoroBreakMinutes ?: 5,
                onboardingCompleted = true,
                publicProfileEnabled = existing?.publicProfileEnabled ?: false,
                updatedAtMillis = System.currentTimeMillis()
            )
            syncRepo.saveProfile(updatedProfile)

            // Sync ONLY the selected subjects (never force unselected subjects!)
            val suggestions = EducationCatalog.suggestSubjects(
                educationLevel, classOrCourse, board, stream, degreeCourse, targetExams
            )
            val existingSubjNames = subjects.value.map { it.name.lowercase() }.toSet()
            val palette = EducationCatalog.subjectColorPalette

            selectedSubjectNames.forEachIndexed { idx, subjName ->
                if (subjName.lowercase() !in existingSubjNames) {
                    val matched = suggestions.firstOrNull { it.name.equals(subjName, ignoreCase = true) }
                    val subjId = syncRepo.newValidId("sub")
                    val examTag = matched?.examTag ?: when {
                        board.isNotBlank() && classOrCourse.isNotBlank() -> "$board $classOrCourse"
                        targetExams.isNotEmpty() -> targetExams.first()
                        else -> educationLevel
                    }
                    syncRepo.saveSubject(
                        SubjectEntity(
                            id = subjId,
                            userId = currentUserId,
                            name = subjName,
                            examTag = examTag,
                            colorHex = matched?.colorHex ?: palette[idx % palette.size],
                            targetHours = 40,
                            customSubject = matched == null
                        )
                    )
                    // Add starter editable chapters for the newly selected subject
                    val starterChapters = matched?.starterChapters.orEmpty().ifEmpty {
                        listOf("Unit 1: Core Concepts", "Unit 2: Practice & Revision")
                    }
                    starterChapters.forEach { chapTitle ->
                        syncRepo.saveChapter(
                            ChapterEntity(
                                id = syncRepo.newValidId("chp"),
                                userId = currentUserId,
                                subjectId = subjId,
                                examTag = examTag,
                                title = chapTitle,
                                syllabusSource = "Starter Template — Verify against official syllabus",
                                academicYear = "2026-27",
                                status = "NOT_STARTED",
                                completionPercent = 0,
                                topics = listOf("Key Concepts", "Solved Examples", "Practice Set")
                            )
                        )
                    }
                }
            }

            // Create separate ExamGoal records for Board (if Class 10/12) + each selected Competitive Exam
            val existingExamNames = examGoals.value.map { it.examName.lowercase() }.toSet()
            val goalsToCreate = mutableListOf<Pair<String, List<String>>>()
            if (EducationCatalog.isSchoolLevel(educationLevel) && classOrCourse.isNotBlank() && board.isNotBlank()) {
                val boardGoalName = "$board $classOrCourse"
                goalsToCreate += boardGoalName to selectedSubjectNames
            }
            targetExams.forEach { exam ->
                val examSubjects = EducationCatalog.subjectsForExam(exam).map { it.first }
                goalsToCreate += exam to examSubjects
            }
            goalsToCreate.forEach { (examName, examSubjs) ->
                if (examName.lowercase() !in existingExamNames) {
                    syncRepo.saveExamGoal(
                        ExamGoalEntity(
                            id = syncRepo.newValidId("exm"),
                            userId = currentUserId,
                            examName = examName,
                            targetYear = targetExamYear.ifBlank { "2027" },
                            syllabusSource = "Configurable — Verify official syllabus",
                            academicYear = "2026-27",
                            subjects = examSubjs.ifEmpty { selectedSubjectNames },
                            mockTestsTaken = 0,
                            avgMockScore = 0,
                            pyqSolved = 0,
                            pyqTotal = 100,
                            customExam = examName !in EducationCatalog.competitiveExams
                        )
                    )
                }
            }

            _editingOnboarding.value = false
            _statusMessage.value = if (language == "hi") "प्रोफ़ाइल सहेजी गई!" else "Study profile personalized & saved!"
        }
    }

    fun updateSettings(transform: (UserProfileEntity) -> UserProfileEntity) {
        val current = profile.value ?: return
        viewModelScope.launch {
            syncRepo.saveProfile(transform(current).copy(updatedAtMillis = System.currentTimeMillis()))
        }
    }

    // --- TIMER ACTIONS ---

    fun startStudyTimer(
        context: Context,
        subjectId: String,
        subjectName: String,
        chapterName: String,
        topicName: String,
        studyMode: String,
        goalMinutes: Int,
        pomodoroEnabled: Boolean,
        pomodoroWork: Int,
        pomodoroBreak: Int
    ) {
        StudyTimerService.startTimer(
            context = context,
            subjectId = subjectId.ifBlank { "general" },
            subjectName = subjectName.ifBlank { "General Study" },
            chapterName = chapterName,
            topicName = topicName,
            studyMode = studyMode,
            goalMinutes = goalMinutes,
            pomodoroEnabled = pomodoroEnabled,
            pomodoroWork = pomodoroWork,
            pomodoroBreak = pomodoroBreak
        )
    }

    fun pauseStudyTimer(context: Context) {
        StudyTimerService.sendAction(context, StudyTimerService.ACTION_PAUSE)
    }

    fun resumeStudyTimer(context: Context) {
        StudyTimerService.sendAction(context, StudyTimerService.ACTION_RESUME)
    }

    fun saveActiveTimerSession(context: Context, notes: String = "") {
        viewModelScope.launch {
            val snap = timerPrefs.getSnapshot().takeIf { it.active } ?: activeTimerState.value
            if (!snap.active) return@launch
            val nowWall = System.currentTimeMillis()
            val activeSec = (snap.computeCurrentActiveMs(nowWallMs = nowWall) / 1000L).coerceAtLeast(1L)
            val pausedSec = (snap.computeCurrentPausedMs(nowWallMs = nowWall) / 1000L).coerceAtLeast(0L)
            val session = StudySessionEntity(
                id = snap.sessionId.ifBlank { syncRepo.newValidId("ses") },
                userId = currentUserId,
                subjectId = snap.subjectId.ifBlank { "general" },
                subjectName = snap.subjectName.ifBlank { "General Study" },
                chapterName = snap.chapterName,
                topicName = snap.topicName,
                studyMode = snap.studyMode.ifBlank { "Self Study" },
                startTimeMillis = snap.sessionStartWallMs.takeIf { it > 0L } ?: (nowWall - activeSec * 1000L),
                endTimeMillis = nowWall,
                durationSeconds = activeSec,
                pausedSeconds = pausedSec,
                goalMinutes = snap.goalMinutes,
                dateKey = StudyAnalyticsCalculator.todayDateKey(nowWall),
                manualEntry = false,
                pomodoroCount = snap.pomodoroCyclesCompleted,
                notes = notes.trim()
            )
            StudyTimerService.sendAction(context, StudyTimerService.ACTION_DISCARD)
            val result = syncRepo.saveSession(session)
            _statusMessage.value = if (result.isSuccess) {
                "Session saved (${StudyAnalyticsCalculator.formatDurationShort(activeSec)})!"
            } else {
                "Session saved locally — will sync when online."
            }
        }
    }

    fun discardActiveTimerSession(context: Context) {
        StudyTimerService.sendAction(context, StudyTimerService.ACTION_DISCARD)
        _statusMessage.value = "Session discarded."
    }

    fun addManualSession(
        subjectId: String,
        subjectName: String,
        chapterName: String,
        topicName: String,
        studyMode: String,
        durationMinutes: Int,
        notes: String
    ) {
        viewModelScope.launch {
            val safeMin = durationMinutes.coerceIn(1, 720)
            val now = System.currentTimeMillis()
            val durSec = safeMin * 60L
            val session = StudySessionEntity(
                id = syncRepo.newValidId("ses"),
                userId = currentUserId,
                subjectId = subjectId.ifBlank { "general" },
                subjectName = subjectName.ifBlank { "General Study" },
                chapterName = chapterName.trim(),
                topicName = topicName.trim(),
                studyMode = studyMode,
                startTimeMillis = now - durSec * 1000L,
                endTimeMillis = now,
                durationSeconds = durSec,
                pausedSeconds = 0L,
                goalMinutes = safeMin,
                dateKey = StudyAnalyticsCalculator.todayDateKey(now),
                manualEntry = true,
                pomodoroCount = 0,
                notes = notes.trim()
            )
            syncRepo.saveSession(session)
            _statusMessage.value = "Manual session logged (${safeMin}m)!"
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            syncRepo.deleteSession(currentUserId, sessionId)
        }
    }

    // --- SUBJECTS, CHAPTERS & EXAMS ---

    fun addCustomSubject(name: String, examTag: String, colorHex: String, targetHours: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            syncRepo.saveSubject(
                SubjectEntity(
                    id = syncRepo.newValidId("sub"),
                    userId = currentUserId,
                    name = name.trim(),
                    examTag = examTag.ifBlank { profile.value?.educationLevel ?: "General" },
                    colorHex = colorHex,
                    targetHours = targetHours.coerceIn(1, 5000),
                    customSubject = true
                )
            )
            _statusMessage.value = "Subject \"$name\" added."
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            syncRepo.deleteSubject(currentUserId, subjectId)
            _statusMessage.value = "Subject removed."
        }
    }

    fun saveChapter(chapter: ChapterEntity) {
        viewModelScope.launch {
            val toSave = if (chapter.id.isBlank()) chapter.copy(id = syncRepo.newValidId("chp"), userId = currentUserId)
            else chapter.copy(userId = currentUserId, updatedAtMillis = System.currentTimeMillis())
            syncRepo.saveChapter(toSave)
        }
    }

    fun deleteChapter(chapterId: String) {
        viewModelScope.launch {
            syncRepo.deleteChapter(currentUserId, chapterId)
        }
    }

    fun saveExamGoal(goal: ExamGoalEntity) {
        viewModelScope.launch {
            val toSave = if (goal.id.isBlank()) goal.copy(id = syncRepo.newValidId("exm"), userId = currentUserId)
            else goal.copy(userId = currentUserId, updatedAtMillis = System.currentTimeMillis())
            syncRepo.saveExamGoal(toSave)
            _statusMessage.value = "Exam tracker updated."
        }
    }

    fun deleteExamGoal(examId: String) {
        viewModelScope.launch {
            syncRepo.deleteExamGoal(currentUserId, examId)
        }
    }

    // --- TASKS ---

    fun saveTask(task: StudyTaskEntity) {
        viewModelScope.launch {
            val toSave = if (task.id.isBlank()) task.copy(id = syncRepo.newValidId("tsk"), userId = currentUserId)
            else task.copy(userId = currentUserId, updatedAtMillis = System.currentTimeMillis())
            syncRepo.saveTask(toSave)
        }
    }

    fun toggleTaskCompleted(task: StudyTaskEntity) {
        saveTask(task.copy(completed = !task.completed))
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            syncRepo.deleteTask(currentUserId, taskId)
        }
    }

    // --- TIMETABLE ---

    fun saveTimetableSlot(slot: TimetableSlotEntity) {
        viewModelScope.launch {
            val toSave = if (slot.id.isBlank()) slot.copy(id = syncRepo.newValidId("slt"), userId = currentUserId)
            else slot.copy(userId = currentUserId, updatedAtMillis = System.currentTimeMillis())
            syncRepo.saveTimetableSlot(toSave)
            _statusMessage.value = "Schedule block saved."
        }
    }

    fun deleteTimetableSlot(slotId: String) {
        viewModelScope.launch {
            syncRepo.deleteTimetableSlot(currentUserId, slotId)
        }
    }

    // --- NOTES ---

    fun saveNote(note: StudyNoteEntity) {
        viewModelScope.launch {
            val toSave = if (note.id.isBlank()) note.copy(id = syncRepo.newValidId("not"), userId = currentUserId)
            else note.copy(userId = currentUserId, updatedAtMillis = System.currentTimeMillis())
            syncRepo.saveNote(toSave)
            _statusMessage.value = "Note saved."
        }
    }

    fun togglePinNote(note: StudyNoteEntity) {
        saveNote(note.copy(pinned = !note.pinned))
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            syncRepo.deleteNote(currentUserId, noteId)
        }
    }

    // --- STUDY GROUPS ---

    fun selectGroup(group: FsStudyGroup?) {
        _selectedGroup.value = group
    }

    fun createStudyGroup(
        name: String,
        description: String,
        subjectTag: String,
        examTag: String,
        visibility: String,
        dailyTargetMinutes: Int
    ) {
        viewModelScope.launch {
            val prof = profile.value
            val result = groupRepo.createGroup(
                name = name,
                description = description,
                educationLevel = prof?.educationLevel ?: "General",
                classOrBoard = listOfNotNull(prof?.board?.takeIf { it.isNotBlank() }, prof?.classOrCourse?.takeIf { it.isNotBlank() }).joinToString(" "),
                subjectTag = subjectTag,
                examTag = examTag,
                visibility = visibility,
                dailyTargetMinutes = dailyTargetMinutes,
                creatorDisplayName = prof?.displayName ?: defaultDisplayName
            )
            result.onSuccess { code ->
                _statusMessage.value = "Study Group created! Invite code: $code"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not create study group."
            }
        }
    }

    fun joinStudyGroup(group: FsStudyGroup) {
        viewModelScope.launch {
            val stats = analytics.value
            val name = profile.value?.displayName ?: defaultDisplayName
            val res = groupRepo.joinGroup(
                group = group,
                displayName = name,
                todayMinutes = (stats.todaySeconds / 60L).toInt(),
                totalMinutes = (stats.totalSecondsAllTime / 60L).toInt()
            )
            res.onSuccess {
                _statusMessage.value = "Joined ${group.name}!"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to join group."
            }
        }
    }

    fun joinGroupByInviteCode(code: String) {
        viewModelScope.launch {
            val stats = analytics.value
            val name = profile.value?.displayName ?: defaultDisplayName
            val res = groupRepo.joinByInviteCode(
                code = code,
                displayName = name,
                todayMinutes = (stats.todaySeconds / 60L).toInt(),
                totalMinutes = (stats.totalSecondsAllTime / 60L).toInt()
            )
            res.onSuccess { groupName ->
                _statusMessage.value = "Joined $groupName!"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Invalid invite code."
            }
        }
    }

    fun leaveGroup(group: FsStudyGroup) {
        viewModelScope.launch {
            val res = groupRepo.leaveGroup(group)
            res.onSuccess {
                _selectedGroup.value = null
                _statusMessage.value = "Left ${group.name}."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not leave group."
            }
        }
    }

    fun checkInToGroup(group: FsStudyGroup) {
        viewModelScope.launch {
            val stats = analytics.value
            val name = profile.value?.displayName ?: defaultDisplayName
            val res = groupRepo.checkInAttendance(
                group = group,
                displayName = name,
                todayMinutes = (stats.todaySeconds / 60L).toInt(),
                totalMinutes = (stats.totalSecondsAllTime / 60L).toInt(),
                dateKey = StudyAnalyticsCalculator.todayDateKey()
            )
            res.onSuccess {
                _statusMessage.value = "Attendance checked in & study time synced!"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Check-in failed."
            }
        }
    }

    fun updateGroupAnnouncement(group: FsStudyGroup, announcement: String) {
        viewModelScope.launch {
            val res = groupRepo.updateAnnouncement(group, announcement)
            res.onSuccess { _statusMessage.value = "Announcement posted." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun sendGroupMessage(group: FsStudyGroup, text: String) {
        viewModelScope.launch {
            val name = profile.value?.displayName ?: defaultDisplayName
            val res = groupRepo.sendMessage(group, name, text)
            res.onFailure { _statusMessage.value = it.localizedMessage ?: "Message failed." }
        }
    }

    fun flagGroupMessage(groupId: String, messageId: String) {
        viewModelScope.launch {
            val res = groupRepo.flagMessage(groupId, messageId)
            res.onSuccess { _statusMessage.value = "Message reported for moderation." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Could not flag message." }
        }
    }

    // --- STUDYFLOW AI ASSISTANT (FIREBASE AI LOGIC) ---

    fun sendAiMessage(userPrompt: String) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty() || _aiState.value is AiGenerationState.Loading || _aiState.value is AiGenerationState.Streaming) return

        val userMsg = AiChatMessage(id = syncRepo.newValidId("usr"), fromUser = true, text = trimmed)
        _chatMessages.value = _chatMessages.value + userMsg
        _aiState.value = AiGenerationState.Loading

        viewModelScope.launch {
            try {
                val prof = profile.value
                val subjectNames = subjects.value.map { it.name }
                val studySummary = if (prof?.aiDataPermission == true) {
                    val a = analytics.value
                    val topSubj = a.subjectDistribution.take(5).joinToString(", ") {
                        "${it.subjectName}: ${StudyAnalyticsCalculator.formatDurationShort(it.totalSeconds)}"
                    }
                    "Today studied: ${StudyAnalyticsCalculator.formatDurationShort(a.todaySeconds)} / Daily Goal: ${prof.dailyGoalMinutes}m (${a.goalCompletionPercent}%). Current streak: ${a.currentStreakDays} days. Total sessions: ${a.totalSessionsCount}. Subject breakdown: ${topSubj.ifBlank { "No sessions logged yet" }}."
                } else null

                val reply = aiRepo.streamChatReply(
                    profile = prof,
                    selectedSubjects = subjectNames,
                    optionalStudySummary = studySummary,
                    history = chatHistory.toList(),
                    userMessage = trimmed,
                    onDelta = { partial ->
                        _aiState.value = AiGenerationState.Streaming(partial)
                    }
                )

                if (reply.isNotBlank()) {
                    chatHistory.add(content("user") { text(trimmed) })
                    chatHistory.add(content("model") { text(reply) })
                    _chatMessages.value = _chatMessages.value + AiChatMessage(
                        id = syncRepo.newValidId("ai"),
                        fromUser = false,
                        text = reply
                    )
                    _aiState.value = AiGenerationState.Idle
                } else {
                    _aiState.value = AiGenerationState.Error("StudyFlow AI returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "AI chat timed out", e)
                _aiState.value = AiGenerationState.Error("Request timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI chat failed", e)
                _aiState.value = AiGenerationState.Error(e.localizedMessage ?: "StudyFlow AI encountered an error.")
            }
        }
    }

    fun clearAiChat() {
        chatHistory.clear()
        _chatMessages.value = emptyList()
        _aiState.value = AiGenerationState.Idle
    }

    // --- AI QUIZ GENERATOR & ATTEMPTS ---

    fun generateQuizWithAi(
        subject: String,
        chapter: String,
        topic: String,
        questionFormat: String,
        questionCount: Int
    ) {
        viewModelScope.launch {
            _quizGeneratorState.value = QuizGeneratorState.Loading
            try {
                val payload = aiRepo.generatePracticeQuiz(
                    profile = profile.value,
                    subject = subject,
                    chapter = chapter,
                    topic = topic,
                    questionFormat = questionFormat,
                    questionCount = questionCount.coerceIn(3, 10)
                )
                _quizGeneratorState.value = QuizGeneratorState.Ready(payload)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Quiz generation timed out", e)
                _quizGeneratorState.value = QuizGeneratorState.Error("Quiz generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Quiz generation failed", e)
                _quizGeneratorState.value = QuizGeneratorState.Error(e.localizedMessage ?: "Could not generate practice quiz.")
            }
        }
    }

    fun resetQuizGenerator() {
        _quizGeneratorState.value = QuizGeneratorState.Idle
    }

    fun saveQuizAttempt(
        title: String,
        subjectName: String,
        chapterName: String,
        topicName: String,
        totalQuestions: Int,
        correctAnswers: Int,
        timeTakenSeconds: Int,
        aiGenerated: Boolean
    ) {
        viewModelScope.launch {
            val incorrect = (totalQuestions - correctAnswers).coerceAtLeast(0)
            val accuracy = if (totalQuestions > 0) ((correctAnswers * 100) / totalQuestions).coerceIn(0, 100) else 0
            syncRepo.saveQuizAttempt(
                QuizAttemptEntity(
                    id = syncRepo.newValidId("quz"),
                    userId = currentUserId,
                    title = title,
                    subjectName = subjectName,
                    chapterName = chapterName,
                    topicName = topicName,
                    totalQuestions = totalQuestions,
                    correctAnswers = correctAnswers,
                    incorrectAnswers = incorrect,
                    accuracyPercent = accuracy,
                    timeTakenSeconds = timeTakenSeconds,
                    aiGenerated = aiGenerated
                )
            )
            _statusMessage.value = "Quiz result saved ($accuracy% accuracy)!"
        }
    }

    // --- DATA EXPORT & ACCOUNT DELETION ---

    suspend fun buildExportJson(): String =
        syncRepo.exportUserDataJson(profile.value, subjects.value, sessions.value, tasks.value, notes.value)

    fun deleteAccountAndData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val res = syncRepo.deleteAllUserData(currentUserId)
            res.onSuccess {
                onDeleted()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to delete all cloud data."
            }
        }
    }

    override fun onCleared() {
        syncRepo.stopCloudSync()
        super.onCleared()
    }
}

package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.catalog.AppLabels
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.CalendarTimetableScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.SubjectsSyllabusScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.screens.TodoScreen
import com.example.ui.theme.StudyFlowTokens
import com.example.ui.viewmodel.StudyFlowViewModel

object StudyFlowRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_TODO = "todo"
    const val ROUTE_TIMER = "timer"
    const val ROUTE_CALENDAR = "calendar"
    const val ROUTE_GROUPS = "groups"
    const val ROUTE_STATISTICS = "statistics"
    const val ROUTE_SUBJECTS = "subjects"
    const val ROUTE_NOTES = "notes"
    const val ROUTE_AI = "ai"
    const val ROUTE_QUIZ = "quiz"
    const val ROUTE_PROFILE = "profile"
}

private val TOP_LEVEL_ROUTES = setOf(
    StudyFlowRoutes.ROUTE_HOME,
    StudyFlowRoutes.ROUTE_TODO,
    StudyFlowRoutes.ROUTE_TIMER,
    StudyFlowRoutes.ROUTE_CALENDAR,
    StudyFlowRoutes.ROUTE_GROUPS
)

@Composable
fun MainAppShell(
    viewModel: StudyFlowViewModel,
    userEmail: String?
) {
    val context = LocalContext.current
    val ext = StudyFlowTokens.colors
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val profileSynced by viewModel.profileSyncedFromCloud.collectAsStateWithLifecycle()
    val editingOnboarding by viewModel.editingOnboarding.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()

    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val chapters by viewModel.chapters.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val timetableSlots by viewModel.timetableSlots.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val examGoals by viewModel.examGoals.collectAsStateWithLifecycle()
    val quizAttempts by viewModel.quizAttempts.collectAsStateWithLifecycle()
    val analytics by viewModel.analytics.collectAsStateWithLifecycle()

    val activeTimer by viewModel.activeTimerState.collectAsStateWithLifecycle()
    val liveElapsedSeconds by viewModel.liveElapsedSeconds.collectAsStateWithLifecycle()

    val myGroups by viewModel.myGroups.collectAsStateWithLifecycle()
    val publicGroups by viewModel.publicGroups.collectAsStateWithLifecycle()
    val selectedGroup by viewModel.selectedGroup.collectAsStateWithLifecycle()
    val groupMembers by viewModel.selectedGroupMembers.collectAsStateWithLifecycle()
    val groupMessages by viewModel.selectedGroupMessages.collectAsStateWithLifecycle()

    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val quizGenState by viewModel.quizGeneratorState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // Wait briefly for initial cloud profile check when local Room profile is null
    if (profile == null && !profileSynced && !editingOnboarding) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(id = R.drawable.img_launcher_studyflow_1797189386534),
                    contentDescription = "StudyFlow Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Spacer(Modifier.height(16.dp))
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Syncing your StudyFlow workspace...",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textSecondary
                )
            }
        }
        return
    }

    // Show onboarding flow on first launch or when user explicitly edits academic profile
    if (editingOnboarding || profile?.onboardingCompleted != true) {
        OnboardingScreen(
            existingProfile = profile,
            defaultDisplayName = viewModel.defaultDisplayName,
            isEditing = editingOnboarding,
            onCancelEdit = { viewModel.openOnboardingEditor(false) },
            onComplete = { displayName, eduLevel, classOrCourse, board, stream, degreeCourse,
                           semester, targetExams, targetExamYear, dailyGoalMinutes, language,
                           studySchedule, selectedSubjects, weakSubjects, strongSubjects, aiDataPerm ->
                viewModel.completeOnboarding(
                    displayName = displayName,
                    educationLevel = eduLevel,
                    classOrCourse = classOrCourse,
                    board = board,
                    stream = stream,
                    degreeCourse = degreeCourse,
                    semester = semester,
                    targetExams = targetExams,
                    targetExamYear = targetExamYear,
                    dailyGoalMinutes = dailyGoalMinutes,
                    language = language,
                    studySchedule = studySchedule,
                    selectedSubjectNames = selectedSubjects,
                    weakSubjects = weakSubjects,
                    strongSubjects = strongSubjects,
                    aiDataPermission = aiDataPerm
                )
            }
        )
        return
    }

    val lang = profile?.language ?: "en"
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: StudyFlowRoutes.ROUTE_HOME
    val showNavChrome = currentRoute in TOP_LEVEL_ROUTES

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && showNavChrome) {
                NavigationRail(
                    containerColor = ext.cardSurface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    header = {
                        FloatingActionButton(
                            onClick = { navigateTopLevel(StudyFlowRoutes.ROUTE_TIMER) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = CircleShape,
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .testTag("rail_timer_button")
                        ) {
                            Icon(
                                imageVector = if (activeTimer.active) Icons.Default.Timer else Icons.Default.PlayArrow,
                                contentDescription = "Start Study Timer"
                            )
                        }
                    }
                ) {
                    NavigationRailItem(
                        selected = currentRoute == StudyFlowRoutes.ROUTE_HOME,
                        onClick = { navigateTopLevel(StudyFlowRoutes.ROUTE_HOME) },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                        label = { Text(AppLabels.t(lang, "Home", "होम")) }
                    )
                    NavigationRailItem(
                        selected = currentRoute == StudyFlowRoutes.ROUTE_TODO,
                        onClick = { navigateTopLevel(StudyFlowRoutes.ROUTE_TODO) },
                        icon = { Icon(Icons.Default.CheckCircle, contentDescription = "To-Do") },
                        label = { Text(AppLabels.t(lang, "To-Do", "कार्य")) }
                    )
                    NavigationRailItem(
                        selected = currentRoute == StudyFlowRoutes.ROUTE_CALENDAR,
                        onClick = { navigateTopLevel(StudyFlowRoutes.ROUTE_CALENDAR) },
                        icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Calendar") },
                        label = { Text(AppLabels.t(lang, "Calendar", "कैलेंडर")) }
                    )
                    NavigationRailItem(
                        selected = currentRoute == StudyFlowRoutes.ROUTE_GROUPS,
                        onClick = { navigateTopLevel(StudyFlowRoutes.ROUTE_GROUPS) },
                        icon = { Icon(Icons.Default.Group, contentDescription = "Groups") },
                        label = { Text(AppLabels.t(lang, "Groups", "समूह")) }
                    )
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail && showNavChrome) {
                        StudyFlowBottomBar(
                            currentRoute = currentRoute,
                            lang = lang,
                            timerActive = activeTimer.active,
                            onSelectRoute = { navigateTopLevel(it) }
                        )
                    }
                }
            ) { innerPadding ->
                StudyFlowNavHost(
                    navController = navController,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    viewModel = viewModel,
                    userEmail = userEmail,
                    context = context,
                    profile = profile,
                    syncStatus = syncStatus,
                    subjects = subjects,
                    chapters = chapters,
                    sessions = sessions,
                    tasks = tasks,
                    timetableSlots = timetableSlots,
                    notes = notes,
                    examGoals = examGoals,
                    quizAttempts = quizAttempts,
                    analytics = analytics,
                    activeTimer = activeTimer,
                    liveElapsedSeconds = liveElapsedSeconds,
                    myGroups = myGroups,
                    publicGroups = publicGroups,
                    selectedGroup = selectedGroup,
                    groupMembers = groupMembers,
                    groupMessages = groupMessages,
                    chatMessages = chatMessages,
                    aiState = aiState,
                    quizGenState = quizGenState,
                    onNavigateTopLevel = { navigateTopLevel(it) }
                )
            }
        }
    }
}

@Composable
private fun StudyFlowBottomBar(
    currentRoute: String,
    lang: String,
    timerActive: Boolean,
    onSelectRoute: (String) -> Unit
) {
    val ext = StudyFlowTokens.colors
    Surface(
        color = ext.cardSurface,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavTab(
                label = AppLabels.t(lang, "Home", "होम"),
                icon = Icons.Default.Home,
                selected = currentRoute == StudyFlowRoutes.ROUTE_HOME,
                tag = "nav_home",
                onClick = { onSelectRoute(StudyFlowRoutes.ROUTE_HOME) },
                modifier = Modifier.weight(1f)
            )
            BottomNavTab(
                label = AppLabels.t(lang, "To-Do", "कार्य"),
                icon = Icons.Default.CheckCircle,
                selected = currentRoute == StudyFlowRoutes.ROUTE_TODO,
                tag = "nav_todo",
                onClick = { onSelectRoute(StudyFlowRoutes.ROUTE_TODO) },
                modifier = Modifier.weight(1f)
            )

            // Prominent green circular Start Timer button
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (timerActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp,
                    border = if (currentRoute == StudyFlowRoutes.ROUTE_TIMER) {
                        BorderStroke(2.5.dp, MaterialTheme.colorScheme.onBackground)
                    } else null,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .clickable { onSelectRoute(StudyFlowRoutes.ROUTE_TIMER) }
                        .testTag("nav_timer_fab")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (timerActive) Icons.Default.Timer else Icons.Default.PlayArrow,
                            contentDescription = "Start Study Timer",
                            tint = if (timerActive) Color.Black else MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            BottomNavTab(
                label = AppLabels.t(lang, "Calendar", "कैलेंडर"),
                icon = Icons.Default.CalendarMonth,
                selected = currentRoute == StudyFlowRoutes.ROUTE_CALENDAR,
                tag = "nav_calendar",
                onClick = { onSelectRoute(StudyFlowRoutes.ROUTE_CALENDAR) },
                modifier = Modifier.weight(1f)
            )
            BottomNavTab(
                label = AppLabels.t(lang, "Groups", "समूह"),
                icon = Icons.Default.Group,
                selected = currentRoute == StudyFlowRoutes.ROUTE_GROUPS,
                tag = "nav_groups",
                onClick = { onSelectRoute(StudyFlowRoutes.ROUTE_GROUPS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = StudyFlowTokens.colors
    val tint = if (selected) MaterialTheme.colorScheme.primary else ext.textSecondary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StudyFlowNavHost(
    navController: NavHostController,
    modifier: Modifier,
    viewModel: StudyFlowViewModel,
    userEmail: String?,
    context: android.content.Context,
    profile: com.example.data.local.UserProfileEntity?,
    syncStatus: String,
    subjects: List<com.example.data.local.SubjectEntity>,
    chapters: List<com.example.data.local.ChapterEntity>,
    sessions: List<com.example.data.local.StudySessionEntity>,
    tasks: List<com.example.data.local.StudyTaskEntity>,
    timetableSlots: List<com.example.data.local.TimetableSlotEntity>,
    notes: List<com.example.data.local.StudyNoteEntity>,
    examGoals: List<com.example.data.local.ExamGoalEntity>,
    quizAttempts: List<com.example.data.local.QuizAttemptEntity>,
    analytics: com.example.ui.viewmodel.RealStudyAnalytics,
    activeTimer: com.example.data.local.ActiveTimerSnapshot,
    liveElapsedSeconds: Long,
    myGroups: com.example.ui.viewmodel.GroupsUiState<List<com.example.data.remote.FsStudyGroup>>,
    publicGroups: com.example.ui.viewmodel.GroupsUiState<List<com.example.data.remote.FsStudyGroup>>,
    selectedGroup: com.example.data.remote.FsStudyGroup?,
    groupMembers: List<com.example.data.remote.FsGroupMember>,
    groupMessages: List<com.example.data.remote.FsGroupMessage>,
    chatMessages: List<com.example.ui.viewmodel.AiChatMessage>,
    aiState: com.example.ui.viewmodel.AiGenerationState,
    quizGenState: com.example.ui.viewmodel.QuizGeneratorState,
    onNavigateTopLevel: (String) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = StudyFlowRoutes.ROUTE_HOME,
        modifier = modifier
    ) {
        composable(StudyFlowRoutes.ROUTE_HOME) {
            HomeDashboardScreen(
                profile = profile,
                subjects = subjects,
                chapters = chapters,
                tasks = tasks,
                timetable = timetableSlots,
                examGoals = examGoals,
                analytics = analytics,
                activeTimer = activeTimer,
                liveElapsedSeconds = liveElapsedSeconds,
                onStartStudying = { onNavigateTopLevel(StudyFlowRoutes.ROUTE_TIMER) },
                onNavigateStatistics = { navController.navigate(StudyFlowRoutes.ROUTE_STATISTICS) },
                onNavigateSubjects = { navController.navigate(StudyFlowRoutes.ROUTE_SUBJECTS) },
                onNavigateNotes = { navController.navigate(StudyFlowRoutes.ROUTE_NOTES) },
                onNavigateAi = { navController.navigate(StudyFlowRoutes.ROUTE_AI) },
                onNavigateQuiz = { navController.navigate(StudyFlowRoutes.ROUTE_QUIZ) },
                onNavigateProfile = { navController.navigate(StudyFlowRoutes.ROUTE_PROFILE) },
                onNavigateTodo = { onNavigateTopLevel(StudyFlowRoutes.ROUTE_TODO) },
                onNavigateCalendar = { onNavigateTopLevel(StudyFlowRoutes.ROUTE_CALENDAR) },
                onToggleTask = { viewModel.toggleTaskCompleted(it) }
            )
        }

        composable(StudyFlowRoutes.ROUTE_TODO) {
            TodoScreen(
                tasks = tasks,
                subjects = subjects,
                onSaveTask = { viewModel.saveTask(it) },
                onToggleCompleted = { viewModel.toggleTaskCompleted(it) },
                onDeleteTask = { viewModel.deleteTask(it) }
            )
        }

        composable(StudyFlowRoutes.ROUTE_TIMER) {
            TimerScreen(
                profile = profile,
                subjects = subjects,
                chapters = chapters,
                sessions = sessions,
                analytics = analytics,
                activeTimer = activeTimer,
                liveElapsedSeconds = liveElapsedSeconds,
                onStartTimer = { subjectId, subjectName, chapterName, topicName, studyMode,
                                 goalMinutes, pomodoroEnabled, pomodoroWork, pomodoroBreak ->
                    viewModel.startStudyTimer(
                        context = context,
                        subjectId = subjectId,
                        subjectName = subjectName,
                        chapterName = chapterName,
                        topicName = topicName,
                        studyMode = studyMode,
                        goalMinutes = goalMinutes,
                        pomodoroEnabled = pomodoroEnabled,
                        pomodoroWork = pomodoroWork,
                        pomodoroBreak = pomodoroBreak
                    )
                },
                onPauseTimer = { viewModel.pauseStudyTimer(context) },
                onResumeTimer = { viewModel.resumeStudyTimer(context) },
                onSaveSession = { notesText -> viewModel.saveActiveTimerSession(context, notesText) },
                onDiscardSession = { viewModel.discardActiveTimerSession(context) },
                onAddManualSession = { subjectId, subjectName, chapterName, topicName, studyMode, durationMinutes, notesText ->
                    viewModel.addManualSession(
                        subjectId = subjectId,
                        subjectName = subjectName,
                        chapterName = chapterName,
                        topicName = topicName,
                        studyMode = studyMode,
                        durationMinutes = durationMinutes,
                        notes = notesText
                    )
                },
                onDeleteSession = { viewModel.deleteSession(it) }
            )
        }

        composable(StudyFlowRoutes.ROUTE_CALENDAR) {
            CalendarTimetableScreen(
                slots = timetableSlots,
                subjects = subjects,
                sessions = sessions,
                onSaveSlot = { viewModel.saveTimetableSlot(it) },
                onDeleteSlot = { viewModel.deleteTimetableSlot(it) }
            )
        }

        composable(StudyFlowRoutes.ROUTE_GROUPS) {
            GroupsScreen(
                currentUserId = viewModel.currentUserId,
                profile = profile,
                subjects = subjects,
                myGroupsState = myGroups,
                publicGroupsState = publicGroups,
                selectedGroup = selectedGroup,
                members = groupMembers,
                messages = groupMessages,
                onSelectGroup = { viewModel.selectGroup(it) },
                onCreateGroup = { name, desc, subj, exam, vis, target ->
                    viewModel.createStudyGroup(name, desc, subj, exam, vis, target)
                },
                onJoinGroup = { viewModel.joinStudyGroup(it) },
                onJoinByCode = { viewModel.joinGroupByInviteCode(it) },
                onLeaveGroup = { viewModel.leaveGroup(it) },
                onCheckIn = { viewModel.checkInToGroup(it) },
                onUpdateAnnouncement = { grp, text -> viewModel.updateGroupAnnouncement(grp, text) },
                onSendMessage = { grp, text -> viewModel.sendGroupMessage(grp, text) },
                onFlagMessage = { grpId, msgId -> viewModel.flagGroupMessage(grpId, msgId) },
                onNotify = { viewModel.postMessage(it) }
            )
        }

        composable(StudyFlowRoutes.ROUTE_STATISTICS) {
            StatisticsScreen(
                analytics = analytics,
                sessions = sessions,
                onBack = { navController.popBackStack() }
            )
        }

        composable(StudyFlowRoutes.ROUTE_SUBJECTS) {
            SubjectsSyllabusScreen(
                profile = profile,
                subjects = subjects,
                chapters = chapters,
                examGoals = examGoals,
                onBack = { navController.popBackStack() },
                onAddSubject = { name, examTag, colorHex, targetHours ->
                    viewModel.addCustomSubject(name, examTag, colorHex, targetHours)
                },
                onDeleteSubject = { viewModel.deleteSubject(it) },
                onSaveChapter = { viewModel.saveChapter(it) },
                onDeleteChapter = { viewModel.deleteChapter(it) },
                onSaveExamGoal = { viewModel.saveExamGoal(it) },
                onDeleteExamGoal = { viewModel.deleteExamGoal(it) }
            )
        }

        composable(StudyFlowRoutes.ROUTE_NOTES) {
            NotesScreen(
                notes = notes,
                subjects = subjects,
                onBack = { navController.popBackStack() },
                onSaveNote = { viewModel.saveNote(it) },
                onTogglePin = { viewModel.togglePinNote(it) },
                onDeleteNote = { viewModel.deleteNote(it) }
            )
        }

        composable(StudyFlowRoutes.ROUTE_AI) {
            AiAssistantScreen(
                profile = profile,
                subjects = subjects,
                messages = chatMessages,
                aiState = aiState,
                onBack = { navController.popBackStack() },
                onSendMessage = { viewModel.sendAiMessage(it) },
                onClearChat = { viewModel.clearAiChat() },
                onToggleAiDataPermission = { enabled ->
                    viewModel.updateSettings { it.copy(aiDataPermission = enabled) }
                },
                onOpenQuizScreen = { navController.navigate(StudyFlowRoutes.ROUTE_QUIZ) }
            )
        }

        composable(StudyFlowRoutes.ROUTE_QUIZ) {
            QuizScreen(
                profile = profile,
                subjects = subjects,
                chapters = chapters,
                quizAttempts = quizAttempts,
                generatorState = quizGenState,
                onBack = { navController.popBackStack() },
                onGenerateAiQuiz = { subject, chapter, topic, format, count ->
                    viewModel.generateQuizWithAi(subject, chapter, topic, format, count)
                },
                onResetGenerator = { viewModel.resetQuizGenerator() },
                onSaveQuizAttempt = { title, subjectName, chapterName, topicName, total, correct, seconds, aiGen ->
                    viewModel.saveQuizAttempt(title, subjectName, chapterName, topicName, total, correct, seconds, aiGen)
                },
                onReportQuestion = { msg -> viewModel.postMessage(msg) }
            )
        }

        composable(StudyFlowRoutes.ROUTE_PROFILE) {
            ProfileSettingsScreen(
                profile = profile,
                userEmail = userEmail,
                subjects = subjects,
                analytics = analytics,
                syncStatus = syncStatus,
                onBack = { navController.popBackStack() },
                onEditAcademicProfile = { viewModel.openOnboardingEditor(true) },
                onUpdateSettings = { transform -> viewModel.updateSettings(transform) },
                onBuildExportJson = { viewModel.buildExportJson() },
                onBeforeSignOut = { viewModel.prepareForSignOut() },
                onDeleteAccountAndData = { onDeleted -> viewModel.deleteAccountAndData(onDeleted) },
                onNotify = { viewModel.postMessage(it) }
            )
        }
    }
}

package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.EducationCatalog
import com.example.data.local.ActiveTimerSnapshot
import com.example.data.local.ChapterEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.UserProfileEntity
import com.example.service.StudyTimerService
import com.example.ui.components.AccentPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudyCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudyFlowTokens
import com.example.ui.viewmodel.RealStudyAnalytics
import com.example.ui.viewmodel.StudyAnalyticsCalculator

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    profile: UserProfileEntity?,
    subjects: List<SubjectEntity>,
    chapters: List<ChapterEntity>,
    sessions: List<StudySessionEntity>,
    analytics: RealStudyAnalytics,
    activeTimer: ActiveTimerSnapshot,
    liveElapsedSeconds: Long,
    onStartTimer: (
        subjectId: String,
        subjectName: String,
        chapterName: String,
        topicName: String,
        studyMode: String,
        goalMinutes: Int,
        pomodoroEnabled: Boolean,
        pomodoroWork: Int,
        pomodoroBreak: Int
    ) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onSaveSession: (notes: String) -> Unit,
    onDiscardSession: () -> Unit,
    onAddManualSession: (
        subjectId: String,
        subjectName: String,
        chapterName: String,
        topicName: String,
        studyMode: String,
        durationMinutes: Int,
        notes: String
    ) -> Unit,
    onDeleteSession: (String) -> Unit
) {
    val context = LocalContext.current
    val ext = StudyFlowTokens.colors

    var selectedSubject by remember(subjects) { mutableStateOf(subjects.firstOrNull()) }
    var selectedChapter by remember { mutableStateOf("") }
    var topicInput by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("Self Study") }
    var goalMinutes by remember { mutableIntStateOf(60) }
    var pomodoroEnabled by remember { mutableStateOf(false) }
    var pomodoroWork by remember(profile) { mutableIntStateOf(profile?.pomodoroWorkMinutes ?: 25) }
    var pomodoroBreak by remember(profile) { mutableIntStateOf(profile?.pomodoroBreakMinutes ?: 5) }
    var distractionFreeMode by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var sessionNotes by remember { mutableStateOf("") }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Proceed with timer regardless; notification appears when granted */ }
    )

    val matchingChapters = remember(chapters, selectedSubject) {
        if (selectedSubject == null) emptyList()
        else chapters.filter { it.subjectId == selectedSubject!!.id }
    }

    // Distraction-Free Focus Mode Full Screen
    if (distractionFreeMode && activeTimer.active) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                AccentPill(
                    text = if (activeTimer.pomodoroEnabled) "FOCUS POMODORO • CYCLE #${activeTimer.pomodoroCyclesCompleted + 1}" else "DISTRACTION-FREE FOCUS MODE",
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = activeTimer.subjectName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (activeTimer.chapterName.isNotBlank()) {
                    Text(
                        text = activeTimer.chapterName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.textSecondary
                    )
                }

                TimerDial(
                    elapsedSeconds = liveElapsedSeconds,
                    goalMinutes = activeTimer.goalMinutes,
                    isPaused = activeTimer.paused,
                    pomodoroEnabled = activeTimer.pomodoroEnabled,
                    pomodoroWorkMinutes = activeTimer.pomodoroWorkMinutes
                )

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Button(
                        onClick = { if (activeTimer.paused) onResumeTimer() else onPauseTimer() },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (activeTimer.paused) MaterialTheme.colorScheme.primary else ext.accentOrange
                        ),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(if (activeTimer.paused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (activeTimer.paused) "Resume" else "Pause", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showSaveDialog = true },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Finish & Save")
                    }
                }

                TextButton(onClick = { distractionFreeMode = false }) {
                    Icon(Icons.Default.FullscreenExit, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Exit Focus Mode")
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Universal Study Timer", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Focus Score ${analytics.productivityScore}/100 • Streak ${analytics.currentStreakDays}d",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = { showManualDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("manual_session_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Manual Log")
                    }
                }
            }

            // Main Timer Ring Card
            item {
                StudyCard(
                    highlightedBorder = if (activeTimer.active) MaterialTheme.colorScheme.primary else null
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (activeTimer.active) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AccentPill(
                                    text = "${activeTimer.subjectName} • ${activeTimer.studyMode}",
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { distractionFreeMode = true },
                                    modifier = Modifier.testTag("enter_focus_mode_button")
                                ) {
                                    Icon(
                                        Icons.Default.CenterFocusStrong,
                                        contentDescription = "Enter Distraction-Free Focus Mode",
                                        tint = ext.accentOrange
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }

                        TimerDial(
                            elapsedSeconds = if (activeTimer.active) liveElapsedSeconds else 0L,
                            goalMinutes = if (activeTimer.active) activeTimer.goalMinutes else goalMinutes,
                            isPaused = activeTimer.paused,
                            pomodoroEnabled = if (activeTimer.active) activeTimer.pomodoroEnabled else pomodoroEnabled,
                            pomodoroWorkMinutes = if (activeTimer.active) activeTimer.pomodoroWorkMinutes else pomodoroWork
                        )

                        Spacer(Modifier.height(18.dp))

                        if (!activeTimer.active) {
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    onStartTimer(
                                        selectedSubject?.id ?: "general",
                                        selectedSubject?.name ?: "General Study",
                                        selectedChapter,
                                        topicInput.trim(),
                                        selectedMode,
                                        goalMinutes,
                                        pomodoroEnabled,
                                        pomodoroWork,
                                        pomodoroBreak
                                    )
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("timer_start_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Start Study Session", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { if (activeTimer.paused) onResumeTimer() else onPauseTimer() },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (activeTimer.paused) MaterialTheme.colorScheme.primary else ext.accentOrange
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("timer_pause_resume_button")
                                ) {
                                    Icon(if (activeTimer.paused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (activeTimer.paused) "Resume" else "Pause", fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { showSaveDialog = true },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ext.accentEmerald,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("timer_save_button")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save", fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            TextButton(
                                onClick = onDiscardSession,
                                modifier = Modifier.testTag("timer_discard_button")
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Discard Session", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Session Configuration (when idle)
            if (!activeTimer.active) {
                item {
                    StudyCard {
                        Text("Session Setup", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))

                        Text("Select Subject", style = MaterialTheme.typography.labelLarge, color = ext.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (subjects.isEmpty()) {
                                FilterChip(selected = true, onClick = {}, label = { Text("General Study") })
                            } else {
                                subjects.forEach { subj ->
                                    FilterChip(
                                        selected = selectedSubject?.id == subj.id,
                                        onClick = {
                                            selectedSubject = subj
                                            selectedChapter = ""
                                        },
                                        label = { Text(subj.name) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                            }
                        }

                        if (matchingChapters.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text("Select Chapter (Optional)", style = MaterialTheme.typography.labelLarge, color = ext.textSecondary)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                matchingChapters.take(8).forEach { chap ->
                                    FilterChip(
                                        selected = selectedChapter == chap.title,
                                        onClick = { selectedChapter = if (selectedChapter == chap.title) "" else chap.title },
                                        label = { Text(chap.title) }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            label = { Text("Topic / Chapter Focus (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(12.dp))
                        Text("Study Mode", style = MaterialTheme.typography.labelLarge, color = ext.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EducationCatalog.studyModes.forEach { mode ->
                                FilterChip(
                                    selected = selectedMode == mode,
                                    onClick = { selectedMode = mode },
                                    label = { Text(mode) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ext.accentOrange,
                                        selectedLabelColor = MaterialTheme.colorScheme.onTertiary
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("Session Goal", style = MaterialTheme.typography.labelLarge, color = ext.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(25, 45, 60, 90, 120).forEach { mins ->
                                FilterChip(
                                    selected = goalMinutes == mins,
                                    onClick = { goalMinutes = mins },
                                    label = { Text("${mins}m") }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Pomodoro Focus Cycles", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "$pomodoroWork min focus / $pomodoroBreak min break alert",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textSecondary
                                )
                            }
                            Switch(checked = pomodoroEnabled, onCheckedChange = { pomodoroEnabled = it })
                        }
                        if (pomodoroEnabled) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(25 to 5, 50 to 10, 45 to 15).forEach { (w, b) ->
                                    FilterChip(
                                        selected = pomodoroWork == w && pomodoroBreak == b,
                                        onClick = { pomodoroWork = w; pomodoroBreak = b },
                                        label = { Text("$w/$b min") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Saved Study Sessions
            item {
                SectionHeader(
                    title = "Recent Study Sessions",
                    subtitle = "${sessions.size} saved • Total ${StudyAnalyticsCalculator.formatDurationShort(analytics.totalSecondsAllTime)}"
                )
            }

            if (sessions.isEmpty()) {
                item {
                    StudyCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = ext.textSecondary)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "No sessions recorded yet. Start the timer or log a manual session!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(sessions.take(15), key = { it.id }) { session ->
                    StudyCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.subjectName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = buildString {
                                        append(session.studyMode)
                                        if (session.chapterName.isNotBlank()) append(" • ${session.chapterName}")
                                        append(" • ${session.dateKey}")
                                        if (session.manualEntry) append(" (Manual)")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textSecondary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = StudyAnalyticsCalculator.formatDurationShort(session.durationSeconds),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(onClick = { onDeleteSession(session.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete session",
                                        tint = ext.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Save Session Confirmation Dialog
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Study Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Active study time: ${StudyTimerService.formatTimer(liveElapsedSeconds)} (paused time excluded).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = sessionNotes,
                        onValueChange = { sessionNotes = it },
                        label = { Text("Session takeaway / notes (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveSession(sessionNotes)
                    sessionNotes = ""
                    showSaveDialog = false
                    distractionFreeMode = false
                }) {
                    Text("Save Session")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Continue Studying") }
            }
        )
    }

    // Manual Session Entry Dialog
    if (showManualDialog) {
        var manualMinutes by remember { mutableStateOf("45") }
        var manualChapter by remember { mutableStateOf("") }
        var manualTopic by remember { mutableStateOf("") }
        var manualNotes by remember { mutableStateOf("") }
        var manualMode by remember { mutableStateOf("Self Study") }
        var manualSubj by remember { mutableStateOf(subjects.firstOrNull()) }

        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("Log Manual Study Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (subjects.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            subjects.take(6).forEach { s ->
                                FilterChip(
                                    selected = manualSubj?.id == s.id,
                                    onClick = { manualSubj = s },
                                    label = { Text(s.name) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = manualMinutes,
                        onValueChange = { manualMinutes = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Duration (minutes)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = manualChapter,
                        onValueChange = { manualChapter = it },
                        label = { Text("Chapter (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = manualTopic,
                        onValueChange = { manualTopic = it },
                        label = { Text("Topic (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Self Study", "Online Lecture", "Practice", "Revision", "Homework", "Mock Test").forEach { m ->
                            FilterChip(
                                selected = manualMode == m,
                                onClick = { manualMode = m },
                                label = { Text(m) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = manualNotes,
                        onValueChange = { manualNotes = it },
                        label = { Text("Notes (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val mins = manualMinutes.toIntOrNull() ?: 30
                    onAddManualSession(
                        manualSubj?.id ?: "general",
                        manualSubj?.name ?: "General Study",
                        manualChapter,
                        manualTopic,
                        manualMode,
                        mins,
                        manualNotes
                    )
                    showManualDialog = false
                }) {
                    Text("Save Entry")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TimerDial(
    elapsedSeconds: Long,
    goalMinutes: Int,
    isPaused: Boolean,
    pomodoroEnabled: Boolean,
    pomodoroWorkMinutes: Int
) {
    val ext = StudyFlowTokens.colors
    val targetSec = if (pomodoroEnabled) (pomodoroWorkMinutes.coerceAtLeast(1) * 60L) else (goalMinutes.coerceAtLeast(1) * 60L)
    val progress = ((elapsedSeconds % targetSec).toFloat() / targetSec.toFloat())
        .let { if (elapsedSeconds >= targetSec && !pomodoroEnabled) 1f else it }
    val ringColor = if (isPaused) ext.accentOrange else MaterialTheme.colorScheme.primary
    val trackColor = ext.cardElevated

    Box(
        modifier = Modifier.size(216.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = StudyTimerService.formatTimer(elapsedSeconds),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 34.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    isPaused -> "PAUSED"
                    pomodoroEnabled -> "Pomodoro • ${pomodoroWorkMinutes}m cycle"
                    else -> "Goal • ${goalMinutes}m"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (isPaused) ext.accentOrange else ext.textSecondary
            )
        }
    }
}

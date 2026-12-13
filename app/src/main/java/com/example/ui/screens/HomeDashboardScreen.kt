package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.AppLabels
import com.example.data.catalog.EducationCatalog
import com.example.data.local.ActiveTimerSnapshot
import com.example.data.local.ChapterEntity
import com.example.data.local.ExamGoalEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.TimetableSlotEntity
import com.example.data.local.UserProfileEntity
import com.example.service.StudyTimerService
import com.example.ui.components.AccentPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudyCard
import com.example.ui.components.parseHexColor
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudyFlowTokens
import com.example.ui.viewmodel.RealStudyAnalytics
import com.example.ui.viewmodel.StudyAnalyticsCalculator
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    profile: UserProfileEntity?,
    subjects: List<SubjectEntity>,
    chapters: List<ChapterEntity>,
    tasks: List<StudyTaskEntity>,
    timetable: List<TimetableSlotEntity>,
    examGoals: List<ExamGoalEntity>,
    analytics: RealStudyAnalytics,
    activeTimer: ActiveTimerSnapshot,
    liveElapsedSeconds: Long,
    onStartStudying: () -> Unit,
    onNavigateStatistics: () -> Unit,
    onNavigateSubjects: () -> Unit,
    onNavigateNotes: () -> Unit,
    onNavigateAi: () -> Unit,
    onNavigateQuiz: () -> Unit,
    onNavigateProfile: () -> Unit,
    onNavigateTodo: () -> Unit,
    onNavigateCalendar: () -> Unit,
    onToggleTask: (StudyTaskEntity) -> Unit
) {
    val ext = StudyFlowTokens.colors
    val lang = profile?.language ?: "en"
    val isPrimary = EducationCatalog.isPrimaryMode(profile?.educationLevel.orEmpty())
    val quotes = remember(lang, isPrimary) { EducationCatalog.motivationalQuotes(lang, isPrimary) }
    val quoteOfDay = remember(quotes) {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        quotes[day % quotes.size]
    }

    val todayDow = remember {
        val calDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        if (calDow == Calendar.SUNDAY) 7 else calDow - 1 // 1=Mon..7=Sun
    }
    val todaySlots = remember(timetable, todayDow) {
        timetable.filter { it.dayOfWeek == todayDow || it.dayOfWeek == 0 }
            .sortedBy { it.startMinuteOfDay }
            .take(4)
    }
    val upcomingTasks = remember(tasks) {
        tasks.filter { !it.completed }.sortedBy { it.dueDateMillis }.take(4)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Personalized Welcome Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPrimary) {
                            AppLabels.t(lang, "Hi Champion,", "नमस्ते चैंपियन,")
                        } else {
                            AppLabels.t(lang, "Welcome back,", "वापसी पर स्वागत है,")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.textSecondary
                    )
                    Text(
                        text = profile?.displayName?.ifBlank { "Student" } ?: "Student",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentPill(
                        text = "${analytics.currentStreakDays}d",
                        color = ext.accentOrange,
                        icon = Icons.Default.LocalFireDepartment
                    )
                    Surface(
                        shape = CircleShape,
                        color = ext.cardSurface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onNavigateProfile)
                            .testTag("home_profile_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Open Profile & Settings",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Dynamic Academic Badges (Class/Course, Board, Competitive Exams)
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!profile?.classOrCourse.isNullOrBlank()) {
                    AccentPill(text = profile!!.classOrCourse, color = MaterialTheme.colorScheme.primary)
                }
                if (!profile?.board.isNullOrBlank() && profile?.board != "Other") {
                    AccentPill(text = profile!!.board, color = ext.accentEmerald)
                }
                if (!profile?.stream.isNullOrBlank() && EducationCatalog.isSchoolLevel(profile?.educationLevel.orEmpty())) {
                    AccentPill(text = profile!!.stream, color = ext.accentBlue)
                }
                profile?.targetExams?.take(3)?.forEach { exam ->
                    AccentPill(text = exam, color = ext.accentOrange)
                }
            }
        }

        // Active Running Timer Banner (if timer is running in background!)
        if (activeTimer.active) {
            item {
                StudyCard(
                    onClick = onStartStudying,
                    highlightedBorder = MaterialTheme.colorScheme.primary
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (activeTimer.paused) "SESSION PAUSED" else "LIVE STUDY SESSION",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeTimer.paused) ext.accentOrange else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${activeTimer.subjectName} • ${activeTimer.studyMode}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = StudyTimerService.formatTimer(liveElapsedSeconds),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // 2. Hero Daily Study Progress Card + Large Start Studying Button
        item {
            StudyCard(
                highlightedBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPrimary) {
                                AppLabels.t(lang, "Today's Learning Star", "आज का पढ़ाई लक्ष्य")
                            } else {
                                AppLabels.t(lang, "Today's Study Progress", "आज की पढ़ाई प्रगति")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.textSecondary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = StudyAnalyticsCalculator.formatDurationShort(analytics.todaySeconds),
                            style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        val goalMin = profile?.dailyGoalMinutes ?: 180
                        Text(
                            text = AppLabels.t(
                                lang,
                                "Goal: ${StudyAnalyticsCalculator.formatDurationShort(goalMin * 60L)} • ${analytics.goalCompletionPercent}% done",
                                "लक्ष्य: ${StudyAnalyticsCalculator.formatDurationShort(goalMin * 60L)} • ${analytics.goalCompletionPercent}% पूर्ण"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Circular Goal Ring
                    val ringProgress = (analytics.goalCompletionPercent / 100f).coerceIn(0f, 1f)
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val trackColor = ext.cardBorder
                    Box(
                        modifier = Modifier.size(86.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke
                            )
                            drawArc(
                                color = primaryColor,
                                startAngle = -90f,
                                sweepAngle = 360f * ringProgress,
                                useCenter = false,
                                style = stroke
                            )
                        }
                        Text(
                            text = "${analytics.goalCompletionPercent}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Motivational quote strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ext.cardElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "“$quoteOfDay”",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Prominent Start Studying Button
                Button(
                    onClick = onStartStudying,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("dashboard_start_studying_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (activeTimer.active) {
                            AppLabels.t(lang, "Open Active Timer", "सक्रिय टाइमर खोलें")
                        } else {
                            AppLabels.t(lang, "Start Studying", "पढ़ाई शुरू करें")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 3. Quick Access Tools Grid (Statistics, Subjects/Exams, Notes, StudyFlow AI, Quiz)
        item {
            SectionHeader(
                title = AppLabels.t(lang, "Study Workspace", "स्टडी टूलकिट"),
                subtitle = AppLabels.t(lang, "Everything tailored to your subjects", "आपके विषयों के अनुसार")
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickToolCard(
                    title = AppLabels.t(lang, "StudyFlow AI", "AI सहायक"),
                    subtitle = "Gemini Tutor",
                    icon = Icons.Default.AutoAwesome,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = onNavigateAi,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_ai_card")
                )
                QuickToolCard(
                    title = AppLabels.t(lang, "Statistics", "आँकड़े"),
                    subtitle = "${analytics.totalSessionsCount} sessions",
                    icon = Icons.Default.BarChart,
                    accent = ext.accentOrange,
                    onClick = onNavigateStatistics,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_stats_card")
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickToolCard(
                    title = AppLabels.t(lang, "Subjects & Exams", "विषय व परीक्षा"),
                    subtitle = "${subjects.size} subjects",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    accent = ext.accentEmerald,
                    onClick = onNavigateSubjects,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_subjects_card")
                )
                QuickToolCard(
                    title = AppLabels.t(lang, "Notebook", "नोटबुक"),
                    subtitle = "Notes & Formulas",
                    icon = Icons.Default.EditNote,
                    accent = ext.accentBlue,
                    onClick = onNavigateNotes,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_notes_card")
                )
                QuickToolCard(
                    title = AppLabels.t(lang, "Practice Quiz", "क्विज़"),
                    subtitle = "AI & Custom",
                    icon = Icons.Default.Quiz,
                    accent = ext.accentPurple,
                    onClick = onNavigateQuiz,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_quiz_card")
                )
            }
        }

        // 4. Competitive / Board Exam Readiness Strip (for non-primary students with exam goals)
        if (!isPrimary && examGoals.isNotEmpty()) {
            item {
                SectionHeader(
                    title = AppLabels.t(lang, "Exam Preparation", "परीक्षा तैयारी"),
                    actionLabel = AppLabels.t(lang, "Manage", "प्रबंधन"),
                    onActionClick = onNavigateSubjects
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    examGoals.take(3).forEach { goal ->
                        val goalChapters = chapters.filter { it.examTag.equals(goal.examName, ignoreCase = true) }
                        val pct = if (goalChapters.isEmpty()) 0 else goalChapters.sumOf { it.completionPercent } / goalChapters.size
                        StudyCard(onClick = onNavigateSubjects) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ext.accentOrange, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(goal.examName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Target ${goal.targetYear} • ${goal.mockTestsTaken} Mocks • ${goal.pyqSolved}/${goal.pyqTotal} PYQs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.textSecondary
                                        )
                                    }
                                }
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = ext.accentOrange,
                                trackColor = ext.cardElevated
                            )
                        }
                    }
                }
            }
        }

        // 5. Weekly Study Progress Mini-Bar Card
        item {
            SectionHeader(
                title = AppLabels.t(lang, "Weekly Progress", "साप्ताहिक प्रगति"),
                actionLabel = AppLabels.t(lang, "Details", "विस्तार"),
                onActionClick = onNavigateStatistics
            )
            Spacer(Modifier.height(10.dp))
            StudyCard(onClick = onNavigateStatistics) {
                val maxDaySec = (analytics.last7Days.maxOfOrNull { it.totalSeconds } ?: 0L).coerceAtLeast(3600L)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    analytics.last7Days.forEachIndexed { idx, pt ->
                        val ratio = (pt.totalSeconds.toFloat() / maxDaySec.toFloat()).coerceIn(0.06f, 1f)
                        val isToday = idx == analytics.last7Days.lastIndex
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height((72f * ratio).dp)
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(
                                        if (pt.totalSeconds == 0L) ext.cardElevated
                                        else if (isToday) ext.accentOrange
                                        else MaterialTheme.colorScheme.primary
                                    )
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = pt.shortLabel.take(3),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isToday) ext.accentOrange else ext.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // 6. Subject-wise Study Time (ONLY student's selected subjects!)
        item {
            SectionHeader(
                title = AppLabels.t(lang, "Your Subjects", "आपके विषय"),
                actionLabel = AppLabels.t(lang, "Syllabus", "पाठ्यक्रम"),
                onActionClick = onNavigateSubjects
            )
            Spacer(Modifier.height(10.dp))
            if (subjects.isEmpty()) {
                StudyCard(onClick = onNavigateSubjects) {
                    Text("No subjects added yet. Tap to add your subjects.", style = MaterialTheme.typography.bodyMedium, color = ext.textSecondary)
                }
            } else {
                val studiedByName = analytics.subjectDistribution.associate { it.subjectName.lowercase() to it.totalSeconds }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.take(6).forEach { subj ->
                        val secs = studiedByName[subj.name.lowercase()] ?: 0L
                        val subjColor = parseHexColor(subj.colorHex, MaterialTheme.colorScheme.primary)
                        StudyCard(onClick = onNavigateSubjects) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(subjColor)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(subj.name, style = MaterialTheme.typography.titleMedium)
                                        Text(subj.examTag, style = MaterialTheme.typography.bodySmall, color = ext.textSecondary)
                                    }
                                }
                                Text(
                                    text = StudyAnalyticsCalculator.formatDurationShort(secs),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                    color = subjColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Today's Timetable Preview
        item {
            SectionHeader(
                title = AppLabels.t(lang, "Today's Timetable", "आज का टाइमटेबल"),
                actionLabel = AppLabels.t(lang, "Full Schedule", "पूरा देखें"),
                onActionClick = onNavigateCalendar
            )
            Spacer(Modifier.height(10.dp))
            if (todaySlots.isEmpty()) {
                StudyCard(onClick = onNavigateCalendar) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = ext.textSecondary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = AppLabels.t(lang, "No blocks scheduled today. Tap to plan your day.", "आज कोई स्लॉट तय नहीं है। टाइमटेबल जोड़ें।"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.textSecondary
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    todaySlots.forEach { slot ->
                        StudyCard(onClick = onNavigateCalendar) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(slot.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${StudyAnalyticsCalculator.formatMinuteOfDay(slot.startMinuteOfDay)} – ${StudyAnalyticsCalculator.formatMinuteOfDay(slot.endMinuteOfDay)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.textSecondary
                                    )
                                }
                                AccentPill(text = slot.slotType, color = parseHexColor(slot.colorHex))
                            }
                        }
                    }
                }
            }
        }

        // 8. Upcoming Tasks
        item {
            SectionHeader(
                title = AppLabels.t(lang, "Upcoming Tasks", "आगामी कार्य"),
                actionLabel = AppLabels.t(lang, "All Tasks", "सभी कार्य"),
                onActionClick = onNavigateTodo
            )
            Spacer(Modifier.height(10.dp))
            if (upcomingTasks.isEmpty()) {
                StudyCard(onClick = onNavigateTodo) {
                    Text(
                        text = AppLabels.t(lang, "All caught up! Add homework, assignments, or revision goals.", "सभी कार्य पूरे हैं! नया होमवर्क या लक्ष्य जोड़ें।"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.textSecondary
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    upcomingTasks.forEach { task ->
                        StudyCard(onClick = onNavigateTodo) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleTask(task) }) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Mark task done",
                                        tint = if (task.completed) MaterialTheme.colorScheme.primary else ext.cardBorder
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(task.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${task.taskType}${if (task.subjectName.isNotBlank()) " • ${task.subjectName}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.textSecondary
                                    )
                                }
                                AccentPill(
                                    text = task.priority,
                                    color = if (task.priority == "URGENT" || task.priority == "HIGH") ext.accentOrange else ext.accentEmerald
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToolCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = StudyFlowTokens.colors
    StudyCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = ext.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

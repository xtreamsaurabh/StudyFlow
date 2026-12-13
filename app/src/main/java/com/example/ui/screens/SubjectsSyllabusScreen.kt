package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.catalog.EducationCatalog
import com.example.data.local.ChapterEntity
import com.example.data.local.ExamGoalEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.UserProfileEntity
import com.example.ui.components.AccentPill
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.StudyCard
import com.example.ui.components.parseHexColor
import com.example.ui.theme.StudyFlowTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectsSyllabusScreen(
    profile: UserProfileEntity?,
    subjects: List<SubjectEntity>,
    chapters: List<ChapterEntity>,
    examGoals: List<ExamGoalEntity>,
    onBack: () -> Unit,
    onAddSubject: (name: String, examTag: String, colorHex: String, targetHours: Int) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onSaveChapter: (ChapterEntity) -> Unit,
    onDeleteChapter: (String) -> Unit,
    onSaveExamGoal: (ExamGoalEntity) -> Unit,
    onDeleteExamGoal: (String) -> Unit
) {
    val ext = StudyFlowTokens.colors
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Subjects & Syllabus, 1 = Exam Prep Mode
    var expandedSubjectId by remember { mutableStateOf<String?>(subjects.firstOrNull()?.id) }

    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var chapterDialogSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var editingChapter by remember { mutableStateOf<ChapterEntity?>(null) }
    var showAddExamDialog by remember { mutableStateOf(false) }
    var editingExamGoal by remember { mutableStateOf<ExamGoalEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Subjects & Exam Prep", style = MaterialTheme.typography.titleLarge)
            }
            Button(
                onClick = {
                    if (selectedTab == 0) showAddSubjectDialog = true else showAddExamDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("add_subject_or_exam_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (selectedTab == 0) "Subject" else "Exam")
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Subjects (${subjects.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Exam Prep (${examGoals.size})") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (subjects.isEmpty()) {
                    item {
                        EmptyStateBanner(
                            icon = Icons.Default.Add,
                            title = "No subjects configured",
                            subtitle = "Tap + Subject to add any school, college, or competitive exam subject."
                        )
                    }
                } else {
                    items(subjects, key = { it.id }) { subject ->
                        val subjChapters = chapters.filter { it.subjectId == subject.id }
                        val avgPct = if (subjChapters.isEmpty()) 0 else subjChapters.sumOf { it.completionPercent } / subjChapters.size
                        val isExpanded = expandedSubjectId == subject.id
                        val subjColor = parseHexColor(subject.colorHex)

                        StudyCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedSubjectId = if (isExpanded) null else subject.id },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(subjColor)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(subject.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${subject.examTag} • ${subjChapters.size} chapters • $avgPct% complete",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.textSecondary
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onDeleteSubject(subject.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete subject", tint = ext.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Expand chapters"
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { avgPct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = subjColor,
                                trackColor = ext.cardElevated
                            )

                            if (isExpanded) {
                                Spacer(Modifier.height(12.dp))
                                subjChapters.forEach { chap ->
                                    val statusColor = when (chap.status) {
                                        "COMPLETED" -> MaterialTheme.colorScheme.primary
                                        "NEEDS_REVISION" -> ext.accentOrange
                                        "IN_PROGRESS" -> ext.accentBlue
                                        else -> ext.textSecondary
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(ext.cardElevated)
                                            .clickable { editingChapter = chap }
                                            .padding(12.dp)
                                    ) {
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(chap.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                                AccentPill(text = chap.status.replace("_", " "), color = statusColor)
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                "${chap.completionPercent}% • Revisions: ${chap.revisionCount} • Practice Qs: ${chap.practiceCount}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ext.textSecondary
                                            )
                                            if (chap.topics.isNotEmpty()) {
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    "Topics: ${chap.topics.joinToString(", ")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ext.textSecondary
                                                )
                                            }
                                            Text(
                                                "${chap.syllabusSource} (${chap.academicYear})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.textSecondary.copy(alpha = 0.75f)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { chapterDialogSubject = subject },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Chapter / Topic")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Dedicated Examination Preparation Mode (separate syllabus & progress per exam!)
            LazyColumn(
                contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (examGoals.isEmpty()) {
                    item {
                        EmptyStateBanner(
                            icon = Icons.Default.EmojiEvents,
                            title = "No Examination Trackers Yet",
                            subtitle = "Add your School Board or any Competitive Exam (JEE, NEET, UPSC, SSC, Banking, GATE, CAT, or Custom) to track syllabus, mock tests, and PYQs separately."
                        )
                    }
                } else {
                    items(examGoals, key = { it.id }) { goal ->
                        val goalChapters = chapters.filter { it.examTag.equals(goal.examName, ignoreCase = true) }
                        val syllabusPct = if (goalChapters.isEmpty()) 0 else goalChapters.sumOf { it.completionPercent } / goalChapters.size
                        val pyqPct = if (goal.pyqTotal > 0) ((goal.pyqSolved * 100) / goal.pyqTotal).coerceIn(0, 100) else 0

                        StudyCard(onClick = { editingExamGoal = goal }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ext.accentOrange)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(goal.examName, style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            "Target ${goal.targetYear} • ${goal.academicYear}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.textSecondary
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteExamGoal(goal.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete exam goal", tint = ext.textSecondary)
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Syllabus Source: ${goal.syllabusSource}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.textSecondary
                            )
                            Spacer(Modifier.height(8.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                goal.subjects.forEach { s ->
                                    AccentPill(text = s, color = MaterialTheme.colorScheme.primary)
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Syllabus", style = MaterialTheme.typography.labelSmall, color = ext.textSecondary)
                                    Text("$syllabusPct%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Column {
                                    Text("Mock Tests", style = MaterialTheme.typography.labelSmall, color = ext.textSecondary)
                                    Text("${goal.mockTestsTaken} (Avg ${goal.avgMockScore}%)", style = MaterialTheme.typography.titleMedium, color = ext.accentOrange)
                                }
                                Column {
                                    Text("PYQs Solved", style = MaterialTheme.typography.labelSmall, color = ext.textSecondary)
                                    Text("${goal.pyqSolved}/${goal.pyqTotal} ($pyqPct%)", style = MaterialTheme.typography.titleMedium, color = ext.accentBlue)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { pyqPct / 100f },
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
    }

    // Add Custom Subject Dialog
    if (showAddSubjectDialog) {
        var name by remember { mutableStateOf("") }
        var examTag by remember { mutableStateOf(examGoals.firstOrNull()?.examName ?: profile?.board.orEmpty()) }
        var targetHours by remember { mutableStateOf("40") }
        var chosenColor by remember { mutableStateOf(EducationCatalog.subjectColorPalette.first()) }

        AlertDialog(
            onDismissRequest = { showAddSubjectDialog = false },
            title = { Text("Add Custom Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = examTag, onValueChange = { examTag = it }, label = { Text("Board / Exam / Semester Tag") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = targetHours, onValueChange = { targetHours = it.filter { c -> c.isDigit() } }, label = { Text("Target Study Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EducationCatalog.subjectColorPalette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .clickable { chosenColor = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddSubject(name, examTag, chosenColor, targetHours.toIntOrNull() ?: 40)
                        showAddSubjectDialog = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddSubjectDialog = false }) { Text("Cancel") } }
        )
    }

    // Add or Edit Chapter Dialog
    val activeSubjForNewChap = chapterDialogSubject
    val chapToEdit = editingChapter
    if (activeSubjForNewChap != null || chapToEdit != null) {
        var title by remember(chapToEdit) { mutableStateOf(chapToEdit?.title ?: "") }
        var status by remember(chapToEdit) { mutableStateOf(chapToEdit?.status ?: "NOT_STARTED") }
        var completion by remember(chapToEdit) { mutableFloatStateOf((chapToEdit?.completionPercent ?: 0).toFloat()) }
        var revisions by remember(chapToEdit) { mutableStateOf((chapToEdit?.revisionCount ?: 0).toString()) }
        var practice by remember(chapToEdit) { mutableStateOf((chapToEdit?.practiceCount ?: 0).toString()) }
        var topicsText by remember(chapToEdit) { mutableStateOf(chapToEdit?.topics?.joinToString(", ") ?: "") }
        var syllabusSource by remember(chapToEdit) { mutableStateOf(chapToEdit?.syllabusSource ?: "Custom / Verified Syllabus") }
        var notesSummary by remember(chapToEdit) { mutableStateOf(chapToEdit?.notesSummary ?: "") }

        AlertDialog(
            onDismissRequest = {
                chapterDialogSubject = null
                editingChapter = null
            },
            title = { Text(if (chapToEdit != null) "Edit Chapter" else "Add Chapter") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Chapter Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NOT_STARTED", "IN_PROGRESS", "COMPLETED", "NEEDS_REVISION").forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = {
                                    status = st
                                    if (st == "COMPLETED") completion = 100f
                                },
                                label = { Text(st.replace("_", " ")) }
                            )
                        }
                    }
                    Text("Completion: ${completion.toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(value = completion, onValueChange = { completion = it }, valueRange = 0f..100f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = revisions, onValueChange = { revisions = it.filter { c -> c.isDigit() } }, label = { Text("Revisions") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = practice, onValueChange = { practice = it.filter { c -> c.isDigit() } }, label = { Text("Practice Qs") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = topicsText, onValueChange = { topicsText = it }, label = { Text("Topics (comma separated)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = syllabusSource, onValueChange = { syllabusSource = it }, label = { Text("Syllabus Source") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notesSummary, onValueChange = { notesSummary = it }, label = { Text("Personal Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        val topicsList = topicsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        val entity = (chapToEdit ?: ChapterEntity(
                            id = "",
                            userId = "",
                            subjectId = activeSubjForNewChap!!.id,
                            examTag = activeSubjForNewChap.examTag,
                            title = title
                        )).copy(
                            title = title.trim(),
                            status = status,
                            completionPercent = completion.toInt(),
                            revisionCount = revisions.toIntOrNull() ?: 0,
                            practiceCount = practice.toIntOrNull() ?: 0,
                            topics = topicsList,
                            syllabusSource = syllabusSource.trim(),
                            notesSummary = notesSummary.trim()
                        )
                        onSaveChapter(entity)
                        chapterDialogSubject = null
                        editingChapter = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (chapToEdit != null) {
                        TextButton(onClick = {
                            onDeleteChapter(chapToEdit.id)
                            editingChapter = null
                        }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                    TextButton(onClick = {
                        chapterDialogSubject = null
                        editingChapter = null
                    }) { Text("Cancel") }
                }
            }
        )
    }

    // Add / Edit Exam Goal Dialog
    if (showAddExamDialog || editingExamGoal != null) {
        val existing = editingExamGoal
        var examName by remember(existing) { mutableStateOf(existing?.examName ?: "") }
        var targetYear by remember(existing) { mutableStateOf(existing?.targetYear ?: "2027") }
        var subjectsCsv by remember(existing) { mutableStateOf(existing?.subjects?.joinToString(", ") ?: "") }
        var mocksTaken by remember(existing) { mutableStateOf((existing?.mockTestsTaken ?: 0).toString()) }
        var avgScore by remember(existing) { mutableStateOf((existing?.avgMockScore ?: 0).toString()) }
        var pyqSolved by remember(existing) { mutableStateOf((existing?.pyqSolved ?: 0).toString()) }
        var pyqTotal by remember(existing) { mutableStateOf((existing?.pyqTotal ?: 100).toString()) }

        AlertDialog(
            onDismissRequest = {
                showAddExamDialog = false
                editingExamGoal = null
            },
            title = { Text(if (existing != null) "Update ${existing.examName}" else "Add Exam Tracker") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (existing == null) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("JEE Main", "NEET UG", "UPSC", "SSC CGL", "Banking Exams", "GATE", "CAT").forEach { preset ->
                                FilterChip(
                                    selected = examName == preset,
                                    onClick = {
                                        examName = preset
                                        subjectsCsv = EducationCatalog.subjectsForExam(preset).joinToString(", ") { it.first }
                                    },
                                    label = { Text(preset) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = examName, onValueChange = { examName = it }, label = { Text("Exam Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = targetYear, onValueChange = { targetYear = it }, label = { Text("Target Year") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subjectsCsv, onValueChange = { subjectsCsv = it }, label = { Text("Subjects (comma separated)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = mocksTaken, onValueChange = { mocksTaken = it.filter { c -> c.isDigit() } }, label = { Text("Mocks Taken") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = avgScore, onValueChange = { avgScore = it.filter { c -> c.isDigit() } }, label = { Text("Avg Score %") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = pyqSolved, onValueChange = { pyqSolved = it.filter { c -> c.isDigit() } }, label = { Text("PYQs Solved") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = pyqTotal, onValueChange = { pyqTotal = it.filter { c -> c.isDigit() } }, label = { Text("PYQ Target") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (examName.isNotBlank()) {
                        val subList = subjectsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        onSaveExamGoal(
                            (existing ?: ExamGoalEntity(id = "", userId = "", examName = examName, targetYear = targetYear)).copy(
                                examName = examName.trim(),
                                targetYear = targetYear.trim().ifBlank { "2027" },
                                subjects = subList,
                                mockTestsTaken = mocksTaken.toIntOrNull() ?: 0,
                                avgMockScore = (avgScore.toIntOrNull() ?: 0).coerceIn(0, 100),
                                pyqSolved = pyqSolved.toIntOrNull() ?: 0,
                                pyqTotal = (pyqTotal.toIntOrNull() ?: 100).coerceAtLeast(1),
                                customExam = examName !in EducationCatalog.competitiveExams
                            )
                        )
                        showAddExamDialog = false
                        editingExamGoal = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddExamDialog = false
                    editingExamGoal = null
                }) { Text("Cancel") }
            }
        )
    }
}

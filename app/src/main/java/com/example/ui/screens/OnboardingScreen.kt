package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.EducationCatalog
import com.example.data.local.UserProfileEntity
import com.example.ui.components.StudyCard
import com.example.ui.theme.StudyFlowTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    existingProfile: UserProfileEntity?,
    defaultDisplayName: String,
    isEditing: Boolean,
    onCancelEdit: () -> Unit,
    onComplete: (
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
        selectedSubjects: List<String>,
        weakSubjects: List<String>,
        strongSubjects: List<String>,
        aiDataPermission: Boolean
    ) -> Unit
) {
    val ext = StudyFlowTokens.colors
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 5

    var displayName by remember { mutableStateOf(existingProfile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName.ifBlank { "Student" }) }
    var educationLevel by remember { mutableStateOf(existingProfile?.educationLevel?.ifBlank { "Secondary School" } ?: "Secondary School") }
    var classOrCourse by remember { mutableStateOf(existingProfile?.classOrCourse ?: "Class 10") }
    var board by remember { mutableStateOf(existingProfile?.board ?: "CBSE") }
    var stream by remember { mutableStateOf(existingProfile?.stream ?: "Science PCM") }
    var degreeCourse by remember { mutableStateOf(existingProfile?.degreeCourse ?: "") }
    var semester by remember { mutableStateOf(existingProfile?.semester ?: "Semester 1") }

    val selectedExams = remember {
        mutableStateListOf<String>().apply {
            existingProfile?.targetExams?.let { addAll(it) }
        }
    }
    var customExamInput by remember { mutableStateOf("") }

    val selectedSubjects = remember { mutableStateListOf<String>() }
    var customSubjectInput by remember { mutableStateOf("") }

    var dailyGoalMinutes by remember { mutableFloatStateOf((existingProfile?.dailyGoalMinutes ?: 180).toFloat()) }
    var targetExamYear by remember { mutableStateOf(existingProfile?.targetExamYear ?: "2027") }
    var language by remember { mutableStateOf(existingProfile?.language ?: "en") }
    var studySchedule by remember { mutableStateOf(existingProfile?.studySchedule ?: "After School (4 PM – 9 PM)") }
    val weakSubjects = remember { mutableStateListOf<String>().apply { existingProfile?.weakSubjects?.let { addAll(it) } } }
    val strongSubjects = remember { mutableStateListOf<String>().apply { existingProfile?.strongSubjects?.let { addAll(it) } } }
    var aiDataPermission by remember { mutableStateOf(existingProfile?.aiDataPermission ?: false) }

    // Dynamically refresh suggested subjects whenever academic context changes
    val suggestedSubjects = remember(educationLevel, classOrCourse, board, stream, degreeCourse, selectedExams.toList()) {
        EducationCatalog.suggestSubjects(
            educationLevel = educationLevel,
            classOrCourse = classOrCourse,
            board = board,
            stream = stream,
            degreeCourse = degreeCourse,
            targetExams = selectedExams.toList()
        )
    }

    LaunchedEffect(educationLevel) {
        if (EducationCatalog.isSchoolLevel(educationLevel)) {
            val validClasses = EducationCatalog.schoolClassesByLevel[educationLevel].orEmpty()
            if (classOrCourse !in validClasses && validClasses.isNotEmpty()) {
                classOrCourse = validClasses.last()
            }
        } else if (EducationCatalog.isHigherEdLevel(educationLevel)) {
            if (classOrCourse !in EducationCatalog.higherEdCourses) {
                classOrCourse = "Undergraduate"
            }
            if (degreeCourse.isBlank()) degreeCourse = EducationCatalog.popularDegrees.first()
        } else if (educationLevel == "Competitive Exam Preparation") {
            classOrCourse = "Competitive Aspirant"
        }
    }

    // Pre-select suggested subjects when entering step 3 if empty
    LaunchedEffect(step, suggestedSubjects) {
        if (step == 3 && selectedSubjects.isEmpty()) {
            selectedSubjects.addAll(suggestedSubjects.map { it.name })
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar with progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isEditing) "Edit Study Profile" else "Personalize StudyFlow",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (isEditing) {
                    IconButton(onClick = onCancelEdit) {
                        Icon(Icons.Default.Close, contentDescription = "Close editor")
                    }
                } else {
                    Text(
                        text = "Step ${step + 1}/$totalSteps",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.accentOrange
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (step + 1).toFloat() / totalSteps.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = ext.cardSurface
            )

            Spacer(Modifier.height(18.dp))

            // Main scrollable step content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (step) {
                    0 -> {
                        Text(
                            text = "Welcome! Tell us about yourself",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "StudyFlow adapts subjects, language, dashboard, and StudyFlow AI to match your exact academic stage.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.textSecondary
                        )

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Your Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_name_input")
                        )

                        Text(
                            text = "Select Education Level",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        EducationCatalog.educationLevels.forEach { level ->
                            val selected = educationLevel == level
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else ext.cardSurface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else ext.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        educationLevel = level
                                        selectedSubjects.clear()
                                    }
                                    .testTag("level_${level.lowercase().replace(" ", "_")}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = level,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Text(
                            text = "Class, Course & Board",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Choose your current class or degree and academic board so your curriculum fits naturally.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.textSecondary
                        )

                        if (EducationCatalog.isSchoolLevel(educationLevel)) {
                            val classes = EducationCatalog.schoolClassesByLevel[educationLevel].orEmpty()
                            Text("Select Class", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                classes.forEach { cls ->
                                    FilterChip(
                                        selected = classOrCourse == cls,
                                        onClick = {
                                            classOrCourse = cls
                                            selectedSubjects.clear()
                                        },
                                        label = { Text(cls) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                            }

                            Text("Select Education Board", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EducationCatalog.boards.forEach { b ->
                                    FilterChip(
                                        selected = board == b,
                                        onClick = { board = b },
                                        label = { Text(b) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ext.accentOrange,
                                            selectedLabelColor = MaterialTheme.colorScheme.onTertiary
                                        )
                                    )
                                }
                            }

                            if (educationLevel == "Senior Secondary" || classOrCourse in listOf("Class 11", "Class 12")) {
                                Text("Select Stream", style = MaterialTheme.typography.titleMedium)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EducationCatalog.streams.forEach { st ->
                                        FilterChip(
                                            selected = stream == st,
                                            onClick = {
                                                stream = st
                                                selectedSubjects.clear()
                                            },
                                            label = { Text(st) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        )
                                    }
                                }
                            }
                        } else if (EducationCatalog.isHigherEdLevel(educationLevel)) {
                            Text("Program Type", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EducationCatalog.higherEdCourses.forEach { c ->
                                    FilterChip(
                                        selected = classOrCourse == c,
                                        onClick = { classOrCourse = c },
                                        label = { Text(c) }
                                    )
                                }
                            }

                            Text("Degree / Course", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EducationCatalog.popularDegrees.forEach { deg ->
                                    FilterChip(
                                        selected = degreeCourse == deg,
                                        onClick = {
                                            degreeCourse = deg
                                            selectedSubjects.clear()
                                        },
                                        label = { Text(deg) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = degreeCourse,
                                onValueChange = { degreeCourse = it },
                                label = { Text("Or type your exact degree / major") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text("Semester / Year", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EducationCatalog.semesters.forEach { sem ->
                                    FilterChip(
                                        selected = semester == sem,
                                        onClick = { semester = sem },
                                        label = { Text(sem) }
                                    )
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = classOrCourse,
                                onValueChange = { classOrCourse = it },
                                label = { Text("Current Course / Focus Track") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = board,
                                onValueChange = { board = it },
                                label = { Text("Board / Institution / Organization (Optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    2 -> {
                        Text(
                            text = "Competitive Examinations (Optional)",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Select one or multiple exams — e.g., Class 12 Board + JEE Advanced, or UPSC + State PCS. Skip if not preparing for competitive exams.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.textSecondary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EducationCatalog.competitiveExams.forEach { exam ->
                                val picked = exam in selectedExams
                                FilterChip(
                                    selected = picked,
                                    onClick = {
                                        if (picked) selectedExams.remove(exam) else selectedExams.add(exam)
                                        selectedSubjects.clear()
                                    },
                                    label = { Text(exam) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ext.accentOrange,
                                        selectedLabelColor = MaterialTheme.colorScheme.onTertiary
                                    )
                                )
                            }
                        }

                        // Custom exam entry
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customExamInput,
                                onValueChange = { customExamInput = it },
                                label = { Text("Add custom exam") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val clean = customExamInput.trim()
                                    if (clean.isNotEmpty() && clean !in selectedExams) {
                                        selectedExams.add(clean)
                                        customExamInput = ""
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add custom exam")
                            }
                        }

                        if (selectedExams.isNotEmpty()) {
                            StudyCard {
                                Text("Selected Exams (${selectedExams.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(6.dp))
                                Text(selectedExams.joinToString(" • "), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    3 -> {
                        Text(
                            text = "Choose Your Subjects",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Suggestions are tailored for $educationLevel ($classOrCourse). Only subjects you select will appear in StudyFlow.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.textSecondary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val allDisplaySubjects = (suggestedSubjects.map { it.name } + selectedSubjects).distinct()
                            allDisplaySubjects.forEach { subj ->
                                val picked = subj in selectedSubjects
                                FilterChip(
                                    selected = picked,
                                    onClick = {
                                        if (picked) selectedSubjects.remove(subj) else selectedSubjects.add(subj)
                                    },
                                    label = { Text(subj) },
                                    leadingIcon = if (picked) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customSubjectInput,
                                onValueChange = { customSubjectInput = it },
                                label = { Text("Add custom subject") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val clean = customSubjectInput.trim()
                                    if (clean.isNotEmpty() && clean !in selectedSubjects) {
                                        selectedSubjects.add(clean)
                                        customSubjectInput = ""
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add custom subject")
                            }
                        }
                    }

                    4 -> {
                        Text(
                            text = "Daily Goals & Preferences",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        StudyCard {
                            val hrs = dailyGoalMinutes.toInt() / 60
                            val mins = dailyGoalMinutes.toInt() % 60
                            Text("Daily Study Target", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${hrs}h ${mins}m per day",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Slider(
                                value = dailyGoalMinutes,
                                onValueChange = { dailyGoalMinutes = it },
                                valueRange = 30f..720f,
                                steps = 22,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = targetExamYear,
                                onValueChange = { targetExamYear = it.take(10) },
                                label = { Text("Target Year") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Language", style = MaterialTheme.typography.labelMedium, color = ext.textSecondary)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = language == "en",
                                        onClick = { language = "en" },
                                        label = { Text("English") }
                                    )
                                    FilterChip(
                                        selected = language == "hi",
                                        onClick = { language = "hi" },
                                        label = { Text("हिन्दी") }
                                    )
                                }
                            }
                        }

                        Text("Preferred Study Schedule", style = MaterialTheme.typography.titleMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EducationCatalog.studySchedules.forEach { sched ->
                                FilterChip(
                                    selected = studySchedule == sched,
                                    onClick = { studySchedule = sched },
                                    label = { Text(sched) }
                                )
                            }
                        }

                        if (selectedSubjects.isNotEmpty()) {
                            Text("Weak Subjects (Focus Priority)", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                selectedSubjects.forEach { s ->
                                    val isWeak = s in weakSubjects
                                    FilterChip(
                                        selected = isWeak,
                                        onClick = {
                                            if (isWeak) weakSubjects.remove(s) else {
                                                weakSubjects.add(s)
                                                strongSubjects.remove(s)
                                            }
                                        },
                                        label = { Text(s) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ext.accentOrange,
                                            selectedLabelColor = MaterialTheme.colorScheme.onTertiary
                                        )
                                    )
                                }
                            }

                            Text("Strong Subjects", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                selectedSubjects.forEach { s ->
                                    val isStrong = s in strongSubjects
                                    FilterChip(
                                        selected = isStrong,
                                        onClick = {
                                            if (isStrong) strongSubjects.remove(s) else {
                                                strongSubjects.add(s)
                                                weakSubjects.remove(s)
                                            }
                                        },
                                        label = { Text(s) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                            }
                        }

                        StudyCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Allow StudyFlow AI Progress Insights", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Optional: Let StudyFlow AI analyze your real study hours & streaks. You can toggle this anytime in Privacy Settings.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.textSecondary
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Switch(
                                    checked = aiDataPermission,
                                    onCheckedChange = { aiDataPermission = it }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Footer Navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step-- },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Back")
                    }
                }

                Button(
                    onClick = {
                        if (step < totalSteps - 1) {
                            step++
                        } else {
                            val finalSubjects = selectedSubjects.toList().ifEmpty {
                                suggestedSubjects.map { it.name }.ifEmpty { listOf("General Studies") }
                            }
                            onComplete(
                                displayName,
                                educationLevel,
                                classOrCourse,
                                board,
                                stream,
                                degreeCourse,
                                semester,
                                selectedExams.toList(),
                                targetExamYear,
                                dailyGoalMinutes.toInt(),
                                language,
                                studySchedule,
                                finalSubjects,
                                weakSubjects.toList(),
                                strongSubjects.toList(),
                                aiDataPermission
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("onboarding_next_button")
                ) {
                    Text(
                        text = if (step < totalSteps - 1) "Continue" else "Launch StudyFlow",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = if (step < totalSteps - 1) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.Check,
                        contentDescription = null
                    )
                }
            }
        }
    }
}

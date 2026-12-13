package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.GeneratedQuizPayload
import com.example.data.ai.GeneratedQuizQuestion
import com.example.data.catalog.AppLabels
import com.example.data.local.ChapterEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.UserProfileEntity
import com.example.ui.components.AccentPill
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudyCard
import com.example.ui.theme.StudyFlowTokens
import com.example.ui.viewmodel.QuizGeneratorState
import com.example.ui.viewmodel.StudyAnalyticsCalculator
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class QuizStage { SETUP, RUNNING, RESULT }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizScreen(
    profile: UserProfileEntity?,
    subjects: List<SubjectEntity>,
    chapters: List<ChapterEntity>,
    quizAttempts: List<QuizAttemptEntity>,
    generatorState: QuizGeneratorState,
    onBack: () -> Unit,
    onGenerateAiQuiz: (subject: String, chapter: String, topic: String, format: String, count: Int) -> Unit,
    onResetGenerator: () -> Unit,
    onSaveQuizAttempt: (
        title: String,
        subjectName: String,
        chapterName: String,
        topicName: String,
        totalQuestions: Int,
        correctAnswers: Int,
        timeTakenSeconds: Int,
        aiGenerated: Boolean
    ) -> Unit,
    onReportQuestion: (String) -> Unit
) {
    val ext = StudyFlowTokens.colors
    val lang = profile?.language ?: "en"

    var stage by remember { mutableStateOf(QuizStage.SETUP) }
    var selectedSubjectName by remember(subjects) {
        mutableStateOf(subjects.firstOrNull()?.name ?: "General Study")
    }
    var selectedChapterName by remember { mutableStateOf("") }
    var topicInput by remember { mutableStateOf("") }
    var selectedFormat by remember { mutableStateOf("MIXED") }
    var questionCountSlider by remember { mutableFloatStateOf(5f) }

    // Active quiz session state
    var activeQuiz by remember { mutableStateOf<GeneratedQuizPayload?>(null) }
    var activeIsAiGenerated by remember { mutableStateOf(true) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    val userAnswers = remember { mutableStateMapOf<Int, String>() }
    var shortAnswerDraft by remember { mutableStateOf("") }
    val reportedQuestions = remember { mutableStateListOf<Int>() }
    var showCustomBuilder by remember { mutableStateOf(false) }

    // Transition automatically when AI quiz finishes generating
    LaunchedEffect(generatorState) {
        if (generatorState is QuizGeneratorState.Ready) {
            activeQuiz = generatorState.payload
            activeIsAiGenerated = true
            currentIndex = 0
            elapsedSeconds = 0
            userAnswers.clear()
            reportedQuestions.clear()
            shortAnswerDraft = ""
            stage = QuizStage.RUNNING
            onResetGenerator()
        }
    }

    // Live quiz timer while running
    LaunchedEffect(stage) {
        if (stage == QuizStage.RUNNING) {
            while (true) {
                delay(1000L)
                elapsedSeconds += 1
            }
        }
    }

    val matchingSubject = subjects.firstOrNull { it.name == selectedSubjectName }
    val subjectChapters = remember(chapters, matchingSubject) {
        if (matchingSubject == null) emptyList()
        else chapters.filter { it.subjectId == matchingSubject.id }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (stage != QuizStage.SETUP) {
                        stage = QuizStage.SETUP
                        activeQuiz = null
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.testTag("quiz_back_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AppLabels.t(lang, "Practice & Smart Quizzes", "अभ्यास और स्मार्ट क्विज़"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = AppLabels.t(
                        lang,
                        "Topic-wise AI practice & custom self-tests",
                        "टॉपिक-वार AI अभ्यास और कस्टम स्व-परीक्षण"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textSecondary
                )
            }
            if (stage == QuizStage.RUNNING) {
                AccentPill(
                    text = StudyAnalyticsCalculator.formatTimerClock(elapsedSeconds.toLong()),
                    color = MaterialTheme.colorScheme.tertiary,
                    icon = Icons.Default.Timer
                )
            }
        }

        when (stage) {
            QuizStage.SETUP -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        StudyCard(highlightedBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AccentPill(
                                    text = AppLabels.t(lang, "StudyFlow AI Quiz", "StudyFlow AI क्विज़"),
                                    color = MaterialTheme.colorScheme.primary,
                                    icon = Icons.Default.AutoAwesome
                                )
                                Text(
                                    text = "${profile?.educationLevel ?: "General"} ${profile?.classOrCourse.orEmpty()}".trim(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.textSecondary
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = AppLabels.t(lang, "Select Subject", "विषय चुनें"),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(8.dp))
                            val subjectOptions = if (subjects.isNotEmpty()) subjects.map { it.name } else listOf("General Study")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                subjectOptions.forEach { subj ->
                                    FilterChip(
                                        selected = selectedSubjectName == subj,
                                        onClick = {
                                            selectedSubjectName = subj
                                            selectedChapterName = ""
                                        },
                                        label = { Text(subj) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }

                            if (subjectChapters.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = AppLabels.t(lang, "Chapter (Optional)", "अध्याय (वैकल्पिक)"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    subjectChapters.take(8).forEach { chap ->
                                        FilterChip(
                                            selected = selectedChapterName == chap.title,
                                            onClick = {
                                                selectedChapterName = if (selectedChapterName == chap.title) "" else chap.title
                                            },
                                            label = { Text(chap.title) }
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = topicInput,
                                onValueChange = { topicInput = it },
                                label = {
                                    Text(
                                        AppLabels.t(
                                            lang,
                                            "Specific Topic (e.g., Newton's Laws, Photosynthesis, Fractions)",
                                            "विशिष्ट टॉपिक लिखें (जैसे: गति के नियम, प्रकाश संश्लेषण)"
                                        )
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_topic_input"),
                                shape = RoundedCornerShape(14.dp)
                            )

                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = AppLabels.t(lang, "Question Format", "प्रश्न प्रकार"),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            val formats = listOf(
                                "MIXED" to "Mixed",
                                "MCQ" to "MCQs",
                                "TRUE_FALSE" to "True / False",
                                "SHORT_ANSWER" to "Short Answer"
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                formats.forEach { (code, label) ->
                                    FilterChip(
                                        selected = selectedFormat == code,
                                        onClick = { selectedFormat = code },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f),
                                            selectedLabelColor = MaterialTheme.colorScheme.tertiary
                                        )
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = AppLabels.t(lang, "Number of Questions", "प्रश्नों की संख्या"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.textSecondary
                                )
                                Text(
                                    text = "${questionCountSlider.toInt()} Questions",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = questionCountSlider,
                                onValueChange = { questionCountSlider = it },
                                valueRange = 3f..10f,
                                steps = 6,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )

                            if (generatorState is QuizGeneratorState.Error) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = generatorState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onGenerateAiQuiz(
                                            selectedSubjectName,
                                            selectedChapterName,
                                            topicInput,
                                            selectedFormat,
                                            questionCountSlider.toInt()
                                        )
                                    },
                                    enabled = generatorState !is QuizGeneratorState.Loading,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("generate_ai_quiz_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    if (generatorState is QuizGeneratorState.Loading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(AppLabels.t(lang, "Generating...", "बनाया जा रहा है..."))
                                    } else {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            AppLabels.t(lang, "Generate AI Quiz", "AI क्विज़ बनाएँ"),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showCustomBuilder = true },
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("create_custom_quiz_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(AppLabels.t(lang, "Custom", "कस्टम"))
                                }
                            }
                        }
                    }

                    // Quiz History Section
                    item {
                        SectionHeader(
                            title = AppLabels.t(lang, "Recent Quiz Results", "हाल के क्विज़ परिणाम"),
                            subtitle = AppLabels.t(
                                lang,
                                "${quizAttempts.size} saved practice attempts",
                                "${quizAttempts.size} सहेजे गए अभ्यास प्रयास"
                            )
                        )
                    }

                    if (quizAttempts.isEmpty()) {
                        item {
                            EmptyStateBanner(
                                icon = Icons.Default.Quiz,
                                title = AppLabels.t(lang, "No quizzes completed yet", "अभी कोई क्विज़ पूरा नहीं हुआ"),
                                subtitle = AppLabels.t(
                                    lang,
                                    "Generate a topic-wise AI quiz or build a custom self-test above.",
                                    "ऊपर से AI क्विज़ बनाएँ या अपना कस्टम टेस्ट शुरू करें।"
                                )
                            )
                        }
                    } else {
                        items(quizAttempts, key = { it.id }) { attempt ->
                            QuizAttemptHistoryCard(attempt = attempt)
                        }
                    }
                }
            }

            QuizStage.RUNNING -> {
                val payload = activeQuiz
                if (payload == null || payload.questions.isEmpty()) {
                    stage = QuizStage.SETUP
                } else {
                    val q = payload.questions[currentIndex.coerceIn(0, payload.questions.lastIndex)]
                    val progress = (currentIndex + 1).toFloat() / payload.questions.size.toFloat()

                    LaunchedEffect(currentIndex) {
                        shortAnswerDraft = userAnswers[q.id].orEmpty()
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            // Mandatory AI-generated verification disclaimer badge
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (activeIsAiGenerated) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    if (activeIsAiGenerated) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (activeIsAiGenerated) Icons.Default.AutoAwesome else Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = if (activeIsAiGenerated) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (activeIsAiGenerated) {
                                            "AI-Generated Practice Quiz — Verify against textbook"
                                        } else {
                                            "Custom Self-Test Quiz"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        item {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Question ${currentIndex + 1} of ${payload.questions.size}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = q.questionType.replace("_", " "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ext.textSecondary
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = ext.cardElevated
                                )
                            }
                        }

                        item {
                            StudyCard {
                                Text(
                                    text = q.question,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(14.dp))

                                val effectiveOptions = when {
                                    q.options.isNotEmpty() -> q.options
                                    q.questionType == "TRUE_FALSE" -> listOf("True", "False")
                                    else -> emptyList()
                                }

                                if (effectiveOptions.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        effectiveOptions.forEachIndexed { idx, opt ->
                                            val selected = userAnswers[q.id] == opt
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { userAnswers[q.id] = opt }
                                                    .testTag("quiz_option_$idx"),
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                                else ext.cardElevated,
                                                border = BorderStroke(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else ext.cardBorder
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (selected) MaterialTheme.colorScheme.primary
                                                                else ext.cardSurface
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = ('A' + idx).toString(),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                                            else ext.textSecondary,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    Spacer(Modifier.width(12.dp))
                                                    Text(
                                                        text = opt,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = shortAnswerDraft,
                                        onValueChange = {
                                            shortAnswerDraft = it
                                            userAnswers[q.id] = it
                                        },
                                        label = { Text("Type your short answer") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("quiz_short_answer_input"),
                                        minLines = 2,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                }

                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    val isReported = q.id in reportedQuestions
                                    TextButton(
                                        onClick = {
                                            if (!isReported) {
                                                reportedQuestions.add(q.id)
                                                onReportQuestion("Question #${q.id} flagged for review. Always verify with your official textbook.")
                                            }
                                        },
                                        modifier = Modifier.testTag("report_question_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Flag,
                                            contentDescription = "Report incorrect question",
                                            tint = if (isReported) MaterialTheme.colorScheme.tertiary else ext.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isReported) "Reported" else "Report incorrect question",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isReported) MaterialTheme.colorScheme.tertiary else ext.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { if (currentIndex > 0) currentIndex -= 1 },
                                    enabled = currentIndex > 0,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Previous")
                                }
                                val isLast = currentIndex == payload.questions.lastIndex
                                Button(
                                    onClick = {
                                        if (!isLast) {
                                            currentIndex += 1
                                        } else {
                                            val correct = payload.questions.count { question ->
                                                isAnswerCorrect(question, userAnswers[question.id].orEmpty())
                                            }
                                            onSaveQuizAttempt(
                                                payload.title,
                                                selectedSubjectName,
                                                selectedChapterName,
                                                topicInput,
                                                payload.questions.size,
                                                correct,
                                                elapsedSeconds,
                                                activeIsAiGenerated
                                            )
                                            stage = QuizStage.RESULT
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag(if (isLast) "submit_quiz_button" else "next_question_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text(
                                        text = if (isLast) "Finish & Grade" else "Next",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            QuizStage.RESULT -> {
                val payload = activeQuiz
                if (payload == null) {
                    stage = QuizStage.SETUP
                } else {
                    val total = payload.questions.size
                    val correctCount = payload.questions.count { isAnswerCorrect(it, userAnswers[it.id].orEmpty()) }
                    val incorrectCount = (total - correctCount).coerceAtLeast(0)
                    val accuracy = if (total > 0) (correctCount * 100) / total else 0

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            StudyCard(highlightedBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) {
                                Text(
                                    text = payload.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ResultMetric("Score", "$correctCount/$total", MaterialTheme.colorScheme.primary)
                                    ResultMetric("Accuracy", "$accuracy%", MaterialTheme.colorScheme.tertiary)
                                    ResultMetric("Wrong", "$incorrectCount", MaterialTheme.colorScheme.error)
                                    ResultMetric("Time", StudyAnalyticsCalculator.formatDurationShort(elapsedSeconds.toLong()), MaterialTheme.colorScheme.secondary)
                                }
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        stage = QuizStage.SETUP
                                        activeQuiz = null
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("take_another_quiz_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Back to Quiz Setup", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        item {
                            SectionHeader(
                                title = "Answer Review & Explanations",
                                subtitle = if (activeIsAiGenerated) "AI-generated solutions — verify against textbook" else "Custom quiz review"
                            )
                        }

                        items(payload.questions, key = { it.id }) { q ->
                            val given = userAnswers[q.id].orEmpty()
                            val correct = isAnswerCorrect(q, given)
                            StudyCard(
                                highlightedBorder = if (correct) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (correct) Icons.Default.CheckCircle else Icons.Default.Close,
                                        contentDescription = if (correct) "Correct" else "Incorrect",
                                        tint = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Q${q.id}. ${q.question}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Your answer: ${given.ifBlank { "Skipped" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "Expected answer: ${q.correctAnswer}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (q.explanation.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = q.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomBuilder) {
        CustomQuizBuilderDialog(
            subjectName = selectedSubjectName,
            onDismiss = { showCustomBuilder = false },
            onStartCustomQuiz = { customPayload ->
                showCustomBuilder = false
                activeQuiz = customPayload
                activeIsAiGenerated = false
                currentIndex = 0
                elapsedSeconds = 0
                userAnswers.clear()
                reportedQuestions.clear()
                shortAnswerDraft = ""
                stage = QuizStage.RUNNING
            }
        )
    }
}

private fun isAnswerCorrect(question: GeneratedQuizQuestion, userAnswer: String): Boolean {
    val cleanUser = userAnswer.trim().lowercase()
    val cleanExpected = question.correctAnswer.trim().lowercase()
    if (cleanUser.isEmpty() || cleanExpected.isEmpty()) return false
    return cleanUser == cleanExpected ||
        (question.questionType == "SHORT_ANSWER" && (cleanUser.contains(cleanExpected) || cleanExpected.contains(cleanUser)))
}

@Composable
private fun ResultMetric(label: String, value: String, color: Color) {
    val ext = StudyFlowTokens.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = color,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ext.textSecondary
        )
    }
}

@Composable
private fun QuizAttemptHistoryCard(attempt: QuizAttemptEntity) {
    val ext = StudyFlowTokens.colors
    val dateLabel = remember(attempt.createdAtMillis) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(attempt.createdAtMillis))
    }
    StudyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attempt.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = listOf(attempt.subjectName, attempt.chapterName, attempt.topicName)
                        .filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textSecondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$dateLabel • ${StudyAnalyticsCalculator.formatDurationShort(attempt.timeTakenSeconds.toLong())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.textSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                AccentPill(
                    text = "${attempt.accuracyPercent}%",
                    color = if (attempt.accuracyPercent >= 70) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${attempt.correctAnswers}/${attempt.totalQuestions} correct",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.textSecondary
                )
            }
        }
    }
}

@Composable
private fun CustomQuizBuilderDialog(
    subjectName: String,
    onDismiss: () -> Unit,
    onStartCustomQuiz: (GeneratedQuizPayload) -> Unit
) {
    var title by remember { mutableStateOf("$subjectName Self-Test") }
    var questionText by remember { mutableStateOf("") }
    var answerText by remember { mutableStateOf("") }
    var explanationText by remember { mutableStateOf("") }
    val draftQuestions = remember { mutableStateListOf<GeneratedQuizQuestion>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Practice Quiz") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Quiz Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    label = { Text("Question Prompt") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = answerText,
                    onValueChange = { answerText = it },
                    label = { Text("Expected Short Answer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = explanationText,
                    onValueChange = { explanationText = it },
                    label = { Text("Note / Hint (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        if (questionText.isNotBlank() && answerText.isNotBlank()) {
                            draftQuestions.add(
                                GeneratedQuizQuestion(
                                    id = draftQuestions.size + 1,
                                    questionType = "SHORT_ANSWER",
                                    question = questionText.trim(),
                                    options = emptyList(),
                                    correctAnswer = answerText.trim(),
                                    explanation = explanationText.trim()
                                )
                            )
                            questionText = ""
                            answerText = ""
                            explanationText = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Question (${draftQuestions.size} added)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalList = draftQuestions.toMutableList()
                    if (questionText.isNotBlank() && answerText.isNotBlank()) {
                        finalList.add(
                            GeneratedQuizQuestion(
                                id = finalList.size + 1,
                                questionType = "SHORT_ANSWER",
                                question = questionText.trim(),
                                options = emptyList(),
                                correctAnswer = answerText.trim(),
                                explanation = explanationText.trim()
                            )
                        )
                    }
                    if (finalList.isNotEmpty()) {
                        onStartCustomQuiz(
                            GeneratedQuizPayload(
                                title = title.trim().ifBlank { "$subjectName Custom Quiz" },
                                disclaimer = "Custom student-authored self-test",
                                questions = finalList
                            )
                        )
                    }
                },
                enabled = draftQuestions.isNotEmpty() || (questionText.isNotBlank() && answerText.isNotBlank())
            ) {
                Text("Start Quiz")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

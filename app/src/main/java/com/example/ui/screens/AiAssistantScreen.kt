package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.AppLabels
import com.example.data.local.SubjectEntity
import com.example.data.local.UserProfileEntity
import com.example.ui.components.AccentPill
import com.example.ui.components.StudyCard
import com.example.ui.theme.StudyFlowTokens
import com.example.ui.viewmodel.AiChatMessage
import com.example.ui.viewmodel.AiGenerationState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    profile: UserProfileEntity?,
    subjects: List<SubjectEntity>,
    messages: List<AiChatMessage>,
    aiState: AiGenerationState,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onToggleAiDataPermission: (Boolean) -> Unit,
    onOpenQuizScreen: () -> Unit
) {
    val ext = StudyFlowTokens.colors
    val lang = profile?.language ?: "en"
    var inputText by remember { mutableStateOf("") }
    var lastFailedPrompt by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val isBusy = aiState is AiGenerationState.Loading || aiState is AiGenerationState.Streaming
    val primarySubject = subjects.firstOrNull()?.name ?: "my subjects"
    val targetExamLabel = profile?.targetExams?.firstOrNull() ?: profile?.classOrCourse?.ifBlank { null } ?: "my exams"

    val quickActions = remember(lang, primarySubject, targetExamLabel) {
        listOf(
            "Ask a Doubt" to "I have a doubt in $primarySubject. Can you explain a tricky concept step-by-step?",
            "Create Study Plan" to "Create a realistic 7-day study plan for my selected subjects and daily study target.",
            "Explain a Topic" to "Explain an important foundational topic from $primarySubject with clear examples.",
            "Generate Quiz" to "__OPEN_QUIZ__",
            "Analyze My Progress" to "Analyze my current study progress and suggest specific improvements for my weak areas.",
            "Create Revision Notes" to "Create concise bullet-point revision notes and formulas for $primarySubject.",
            "Prepare for Exam" to "Give me a structured preparation & revision strategy for $targetExamLabel."
        )
    }

    LaunchedEffect(messages.size, aiState) {
        val totalItems = messages.size + 2
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_button")) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Image(
                painter = painterResource(id = R.drawable.img_ai_companion_1797189388441),
                contentDescription = "StudyFlow AI Avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "StudyFlow AI",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                val contextSummary = listOfNotNull(
                    profile?.classOrCourse?.takeIf { it.isNotBlank() } ?: profile?.educationLevel,
                    profile?.board?.takeIf { it.isNotBlank() },
                    profile?.targetExams?.firstOrNull()
                ).joinToString(" • ")
                Text(
                    text = contextSummary.ifBlank { "Adaptive Student Mentor" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (messages.isNotEmpty()) {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("ai_clear_chat_button")
                ) {
                    Icon(
                        Icons.Default.DeleteSweep,
                        contentDescription = "Clear conversation",
                        tint = ext.textSecondary
                    )
                }
            }
        }

        // Conversation + Welcome / Quick Actions
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Academic context & Privacy Permission card
            item {
                StudyCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = AppLabels.t(
                                        lang,
                                        "Share my real study stats with AI",
                                        "AI के साथ मेरे वास्तविक अध्ययन आँकड़े साझा करें"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (profile?.aiDataPermission == true) {
                                        "Enabled — AI can analyze your logged sessions & streak"
                                    } else {
                                        "Off — AI only sees your class, board & selected subjects"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textSecondary
                                )
                            }
                        }
                        Switch(
                            checked = profile?.aiDataPermission == true,
                            onCheckedChange = onToggleAiDataPermission,
                            modifier = Modifier.testTag("ai_permission_toggle")
                        )
                    }
                }
            }

            // Quick Actions Grid
            item {
                Column {
                    Text(
                        text = AppLabels.t(lang, "Quick Study Actions", "त्वरित अध्ययन विकल्प"),
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickActions.forEach { (label, prompt) ->
                            AssistChip(
                                onClick = {
                                    if (prompt == "__OPEN_QUIZ__") {
                                        onOpenQuizScreen()
                                    } else if (!isBusy) {
                                        lastFailedPrompt = prompt
                                        onSendMessage(prompt)
                                    }
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = ext.cardSurface,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                border = BorderStroke(1.dp, ext.cardBorder)
                            )
                        }
                    }
                }
            }

            if (messages.isEmpty() && aiState is AiGenerationState.Idle) {
                item {
                    StudyCard(highlightedBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) {
                        AccentPill(
                            text = if (lang == "hi") "हिन्दी + English समर्थित" else "English & Hindi Supported",
                            color = MaterialTheme.colorScheme.primary,
                            icon = Icons.Default.AutoAwesome
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = AppLabels.t(
                                lang,
                                "Hi ${profile?.displayName?.ifBlank { "Student" } ?: "Student"}! Ask any doubt, paste a chapter topic, or request a personalized study plan tailored to your level.",
                                "नमस्ते ${profile?.displayName?.ifBlank { "विद्यार्थी" } ?: "विद्यार्थी"}! कोई भी शंका पूछें, टॉपिक समझें, या अपनी कक्षा के अनुसार स्टडी प्लान बनवाएँ।"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Chat Messages
            items(messages, key = { it.id }) { msg ->
                ChatBubble(text = msg.text, fromUser = msg.fromUser)
            }

            // Streaming / Loading bubble
            when (aiState) {
                is AiGenerationState.Loading -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ext.cardSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = AppLabels.t(lang, "StudyFlow AI is thinking...", "StudyFlow AI उत्तर तैयार कर रहा है..."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textSecondary
                                )
                            }
                        }
                    }
                }
                is AiGenerationState.Streaming -> {
                    item {
                        ChatBubble(text = aiState.partialText, fromUser = false, isStreaming = true)
                    }
                }
                is AiGenerationState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = aiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f)
                                )
                                val retryPrompt = lastFailedPrompt ?: messages.lastOrNull { it.fromUser }?.text
                                if (!retryPrompt.isNullOrBlank()) {
                                    TextButton(onClick = { onSendMessage(retryPrompt) }) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }
                }
                AiGenerationState.Idle -> Unit
            }
        }

        // Message Composer Bar
        Surface(
            color = ext.cardSurface,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            AppLabels.t(
                                lang,
                                "Ask a doubt, topic, or study plan...",
                                "कोई शंका, टॉपिक या स्टडी प्लान पूछें..."
                            )
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_message_input")
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = if (inputText.isNotBlank() && !isBusy) MaterialTheme.colorScheme.primary else ext.cardElevated,
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = {
                            val prompt = inputText.trim()
                            if (prompt.isNotEmpty() && !isBusy) {
                                lastFailedPrompt = prompt
                                inputText = ""
                                onSendMessage(prompt)
                            }
                        },
                        enabled = inputText.isNotBlank() && !isBusy,
                        modifier = Modifier.testTag("ai_send_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send to StudyFlow AI",
                            tint = if (inputText.isNotBlank() && !isBusy) MaterialTheme.colorScheme.onPrimary else ext.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(text: String, fromUser: Boolean, isStreaming: Boolean = false) {
    val ext = StudyFlowTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (fromUser) 18.dp else 4.dp,
                bottomEnd = if (fromUser) 4.dp else 18.dp
            ),
            color = if (fromUser) MaterialTheme.colorScheme.primary else ext.cardSurface,
            border = if (fromUser) null else BorderStroke(1.dp, ext.cardBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (fromUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                if (isStreaming) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Streaming...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

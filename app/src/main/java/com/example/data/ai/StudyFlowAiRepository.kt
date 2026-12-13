package com.example.data.ai

import android.util.Log
import com.example.data.local.UserProfileEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "StudyFlowAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class GeneratedQuizQuestion(
    val id: Int,
    val questionType: String, // MCQ, TRUE_FALSE, SHORT_ANSWER
    val question: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanation: String
)

data class GeneratedQuizPayload(
    val title: String,
    val disclaimer: String,
    val questions: List<GeneratedQuizQuestion>
)

class StudyFlowAiRepository {

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short quiz title"),
            "disclaimer" to Schema.string(description = "Notice that questions are AI-generated and should be verified against official textbooks"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "questionType" to Schema.enumeration(
                            values = listOf("MCQ", "TRUE_FALSE", "SHORT_ANSWER"),
                            description = "Question format"
                        ),
                        "question" to Schema.string(description = "Clear age-appropriate question text"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "4 choices for MCQ, ['True', 'False'] for TRUE_FALSE, or empty list for SHORT_ANSWER"
                        ),
                        "correctAnswer" to Schema.string(description = "Exact correct option string or concise expected answer"),
                        "explanation" to Schema.string(description = "Step-by-step explanation appropriate for the student level")
                    )
                ),
                description = "List of practice questions"
            )
        )
    )

    private fun createChatModel(modelName: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )

    private fun quizGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quizSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = quizGenerationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = quizGenerationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun buildSystemPrompt(
        profile: UserProfileEntity?,
        selectedSubjects: List<String>,
        optionalStudySummary: String?
    ): String {
        val level = profile?.educationLevel ?: "Secondary School"
        val classOrCourse = profile?.classOrCourse.orEmpty()
        val board = profile?.board.orEmpty()
        val stream = profile?.stream.orEmpty()
        val exams = profile?.targetExams?.joinToString(", ").orEmpty()
        val lang = if (profile?.language == "hi") "Hindi (Devanagari, with standard English technical terms in parentheses when helpful)" else "English"

        val toneGuidance = when (level) {
            "Primary School" -> "Use very simple, warm, encouraging words and fun everyday examples suitable for a young primary school child. Keep answers short and clear."
            "Middle School", "Secondary School" -> "Explain textbook concepts clearly, solve Mathematics step-by-step, and provide structured Science/Social Science revision notes."
            "Senior Secondary" -> "Provide thorough board-exam and numerical problem-solving steps, clear formulas, and chapter-wise revision plans."
            "Competitive Exam Preparation" -> "Focus on high-yield conceptual depth, exam-level shortcuts/derivations, practice MCQs, weak-area targeting, and realistic revision strategies."
            else -> "Provide university/college-level structured academic explanations, derivations, and concise study plans."
        }

        val statsBlock = if (profile?.aiDataPermission == true && !optionalStudySummary.isNullOrBlank()) {
            "\nAuthorized Student Study Summary (shared with explicit student permission):\n$optionalStudySummary"
        } else {
            "\nStudent has NOT granted permission to view personal study statistics; do not invent or guess their study hours or mock test scores."
        }

        return """
            You are StudyFlow AI, an intelligent, honest educational companion inside the StudyFlow Android app.
            Student Profile:
            - Education Level: $level
            - Class / Course: ${classOrCourse.ifBlank { "Not specified" }}
            - Board: ${board.ifBlank { "Not specified" }}
            - Stream / Degree: ${stream.ifBlank { profile?.degreeCourse.orEmpty().ifBlank { "Not specified" } }}
            - Target Examinations: ${exams.ifBlank { "None selected" }}
            - Selected Subjects: ${selectedSubjects.joinToString(", ").ifBlank { "General" }}
            - Preferred Language: $lang
            $statsBlock

            Pedagogical Guidance:
            $toneGuidance

            Strict Accuracy & Safety Rules:
            1. NEVER fabricate official syllabus details, official exam dates, cutoff marks, or student performance statistics.
            2. If official syllabus details or exam dates are uncertain or unverified, explicitly mark them as "[Unverified — please check official board/exam notification or paste your syllabus]".
            3. Always respond in the student's preferred language unless the student writes in the other language (support both Hindi and English seamlessly).
            4. Keep explanations structured, clean, and directly actionable.
        """.trimIndent()
    }

    suspend fun streamChatReply(
        profile: UserProfileEntity?,
        selectedSubjects: List<String>,
        optionalStudySummary: String?,
        history: List<Content>,
        userMessage: String,
        onDelta: (String) -> Unit
    ): String {
        val systemPrompt = buildSystemPrompt(profile, selectedSubjects, optionalStudySummary)
        val primary = createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
        val fallback = createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onDelta(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generatePracticeQuiz(
        profile: UserProfileEntity?,
        subject: String,
        chapter: String,
        topic: String,
        questionFormat: String, // "MIXED", "MCQ", "TRUE_FALSE", "SHORT_ANSWER"
        questionCount: Int
    ): GeneratedQuizPayload {
        val level = profile?.educationLevel ?: "Secondary School"
        val classOrCourse = profile?.classOrCourse.orEmpty()
        val board = profile?.board.orEmpty()
        val exams = profile?.targetExams?.joinToString(", ").orEmpty()
        val lang = if (profile?.language == "hi") "Hindi" else "English"

        val formatInstruction = when (questionFormat) {
            "MCQ" -> "Generate strictly MCQ questions with 4 distinct options each."
            "TRUE_FALSE" -> "Generate strictly TRUE_FALSE questions with options ['True', 'False']."
            "SHORT_ANSWER" -> "Generate strictly SHORT_ANSWER questions with empty options list and a concise exact correctAnswer."
            else -> "Generate a balanced mix of MCQ, TRUE_FALSE, and SHORT_ANSWER questions."
        }

        val prompt = """
            Generate a $questionCount-question practice quiz in $lang for a student with:
            Education Level: $level, Class/Course: $classOrCourse, Board: $board, Target Exams: ${exams.ifBlank { "General" }}.
            Subject: $subject
            Chapter: ${chapter.ifBlank { "Core Fundamentals" }}
            Topic: ${topic.ifBlank { "General Practice" }}
            $formatInstruction
            Keep difficulty strictly age-appropriate and syllabus-aligned for $level $classOrCourse.
            Include a clear step-by-step explanation for every question.
            Do NOT fabricate official exam dates or claims of official past papers unless clearly labeled as practice questions.
        """.trimIndent()

        val jsonString = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("StudyFlow AI returned an empty quiz response.")
        }

        val root = JSONObject(jsonString)
        val title = root.optString("title", "$subject Practice Quiz")
        val disclaimer = root.optString(
            "disclaimer",
            "AI-Generated Practice Quiz — Verify answers against your official textbook."
        )
        val arr = root.getJSONArray("questions")
        val questions = (0 until arr.length()).map { idx ->
            val item = arr.getJSONObject(idx)
            val optsArr = item.optJSONArray("options")
            val options = if (optsArr != null) {
                (0 until optsArr.length()).map { optsArr.getString(it) }
            } else emptyList()
            GeneratedQuizQuestion(
                id = idx + 1,
                questionType = item.optString("questionType", "MCQ"),
                question = item.getString("question"),
                options = options,
                correctAnswer = item.getString("correctAnswer"),
                explanation = item.optString("explanation", "")
            )
        }
        return GeneratedQuizPayload(title = title, disclaimer = disclaimer, questions = questions)
    }
}

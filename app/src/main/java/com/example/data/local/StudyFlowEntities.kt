package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

class StudyFlowTypeConverters {
    @TypeConverter
    fun fromStringList(list: List<String>): String =
        list.joinToString(separator = "|||") { it.replace("|||", " ") }

    @TypeConverter
    fun toStringList(raw: String): List<String> =
        if (raw.isBlank()) emptyList() else raw.split("|||").filter { it.isNotBlank() }
}

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val displayName: String,
    val educationLevel: String,
    val classOrCourse: String,
    val board: String,
    val stream: String = "",
    val degreeCourse: String = "",
    val semester: String = "",
    val targetExams: List<String> = emptyList(),
    val targetExamYear: String = "2027",
    val dailyGoalMinutes: Int = 180,
    val language: String = "en",
    val studySchedule: String = "Flexible Schedule",
    val weakSubjects: List<String> = emptyList(),
    val strongSubjects: List<String> = emptyList(),
    val darkTheme: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val aiDataPermission: Boolean = false,
    val pomodoroWorkMinutes: Int = 25,
    val pomodoroBreakMinutes: Int = 5,
    val onboardingCompleted: Boolean = false,
    val publicProfileEnabled: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val examTag: String,
    val colorHex: String,
    val targetHours: Int = 40,
    val customSubject: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "chapters")
data class ChapterEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val subjectId: String,
    val examTag: String,
    val title: String,
    val syllabusSource: String = "Starter Template — Verify against official syllabus",
    val academicYear: String = "2026-27",
    val status: String = "NOT_STARTED",
    val completionPercent: Int = 0,
    val practiceCount: Int = 0,
    val revisionCount: Int = 0,
    val notesSummary: String = "",
    val topics: List<String> = emptyList(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val subjectId: String,
    val subjectName: String,
    val chapterName: String = "",
    val topicName: String = "",
    val studyMode: String = "Self Study",
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Long,
    val pausedSeconds: Long = 0L,
    val goalMinutes: Int = 0,
    val dateKey: String,
    val manualEntry: Boolean = false,
    val pomodoroCount: Int = 0,
    val notes: String = "",
    val syncedToCloud: Boolean = false
)

@Entity(tableName = "study_tasks")
data class StudyTaskEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val description: String = "",
    val taskType: String = "Homework",
    val subjectId: String = "",
    val subjectName: String = "",
    val examTag: String = "",
    val priority: String = "MEDIUM",
    val dueDateMillis: Long,
    val completed: Boolean = false,
    val reminderEnabled: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "timetable_slots")
data class TimetableSlotEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val slotType: String = "STUDY",
    val subjectName: String = "",
    val examTag: String = "",
    val dayOfWeek: Int = 1, // 1=Mon..7=Sun, 0=Every day
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val repeatWeekly: Boolean = true,
    val reminderEnabled: Boolean = false,
    val colorHex: String = "#70F05D",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_notes")
data class StudyNoteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val content: String,
    val subjectName: String,
    val chapterName: String = "",
    val noteType: String = "PERSONAL",
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val imageUri: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "exam_goals")
data class ExamGoalEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val examName: String,
    val targetYear: String,
    val syllabusSource: String = "Configurable — Verify official syllabus",
    val academicYear: String = "2026-27",
    val subjects: List<String> = emptyList(),
    val mockTestsTaken: Int = 0,
    val avgMockScore: Int = 0,
    val pyqSolved: Int = 0,
    val pyqTotal: Int = 100,
    val customExam: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val subjectName: String,
    val chapterName: String = "",
    val topicName: String = "",
    val totalQuestions: Int,
    val correctAnswers: Int,
    val incorrectAnswers: Int,
    val accuracyPercent: Int,
    val timeTakenSeconds: Int,
    val aiGenerated: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

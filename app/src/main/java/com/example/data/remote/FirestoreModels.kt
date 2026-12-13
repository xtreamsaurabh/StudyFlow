package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val educationLevel: String = "Secondary School",
    val classOrCourse: String = "",
    val board: String = "",
    val stream: String = "",
    val degreeCourse: String = "",
    val semester: String = "",
    val targetExams: List<String> = emptyList(),
    val targetExamYear: String = "2027",
    val dailyGoalMinutes: Long = 180L,
    val language: String = "en",
    val studySchedule: String = "Flexible Schedule",
    val weakSubjects: List<String> = emptyList(),
    val strongSubjects: List<String> = emptyList(),
    val darkTheme: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val aiDataPermission: Boolean = false,
    val pomodoroWorkMinutes: Long = 25L,
    val pomodoroBreakMinutes: Long = 5L,
    val onboardingCompleted: Boolean = false,
    val publicProfileEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsSubject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val examTag: String = "",
    val colorHex: String = "#70F05D",
    val targetHours: Long = 40L,
    val customSubject: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsChapter(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val examTag: String = "",
    val title: String = "",
    val syllabusSource: String = "",
    val academicYear: String = "2026-27",
    val status: String = "NOT_STARTED",
    val completionPercent: Long = 0L,
    val practiceCount: Long = 0L,
    val revisionCount: Long = 0L,
    val notesSummary: String = "",
    val topics: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsStudySession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val chapterName: String = "",
    val topicName: String = "",
    val studyMode: String = "Self Study",
    val startTimeMillis: Long = 0L,
    val endTimeMillis: Long = 0L,
    val durationSeconds: Long = 0L,
    val pausedSeconds: Long = 0L,
    val goalMinutes: Long = 0L,
    val dateKey: String = "",
    val manualEntry: Boolean = false,
    val pomodoroCount: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsStudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val taskType: String = "Homework",
    val subjectId: String = "",
    val subjectName: String = "",
    val examTag: String = "",
    val priority: String = "MEDIUM",
    val dueDateMillis: Long = 0L,
    val completed: Boolean = false,
    val reminderEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsTimetableSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val slotType: String = "STUDY",
    val subjectName: String = "",
    val examTag: String = "",
    val dayOfWeek: Long = 1L,
    val startMinuteOfDay: Long = 540L,
    val endMinuteOfDay: Long = 600L,
    val repeatWeekly: Boolean = true,
    val reminderEnabled: Boolean = false,
    val colorHex: String = "#70F05D",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsStudyNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val subjectName: String = "",
    val chapterName: String = "",
    val noteType: String = "PERSONAL",
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val imageUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsExamGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val examName: String = "",
    val targetYear: String = "2027",
    val syllabusSource: String = "",
    val academicYear: String = "2026-27",
    val subjects: List<String> = emptyList(),
    val mockTestsTaken: Long = 0L,
    val avgMockScore: Long = 0L,
    val pyqSolved: Long = 0L,
    val pyqTotal: Long = 100L,
    val customExam: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsQuizAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subjectName: String = "",
    val chapterName: String = "",
    val topicName: String = "",
    val totalQuestions: Long = 0L,
    val correctAnswers: Long = 0L,
    val incorrectAnswers: Long = 0L,
    val accuracyPercent: Long = 0L,
    val timeTakenSeconds: Long = 0L,
    val aiGenerated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsStudyGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val creatorId: String = "",
    val educationLevel: String = "",
    val classOrBoard: String = "",
    val subjectTag: String = "",
    val examTag: String = "",
    val inviteCode: String = "",
    val visibility: String = "PUBLIC",
    val dailyTargetMinutes: Long = 120L,
    val memberUids: List<String> = emptyList(),
    val memberCount: Long = 1L,
    val announcement: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsGroupMember(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val groupVisibility: String = "PUBLIC",
    val memberUids: List<String> = emptyList(),
    val todayMinutes: Long = 0L,
    val totalMinutes: Long = 0L,
    val attendanceDays: Long = 0L,
    val lastCheckInDate: String = "",
    val role: String = "MEMBER",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsGroupMessage(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val groupVisibility: String = "PUBLIC",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val flagged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

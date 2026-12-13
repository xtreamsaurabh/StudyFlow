package com.example

import com.example.data.catalog.EducationCatalog
import com.example.data.local.ActiveTimerSnapshot
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.ui.viewmodel.StudyAnalyticsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class StudyFlowUnitTests {

    @Test
    fun educationCatalog_dynamicallyAdaptsSubjectsAcrossAllStudentLevels() {
        // Class 1 Primary School -> EVS, Hindi, English, Mathematics, GK
        val primary = EducationCatalog.suggestSubjects(
            educationLevel = "Primary School",
            classOrCourse = "Class 3",
            board = "CBSE",
            stream = "",
            degreeCourse = "",
            targetExams = emptyList()
        ).map { it.name }
        assertTrue(primary.contains("Environmental Studies"))
        assertTrue(primary.contains("Mathematics"))
        assertFalse(primary.contains("Accountancy"))

        // Class 10 Secondary -> Science, Social Science, Mathematics
        val class10 = EducationCatalog.suggestSubjects(
            educationLevel = "Secondary School",
            classOrCourse = "Class 10",
            board = "ICSE",
            stream = "",
            degreeCourse = "",
            targetExams = emptyList()
        ).map { it.name }
        assertTrue(class10.contains("Science"))
        assertTrue(class10.contains("Social Science"))

        // Class 12 Commerce -> Accountancy, Business Studies, Economics (NOT Physics/Biology)
        val commerce = EducationCatalog.suggestSubjects(
            educationLevel = "Senior Secondary",
            classOrCourse = "Class 12",
            board = "CBSE",
            stream = "Commerce",
            degreeCourse = "",
            targetExams = emptyList()
        ).map { it.name }
        assertTrue(commerce.contains("Accountancy"))
        assertTrue(commerce.contains("Business Studies"))
        assertFalse(commerce.contains("Biology"))

        // Class 12 PCM + JEE Advanced -> merges board + competitive exam without duplicate names
        val pcmJee = EducationCatalog.suggestSubjects(
            educationLevel = "Senior Secondary",
            classOrCourse = "Class 12",
            board = "CBSE",
            stream = "Science PCM",
            degreeCourse = "",
            targetExams = listOf("JEE Advanced")
        )
        assertEquals(pcmJee.size, pcmJee.map { it.name.lowercase() }.toSet().size)
        assertTrue(pcmJee.any { it.name == "Physics" })

        // College CS -> Data Structures, OS, DBMS
        val collegeCs = EducationCatalog.suggestSubjects(
            educationLevel = "University",
            classOrCourse = "Undergraduate",
            board = "",
            stream = "",
            degreeCourse = "B.Tech Computer Science",
            targetExams = emptyList()
        ).map { it.name }
        assertTrue(collegeCs.contains("Data Structures & Algorithms"))
        assertTrue(collegeCs.contains("Operating Systems"))

        // UPSC Competitive Exam -> History, Polity, Geography, Economy, Current Affairs
        val upsc = EducationCatalog.suggestSubjects(
            educationLevel = "Competitive Exam Preparation",
            classOrCourse = "",
            board = "",
            stream = "",
            degreeCourse = "",
            targetExams = listOf("UPSC")
        ).map { it.name }
        assertTrue(upsc.contains("Polity"))
        assertTrue(upsc.contains("Current Affairs"))
    }

    @Test
    fun analyticsCalculator_computesZeroStatsWhenEmptyAndAccurateStreakAndGoalWhenPopulated() {
        // Brand new user -> strictly zero fake stats
        val empty = StudyAnalyticsCalculator.calculate(emptyList(), emptyList(), dailyGoalMinutes = 180)
        assertEquals(0L, empty.todaySeconds)
        assertEquals(0, empty.goalCompletionPercent)
        assertEquals(0, empty.currentStreakDays)
        assertEquals(0, empty.totalSessionsCount)

        // Two consecutive days (yesterday & today)
        val todayCal = Calendar.getInstance()
        val todayKey = StudyAnalyticsCalculator.todayDateKey(todayCal.timeInMillis)
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayKey = StudyAnalyticsCalculator.todayDateKey(yesterdayCal.timeInMillis)

        val nowMs = todayCal.timeInMillis
        val yestMs = yesterdayCal.timeInMillis
        val sessions = listOf(
            StudySessionEntity(
                id = "s1",
                userId = "u1",
                subjectId = "sub1",
                subjectName = "Physics",
                startTimeMillis = nowMs - 3_600_000L,
                endTimeMillis = nowMs,
                durationSeconds = 3600L, // 60m today
                dateKey = todayKey
            ),
            StudySessionEntity(
                id = "s2",
                userId = "u1",
                subjectId = "sub2",
                subjectName = "Mathematics",
                startTimeMillis = nowMs - 1_800_000L,
                endTimeMillis = nowMs,
                durationSeconds = 1800L, // 30m today -> 90m total today = 50% of 180m goal
                dateKey = todayKey
            ),
            StudySessionEntity(
                id = "s3",
                userId = "u1",
                subjectId = "sub1",
                subjectName = "Physics",
                startTimeMillis = yestMs - 2_400_000L,
                endTimeMillis = yestMs,
                durationSeconds = 2400L, // 40m yesterday
                dateKey = yesterdayKey
            )
        )
        val tasks = listOf(
            StudyTaskEntity(id = "t1", userId = "u1", title = "HW", dueDateMillis = nowMs, completed = true),
            StudyTaskEntity(id = "t2", userId = "u1", title = "Rev", dueDateMillis = nowMs, completed = false)
        )

        val stats = StudyAnalyticsCalculator.calculate(sessions, tasks, dailyGoalMinutes = 180)
        assertEquals(5400L, stats.todaySeconds)
        assertEquals(50, stats.goalCompletionPercent)
        assertEquals(2, stats.currentStreakDays)
        assertEquals(3600L, stats.longestSessionSeconds)
        assertEquals(3, stats.totalSessionsCount)
        assertTrue(stats.productivityScore > 0)
        assertEquals("Physics", stats.subjectDistribution.first().subjectName)
    }

    @Test
    fun activeTimerSnapshot_excludesPausedDurationAccurately() {
        val startWall = 1_000_000L
        val runningSnap = ActiveTimerSnapshot(
            active = true,
            running = true,
            paused = false,
            sessionId = "ses_test",
            subjectId = "sub1",
            subjectName = "Chemistry",
            sessionStartWallMs = startWall,
            lastResumeWallMs = startWall + 50_000L,
            lastResumeRealtimeMs = 0L,
            accumulatedActiveMs = 30_000L, // 30s active before pause
            accumulatedPausedMs = 20_000L, // 20s paused
            lastPauseWallMs = 0L
        )
        // 15 seconds after resuming -> 30s + 15s = 45s active, 20s paused
        val nowWall = startWall + 65_000L
        assertEquals(45_000L, runningSnap.computeCurrentActiveMs(nowRealtimeMs = 0L, nowWallMs = nowWall))
        assertEquals(20_000L, runningSnap.computeCurrentPausedMs(nowWallMs = nowWall))

        // While paused, active time freezes and paused time accumulates
        val pausedSnap = runningSnap.copy(
            running = false,
            paused = true,
            accumulatedActiveMs = 45_000L,
            lastPauseWallMs = nowWall
        )
        val laterWall = nowWall + 10_000L
        assertEquals(45_000L, pausedSnap.computeCurrentActiveMs(nowRealtimeMs = 0L, nowWallMs = laterWall))
        assertEquals(30_000L, pausedSnap.computeCurrentPausedMs(nowWallMs = laterWall))
    }
}

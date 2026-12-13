package com.example.ui.viewmodel

import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.TimetableSlotEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyPoint(
    val dateKey: String,
    val shortLabel: String,
    val totalSeconds: Long
)

data class SubjectDistributionItem(
    val subjectName: String,
    val totalSeconds: Long,
    val fraction: Float
)

data class RealStudyAnalytics(
    val todaySeconds: Long = 0L,
    val goalCompletionPercent: Int = 0,
    val currentStreakDays: Int = 0,
    val totalSecondsAllTime: Long = 0L,
    val totalSessionsCount: Int = 0,
    val averageDailySecondsLast7: Long = 0L,
    val longestSessionSeconds: Long = 0L,
    val last7Days: List<DailyPoint> = emptyList(),
    val last8Weeks: List<DailyPoint> = emptyList(),
    val last12Months: List<DailyPoint> = emptyList(),
    val heatmapByDate: Map<String, Long> = emptyMap(),
    val subjectDistribution: List<SubjectDistributionItem> = emptyList(),
    val productivityScore: Int = 0,
    val weekOverWeekDeltaPercent: Int = 0
)

object StudyAnalyticsCalculator {

    private val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val dayLabelFormat = SimpleDateFormat("EEE", Locale.US)
    private val monthLabelFormat = SimpleDateFormat("MMM", Locale.US)

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String =
        dateKeyFormat.format(Date(nowMillis))

    fun dateKeyOffsetDays(daysOffset: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, daysOffset)
        }
        return dateKeyFormat.format(cal.time)
    }

    fun formatDurationShort(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0L)
        val hours = s / 3600
        val mins = (s % 3600) / 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            mins > 0 -> "${mins}m"
            s > 0 -> "${s}s"
            else -> "0m"
        }
    }

    fun formatTimerClock(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0L)
        val hours = s / 3600
        val mins = (s % 3600) / 60
        val secs = s % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatMinuteOfDay(minute: Int): String {
        val clamped = minute.coerceIn(0, 1440)
        val h24 = (clamped / 60) % 24
        val m = clamped % 60
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun calculate(
        sessions: List<StudySessionEntity>,
        tasks: List<StudyTaskEntity>,
        dailyGoalMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): RealStudyAnalytics {
        val todayKey = todayDateKey(nowMillis)
        val byDate = sessions.groupBy { it.dateKey }.mapValues { (_, list) ->
            list.sumOf { it.durationSeconds }
        }

        val todaySeconds = byDate[todayKey] ?: 0L
        val goalSeconds = (dailyGoalMinutes.coerceAtLeast(1) * 60L)
        val goalPct = ((todaySeconds * 100L) / goalSeconds).toInt().coerceIn(0, 100)

        // Streak calculation (consecutive days with >= 60s studied ending today or yesterday)
        var streak = 0
        var offset = if ((byDate[todayKey] ?: 0L) > 0L) 0 else -1
        while (offset > -3650) {
            val key = dateKeyOffsetDays(offset, nowMillis)
            if ((byDate[key] ?: 0L) > 0L) {
                streak++
                offset--
            } else {
                break
            }
        }

        val totalAllTime = sessions.sumOf { it.durationSeconds }
        val longest = sessions.maxOfOrNull { it.durationSeconds } ?: 0L

        // Last 7 days bar data
        val last7 = (-6..0).map { d ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, d)
            }
            val key = dateKeyFormat.format(cal.time)
            val label = dayLabelFormat.format(cal.time)
            DailyPoint(key, label, byDate[key] ?: 0L)
        }
        val avg7 = if (last7.isNotEmpty()) last7.sumOf { it.totalSeconds } / 7L else 0L

        // Previous 7 days for WoW trend
        val prev7Total = (-13..-7).sumOf { d -> byDate[dateKeyOffsetDays(d, nowMillis)] ?: 0L }
        val curr7Total = last7.sumOf { it.totalSeconds }
        val wowDelta = when {
            prev7Total == 0L && curr7Total > 0L -> 100
            prev7Total == 0L -> 0
            else -> (((curr7Total - prev7Total) * 100L) / prev7Total).toInt()
        }

        // Last 8 weeks
        val last8Weeks = (7 downTo 0).map { weeksAgo ->
            val startOff = -(weeksAgo * 7 + 6)
            val endOff = -(weeksAgo * 7)
            val sum = (startOff..endOff).sumOf { d -> byDate[dateKeyOffsetDays(d, nowMillis)] ?: 0L }
            DailyPoint(
                dateKey = dateKeyOffsetDays(startOff, nowMillis),
                shortLabel = if (weeksAgo == 0) "This Wk" else "W-${weeksAgo}",
                totalSeconds = sum
            )
        }

        // Last 12 months
        val byMonth = sessions.groupBy { it.dateKey.take(7) }.mapValues { (_, list) ->
            list.sumOf { it.durationSeconds }
        }
        val last12Months = (11 downTo 0).map { monthsAgo ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.MONTH, -monthsAgo)
            }
            val ym = String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
            DailyPoint(ym, monthLabelFormat.format(cal.time), byMonth[ym] ?: 0L)
        }

        // Subject distribution
        val subjectMap = sessions.groupBy { it.subjectName.ifBlank { "General" } }
            .mapValues { (_, list) -> list.sumOf { it.durationSeconds } }
            .entries
            .sortedByDescending { it.value }
        val denom = totalAllTime.coerceAtLeast(1L).toFloat()
        val subjectDist = subjectMap.map { (name, secs) ->
            SubjectDistributionItem(name, secs, (secs / denom).coerceIn(0f, 1f))
        }

        // Real Productivity Score (0..100): 50% daily goal adherence + 25% streak consistency + 25% task completion
        val completedTasks = tasks.count { it.completed }
        val taskRatio = if (tasks.isEmpty()) 0f else completedTasks.toFloat() / tasks.size.toFloat()
        val streakScore = (streak.coerceAtMost(7) / 7f) * 25f
        val prodScore = if (sessions.isEmpty() && tasks.isEmpty()) {
            0
        } else {
            ((goalPct * 0.5f) + streakScore + (taskRatio * 25f)).toInt().coerceIn(0, 100)
        }

        return RealStudyAnalytics(
            todaySeconds = todaySeconds,
            goalCompletionPercent = goalPct,
            currentStreakDays = streak,
            totalSecondsAllTime = totalAllTime,
            totalSessionsCount = sessions.size,
            averageDailySecondsLast7 = avg7,
            longestSessionSeconds = longest,
            last7Days = last7,
            last8Weeks = last8Weeks,
            last12Months = last12Months,
            heatmapByDate = byDate,
            subjectDistribution = subjectDist,
            productivityScore = prodScore,
            weekOverWeekDeltaPercent = wowDelta
        )
    }

    fun findOverlaps(
        existing: List<TimetableSlotEntity>,
        candidateDay: Int,
        startMin: Int,
        endMin: Int,
        excludeId: String = ""
    ): List<TimetableSlotEntity> {
        return existing.filter { slot ->
            slot.id != excludeId &&
                (slot.dayOfWeek == candidateDay || slot.dayOfWeek == 0 || candidateDay == 0) &&
                startMin < slot.endMinuteOfDay &&
                endMin > slot.startMinuteOfDay
        }
    }
}

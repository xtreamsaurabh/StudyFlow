package com.example.data.local

import android.content.Context
import android.os.SystemClock
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.timerDataStore: DataStore<Preferences> by preferencesDataStore(name = "studyflow_timer_state")

data class ActiveTimerSnapshot(
    val sessionId: String = "",
    val active: Boolean = false,
    val running: Boolean = false,
    val paused: Boolean = false,
    val subjectId: String = "",
    val subjectName: String = "",
    val chapterName: String = "",
    val topicName: String = "",
    val studyMode: String = "Self Study",
    val goalMinutes: Int = 60,
    val pomodoroEnabled: Boolean = false,
    val pomodoroWorkMinutes: Int = 25,
    val pomodoroBreakMinutes: Int = 5,
    val pomodoroOnBreak: Boolean = false,
    val pomodoroCyclesCompleted: Int = 0,
    val sessionStartWallMs: Long = 0L,
    val accumulatedActiveMs: Long = 0L,
    val lastResumeRealtimeMs: Long = 0L,
    val lastResumeWallMs: Long = 0L,
    val accumulatedPausedMs: Long = 0L,
    val lastPauseWallMs: Long = 0L
) {
    /**
     * Computes accurate elapsed active milliseconds using monotonic clock when available
     * and gracefully recovers across process/device restarts using wall timestamps.
     */
    fun computeCurrentActiveMs(
        nowRealtimeMs: Long = SystemClock.elapsedRealtime(),
        nowWallMs: Long = System.currentTimeMillis()
    ): Long {
        if (!active) return 0L
        if (!running || paused) return accumulatedActiveMs.coerceAtLeast(0L)
        val delta = if (lastResumeRealtimeMs > 0L && nowRealtimeMs >= lastResumeRealtimeMs) {
            nowRealtimeMs - lastResumeRealtimeMs
        } else if (lastResumeWallMs > 0L && nowWallMs >= lastResumeWallMs) {
            nowWallMs - lastResumeWallMs
        } else {
            0L
        }
        return (accumulatedActiveMs + delta).coerceAtLeast(0L)
    }

    fun computeCurrentPausedMs(nowWallMs: Long = System.currentTimeMillis()): Long {
        if (!active) return 0L
        val ongoingPause = if (paused && lastPauseWallMs > 0L && nowWallMs > lastPauseWallMs) {
            nowWallMs - lastPauseWallMs
        } else {
            0L
        }
        return (accumulatedPausedMs + ongoingPause).coerceAtLeast(0L)
    }
}

class TimerPrefsStore(private val context: Context) {
    private object Keys {
        val SESSION_ID = stringPreferencesKey("session_id")
        val ACTIVE = booleanPreferencesKey("active")
        val RUNNING = booleanPreferencesKey("running")
        val PAUSED = booleanPreferencesKey("paused")
        val SUBJECT_ID = stringPreferencesKey("subject_id")
        val SUBJECT_NAME = stringPreferencesKey("subject_name")
        val CHAPTER_NAME = stringPreferencesKey("chapter_name")
        val TOPIC_NAME = stringPreferencesKey("topic_name")
        val STUDY_MODE = stringPreferencesKey("study_mode")
        val GOAL_MINUTES = intPreferencesKey("goal_minutes")
        val POMODORO_ENABLED = booleanPreferencesKey("pomodoro_enabled")
        val POMODORO_WORK = intPreferencesKey("pomodoro_work")
        val POMODORO_BREAK = intPreferencesKey("pomodoro_break")
        val POMODORO_ON_BREAK = booleanPreferencesKey("pomodoro_on_break")
        val POMODORO_CYCLES = intPreferencesKey("pomodoro_cycles")
        val START_WALL = longPreferencesKey("start_wall")
        val ACCUM_ACTIVE = longPreferencesKey("accum_active")
        val RESUME_REALTIME = longPreferencesKey("resume_realtime")
        val RESUME_WALL = longPreferencesKey("resume_wall")
        val ACCUM_PAUSED = longPreferencesKey("accum_paused")
        val PAUSE_WALL = longPreferencesKey("pause_wall")
    }

    val snapshotFlow: Flow<ActiveTimerSnapshot> = context.timerDataStore.data.map { p ->
        ActiveTimerSnapshot(
            sessionId = p[Keys.SESSION_ID].orEmpty(),
            active = p[Keys.ACTIVE] ?: false,
            running = p[Keys.RUNNING] ?: false,
            paused = p[Keys.PAUSED] ?: false,
            subjectId = p[Keys.SUBJECT_ID].orEmpty(),
            subjectName = p[Keys.SUBJECT_NAME].orEmpty(),
            chapterName = p[Keys.CHAPTER_NAME].orEmpty(),
            topicName = p[Keys.TOPIC_NAME].orEmpty(),
            studyMode = p[Keys.STUDY_MODE] ?: "Self Study",
            goalMinutes = p[Keys.GOAL_MINUTES] ?: 60,
            pomodoroEnabled = p[Keys.POMODORO_ENABLED] ?: false,
            pomodoroWorkMinutes = p[Keys.POMODORO_WORK] ?: 25,
            pomodoroBreakMinutes = p[Keys.POMODORO_BREAK] ?: 5,
            pomodoroOnBreak = p[Keys.POMODORO_ON_BREAK] ?: false,
            pomodoroCyclesCompleted = p[Keys.POMODORO_CYCLES] ?: 0,
            sessionStartWallMs = p[Keys.START_WALL] ?: 0L,
            accumulatedActiveMs = p[Keys.ACCUM_ACTIVE] ?: 0L,
            lastResumeRealtimeMs = p[Keys.RESUME_REALTIME] ?: 0L,
            lastResumeWallMs = p[Keys.RESUME_WALL] ?: 0L,
            accumulatedPausedMs = p[Keys.ACCUM_PAUSED] ?: 0L,
            lastPauseWallMs = p[Keys.PAUSE_WALL] ?: 0L
        )
    }

    suspend fun getSnapshot(): ActiveTimerSnapshot = snapshotFlow.first()

    suspend fun save(snapshot: ActiveTimerSnapshot) {
        context.timerDataStore.edit { p ->
            p[Keys.SESSION_ID] = snapshot.sessionId
            p[Keys.ACTIVE] = snapshot.active
            p[Keys.RUNNING] = snapshot.running
            p[Keys.PAUSED] = snapshot.paused
            p[Keys.SUBJECT_ID] = snapshot.subjectId
            p[Keys.SUBJECT_NAME] = snapshot.subjectName
            p[Keys.CHAPTER_NAME] = snapshot.chapterName
            p[Keys.TOPIC_NAME] = snapshot.topicName
            p[Keys.STUDY_MODE] = snapshot.studyMode
            p[Keys.GOAL_MINUTES] = snapshot.goalMinutes
            p[Keys.POMODORO_ENABLED] = snapshot.pomodoroEnabled
            p[Keys.POMODORO_WORK] = snapshot.pomodoroWorkMinutes
            p[Keys.POMODORO_BREAK] = snapshot.pomodoroBreakMinutes
            p[Keys.POMODORO_ON_BREAK] = snapshot.pomodoroOnBreak
            p[Keys.POMODORO_CYCLES] = snapshot.pomodoroCyclesCompleted
            p[Keys.START_WALL] = snapshot.sessionStartWallMs
            p[Keys.ACCUM_ACTIVE] = snapshot.accumulatedActiveMs
            p[Keys.RESUME_REALTIME] = snapshot.lastResumeRealtimeMs
            p[Keys.RESUME_WALL] = snapshot.lastResumeWallMs
            p[Keys.ACCUM_PAUSED] = snapshot.accumulatedPausedMs
            p[Keys.PAUSE_WALL] = snapshot.lastPauseWallMs
        }
    }

    suspend fun clear() {
        context.timerDataStore.edit { it.clear() }
    }
}

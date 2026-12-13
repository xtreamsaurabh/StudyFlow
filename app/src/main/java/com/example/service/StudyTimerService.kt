package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.ActiveTimerSnapshot
import com.example.data.local.TimerPrefsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

class StudyTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var prefsStore: TimerPrefsStore
    private var tickJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        prefsStore = TimerPrefsStore(applicationContext)
        ensureNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val subjectId = intent.getStringExtra(EXTRA_SUBJECT_ID).orEmpty()
                val subjectName = intent.getStringExtra(EXTRA_SUBJECT_NAME).orEmpty().ifBlank { "Study Session" }
                val chapterName = intent.getStringExtra(EXTRA_CHAPTER_NAME).orEmpty()
                val topicName = intent.getStringExtra(EXTRA_TOPIC_NAME).orEmpty()
                val studyMode = intent.getStringExtra(EXTRA_STUDY_MODE).orEmpty().ifBlank { "Self Study" }
                val goalMinutes = intent.getIntExtra(EXTRA_GOAL_MINUTES, 60)
                val pomodoroEnabled = intent.getBooleanExtra(EXTRA_POMODORO_ENABLED, false)
                val pomodoroWork = intent.getIntExtra(EXTRA_POMODORO_WORK, 25)
                val pomodoroBreak = intent.getIntExtra(EXTRA_POMODORO_BREAK, 5)
                startNewSession(
                    subjectId, subjectName, chapterName, topicName,
                    studyMode, goalMinutes, pomodoroEnabled, pomodoroWork, pomodoroBreak
                )
            }
            ACTION_PAUSE -> pauseSession()
            ACTION_RESUME -> resumeSession()
            ACTION_STOP_SERVICE -> stopTimerService(clearState = false)
            ACTION_DISCARD -> stopTimerService(clearState = true)
            else -> restoreIfActive()
        }
        return START_STICKY
    }

    private fun startNewSession(
        subjectId: String,
        subjectName: String,
        chapterName: String,
        topicName: String,
        studyMode: String,
        goalMinutes: Int,
        pomodoroEnabled: Boolean,
        pomodoroWork: Int,
        pomodoroBreak: Int
    ) {
        val nowWall = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime()
        val snapshot = ActiveTimerSnapshot(
            sessionId = "ses_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            active = true,
            running = true,
            paused = false,
            subjectId = subjectId,
            subjectName = subjectName,
            chapterName = chapterName,
            topicName = topicName,
            studyMode = studyMode,
            goalMinutes = goalMinutes,
            pomodoroEnabled = pomodoroEnabled,
            pomodoroWorkMinutes = pomodoroWork,
            pomodoroBreakMinutes = pomodoroBreak,
            pomodoroOnBreak = false,
            pomodoroCyclesCompleted = 0,
            sessionStartWallMs = nowWall,
            accumulatedActiveMs = 0L,
            lastResumeRealtimeMs = nowMono,
            lastResumeWallMs = nowWall,
            accumulatedPausedMs = 0L,
            lastPauseWallMs = 0L
        )
        startForegroundSafe(buildNotification(snapshot, 0L))
        serviceScope.launch {
            prefsStore.save(snapshot)
            _liveTimerState.value = snapshot
            _liveElapsedSeconds.value = 0L
            startTicking()
        }
    }

    private fun pauseSession() {
        serviceScope.launch {
            val current = prefsStore.getSnapshot()
            if (!current.active || current.paused) return@launch
            val nowMono = SystemClock.elapsedRealtime()
            val nowWall = System.currentTimeMillis()
            val elapsedMs = current.computeCurrentActiveMs(nowMono, nowWall)
            val updated = current.copy(
                running = false,
                paused = true,
                accumulatedActiveMs = elapsedMs,
                lastResumeRealtimeMs = 0L,
                lastResumeWallMs = 0L,
                lastPauseWallMs = nowWall
            )
            prefsStore.save(updated)
            _liveTimerState.value = updated
            _liveElapsedSeconds.value = elapsedMs / 1000L
            updateNotification(updated, elapsedMs / 1000L)
        }
    }

    private fun resumeSession() {
        serviceScope.launch {
            val current = prefsStore.getSnapshot()
            if (!current.active || !current.paused) return@launch
            val nowMono = SystemClock.elapsedRealtime()
            val nowWall = System.currentTimeMillis()
            val totalPausedMs = current.computeCurrentPausedMs(nowWall)
            val updated = current.copy(
                running = true,
                paused = false,
                lastResumeRealtimeMs = nowMono,
                lastResumeWallMs = nowWall,
                accumulatedPausedMs = totalPausedMs,
                lastPauseWallMs = 0L
            )
            prefsStore.save(updated)
            _liveTimerState.value = updated
            startForegroundSafe(buildNotification(updated, updated.accumulatedActiveMs / 1000L))
            startTicking()
        }
    }

    private fun restoreIfActive() {
        serviceScope.launch {
            val snapshot = prefsStore.getSnapshot()
            if (snapshot.active) {
                val elapsedSec = snapshot.computeCurrentActiveMs() / 1000L
                _liveTimerState.value = snapshot
                _liveElapsedSeconds.value = elapsedSec
                startForegroundSafe(buildNotification(snapshot, elapsedSec))
                startTicking()
            } else {
                stopSelf()
            }
        }
    }

    private fun stopTimerService(clearState: Boolean) {
        tickJob?.cancel()
        serviceScope.launch {
            if (clearState) {
                prefsStore.clear()
                _liveTimerState.value = ActiveTimerSnapshot()
                _liveElapsedSeconds.value = 0L
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (isActive) {
                val snap = _liveTimerState.value
                if (!snap.active) break
                val activeMs = snap.computeCurrentActiveMs()
                val activeSec = activeMs / 1000L
                _liveElapsedSeconds.value = activeSec

                // Handle Pomodoro cycle alerts when running
                if (snap.running && !snap.paused && snap.pomodoroEnabled && snap.pomodoroWorkMinutes > 0) {
                    val workSec = snap.pomodoroWorkMinutes * 60L
                    val completedCycles = (activeSec / workSec).toInt()
                    if (completedCycles > snap.pomodoroCyclesCompleted) {
                        val updated = snap.copy(
                            pomodoroCyclesCompleted = completedCycles,
                            pomodoroOnBreak = true
                        )
                        prefsStore.save(updated)
                        _liveTimerState.value = updated
                        notifyPomodoroMilestone(completedCycles, snap.pomodoroBreakMinutes)
                    }
                }

                updateNotification(_liveTimerState.value, activeSec)
                delay(1000L)
            }
        }
    }

    private fun startForegroundSafe(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(snapshot: ActiveTimerSnapshot, elapsedSec: Long) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(snapshot, elapsedSec))
    }

    private fun buildNotification(snapshot: ActiveTimerSnapshot, elapsedSec: Long): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleAction = if (snapshot.paused) {
            val pi = PendingIntent.getService(
                this,
                1,
                Intent(this, StudyTimerService::class.java).apply { action = ACTION_RESUME },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action.Builder(android.R.drawable.ic_media_play, "Resume", pi).build()
        } else {
            val pi = PendingIntent.getService(
                this,
                2,
                Intent(this, StudyTimerService::class.java).apply { action = ACTION_PAUSE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action.Builder(android.R.drawable.ic_media_pause, "Pause", pi).build()
        }

        val statusLabel = if (snapshot.paused) "Paused" else snapshot.studyMode
        val title = "${snapshot.subjectName} • ${formatTimer(elapsedSec)}"
        val subtitle = buildString {
            append(statusLabel)
            if (snapshot.chapterName.isNotBlank()) append(" • ${snapshot.chapterName}")
            if (snapshot.pomodoroEnabled) append(" • Pomodoro #${snapshot.pomodoroCyclesCompleted + 1}")
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(toggleAction)
            .build()
    }

    private fun notifyPomodoroMilestone(cycle: Int, breakMin: Int) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(350, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(350, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(350)
                }
            }
        } catch (_: Exception) {
        }

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alert = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Pomodoro #$cycle Complete!")
            .setContentText("Great focus! Take a $breakMin-minute stretch break.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        nm.notify(ALERT_NOTIFICATION_ID, alert)
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Study Timer", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Shows your live active study session timer"
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(ALERT_CHANNEL_ID, "Study Reminders & Breaks", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Alerts for Pomodoro break milestones and study reminders"
                }
            )
        }
    }

    override fun onDestroy() {
        tickJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "studyflow_timer_channel"
        const val ALERT_CHANNEL_ID = "studyflow_alerts_channel"
        const val NOTIFICATION_ID = 7001
        const val ALERT_NOTIFICATION_ID = 7002

        const val ACTION_START = "com.example.studyflow.TIMER_START"
        const val ACTION_PAUSE = "com.example.studyflow.TIMER_PAUSE"
        const val ACTION_RESUME = "com.example.studyflow.TIMER_RESUME"
        const val ACTION_STOP_SERVICE = "com.example.studyflow.TIMER_STOP_SERVICE"
        const val ACTION_DISCARD = "com.example.studyflow.TIMER_DISCARD"

        const val EXTRA_SUBJECT_ID = "subject_id"
        const val EXTRA_SUBJECT_NAME = "subject_name"
        const val EXTRA_CHAPTER_NAME = "chapter_name"
        const val EXTRA_TOPIC_NAME = "topic_name"
        const val EXTRA_STUDY_MODE = "study_mode"
        const val EXTRA_GOAL_MINUTES = "goal_minutes"
        const val EXTRA_POMODORO_ENABLED = "pomodoro_enabled"
        const val EXTRA_POMODORO_WORK = "pomodoro_work"
        const val EXTRA_POMODORO_BREAK = "pomodoro_break"

        private val _liveTimerState = MutableStateFlow(ActiveTimerSnapshot())
        val liveTimerState: StateFlow<ActiveTimerSnapshot> = _liveTimerState.asStateFlow()

        private val _liveElapsedSeconds = MutableStateFlow(0L)
        val liveElapsedSeconds: StateFlow<Long> = _liveElapsedSeconds.asStateFlow()

        fun hydrateFromStore(snapshot: ActiveTimerSnapshot) {
            _liveTimerState.value = snapshot
            _liveElapsedSeconds.value = snapshot.computeCurrentActiveMs() / 1000L
        }

        fun startTimer(
            context: Context,
            subjectId: String,
            subjectName: String,
            chapterName: String,
            topicName: String,
            studyMode: String,
            goalMinutes: Int,
            pomodoroEnabled: Boolean,
            pomodoroWork: Int,
            pomodoroBreak: Int
        ) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SUBJECT_ID, subjectId)
                putExtra(EXTRA_SUBJECT_NAME, subjectName)
                putExtra(EXTRA_CHAPTER_NAME, chapterName)
                putExtra(EXTRA_TOPIC_NAME, topicName)
                putExtra(EXTRA_STUDY_MODE, studyMode)
                putExtra(EXTRA_GOAL_MINUTES, goalMinutes)
                putExtra(EXTRA_POMODORO_ENABLED, pomodoroEnabled)
                putExtra(EXTRA_POMODORO_WORK, pomodoroWork)
                putExtra(EXTRA_POMODORO_BREAK, pomodoroBreak)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, StudyTimerService::class.java).apply { this.action = action }
            context.startService(intent)
        }

        fun formatTimer(totalSeconds: Long): String {
            val s = totalSeconds.coerceAtLeast(0L)
            val h = s / 3600
            val m = (s % 3600) / 60
            val sec = s % 60
            return String.format("%02d:%02d:%02d", h, m, sec)
        }
    }
}

package com.mindfulpace.app.timer

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.mindfulpace.app.MainActivity
import com.mindfulpace.app.MindfulPaceApplication
import com.mindfulpace.app.R
import com.mindfulpace.app.notifications.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ForegroundService hosting the 10-5-10 Mindful Meal countdown.
 * Anchored to SystemClock.elapsedRealtime() so timing remains exact
 * even when the screen is locked or the user switches apps.
 */
class MealTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    private var phaseEndElapsedRealtimeMs: Long = 0L
    private var lastTickElapsedRealtimeMs: Long = 0L
    private var lastNotificationSecond: Long = -1L

    private val appContainer by lazy { (application as MindfulPaceApplication).container }
    private val controller by lazy { appContainer.mealTimerController }
    private val repository by lazy { appContainer.repository }
    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val rawHunger = intent.getIntExtra(EXTRA_START_HUNGER, -1)
                val startHunger = rawHunger.takeIf { it in 0..5 }
                val p1 = intent.getIntExtra(EXTRA_PHASE1_MINUTES, 10).coerceIn(1, 45)
                val p2 = intent.getIntExtra(EXTRA_PAUSE_MINUTES, 5).coerceIn(1, 30)
                val p3 = intent.getIntExtra(EXTRA_PHASE3_MINUTES, 10).coerceIn(1, 45)
                handleStart(startHunger, p1, p2, p3)
            }
            ACTION_PAUSE -> handlePause()
            ACTION_RESUME -> handleResume()
            ACTION_SKIP_PHASE -> handleSkipPhase()
            ACTION_CONTINUE_FINAL -> handleContinueToFinal()
            ACTION_END_MEAL_SATISFIED -> handleEndMeal(finishedPhase3 = false)
            ACTION_RESET -> handleReset()
        }
        return START_NOT_STICKY
    }

    private fun handleStart(
        startHunger: Int?,
        phase1Minutes: Int,
        pauseMinutes: Int,
        phase3Minutes: Int
    ) {
        val phase1Millis = phase1Minutes * 60_000L
        val nowRealtime = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        phaseEndElapsedRealtimeMs = nowRealtime + phase1Millis
        lastTickElapsedRealtimeMs = nowRealtime
        lastNotificationSecond = -1L

        controller.updateState { prev ->
            MealTimerState(
                phase = MealTimerPhase.EAT_SLOWLY,
                isRunning = true,
                isPaused = false,
                remainingMillis = phase1Millis,
                phaseTotalMillis = phase1Millis,
                startHunger = startHunger,
                mealStartedAtEpochMs = nowWall,
                totalActiveElapsedMillis = 0L,
                pauseCompleted = false,
                pauseCountdownFinished = false,
                finishedPhase3 = false,
                isChimeMuted = prev.isChimeMuted,
                phase1Minutes = phase1Minutes,
                pauseMinutes = pauseMinutes,
                phase3Minutes = phase3Minutes
            )
        }

        promoteToForeground(buildTimerNotification(controller.state.value))
        startTicker()
    }

    private fun handlePause() {
        val state = controller.state.value
        if (!state.isRunning || state.isPaused) return

        val nowRealtime = SystemClock.elapsedRealtime()
        val delta = (nowRealtime - lastTickElapsedRealtimeMs).coerceAtLeast(0L)
        val remaining = (phaseEndElapsedRealtimeMs - nowRealtime).coerceAtLeast(0L)

        tickerJob?.cancel()
        controller.updateState {
            it.copy(
                isPaused = true,
                remainingMillis = remaining,
                totalActiveElapsedMillis = it.totalActiveElapsedMillis + delta
            )
        }
        updateOngoingNotification(controller.state.value)
    }

    private fun handleResume() {
        val state = controller.state.value
        if (!state.isRunning || !state.isPaused) return

        val nowRealtime = SystemClock.elapsedRealtime()
        phaseEndElapsedRealtimeMs = nowRealtime + state.remainingMillis
        lastTickElapsedRealtimeMs = nowRealtime
        lastNotificationSecond = -1L

        controller.updateState { it.copy(isPaused = false) }
        updateOngoingNotification(controller.state.value)
        startTicker()
    }

    private fun handleSkipPhase() {
        val state = controller.state.value
        if (!state.isRunning) return

        when (state.phase) {
            MealTimerPhase.EAT_SLOWLY -> enterPausePhase(triggerAlert = true)
            MealTimerPhase.PAUSE -> handleContinueToFinal()
            MealTimerPhase.MINDFUL_FINISH -> handleEndMeal(finishedPhase3 = true)
            else -> Unit
        }
    }

    private fun handleContinueToFinal() {
        val state = controller.state.value
        if (!state.isRunning) return

        val phase3Millis = state.phase3Minutes * 60_000L
        val nowRealtime = SystemClock.elapsedRealtime()
        val delta = if (!state.isPaused && !state.pauseCountdownFinished) {
            (nowRealtime - lastTickElapsedRealtimeMs).coerceAtLeast(0L)
        } else {
            0L
        }

        // Consider pause completed if countdown finished or at least half completed
        val elapsedInPause = (state.phaseTotalMillis - state.remainingMillis).coerceAtLeast(0L)
        val completedPause = state.pauseCompleted ||
            state.pauseCountdownFinished ||
            (state.phase == MealTimerPhase.PAUSE && elapsedInPause >= state.phaseTotalMillis / 2)

        phaseEndElapsedRealtimeMs = nowRealtime + phase3Millis
        lastTickElapsedRealtimeMs = nowRealtime
        lastNotificationSecond = -1L

        controller.updateState {
            it.copy(
                phase = MealTimerPhase.MINDFUL_FINISH,
                isRunning = true,
                isPaused = false,
                remainingMillis = phase3Millis,
                phaseTotalMillis = phase3Millis,
                totalActiveElapsedMillis = it.totalActiveElapsedMillis + delta,
                pauseCompleted = completedPause,
                pauseCountdownFinished = false
            )
        }
        updateOngoingNotification(controller.state.value)
        startTicker()
    }

    private fun enterPausePhase(triggerAlert: Boolean) {
        val state = controller.state.value
        val pauseMillis = state.pauseMinutes * 60_000L
        val nowRealtime = SystemClock.elapsedRealtime()
        val delta = if (!state.isPaused) {
            (nowRealtime - lastTickElapsedRealtimeMs).coerceAtLeast(0L)
        } else {
            0L
        }

        phaseEndElapsedRealtimeMs = nowRealtime + pauseMillis
        lastTickElapsedRealtimeMs = nowRealtime
        lastNotificationSecond = -1L

        controller.updateState {
            it.copy(
                phase = MealTimerPhase.PAUSE,
                isRunning = true,
                isPaused = false,
                remainingMillis = pauseMillis,
                phaseTotalMillis = pauseMillis,
                totalActiveElapsedMillis = it.totalActiveElapsedMillis + delta,
                pauseCountdownFinished = false
            )
        }

        if (triggerAlert) {
            triggerPhaseTransitionFeedback(isCompletion = false)
        }
        updateOngoingNotification(controller.state.value)
        startTicker()
    }

    private fun handleEndMeal(finishedPhase3: Boolean) {
        val state = controller.state.value
        val nowRealtime = SystemClock.elapsedRealtime()
        val delta = if (state.isRunning && !state.isPaused && !state.pauseCountdownFinished) {
            (nowRealtime - lastTickElapsedRealtimeMs).coerceAtLeast(0L)
        } else {
            0L
        }
        val completedPause = state.pauseCompleted ||
            state.pauseCountdownFinished ||
            state.phase == MealTimerPhase.PAUSE ||
            state.phase == MealTimerPhase.MINDFUL_FINISH

        tickerJob?.cancel()
        controller.updateState {
            it.copy(
                phase = MealTimerPhase.POST_MEAL_LOG,
                isRunning = false,
                isPaused = false,
                remainingMillis = 0L,
                totalActiveElapsedMillis = it.totalActiveElapsedMillis + delta,
                pauseCompleted = completedPause,
                finishedPhase3 = finishedPhase3
            )
        }

        if (finishedPhase3) {
            triggerPhaseTransitionFeedback(isCompletion = true)
        }

        stopForegroundCompat()
        stopSelf()
    }

    private fun handleReset() {
        tickerJob?.cancel()
        TimerSoundPlayer.stopAll()
        stopForegroundCompat()
        stopSelf()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                val state = controller.state.value
                if (!state.isRunning || state.isPaused || state.pauseCountdownFinished) {
                    break
                }

                val nowRealtime = SystemClock.elapsedRealtime()
                val delta = (nowRealtime - lastTickElapsedRealtimeMs).coerceAtLeast(0L)
                lastTickElapsedRealtimeMs = nowRealtime
                val remaining = (phaseEndElapsedRealtimeMs - nowRealtime).coerceAtLeast(0L)

                if (remaining <= 0L) {
                    when (state.phase) {
                        MealTimerPhase.EAT_SLOWLY -> {
                            enterPausePhase(triggerAlert = true)
                        }
                        MealTimerPhase.PAUSE -> {
                            controller.updateState {
                                it.copy(
                                    remainingMillis = 0L,
                                    totalActiveElapsedMillis = it.totalActiveElapsedMillis + delta,
                                    pauseCompleted = true,
                                    pauseCountdownFinished = true
                                )
                            }
                            triggerPhaseTransitionFeedback(isCompletion = false)
                            updateOngoingNotification(controller.state.value)
                            break
                        }
                        MealTimerPhase.MINDFUL_FINISH -> {
                            handleEndMeal(finishedPhase3 = true)
                            break
                        }
                        else -> break
                    }
                } else {
                    controller.updateState {
                        it.copy(
                            remainingMillis = remaining,
                            totalActiveElapsedMillis = it.totalActiveElapsedMillis + delta
                        )
                    }
                    val displaySeconds = (remaining + 999L) / 1000L
                    if (displaySeconds != lastNotificationSecond) {
                        lastNotificationSecond = displaySeconds
                        updateOngoingNotification(controller.state.value)
                    }
                }
                delay(250L)
            }
        }
    }

    private fun triggerPhaseTransitionFeedback(isCompletion: Boolean) {
        val mutedInSession = controller.state.value.isChimeMuted
        val appCtx = applicationContext
        val repo = repository
        // Use an independent scope so calling stopSelf() at meal completion
        // never cancels reading settings or playing the completion chime.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val settings = repo.getSettings()
            if (settings.timerChimeEnabled && !mutedInSession) {
                TimerSoundPlayer.playTimerSound(
                    context = appCtx,
                    soundUriString = settings.timerSoundUri,
                    isCompletion = isCompletion
                )
            }
            if (settings.hapticFeedbackEnabled) {
                SynthesizedBellPlayer.playGentleHaptic(appCtx)
            }
        }
    }

    private fun promoteToForeground(notification: Notification) {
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

    private fun stopForegroundCompat() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(NOTIFICATION_ID)
    }

    private fun updateOngoingNotification(state: MealTimerState) {
        if (state.isRunning) {
            notificationManager.notify(NOTIFICATION_ID, buildTimerNotification(state))
        }
    }

    private fun buildTimerNotification(state: MealTimerState): Notification {
        val openTimerIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_TIMER)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_TIMER,
            openTimerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleAction = if (state.isPaused) ACTION_RESUME else ACTION_PAUSE
        val toggleLabel = if (state.isPaused) "Resume" else "Pause"
        val toggleIntent = Intent(this, MealTimerService::class.java).apply {
            action = toggleAction
        }
        val togglePendingIntent = PendingIntent.getService(
            this,
            REQ_TOGGLE_PAUSE,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = when {
            state.phase == MealTimerPhase.PAUSE && state.pauseCountdownFinished ->
                "Pause complete — tap to check in with your fullness"
            state.isPaused ->
                "Paused · ${state.formattedRemaining} remaining"
            else ->
                "${state.formattedRemaining} remaining"
        }

        val builder = NotificationCompat.Builder(this, NotificationChannels.TIMER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_zen)
            .setContentTitle("MindfulPace · ${state.phase.title}")
            .setContentText(contentText)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (!state.pauseCountdownFinished) {
            builder.addAction(0, toggleLabel, togglePendingIntent)
        }

        return builder.build()
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 1001
        private const val REQ_OPEN_TIMER = 2001
        private const val REQ_TOGGLE_PAUSE = 2002

        const val ACTION_START = "com.mindfulpace.app.timer.START"
        const val ACTION_PAUSE = "com.mindfulpace.app.timer.PAUSE"
        const val ACTION_RESUME = "com.mindfulpace.app.timer.RESUME"
        const val ACTION_SKIP_PHASE = "com.mindfulpace.app.timer.SKIP_PHASE"
        const val ACTION_CONTINUE_FINAL = "com.mindfulpace.app.timer.CONTINUE_FINAL"
        const val ACTION_END_MEAL_SATISFIED = "com.mindfulpace.app.timer.END_MEAL_SATISFIED"
        const val ACTION_RESET = "com.mindfulpace.app.timer.RESET"

        const val EXTRA_START_HUNGER = "extra_start_hunger"
        const val EXTRA_PHASE1_MINUTES = "extra_phase1_minutes"
        const val EXTRA_PAUSE_MINUTES = "extra_pause_minutes"
        const val EXTRA_PHASE3_MINUTES = "extra_phase3_minutes"
    }
}

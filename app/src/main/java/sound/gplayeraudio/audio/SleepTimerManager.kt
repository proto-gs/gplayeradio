package sound.gplayeraudio.audio

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class SleepTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        SleepTimerManager.onAlarmTriggered()
    }
}

object SleepTimerManager {
    private const val MAX_TIMER_MINUTES = 1440 // Максимум 24 часа
    private const val ALARM_REQUEST_CODE = 8842

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var uiTickerJob: Job? = null
    private var appContext: Context? = null

    private val _remainingMillis = MutableStateFlow(0L)
    val remainingMillis: StateFlow<Long> = _remainingMillis.asStateFlow()

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    @Synchronized
    fun startTimer(context: Context, minutes: Int) {
        init(context)
        cancelTimer()
        if (minutes <= 0) return

        val safeMinutes = minutes.coerceAtMost(MAX_TIMER_MINUTES)
        val durationMillis = safeMinutes * 60_000L
        val endTime = SystemClock.elapsedRealtime() + durationMillis
        _remainingMillis.value = durationMillis

        scheduleSystemAlarm(endTime)

        // Корутина отвечает только за тики для UI
        uiTickerJob = scope.launch {
            while (isActive) {
                val left = (endTime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _remainingMillis.value = left
                if (left == 0L) break
                delay(minOf(1000L, left).milliseconds)
            }
            if (isActive) {
                onAlarmTriggered()
            }
        }
    }

    @Synchronized
    fun onAlarmTriggered() {
        PlaybackManager.state.value.controller?.pause()
        cancelTimer()
    }

    @Synchronized
    fun cancelTimer() {
        uiTickerJob?.cancel()
        uiTickerJob = null
        _remainingMillis.value = 0L
        cancelSystemAlarm()
    }

    private fun scheduleSystemAlarm(triggerAtElapsedRealtime: Long) {
        val ctx = appContext ?: return
        val alarmManager = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = createAlarmPendingIntent(ctx)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAtElapsedRealtime,
                pendingIntent
            )
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAtElapsedRealtime,
                pendingIntent
            )
        }
    }

    private fun cancelSystemAlarm() {
        val ctx = appContext ?: return
        val alarmManager = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(createAlarmPendingIntent(ctx))
    }

    private fun createAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SleepTimerReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
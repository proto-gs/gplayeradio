package sound.gplayeraudio.audio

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

object SleepTimerManager {
    private const val MAX_TIMER_MINUTES = 1440 // Максимум 24 часа

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    private val _remainingMillis = MutableStateFlow(0L)
    val remainingMillis: StateFlow<Long> = _remainingMillis.asStateFlow()

    @Synchronized
    fun startTimer(minutes: Int) {
        cancelTimer()
        if (minutes <= 0) return

        val safeMinutes = minutes.coerceAtMost(MAX_TIMER_MINUTES)
        val durationMillis = safeMinutes * 60_000L
        val endTime = SystemClock.elapsedRealtime() + durationMillis
        _remainingMillis.value = durationMillis

        timerJob = scope.launch {
            while (isActive) {
                val left = (endTime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _remainingMillis.value = left
                if (left == 0L) break
                delay(minOf(1000L, left).milliseconds)
            }
            if (isActive) {
                PlaybackManager.state.value.controller?.pause()
                synchronized(this@SleepTimerManager) {
                    if (timerJob === coroutineContext[Job]) {
                        timerJob = null
                    }
                }
            }
        }
    }

    @Synchronized
    fun cancelTimer() {
        timerJob?.cancel()
        timerJob = null
        _remainingMillis.value = 0L
    }
}
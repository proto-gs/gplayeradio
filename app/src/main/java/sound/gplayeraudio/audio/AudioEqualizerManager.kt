package sound.gplayeraudio.audio

import android.content.Context
import android.media.audiofx.Equalizer
import android.util.Log
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private const val TAG = "AudioEqualizerManager"
private const val PREFS_NAME = "equalizer_settings"
private const val KEY_ENABLED = "eq_enabled"
private const val KEY_PRESET_PREFIX = "eq_preset_idx_"
private const val KEY_BANDS_PREFIX = "eq_bands_"
private const val KEY_BANDS_LEGACY = "eq_bands"

private const val EQUALIZER_PRIORITY = 0
private const val SAVE_DEBOUNCE_MS = 400L

data class EqualizerUiState(
    val isEnabled: Boolean = false,
    val isAvailable: Boolean = true,
    val hasControl: Boolean = true,
    val bandLevels: List<Int> = listOf(0, 0, 0, 0, 0),
    val centerFreqsHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val presets: List<String> = emptyList(),
    val selectedPresetIndex: Int = -1
)

object AudioEqualizerManager {
    private var equalizer: Equalizer? = null
    private var currentSessionId: Int = 0
    private var appContext: Context? = null

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private var saveJob: Job? = null

    private val _state = MutableStateFlow(EqualizerUiState())
    val state: StateFlow<EqualizerUiState> = _state.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            loadSavedPreferences(bandsCount = 5)
        }
    }

    @Synchronized
    fun attachToAudioSession(context: Context, sessionId: Int) {
        init(context)
        if (sessionId <= 0) {
            releaseEqualizerOnly()
            return
        }
        if (sessionId == currentSessionId && equalizer != null) return

        releaseEqualizerOnly()
        currentSessionId = sessionId

        try {
            val eq = Equalizer(EQUALIZER_PRIORITY, sessionId)
            val bandsCount = eq.numberOfBands.toInt().coerceIn(1, Short.MAX_VALUE.toInt())
            val range = eq.bandLevelRange
            val minMb = range[0].toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            val maxMb = range[1].toInt().coerceIn(minMb, Short.MAX_VALUE.toInt())

            val freqs = (0 until bandsCount).map { i ->
                eq.getCenterFreq(i.toShort()) / 1000
            }

            val presetsCount = eq.numberOfPresets.toInt().coerceIn(0, Short.MAX_VALUE.toInt())
            val presetNames = (0 until presetsCount).map { i ->
                eq.getPresetName(i.toShort())
            }

            loadSavedPreferences(bandsCount)
            val savedState = _state.value

            val validPresetIndex = if (savedState.selectedPresetIndex in presetNames.indices) {
                savedState.selectedPresetIndex
            } else {
                -1
            }

            val controlGranted = try {
                eq.hasControl()
            } catch (_: Exception) {
                false
            }

            if (!controlGranted) {
                Log.w(TAG, "Другой аудиоэффект удерживает контроль над сессией $sessionId")
            }

            try {
                eq.enabled = savedState.isEnabled
            } catch (e: Exception) {
                Log.w(TAG, "Не удалось применить состояние enabled=${savedState.isEnabled}", e)
            }

            val restoredLevels: List<Int> = if (validPresetIndex >= 0) {
                try {
                    eq.usePreset(validPresetIndex.toShort())
                    (0 until bandsCount).map { i ->
                        eq.getBandLevel(i.toShort()).toInt().coerceIn(minMb, maxMb)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Ошибка восстановления пресета $validPresetIndex", e)
                    List(bandsCount) { 0 }
                }
            } else {
                val levels = if (savedState.bandLevels.size == bandsCount) {
                    savedState.bandLevels.map { it.coerceIn(minMb, maxMb) }
                } else {
                    List(bandsCount) { 0 }
                }
                levels.forEachIndexed { index, level ->
                    try {
                        eq.setBandLevel(index.toShort(), level.toShort())
                    } catch (e: Exception) {
                        Log.w(TAG, "Не удалось установить полосу $index", e)
                    }
                }
                levels
            }

            equalizer = eq
            _state.update {
                it.copy(
                    isAvailable = true,
                    hasControl = controlGranted,
                    bandLevels = restoredLevels,
                    centerFreqsHz = freqs,
                    minLevelMb = minMb,
                    maxLevelMb = maxMb,
                    presets = presetNames,
                    selectedPresetIndex = validPresetIndex
                )
            }

            if (validPresetIndex != savedState.selectedPresetIndex) {
                scheduleSavePreferences(immediate = true)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Не удалось инициализировать системный эквалайзер", e)
            releaseEqualizerOnly()
            _state.update { it.copy(isAvailable = false, hasControl = false) }
        }
    }

    @Synchronized
    fun setEnabled(enabled: Boolean) {
        try {
            equalizer?.enabled = enabled
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка переключения эквалайзера", e)
        }
        val controlGranted = try {
            equalizer?.hasControl() ?: true
        } catch (_: Exception) {
            false
        }

        _state.update { it.copy(isEnabled = enabled, hasControl = controlGranted) }
        scheduleSavePreferences(immediate = true)
    }

    @Synchronized
    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val current = _state.value
        if (bandIndex !in current.bandLevels.indices) return

        val clamped = levelMb.coerceIn(current.minLevelMb, current.maxLevelMb)

        try {
            equalizer?.setBandLevel(bandIndex.toShort(), clamped.toShort())
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка установки уровня полосы $bandIndex", e)
        }

        val updatedLevels = current.bandLevels.toMutableList().apply {
            this[bandIndex] = clamped
        }

        _state.update {
            it.copy(
                bandLevels = updatedLevels,
                selectedPresetIndex = -1
            )
        }

        scheduleSavePreferences(immediate = false)
    }

    @Synchronized
    fun selectPreset(presetIndex: Int) {
        val eq = equalizer ?: return
        val current = _state.value
        if (presetIndex !in current.presets.indices) return

        try {
            eq.usePreset(presetIndex.toShort())
            val bandsCount = eq.numberOfBands.toInt().coerceAtLeast(0)
            val newLevels = (0 until bandsCount).map { i ->
                eq.getBandLevel(i.toShort()).toInt().coerceIn(current.minLevelMb, current.maxLevelMb)
            }
            _state.update {
                it.copy(
                    bandLevels = newLevels,
                    selectedPresetIndex = presetIndex
                )
            }
            scheduleSavePreferences(immediate = true)
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка применения пресета $presetIndex", e)
        }
    }

    @Synchronized
    fun resetAllBands() {
        val current = _state.value
        val zeroLevels = List(current.bandLevels.size) { 0 }

        zeroLevels.forEachIndexed { index, _ ->
            try {
                equalizer?.setBandLevel(index.toShort(), 0.toShort())
            } catch (_: Exception) {
            }
        }

        _state.update {
            it.copy(
                bandLevels = zeroLevels,
                selectedPresetIndex = -1
            )
        }
        scheduleSavePreferences(immediate = true)
    }

    private fun loadSavedPreferences(bandsCount: Int) {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val presetIdx = prefs.getInt("$KEY_PRESET_PREFIX$bandsCount", -1)

        val bandsStr = prefs.getString("$KEY_BANDS_PREFIX$bandsCount", null)
            ?: if (bandsCount == 5) prefs.getString(KEY_BANDS_LEGACY, null) else null

        val parsed = bandsStr
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size == bandsCount }

        val levels = parsed ?: List(bandsCount) { 0 }

        _state.update {
            it.copy(
                isEnabled = enabled,
                selectedPresetIndex = presetIdx,
                bandLevels = levels
            )
        }
    }

    private fun scheduleSavePreferences(immediate: Boolean = false) {
        saveJob?.cancel()
        saveJob = ioScope.launch {
            if (!immediate) {
                delay(SAVE_DEBOUNCE_MS.milliseconds)
            }
            ensureActive() // Защита от записи устаревших данных при отмене

            val snapshot = _state.value
            val bandsCount = snapshot.bandLevels.size
            val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?: return@launch

            prefs.edit {
                putBoolean(KEY_ENABLED, snapshot.isEnabled)
                putInt("$KEY_PRESET_PREFIX$bandsCount", snapshot.selectedPresetIndex)
                putString("$KEY_BANDS_PREFIX$bandsCount", snapshot.bandLevels.joinToString(","))
            }
        }
    }
    private fun releaseEqualizerOnly() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        currentSessionId = 0
    }
    @Synchronized
    fun release() {
        releaseEqualizerOnly()
    }
}
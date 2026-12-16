package sound.gplayeraudio.audio

import android.content.Context
import android.media.audiofx.Equalizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val TAG = "AudioEqualizerManager"
private const val PREFS_NAME = "equalizer_settings"

data class EqualizerUiState(
    val isEnabled: Boolean = false,
    val isAvailable: Boolean = true,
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

    private val _state = MutableStateFlow(EqualizerUiState())
    val state: StateFlow<EqualizerUiState> = _state.asStateFlow()

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            loadSavedPreferences()
        }
    }

    fun attachToAudioSession(context: Context, sessionId: Int) {
        init(context)
        if (sessionId == 0 || (sessionId == currentSessionId && equalizer != null)) return

        releaseEqualizerOnly()
        currentSessionId = sessionId

        try {
            val eq = Equalizer(0, sessionId)
            val bandsCount = eq.numberOfBands.toInt().coerceAtLeast(1)
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()

            val freqs = (0 until bandsCount).map { i ->
                eq.getCenterFreq(i.toShort()) / 1000
            }

            val presetNames = (0 until eq.numberOfPresets.toInt()).map { i ->
                eq.getPresetName(i.toShort())
            }

            val savedState = _state.value
            val isSameBandsCount = savedState.bandLevels.size == bandsCount
            val validPresetIndex = if (isSameBandsCount && savedState.selectedPresetIndex in presetNames.indices) {
                savedState.selectedPresetIndex
            } else {
                -1
            }

            eq.enabled = savedState.isEnabled

            val restoredLevels: List<Int> = if (validPresetIndex >= 0) {
                try {
                    eq.usePreset(validPresetIndex.toShort())
                    (0 until bandsCount).map { i ->
                        eq.getBandLevel(i.toShort()).toInt().coerceIn(minMb, maxMb)
                    }
                } catch (_: Exception) {
                    List(bandsCount) { 0 }
                }
            } else {
                val levels = if (isSameBandsCount) {
                    savedState.bandLevels.map { it.coerceIn(minMb, maxMb) }
                } else {
                    List(bandsCount) { 0 }
                }
                levels.forEachIndexed { index, level ->
                    try {
                        eq.setBandLevel(index.toShort(), level.toShort())
                    } catch (_: Exception) {
                    }
                }
                levels
            }

            equalizer = eq
            _state.update {
                it.copy(
                    isAvailable = true,
                    bandLevels = restoredLevels,
                    centerFreqsHz = freqs,
                    minLevelMb = minMb,
                    maxLevelMb = maxMb,
                    presets = presetNames,
                    selectedPresetIndex = validPresetIndex
                )
            }
            if (validPresetIndex != savedState.selectedPresetIndex || !isSameBandsCount) {
                savePreferences()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Не удалось инициализировать системный эквалайзер", e)
            _state.update { it.copy(isAvailable = false) }
        }
    }

    fun setEnabled(enabled: Boolean) {
        try {
            equalizer?.enabled = enabled
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка переключения эквалайзера", e)
        }
        _state.update { it.copy(isEnabled = enabled) }
        savePreferences()
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val current = _state.value
        val clamped = levelMb.coerceIn(current.minLevelMb, current.maxLevelMb)

        try {
            equalizer?.setBandLevel(bandIndex.toShort(), clamped.toShort())
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка установки уровня полосы $bandIndex", e)
        }

        val updatedLevels = current.bandLevels.toMutableList().apply {
            if (bandIndex in indices) this[bandIndex] = clamped
        }

        _state.update {
            it.copy(
                bandLevels = updatedLevels,
                selectedPresetIndex = -1
            )
        }
        savePreferences()
    }

    fun selectPreset(presetIndex: Int) {
        val eq = equalizer ?: return
        val current = _state.value
        if (presetIndex !in current.presets.indices) return

        try {
            eq.usePreset(presetIndex.toShort())
            val newLevels = (0 until eq.numberOfBands.toInt()).map { i ->
                eq.getBandLevel(i.toShort()).toInt()
            }
            _state.update {
                it.copy(
                    bandLevels = newLevels,
                    selectedPresetIndex = presetIndex
                )
            }
            savePreferences()
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка применения пресета $presetIndex", e)
        }
    }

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
        savePreferences()
    }

    private fun loadSavedPreferences() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val enabled = prefs.getBoolean("eq_enabled", false)
        val presetIdx = prefs.getInt("eq_preset_idx", -1)
        val bandsStr = prefs.getString("eq_bands", null)
        val levels = bandsStr
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(0, 0, 0, 0, 0)

        _state.update {
            it.copy(
                isEnabled = enabled,
                selectedPresetIndex = presetIdx,
                bandLevels = levels
            )
        }
    }

    private fun savePreferences() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val current = _state.value
        prefs.edit()
            .putBoolean("eq_enabled", current.isEnabled)
            .putInt("eq_preset_idx", current.selectedPresetIndex)
            .putString("eq_bands", current.bandLevels.joinToString(","))
            .apply()
    }

    private fun releaseEqualizerOnly() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        currentSessionId = 0
    }

    fun release() {
        releaseEqualizerOnly()
    }
}

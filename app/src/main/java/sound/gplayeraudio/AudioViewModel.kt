package sound.gplayeraudio

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sound.gplayeraudio.data.applyOverridesToTracks
import sound.gplayeraudio.data.fetchLocalAudioTracks
import sound.gplayeraudio.data.loadTracksFromStorage
import sound.gplayeraudio.data.saveTracksToStorage
import sound.gplayeraudio.model.AudioTrack
import sound.gplayeraudio.model.TrackSortOrder

private const val TAG = "AudioViewModel"

class AudioViewModel : ViewModel() {
    private val _tracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    val tracks: StateFlow<List<AudioTrack>> = _tracks.asStateFlow()

    private val _allTracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    val allTracks: StateFlow<List<AudioTrack>> = _allTracks.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var rawTracks: List<AudioTrack> = emptyList()
    private var currentSortOrder: TrackSortOrder = TrackSortOrder.DATE_ADDED
    private var currentSearchQuery: String = ""

    private var contentObserver: ContentObserver? = null
    private var observedContext: Context? = null
    private var debounceJob: Job? = null
    private var loadJob: Job? = null

    fun setSearchQuery(query: String) {
        currentSearchQuery = query
        _tracks.value = applyFilterAndSort(rawTracks, currentSearchQuery, currentSortOrder)
    }

    fun setSortOrder(order: TrackSortOrder) {
        currentSortOrder = order
        _allTracks.value = applyFilterAndSort(rawTracks, "", order)
        _tracks.value = applyFilterAndSort(rawTracks, currentSearchQuery, order)
    }

    fun updateSingleTrack(updatedTrack: AudioTrack) {
        rawTracks = rawTracks.map { if (it.id == updatedTrack.id) updatedTrack else it }
        _allTracks.value = applyFilterAndSort(rawTracks, "", currentSortOrder)
        _tracks.value = applyFilterAndSort(rawTracks, currentSearchQuery, currentSortOrder)
    }

    private fun applyFilterAndSort(
        list: List<AudioTrack>,
        query: String,
        order: TrackSortOrder
    ): List<AudioTrack> {
        val filtered = if (query.isBlank()) {
            list
        } else {
            val q = query.trim().lowercase()
            list.filter {
                it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
            }
        }

        return when (order) {
            TrackSortOrder.DATE_ADDED -> filtered
            TrackSortOrder.TITLE -> filtered.sortedBy { it.title.lowercase() }
            TrackSortOrder.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
            TrackSortOrder.DURATION -> filtered.sortedByDescending { it.duration }
        }
    }

    fun loadTracks(context: Context, isManualRefresh: Boolean = false) {
        val appContext = context.applicationContext
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (isManualRefresh) {
                _isRefreshing.value = true
            }

            try {
                if (!isManualRefresh && rawTracks.isEmpty()) {
                    val savedTracks = withContext(Dispatchers.IO) {
                        applyOverridesToTracks(appContext, loadTracksFromStorage(appContext))
                    }
                    if (savedTracks.isNotEmpty() && rawTracks.isEmpty()) {
                        rawTracks = savedTracks
                        _allTracks.value = applyFilterAndSort(savedTracks, "", currentSortOrder)
                        _tracks.value = applyFilterAndSort(savedTracks, currentSearchQuery, currentSortOrder)
                    }
                }

                val scannedTracks = withContext(Dispatchers.IO) {
                    applyOverridesToTracks(appContext, fetchLocalAudioTracks(appContext))
                }

                if (scannedTracks != rawTracks || isManualRefresh) {
                    rawTracks = scannedTracks
                    _allTracks.value = applyFilterAndSort(scannedTracks, "", currentSortOrder)
                    _tracks.value = applyFilterAndSort(scannedTracks, currentSearchQuery, currentSortOrder)
                    withContext(Dispatchers.IO) {
                        saveTracksToStorage(appContext, scannedTracks)
                    }
                }

                if (isManualRefresh) {
                    delay(450)
                }
                if (isManualRefresh) {
                    _isRefreshing.value = false
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.e(TAG, "Ошибка при загрузке треков", e)
                if (isManualRefresh) {
                    _isRefreshing.value = false
                }
            }
        }
    }

    fun setAutoRefreshEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        if (enabled) {
            if (contentObserver != null) return
            try {
                val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) {
                        super.onChange(selfChange)
                        debounceJob?.cancel()
                        debounceJob = viewModelScope.launch {
                            delay(1500)
                            loadTracks(appContext, isManualRefresh = false)
                        }
                    }
                }
                appContext.contentResolver.registerContentObserver(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    true,
                    observer
                )
                contentObserver = observer
                observedContext = appContext
            } catch (e: Exception) {
                Log.e(TAG, "Не удалось зарегистрировать ContentObserver", e)
            }
        } else {
            unregisterObserver()
        }
    }

    private fun unregisterObserver() {
        debounceJob?.cancel()
        try {
            contentObserver?.let { observer ->
                observedContext?.contentResolver?.unregisterContentObserver(observer)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка при отключении ContentObserver", e)
        } finally {
            contentObserver = null
            observedContext = null
        }
    }

    override fun onCleared() {
        loadJob?.cancel()
        unregisterObserver()
        super.onCleared()
    }
}

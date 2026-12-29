package sound.gplayeraudio

import android.annotation.SuppressLint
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
import sound.gplayeraudio.model.FolderFilterMode
import sound.gplayeraudio.model.TrackSortOrder
import java.io.File
import kotlin.time.Duration.Companion.milliseconds

private const val TAG = "AudioViewModel"

data class MusicFolderInfo(
    val path: String,
    val name: String,
    val trackCount: Int
)

class AudioViewModel : ViewModel() {
    private val _tracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    val tracks: StateFlow<List<AudioTrack>> = _tracks.asStateFlow()

    private val _allTracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    val allTracks: StateFlow<List<AudioTrack>> = _allTracks.asStateFlow()

    private val _availableFolders = MutableStateFlow<List<MusicFolderInfo>>(emptyList())
    val availableFolders: StateFlow<List<MusicFolderInfo>> = _availableFolders.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var rawTracks: List<AudioTrack> = emptyList()
    private var currentSortOrder: TrackSortOrder = TrackSortOrder.DATE_ADDED
    private var currentSearchQuery: String = ""
    private var minDurationSeconds: Int = 0
    private var folderFilterMode: FolderFilterMode = FolderFilterMode.ALL
    private var selectedFolders: Set<String> = emptySet()

    private var contentObserver: ContentObserver? = null
    @SuppressLint("StaticFieldLeak")
    private var observedContext: Context? = null
    private var debounceJob: Job? = null
    private var loadJob: Job? = null
    private var recomputeJob: Job? = null

    fun setSearchQuery(query: String) {
        currentSearchQuery = query
        recomputeLists()
    }

    fun setSortOrder(order: TrackSortOrder) {
        currentSortOrder = order
        recomputeLists()
    }

    fun updateFileFilters(
        minDurationSeconds: Int,
        folderFilterMode: FolderFilterMode,
        selectedFolders: Set<String>
    ) {
        this.minDurationSeconds = minDurationSeconds
        this.folderFilterMode = folderFilterMode
        this.selectedFolders = selectedFolders
        recomputeLists()
    }

    fun updateSingleTrack(updatedTrack: AudioTrack) {
        rawTracks = rawTracks.map { if (it.id == updatedTrack.id) updatedTrack else it }
        recomputeFolders()
        recomputeLists()
    }

    private fun recomputeFolders() {
        _availableFolders.value = rawTracks
            .filter { it.folderPath.isNotEmpty() }
            .groupBy { it.folderPath }
            .map { [path, tracksInFolder] ->
                MusicFolderInfo(
                    path = path,
                    name = File(path).name.ifEmpty { path },
                    trackCount = tracksInFolder.size
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    private fun recomputeLists() {
        val snapshotTracks = rawTracks
        val snapshotQuery = currentSearchQuery
        val snapshotOrder = currentSortOrder
        val snapshotMinDuration = minDurationSeconds
        val snapshotFilterMode = folderFilterMode
        val snapshotFolders = selectedFolders

        recomputeJob?.cancel()
        recomputeJob = viewModelScope.launch {
            val [sortedAll, sortedVisible] = withContext(Dispatchers.Default) {
                val visibleByRules = applyFileRules(
                    list = snapshotTracks,
                    minDurationSeconds = snapshotMinDuration,
                    folderFilterMode = snapshotFilterMode,
                    selectedFolders = snapshotFolders
                )
                val all = applySearchAndSort(visibleByRules, "", snapshotOrder)
                val visible = if (snapshotQuery.isBlank()) {
                    all
                } else {
                    applySearchAndSort(visibleByRules, snapshotQuery, snapshotOrder)
                }
                all to visible
            }
            _allTracks.value = sortedAll
            _tracks.value = sortedVisible
        }
    }

    private fun applyFileRules(
        list: List<AudioTrack>,
        minDurationSeconds: Int,
        folderFilterMode: FolderFilterMode,
        selectedFolders: Set<String>
    ): List<AudioTrack> {
        val minDurationMs = minDurationSeconds * 1000L
        return list.filter { track ->
            val matchesDuration = minDurationMs <= 0L || track.duration >= minDurationMs
            val matchesFolder = when (folderFilterMode) {
                FolderFilterMode.ALL -> true
                FolderFilterMode.WHITELIST -> selectedFolders.isEmpty() || track.folderPath in selectedFolders
                FolderFilterMode.BLACKLIST -> track.folderPath !in selectedFolders
            }
            matchesDuration && matchesFolder
        }
    }

    private fun applySearchAndSort(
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
                        recomputeFolders()
                        recomputeLists()
                    }
                }

                val scannedTracks = withContext(Dispatchers.IO) {
                    applyOverridesToTracks(appContext, fetchLocalAudioTracks(appContext))
                }

                if (scannedTracks != rawTracks || isManualRefresh) {
                    rawTracks = scannedTracks
                    recomputeFolders()
                    recomputeLists()
                    withContext(Dispatchers.IO) {
                        saveTracksToStorage(appContext, scannedTracks)
                    }
                }

                if (isManualRefresh) {
                    delay(450.milliseconds)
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
                            delay(1500.milliseconds)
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
    @SuppressLint("EmptySuperCall")
    override fun onCleared() {
        loadJob?.cancel()
        recomputeJob?.cancel()
        unregisterObserver()
        super.onCleared()
    }
}

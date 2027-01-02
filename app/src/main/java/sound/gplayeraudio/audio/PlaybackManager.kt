package sound.gplayeraudio.audio

import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sound.gplayeraudio.PlaybackService
import sound.gplayeraudio.data.PlaylistsRepository
import sound.gplayeraudio.data.SettingsRepository
import sound.gplayeraudio.model.ActiveTrackClickAction
import sound.gplayeraudio.model.AudioTrack
import kotlin.time.Duration.Companion.milliseconds

private val ALBUM_ART_BASE_URI = "content://media/external/audio/albumart".toUri()

data class PlaybackUiState(
    val activeTrack: AudioTrack? = null,
    val queueTracks: List<AudioTrack> = emptyList(),
    val isPlaying: Boolean = false,
    val isPlayerExpanded: Boolean = false,
    val controller: MediaController? = null
)

object PlaybackManager {
    private const val TAG = "PlaybackManager"
    private const val MAX_QUEUE_SIZE = 300
    private const val PREFETCH_THRESHOLD = 30
    private const val PLAY_COUNT_THRESHOLD_MS = 15_000L

    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var appContext: Context? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var pendingPlayIndex: Int? = null
    private var lastCountedTrackId: Long? = null
    private var playCountJob: Job? = null

    // Полная очередь для подгрузки следующих окон
    private var fullSourceQueue: List<AudioTrack> = emptyList()
    private var currentWindowStart: Int = 0
    private var currentWindowEnd: Int = 0

    @Volatile
    private var cachedAllTracks: List<AudioTrack> = emptyList()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updatePlayingUiState()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            updatePlayingUiState()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            updatePlayingUiState()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val shouldCount =
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                        reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK ||
                        reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED
            syncTrackFromMediaItem(mediaItem, scheduleCount = shouldCount)
            maybeExtendQueueWindow()
        }
    }

    private fun updatePlayingUiState() {
        val controller = _state.value.controller
        val activePlaying = controller != null && (controller.isPlaying || (
                controller.playWhenReady &&
                        controller.playbackState != Player.STATE_ENDED &&
                        controller.playbackState != Player.STATE_IDLE
                ))
        _state.update { it.copy(isPlaying = activePlaying) }
    }

    fun connect(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
        val safeAppContext = appContext ?: return

        mainScope.launch {
            val existingController = _state.value.controller
            if (existingController != null && existingController.isConnected) return@launch
            if (controllerFuture != null && existingController == null) return@launch

            releaseInternal()

            val sessionToken = SessionToken(
                safeAppContext,
                ComponentName(safeAppContext, PlaybackService::class.java)
            )
            val future = MediaController.Builder(safeAppContext, sessionToken).buildAsync()
            controllerFuture = future

            future.addListener({
                try {
                    val controller = future.get()
                    if (controllerFuture != future) {
                        controller.release()
                        return@addListener
                    }

                    controller.addListener(playerListener)
                    _state.update { it.copy(controller = controller) }
                    updatePlayingUiState()

                    val pendingIndex = pendingPlayIndex
                    val pendingQueue = _state.value.queueTracks
                    if (pendingIndex != null && pendingQueue.isNotEmpty()) {
                        pendingPlayIndex = null
                        applyQueueToController(controller, pendingQueue, pendingIndex)
                    } else {
                        restoreQueueFromControllerIfNeeded(controller)
                        syncTrackFromMediaItem(controller.currentMediaItem, scheduleCount = false)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to connect MediaController", e)
                    if (controllerFuture == future) {
                        controllerFuture = null
                    }
                }
            }, ContextCompat.getMainExecutor(safeAppContext))
        }
    }

    private fun releaseInternal() {
        playCountJob?.cancel()
        playCountJob = null
        _state.value.controller?.removeListener(playerListener)
        controllerFuture?.let { future ->
            try {
                MediaController.releaseFuture(future)
            } catch (_: Exception) {
            }
        }
        controllerFuture = null
        _state.update { it.copy(controller = null, isPlaying = false) }
    }

    fun updateAllTracksCache(allTracks: List<AudioTrack>) {
        cachedAllTracks = allTracks
        if (allTracks.isNotEmpty()) {
            mainScope.launch {
                val controller = _state.value.controller ?: return@launch
                if (_state.value.queueTracks.isEmpty() && controller.mediaItemCount > 0) {
                    restoreQueueFromControllerIfNeeded(controller)
                }
                if (_state.value.activeTrack == null) {
                    syncTrackFromMediaItem(controller.currentMediaItem, scheduleCount = false)
                }
            }
        }
    }

    private fun restoreQueueFromControllerIfNeeded(controller: MediaController) {
        if (_state.value.queueTracks.isNotEmpty() || controller.mediaItemCount == 0) return
        if (cachedAllTracks.isEmpty()) return

        val tracksById = cachedAllTracks.associateBy { it.id }
        val restored = (0 until controller.mediaItemCount).mapNotNull { index ->
            val id = controller.getMediaItemAt(index).mediaId.toLongOrNull()
            id?.let { tracksById[it] }
        }

        if (restored.isNotEmpty()) {
            fullSourceQueue = restored
            currentWindowStart = 0
            currentWindowEnd = restored.size
            _state.update { it.copy(queueTracks = restored) }
        }
    }

    private fun syncTrackFromMediaItem(mediaItem: MediaItem?, scheduleCount: Boolean) {
        playCountJob?.cancel()
        val id = mediaItem?.mediaId?.toLongOrNull() ?: return
        val currentState = _state.value
        val found = currentState.queueTracks.find { it.id == id }
            ?: cachedAllTracks.find { it.id == id }

        if (found != null) {
            if (currentState.activeTrack?.id != found.id) {
                lastCountedTrackId = null // Сбрасываем при смене трека
            }
            _state.update { it.copy(activeTrack = found) }

            if (scheduleCount && lastCountedTrackId != found.id) {
                val threshold = if (found.duration > 0L) {
                    minOf(PLAY_COUNT_THRESHOLD_MS, (found.duration / 2L).coerceAtLeast(1_000L))
                } else {
                    PLAY_COUNT_THRESHOLD_MS
                }

                playCountJob = mainScope.launch {
                    var playedMs = 0L
                    while (playedMs < threshold) {
                        delay(1000L.milliseconds)
                        val ctrl = _state.value.controller ?: return@launch
                        if (ctrl.currentMediaItem?.mediaId != found.id.toString()) return@launch
                        if (ctrl.isPlaying) {
                            playedMs += 1000L
                        }
                    }
                    lastCountedTrackId = found.id
                    PlaylistsRepository.incrementPlayCount(found.id)
                }
            }
        }
    }
    private fun maybeExtendQueueWindow() {
        val controller = _state.value.controller ?: return
        if (fullSourceQueue.size <= _state.value.queueTracks.size) return
        val currentIndex = controller.currentMediaItemIndex
        val itemCount = controller.mediaItemCount
// Подгрузка вперед
        if (itemCount - currentIndex <= PREFETCH_THRESHOLD && currentWindowEnd < fullSourceQueue.size) {
            val nextEnd = (currentWindowEnd + MAX_QUEUE_SIZE / 2).coerceAtMost(fullSourceQueue.size)
            val newChunk = fullSourceQueue.subList(currentWindowEnd, nextEnd)
            currentWindowEnd = nextEnd
            mainScope.launch {
                val showArtwork = SettingsRepository.settings.value.showNotificationArtwork
                val items = withContext(Dispatchers.Default) {
                    newChunk.map { it.toMediaItem(showArtwork) }
                }
                if (_state.value.controller === controller && controller.isConnected) {
                    controller.addMediaItems(items)
                    _state.update { it.copy(queueTracks = it.queueTracks + newChunk) }
                }
            }
        }
// Подгрузка назад
        if (currentIndex <= PREFETCH_THRESHOLD && currentWindowStart > 0) {
            val prevStart = (currentWindowStart - MAX_QUEUE_SIZE / 2).coerceAtLeast(0)
            val newChunk = fullSourceQueue.subList(prevStart, currentWindowStart)
            currentWindowStart = prevStart
            mainScope.launch {
                val showArtwork = SettingsRepository.settings.value.showNotificationArtwork
                val items = withContext(Dispatchers.Default) {
                    newChunk.map { it.toMediaItem(showArtwork) }
                }
                if (_state.value.controller === controller && controller.isConnected) {
                    controller.addMediaItems(0, items)
                    _state.update { it.copy(queueTracks = newChunk + it.queueTracks) }
                }
            }
        }
    }
    fun handleTrackClick(
        queue: List<AudioTrack>,
        index: Int,
        activeClickAction: ActiveTrackClickAction
    ) {
        val track = queue.getOrNull(index) ?: return
        val currentState = _state.value
        if (currentState.activeTrack?.id == track.id) {
            when (activeClickAction) {
                ActiveTrackClickAction.PAUSE_RESUME -> togglePlayPause()
                ActiveTrackClickAction.OPEN_PLAYER -> setPlayerExpanded(true)
                ActiveTrackClickAction.RESTART -> {
                    lastCountedTrackId = null
                    _state.value.controller?.let {
                        it.seekTo(0L)
                        if (!it.isPlaying) it.play()
                    }
                    syncTrackFromMediaItem(_state.value.controller?.currentMediaItem, scheduleCount = true)
                }
                ActiveTrackClickAction.DO_NOTHING -> Unit
            }
        } else {
            setPlayerExpanded(true)
            playQueueAt(queue, index)
        }
    }
    fun playQueueAt(queue: List<AudioTrack>, index: Int) {
        val track = queue.getOrNull(index) ?: return
        fullSourceQueue = queue.toList()
        currentWindowStart = (index - MAX_QUEUE_SIZE / 2).coerceAtLeast(0)
        currentWindowEnd = (currentWindowStart + MAX_QUEUE_SIZE).coerceAtMost(fullSourceQueue.size)
        val safeQueue = fullSourceQueue.subList(currentWindowStart, currentWindowEnd)
        val safeIndex = index - currentWindowStart
        mainScope.launch {
            _state.update {
                it.copy(
                    activeTrack = track,
                    queueTracks = safeQueue
                )
            }
            val controller = _state.value.controller
            if (controller != null && controller.isConnected) {
                pendingPlayIndex = null
                applyQueueToController(controller, safeQueue, safeIndex)
            } else {
                pendingPlayIndex = safeIndex
                appContext?.let { connect(it) }
            }
        }
    }
    private fun applyQueueToController(
        controller: MediaController,
        queue: List<AudioTrack>,
        startIndex: Int
    ) {
        mainScope.launch {
            val showArtwork = SettingsRepository.settings.value.showNotificationArtwork
            val mediaItems = withContext(Dispatchers.Default) {
                queue.map { item -> item.toMediaItem(showArtwork) }
            }
            if (_state.value.controller === controller && controller.isConnected) {
                controller.setMediaItems(mediaItems, startIndex, 0L)
                controller.prepare()
                controller.play()
            }
        }
    }

    fun togglePlayPause() {
        _state.value.controller?.let {
            if (it.isPlaying) it.pause() else it.play()
        }
    }
    fun nextTrack() {
        _state.value.controller?.seekToNextMediaItem()
    }
    fun previousTrack() {
        _state.value.controller?.seekToPreviousMediaItem()
    }
    fun setPlayerExpanded(expanded: Boolean) {
        _state.update { it.copy(isPlayerExpanded = expanded) }
    }
    fun dismissPlayer() {
        pendingPlayIndex = null
        fullSourceQueue = emptyList()
        currentWindowStart = 0
        currentWindowEnd = 0
        mainScope.launch {
            lastCountedTrackId = null
            _state.value.controller?.let {
                it.stop()
                it.clearMediaItems()
            }
            releaseInternal()
            _state.update {
                it.copy(
                    activeTrack = null,
                    queueTracks = emptyList(),
                    isPlayerExpanded = false
                )
            }
        }
    }
    fun onTrackMetadataUpdated(updatedTrack: AudioTrack) {
        fullSourceQueue = fullSourceQueue.map {
            if (it.id == updatedTrack.id) updatedTrack else it
        }
        _state.update { current ->
            current.copy(
                activeTrack = if (current.activeTrack?.id == updatedTrack.id) updatedTrack else current.activeTrack,
                queueTracks = current.queueTracks.map {
                    if (it.id == updatedTrack.id) updatedTrack else it
                }
            )
        }
        mainScope.launch {
            val controller = _state.value.controller ?: return@launch
            val targetId = updatedTrack.id.toString()
            val indexInController = (0 until controller.mediaItemCount).firstOrNull { idx ->
                controller.getMediaItemAt(idx).mediaId == targetId
            } ?: return@launch
            val showArtwork = SettingsRepository.settings.value.showNotificationArtwork
            controller.replaceMediaItem(indexInController, updatedTrack.toMediaItem(showArtwork))
        }
    }
    fun refreshMediaItemsArtwork(showArtwork: Boolean) {
        mainScope.launch {
            val controller = _state.value.controller ?: return@launch
            val queue = _state.value.queueTracks
            if (queue.isEmpty() || controller.mediaItemCount != queue.size) return@launch
            val updatedItems = withContext(Dispatchers.Default) {
                queue.map { it.toMediaItem(showArtwork) }
            }
            if (_state.value.controller === controller && controller.mediaItemCount == updatedItems.size) {
                controller.replaceMediaItems(0, updatedItems.size, updatedItems)
            }
        }
    }
    private fun AudioTrack.toMediaItem(showArtwork: Boolean): MediaItem {
        val artworkUri = if (showArtwork) {
            customCoverUri ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                uri
            } else {
                ContentUris.withAppendedId(ALBUM_ART_BASE_URI, albumId)
            }
        } else {
            null
        }
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setArtworkUri(artworkUri)
                    .build()
            )
            .build()
    }
}
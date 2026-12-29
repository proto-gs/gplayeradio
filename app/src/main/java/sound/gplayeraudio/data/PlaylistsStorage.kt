package sound.gplayeraudio.data

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import android.util.JsonWriter
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "PlaylistsStorage"
private const val PLAYLISTS_FILE = "playlists_data.json"
private const val PLAYLIST_COVERS_DIR = "playlist_covers"

data class UserPlaylist(
    val id: Long,
    val name: String,
    val trackIds: List<Long>,
    val description: String = "",
    val customCoverPath: String? = null
)

data class PlaylistsUiState(
    val favoriteTrackIds: Set<Long> = emptySet(),
    val playlists: List<UserPlaylist> = emptyList(),
    val playCounts: Map<Long, Int> = emptyMap()
)

object PlaylistsRepository {
    private var appContext: Context? = null
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val fileLock = Any()
    private val lastGeneratedId = AtomicLong(0L)

    private val _state = MutableStateFlow(PlaylistsUiState())
    val state: StateFlow<PlaylistsUiState> = _state.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            loadFromDisk()
        }
    }

    private fun nextUniqueId(): Long {
        while (true) {
            val now = System.currentTimeMillis()
            val prev = lastGeneratedId.get()
            val next = maxOf(now, prev + 1)
            if (lastGeneratedId.compareAndSet(prev, next)) {
                return next
            }
        }
    }

    fun incrementPlayCount(trackId: Long) {
        if (trackId <= 0L) return
        _state.update { current ->
            val updatedCounts = current.playCounts.toMutableMap().apply {
                this[trackId] = (this[trackId] ?: 0) + 1
            }
            current.copy(playCounts = updatedCounts)
        }
        saveToDiskAsync()
    }

    fun toggleFavorite(trackId: Long) {
        _state.update { current ->
            val updated = current.favoriteTrackIds.toMutableSet().apply {
                if (contains(trackId)) remove(trackId) else add(trackId)
            }
            current.copy(favoriteTrackIds = updated)
        }
        saveToDiskAsync()
    }


    fun createPlaylist(name: String, initialTrackId: Long? = null): UserPlaylist? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null

        val newPlaylist = UserPlaylist(
            id = nextUniqueId(),
            name = trimmed,
            trackIds = if (initialTrackId != null) listOf(initialTrackId) else emptyList()
        )
        _state.update { current ->
            current.copy(playlists = current.playlists + newPlaylist)
        }
        saveToDiskAsync()
        return newPlaylist
    }

    fun deletePlaylist(playlistId: Long) {
        val target = _state.value.playlists.find { it.id == playlistId }
        target?.customCoverPath?.let { path ->
            ioScope.launch {
                try {
                    File(path).delete()
                } catch (_: Exception) {
                }
            }
        }
        _state.update { current ->
            current.copy(playlists = current.playlists.filterNot { it.id == playlistId })
        }
        saveToDiskAsync()
    }


    fun updatePlaylist(
        context: Context,
        playlistId: Long,
        newName: String,
        newDescription: String,
        newTrackIds: List<Long>,
        selectedCoverUri: Uri?
    ) {
        val trimmedName = newName.trim()
        if (trimmedName.isEmpty()) return
        if (_state.value.playlists.none { it.id == playlistId }) return

        val appCtx = context.applicationContext

        _state.update { current ->
            current.copy(
                playlists = current.playlists.map { pl ->
                    if (pl.id == playlistId) {
                        pl.copy(
                            name = trimmedName,
                            description = newDescription.trim(),
                            trackIds = newTrackIds
                        )
                    } else {
                        pl
                    }
                }
            )
        }
        saveToDiskAsync()

        if (selectedCoverUri != null) {
            ioScope.launch {
                val coversDir = File(appCtx.filesDir, PLAYLIST_COVERS_DIR).apply { mkdirs() }
                val destFile = File(coversDir, "pl_cover_${playlistId}_${System.currentTimeMillis()}.jpg")

                if (compressImageToFile(appCtx, selectedCoverUri, destFile)) {
                    var oldCoverToDelete: String? = null
                    var playlistStillExists = false

                    _state.update { current ->
                        current.copy(
                            playlists = current.playlists.map { pl ->
                                if (pl.id == playlistId) {
                                    playlistStillExists = true
                                    oldCoverToDelete = pl.customCoverPath
                                    pl.copy(customCoverPath = destFile.absolutePath)
                                } else {
                                    pl
                                }
                            }
                        )
                    }

                    if (playlistStillExists) {
                        oldCoverToDelete?.let { oldPath ->
                            if (oldPath != destFile.absolutePath) {
                                try {
                                    File(oldPath).delete()
                                } catch (_: Exception) {
                                }
                            }
                        }
                        saveToDiskAsync()
                    } else {
                        destFile.delete()
                    }
                } else {
                    destFile.delete()
                }
            }
        }
    }

    fun toggleTrackInPlaylist(playlistId: Long, trackId: Long) {
        _state.update { current ->
            current.copy(
                playlists = current.playlists.map { playlist ->
                    if (playlist.id == playlistId) {
                        val updatedIds = if (playlist.trackIds.contains(trackId)) {
                            playlist.trackIds.filterNot { it == trackId }
                        } else {
                            playlist.trackIds + trackId
                        }
                        playlist.copy(trackIds = updatedIds)
                    } else {
                        playlist
                    }
                }
            )
        }
        saveToDiskAsync()
    }


    private fun loadFromDisk() {
        val ctx = appContext ?: return
        synchronized(fileLock) {
            val file = File(ctx.filesDir, PLAYLISTS_FILE)
            if (!file.exists()) return

            try {
                val favSet = mutableSetOf<Long>()
                val playlistsList = mutableListOf<UserPlaylist>()
                val countsMap = mutableMapOf<Long, Int>()
                var maxId = 0L

                file.bufferedReader().use { input ->
                    JsonReader(input).use { reader ->
                        reader.beginObject()
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "favorites" -> {
                                    reader.beginArray()
                                    while (reader.hasNext()) {
                                        val id = reader.nextLong()
                                        if (id > 0L) favSet.add(id)
                                    }
                                    reader.endArray()
                                }
                                "playlists" -> {
                                    reader.beginArray()
                                    while (reader.hasNext()) {
                                        var id = 0L
                                        var name = ""
                                        var description = ""
                                        var coverPath: String? = null
                                        val trackIds = mutableListOf<Long>()

                                        reader.beginObject()
                                        while (reader.hasNext()) {
                                            when (reader.nextName()) {
                                                "id" -> id = reader.nextLong()
                                                "name" -> name = reader.nextString()
                                                "description" -> description = reader.nextString()
                                                "customCoverPath" -> {
                                                    val path = reader.nextString()
                                                    if (path.isNotEmpty() && File(path).exists()) {
                                                        coverPath = path
                                                    }
                                                }
                                                "trackIds" -> {
                                                    reader.beginArray()
                                                    while (reader.hasNext()) {
                                                        val tid = reader.nextLong()
                                                        if (tid > 0L) trackIds.add(tid)
                                                    }
                                                    reader.endArray()
                                                }
                                                else -> reader.skipValue()
                                            }
                                        }
                                        reader.endObject()
                                        if (id > maxId) maxId = id
                                        if (name.isNotBlank()) {
                                            playlistsList.add(
                                                UserPlaylist(
                                                    id = id,
                                                    name = name,
                                                    trackIds = trackIds,
                                                    description = description,
                                                    customCoverPath = coverPath
                                                )
                                            )
                                        }
                                    }
                                    reader.endArray()
                                }
                                "playCounts" -> {
                                    reader.beginObject()
                                    while (reader.hasNext()) {
                                        val id = reader.nextName().toLongOrNull()
                                        val count = reader.nextInt()
                                        if (id != null && count > 0) {
                                            countsMap[id] = count
                                        }
                                    }
                                    reader.endObject()
                                }
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()
                    }
                }
                lastGeneratedId.set(maxId)
                _state.value = PlaylistsUiState(
                    favoriteTrackIds = favSet,
                    playlists = playlistsList,
                    playCounts = countsMap
                )
            } catch (e: Exception) {
                Log.e(TAG, "Ошибка чтения playlists_data.json", e)
            }
        }
    }
    private fun saveToDiskAsync() {
        val ctx = appContext ?: return
        val snapshot = _state.value
        ioScope.launch {
            synchronized(fileLock) {
                try {
                    val targetFile = File(ctx.filesDir, PLAYLISTS_FILE)
                    val tempFile = File(ctx.filesDir, "$PLAYLISTS_FILE.tmp")
                    tempFile.bufferedWriter().use { out ->
                        JsonWriter(out).use { writer ->
                            writer.beginObject()
                            writer.name("favorites").beginArray()
                            snapshot.favoriteTrackIds.forEach { writer.value(it) }
                            writer.endArray()
                            writer.name("playlists").beginArray()
                            snapshot.playlists.forEach { pl ->
                                writer.beginObject()
                                writer.name("id").value(pl.id)
                                writer.name("name").value(pl.name)
                                writer.name("description").value(pl.description)
                                writer.name("customCoverPath").value(pl.customCoverPath ?: "")
                                writer.name("trackIds").beginArray()
                                pl.trackIds.forEach { writer.value(it) }
                                writer.endArray()
                                writer.endObject()
                            }
                            writer.endArray()
                            writer.name("playCounts").beginObject()
                            snapshot.playCounts.forEach { [id, count] ->
                                if (count > 0) {
                                    writer.name(id.toString()).value(count)
                                }
                            }
                            writer.endObject()
                            writer.endObject()
                        }
                    }
                    atomicReplaceFile(tempFile, targetFile)
                } catch (e: Exception) {
                    Log.e(TAG, "Ошибка сохранения playlists_data.json", e)
                }
            }
        }
    }
}
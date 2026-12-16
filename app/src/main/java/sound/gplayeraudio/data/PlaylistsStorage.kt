package sound.gplayeraudio.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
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

    fun isFavorite(trackId: Long): Boolean {
        return _state.value.favoriteTrackIds.contains(trackId)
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

    fun renamePlaylist(playlistId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        _state.update { current ->
            current.copy(
                playlists = current.playlists.map {
                    if (it.id == playlistId) it.copy(name = trimmed) else it
                }
            )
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

        val appCtx = context.applicationContext
        val existing = _state.value.playlists.find { it.id == playlistId } ?: return

        val finalCoverPath = if (selectedCoverUri != null) {
            val coversDir = File(appCtx.filesDir, PLAYLIST_COVERS_DIR).apply { mkdirs() }
            val destFile = File(coversDir, "pl_cover_${playlistId}_${System.currentTimeMillis()}.jpg")
            if (saveCompressedPlaylistCover(appCtx, selectedCoverUri, destFile)) {
                existing.customCoverPath?.let { oldPath ->
                    try {
                        File(oldPath).delete()
                    } catch (_: Exception) {
                    }
                }
                destFile.absolutePath
            } else {
                existing.customCoverPath
            }
        } else {
            existing.customCoverPath
        }

        _state.update { current ->
            current.copy(
                playlists = current.playlists.map { pl ->
                    if (pl.id == playlistId) {
                        pl.copy(
                            name = trimmedName,
                            description = newDescription.trim(),
                            trackIds = newTrackIds,
                            customCoverPath = finalCoverPath
                        )
                    } else {
                        pl
                    }
                }
            )
        }
        saveToDiskAsync()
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

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        _state.update { current ->
            current.copy(
                playlists = current.playlists.map { playlist ->
                    if (playlist.id == playlistId) {
                        playlist.copy(trackIds = playlist.trackIds.filterNot { it == trackId })
                    } else {
                        playlist
                    }
                }
            )
        }
        saveToDiskAsync()
    }

    private fun saveCompressedPlaylistCover(context: Context, sourceUri: Uri, destFile: File): Boolean {
        return try {
            val maxSide = 800
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOptions)
            }
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return false

            var sampleSize = 1
            while (boundsOptions.outWidth / sampleSize > maxSide * 2 ||
                boundsOptions.outHeight / sampleSize > maxSide * 2
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOptions)
            } ?: return false

            val scale = minOf(maxSide.toFloat() / bitmap.width, maxSide.toFloat() / bitmap.height, 1f)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }

            try {
                val stream = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, stream)
                destFile.writeBytes(stream.toByteArray())
            } finally {
                if (scaled !== bitmap) scaled.recycle()
                bitmap.recycle()
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка сохранения обложки плейлиста", e)
            false
        }
    }

    private fun loadFromDisk() {
        val ctx = appContext ?: return
        synchronized(fileLock) {
            val file = File(ctx.filesDir, PLAYLISTS_FILE)
            if (!file.exists()) return

            try {
                val root = JSONObject(file.readText())
                val favArray = root.optJSONArray("favorites") ?: JSONArray()
                val favSet = mutableSetOf<Long>()
                for (i in 0 until favArray.length()) {
                    val id = favArray.optLong(i, -1L)
                    if (id != -1L) favSet.add(id)
                }

                val playlistsArray = root.optJSONArray("playlists") ?: JSONArray()
                val playlistsList = mutableListOf<UserPlaylist>()
                var maxId = 0L
                for (i in 0 until playlistsArray.length()) {
                    val obj = playlistsArray.optJSONObject(i) ?: continue
                    val id = obj.optLong("id", 0L)
                    if (id > maxId) maxId = id
                    val name = obj.optString("name", "").takeIf { it.isNotBlank() } ?: continue
                    val description = obj.optString("description", "")
                    val coverPath = obj.optString("customCoverPath").takeIf { it.isNotEmpty() && File(it).exists() }
                    val tracksArr = obj.optJSONArray("trackIds") ?: JSONArray()
                    val trackIds = mutableListOf<Long>()
                    for (j in 0 until tracksArr.length()) {
                        val tid = tracksArr.optLong(j, -1L)
                        if (tid != -1L) trackIds.add(tid)
                    }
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
                lastGeneratedId.set(maxId)
                val playCountsObj = root.optJSONObject("playCounts") ?: JSONObject()
                val countsMap = mutableMapOf<Long, Int>()
                playCountsObj.keys().forEach { key ->
                    val id = key.toLongOrNull() ?: return@forEach
                    val count = playCountsObj.optInt(key, 0)
                    if (count > 0) countsMap[id] = count
                }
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
                    val root = JSONObject()
                    val favArray = JSONArray()
                    snapshot.favoriteTrackIds.forEach { favArray.put(it) }
                    root.put("favorites", favArray)
                    val playlistsArray = JSONArray()
                    snapshot.playlists.forEach { pl ->
                        val obj = JSONObject().apply {
                            put("id", pl.id)
                            put("name", pl.name)
                            put("description", pl.description)
                            put("customCoverPath", pl.customCoverPath ?: "")
                            val idsArr = JSONArray()
                            pl.trackIds.forEach { idsArr.put(it) }
                            put("trackIds", idsArr)
                        }
                        playlistsArray.put(obj)
                    }
                    root.put("playlists", playlistsArray)
                    val playCountsObj = JSONObject()
                    snapshot.playCounts.forEach { (id, count) ->
                        if (count > 0) playCountsObj.put(id.toString(), count)
                    }
                    root.put("playCounts", playCountsObj)
                    val targetFile = File(ctx.filesDir, PLAYLISTS_FILE)
                    val tempFile = File(ctx.filesDir, "$PLAYLISTS_FILE.tmp")
                    tempFile.writeText(root.toString())
                    if (!tempFile.renameTo(targetFile)) {
                        targetFile.writeText(root.toString())
                        tempFile.delete()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Ошибка сохранения playlists_data.json", e)
                }
            }
        }
    }
}
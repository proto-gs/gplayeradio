package sound.gplayeraudio.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import sound.gplayeraudio.R
import sound.gplayeraudio.model.AudioTrack
import java.io.File

private const val TAG = "AudioTrackStorage"
private const val CACHE_FILE_NAME = "cached_tracks.json"
private const val MIN_DURATION_MS = 10_000L

private const val KEY_ID = "id"
private const val KEY_URI = "uri"
private const val KEY_TITLE = "title"
private const val KEY_ARTIST = "artist"
private const val KEY_DURATION = "duration"
private const val KEY_ALBUM_ID = "albumId"

fun fetchLocalAudioTracks(context: Context): List<AudioTrack> {
    val tracks = mutableListOf<AudioTrack>()
    val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.ALBUM_ID
    )

    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
    val selectionArgs = arrayOf(MIN_DURATION_MS.toString())
    val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
    val unknownTrack = context.getString(R.string.unknown_track)
    val unknownArtist = context.getString(R.string.unknown_artist)

    try {
        context.contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            val durationColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
            val albumIdColumn = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)

            if (idColumn == -1) return emptyList()

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val rawTitle = if (titleColumn != -1) cursor.getString(titleColumn) else null
                val rawArtist = if (artistColumn != -1) cursor.getString(artistColumn) else null
                val duration = if (durationColumn != -1) cursor.getLong(durationColumn) else 0L
                val albumId = if (albumIdColumn != -1) cursor.getLong(albumIdColumn) else 0L
                val contentUri = ContentUris.withAppendedId(collection, id)

                val cleanTitle = rawTitle
                    ?.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                    ?: unknownTrack

                val cleanArtist = rawArtist
                    ?.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                    ?: unknownArtist

                tracks.add(
                    AudioTrack(
                        id = id,
                        uri = contentUri,
                        title = cleanTitle,
                        artist = cleanArtist,
                        duration = duration,
                        albumId = albumId
                    )
                )
            }
        }
    } catch (e: SecurityException) {
        Log.e(TAG, "Нет разрешения на чтение аудиофайлов", e)
    } catch (e: Exception) {
        Log.e(TAG, "Ошибка при чтении MediaStore", e)
    }

    return tracks
}

fun saveTracksToStorage(context: Context, tracks: List<AudioTrack>) {
    try {
        val jsonArray = JSONArray()
        tracks.forEach { track ->
            val obj = JSONObject().apply {
                put(KEY_ID, track.id)
                put(KEY_URI, track.uri.toString())
                put(KEY_TITLE, track.title)
                put(KEY_ARTIST, track.artist)
                put(KEY_DURATION, track.duration)
                put(KEY_ALBUM_ID, track.albumId)
            }
            jsonArray.put(obj)
        }

        val targetFile = File(context.filesDir, CACHE_FILE_NAME)
        val tempFile = File(context.filesDir, "$CACHE_FILE_NAME.tmp")

        tempFile.writeText(jsonArray.toString())
        if (!tempFile.renameTo(targetFile)) {
            targetFile.writeText(jsonArray.toString())
            tempFile.delete()
        }
    } catch (e: Exception) {
        Log.e(TAG, "Ошибка сохранения кеша треков", e)
    }
}

fun loadTracksFromStorage(context: Context): List<AudioTrack> {
    val file = File(context.filesDir, CACHE_FILE_NAME)
    if (!file.exists()) return emptyList()

    val result = mutableListOf<AudioTrack>()
    val unknownTrack = context.getString(R.string.unknown_track)
    val unknownArtist = context.getString(R.string.unknown_artist)

    try {
        val jsonString = file.readText()
        if (jsonString.isBlank()) return emptyList()

        val jsonArray = JSONArray(jsonString)
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.optJSONObject(i) ?: continue
            val uriString = obj.optString(KEY_URI)
            if (uriString.isEmpty()) continue

            result.add(
                AudioTrack(
                    id = obj.optLong(KEY_ID, 0L),
                    uri = Uri.parse(uriString),
                    title = obj.optString(KEY_TITLE).ifBlank { unknownTrack },
                    artist = obj.optString(KEY_ARTIST).ifBlank { unknownArtist },
                    duration = obj.optLong(KEY_DURATION, 0L),
                    albumId = obj.optLong(KEY_ALBUM_ID, 0L)
                )
            )
        }
    } catch (e: Exception) {
        Log.e(TAG, "Ошибка чтения кеша треков, файл может быть поврежден", e)
    }
    return result
}

package sound.gplayeraudio.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.JsonReader
import android.util.JsonWriter
import android.util.Log
import androidx.core.net.toUri
import sound.gplayeraudio.R
import sound.gplayeraudio.model.AudioTrack
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

private const val TAG = "AudioTrackStorage"
private const val CACHE_FILE_NAME = "cached_tracks.json"
private const val MIN_DURATION_MS = 10_000L

private const val KEY_ID = "id"
private const val KEY_URI = "uri"
private const val KEY_TITLE = "title"
private const val KEY_ARTIST = "artist"
private const val KEY_DURATION = "duration"
private const val KEY_ALBUM_ID = "albumId"
private const val KEY_FOLDER_PATH = "folderPath"

fun fetchLocalAudioTracks(context: Context): List<AudioTrack> {
    val tracks = mutableListOf<AudioTrack>()
    val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

    val projectionList = mutableListOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.ALBUM_ID
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        projectionList.add(MediaStore.Audio.Media.RELATIVE_PATH)
    } else {
        @Suppress("DEPRECATION")
        projectionList.add(MediaStore.Audio.Media.DATA)
    }

    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
    val selectionArgs = arrayOf(MIN_DURATION_MS.toString())
    val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
    val unknownTrack = context.getString(R.string.unknown_track)
    val unknownArtist = context.getString(R.string.unknown_artist)
    @Suppress("DEPRECATION")
    val externalRoot = Environment.getExternalStorageDirectory().path

    try {
        context.contentResolver.query(
            collection,
            projectionList.toTypedArray(),
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            val durationColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
            val albumIdColumn = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)

            val relPathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                -1
            }
            @Suppress("DEPRECATION")
            val dataColumn = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            } else {
                -1
            }

            if (idColumn == -1) return emptyList()

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val rawTitle = if (titleColumn != -1) cursor.getString(titleColumn) else null
                val rawArtist = if (artistColumn != -1) cursor.getString(artistColumn) else null
                val duration = if (durationColumn != -1) cursor.getLong(durationColumn) else 0L
                val albumId = if (albumIdColumn != -1) cursor.getLong(albumIdColumn) else 0L

                val folderPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && relPathColumn != -1) {
                    val rel = (cursor.getString(relPathColumn) ?: "").trim('/')
                    if (rel.isNotEmpty()) "$externalRoot/$rel" else externalRoot
                } else if (dataColumn != -1) {
                    val fullPath = cursor.getString(dataColumn) ?: ""
                    if (fullPath.isNotBlank()) File(fullPath).parent ?: "" else ""
                } else {
                    ""
                }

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
                        albumId = albumId,
                        folderPath = folderPath
                    )
                )
            }
        }
    } catch (e: SecurityException) {
        Log.e(TAG, "Нет разрешения на чтение аудиофайлов", e)
    } catch (e: Exception) {
        Log.e(TAG, "Ошибка при чтении MediaStore", e)
    }

    return applyOverridesToTracks(context, tracks)
}

fun saveTracksToStorage(context: Context, tracks: List<AudioTrack>) {
    try {
        val targetFile = File(context.filesDir, CACHE_FILE_NAME)
        val tempFile = File(context.filesDir, "$CACHE_FILE_NAME.tmp")

        tempFile.bufferedWriter().use { out ->
            JsonWriter(out).use { writer ->
                writer.beginArray()
                tracks.forEach { track ->
                    writer.beginObject()
                    writer.name(KEY_ID).value(track.id)
                    writer.name(KEY_URI).value(track.uri.toString())
                    writer.name(KEY_TITLE).value(track.title)
                    writer.name(KEY_ARTIST).value(track.artist)
                    writer.name(KEY_DURATION).value(track.duration)
                    writer.name(KEY_ALBUM_ID).value(track.albumId)
                    writer.name(KEY_FOLDER_PATH).value(track.folderPath)
                    writer.endObject()
                }
                writer.endArray()
            }
        }

        atomicReplaceFile(tempFile, targetFile)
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
        file.bufferedReader().use { input ->
            JsonReader(input).use { reader ->
                reader.beginArray()
                while (reader.hasNext()) {
                    var id = 0L
                    var uriString = ""
                    var title = ""
                    var artist = ""
                    var duration = 0L
                    var albumId = 0L
                    var folderPath = ""

                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            KEY_ID -> id = reader.nextLong()
                            KEY_URI -> uriString = reader.nextString()
                            KEY_TITLE -> title = reader.nextString()
                            KEY_ARTIST -> artist = reader.nextString()
                            KEY_DURATION -> duration = reader.nextLong()
                            KEY_ALBUM_ID -> albumId = reader.nextLong()
                            KEY_FOLDER_PATH -> folderPath = reader.nextString()
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()

                    if (uriString.isNotEmpty()) {
                        result.add(
                            AudioTrack(
                                id = id,
                                uri = uriString.toUri(),
                                title = title.ifBlank { unknownTrack },
                                artist = artist.ifBlank { unknownArtist },
                                duration = duration,
                                albumId = albumId,
                                folderPath = folderPath
                            )
                        )
                    }
                }
                reader.endArray()
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Ошибка чтения кеша треков, удаляем поврежденный файл", e)
        try {
            file.delete()
        } catch (_: Exception) {
        }
    }
    return applyOverridesToTracks(context, result)
}

internal fun atomicReplaceFile(tempFile: File, targetFile: File) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        try {
            Files.move(
                tempFile.toPath(),
                targetFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
            return
        } catch (_: Exception) {
        }
    }
    if (!tempFile.renameTo(targetFile)) {
        tempFile.copyTo(targetFile, overwrite = true)
        tempFile.delete()
    }
}

package sound.gplayeraudio.data

import android.annotation.SuppressLint
import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.JsonReader
import android.util.JsonWriter
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.images.ArtworkFactory
import sound.gplayeraudio.R
import sound.gplayeraudio.model.AudioTrack
import java.io.File
import java.io.IOException

private const val TAG = "TrackMetadataEditor"
private const val OVERRIDES_FILE = "track_overrides.json"
private const val COVERS_DIR = "custom_covers"

private val overridesMutex = Mutex()
private val overridesFileLock = Any()

@Volatile
private var cachedOverrides: Map<Long, TrackOverride>? = null

@Volatile
private var cachedLyricsEntry: Pair<Long, String?>? = null

data class TrackOverride(
    val title: String,
    val artist: String,
    val customCoverPath: String?,
    val customLyrics: String? = null
)

sealed class FileEditResult {
    data object Success : FileEditResult()
    data class PermissionRequired(val intentSender: IntentSender) : FileEditResult()
    data class Error(val message: String) : FileEditResult()
}

fun loadTrackOverrides(context: Context): Map<Long, TrackOverride> {
    cachedOverrides?.let { return it }
    synchronized(overridesFileLock) {
        cachedOverrides?.let { return it }
        val file = File(context.filesDir, OVERRIDES_FILE)
        if (!file.exists()) {
            return emptyMap<Long, TrackOverride>().also { cachedOverrides = it }
        }
        return try {
            val map = mutableMapOf<Long, TrackOverride>()
            file.bufferedReader().use { input ->
                JsonReader(input).use { reader ->
                    reader.beginObject()
                    while (reader.hasNext()) {
                        val id = reader.nextName().toLongOrNull()
                        if (id == null) {
                            reader.skipValue()
                            continue
                        }
                        var title = ""
                        var artist = ""
                        var coverPath: String? = null
                        var lyrics: String? = null

                        reader.beginObject()
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "title" -> title = reader.nextString()
                                "artist" -> artist = reader.nextString()
                                "coverPath" -> {
                                    val path = reader.nextString()
                                    if (path.isNotEmpty() && File(path).exists()) {
                                        coverPath = path
                                    }
                                }
                                "lyrics" -> {
                                    val text = reader.nextString()
                                    if (text.isNotEmpty()) lyrics = text
                                }
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()

                        map[id] = TrackOverride(
                            title = title,
                            artist = artist,
                            customCoverPath = coverPath,
                            customLyrics = lyrics
                        )
                    }
                    reader.endObject()
                }
            }
            map.also { cachedOverrides = it }
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка чтения track_overrides.json", e)
            emptyMap<Long, TrackOverride>().also { cachedOverrides = it }
        }
    }
}

fun applyOverridesToTracks(context: Context, tracks: List<AudioTrack>): List<AudioTrack> {
    val overrides = loadTrackOverrides(context)
    if (overrides.isEmpty()) return tracks
    return tracks.map { track ->
        val ov = overrides[track.id]
        if (ov != null) {
            track.copy(
                title = ov.title.ifBlank { track.title },
                artist = ov.artist.ifBlank { track.artist },
                customCoverUri = ov.customCoverPath?.let { Uri.fromFile(File(it)) } ?: track.customCoverUri
            )
        } else {
            track
        }
    }
}

suspend fun saveLocalTrackOverride(
    context: Context,
    track: AudioTrack,
    newTitle: String,
    newArtist: String,
    selectedImageUri: Uri?,
    removeCover: Boolean
): AudioTrack = withContext(Dispatchers.IO) {
    overridesMutex.withLock {
        val coversDir = File(context.filesDir, COVERS_DIR).apply { mkdirs() }
        val existingOverrides = loadTrackOverrides(context).toMutableMap()
        val prev = existingOverrides[track.id]
        val prevCoverPath = prev?.customCoverPath

        val finalCoverPath: String? = when {
            removeCover -> {
                prevCoverPath?.let { File(it).delete() }
                null
            }
            selectedImageUri != null -> {
                val destFile = File(coversDir, "cover_${track.id}_${System.currentTimeMillis()}.jpg")
                if (compressImageToFile(context, selectedImageUri, destFile)) {
                    prevCoverPath?.let { File(it).delete() }
                    destFile.absolutePath
                } else {
                    destFile.delete()
                    prevCoverPath
                }
            }
            else -> prevCoverPath
        }

        existingOverrides[track.id] = TrackOverride(
            title = newTitle.trim(),
            artist = newArtist.trim(),
            customCoverPath = finalCoverPath,
            customLyrics = prev?.customLyrics
        )

        writeOverridesJson(context, existingOverrides)

        track.copy(
            title = newTitle.trim().ifBlank { track.title },
            artist = newArtist.trim().ifBlank { track.artist },
            customCoverUri = finalCoverPath?.let { Uri.fromFile(File(it)) }
        )
    }
}

private suspend fun clearLocalTrackOverrideAfterFileWrite(context: Context, trackId: Long) {
    overridesMutex.withLock {
        val existingOverrides = loadTrackOverrides(context).toMutableMap()
        val prev = existingOverrides[trackId] ?: return@withLock
        prev.customCoverPath?.let { path ->
            try {
                File(path).delete()
            } catch (_: Exception) {
            }
        }
        if (prev.customLyrics.isNullOrBlank()) {
            existingOverrides.remove(trackId)
        } else {
            existingOverrides[trackId] = TrackOverride(
                title = "",
                artist = "",
                customCoverPath = null,
                customLyrics = prev.customLyrics
            )
        }
        writeOverridesJson(context, existingOverrides)
    }
}

suspend fun getTrackLyrics(context: Context, track: AudioTrack): String? = withContext(Dispatchers.IO) {
    val localLyrics = loadTrackOverrides(context)[track.id]?.customLyrics
    if (!localLyrics.isNullOrBlank()) return@withContext localLyrics

    cachedLyricsEntry?.let { (cachedId, cachedText) ->
        if (cachedId == track.id) return@withContext cachedText
    }

    var tempFile: File? = null
    val resolvedLyrics = try {
        val ext = getExtensionFromUri(context, track.uri) ?: return@withContext null
        tempFile = File(context.cacheDir, "lyrics_${track.id}_${System.currentTimeMillis()}.$ext")
        context.contentResolver.openInputStream(track.uri)?.use { input ->
            tempFile.outputStream().use { output -> input.copyTo(output) }
        } ?: return@withContext null

        val audioFile = AudioFileIO.read(tempFile)
        audioFile.tag?.getFirst(FieldKey.LYRICS)?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    } finally {
        tempFile?.delete()
    }

    cachedLyricsEntry = track.id to resolvedLyrics
    resolvedLyrics
}

private fun writeOverridesJson(context: Context, overrides: Map<Long, TrackOverride>) {
    synchronized(overridesFileLock) {
        val snapshot = overrides.toMap()
        val targetFile = File(context.filesDir, OVERRIDES_FILE)
        val tempFile = File(context.filesDir, "$OVERRIDES_FILE.tmp")

        tempFile.bufferedWriter().use { out ->
            JsonWriter(out).use { writer ->
                writer.beginObject()
                snapshot.forEach { (id, ov) ->
                    writer.name(id.toString()).beginObject()
                    writer.name("title").value(ov.title)
                    writer.name("artist").value(ov.artist)
                    writer.name("coverPath").value(ov.customCoverPath ?: "")
                    writer.name("lyrics").value(ov.customLyrics ?: "")
                    writer.endObject()
                }
                writer.endObject()
            }
        }
        atomicReplaceFile(tempFile, targetFile)
        cachedOverrides = snapshot
    }
}
@SuppressLint("UsableSpace")
suspend fun writeMetadataToAudioFile(
    context: Context,
    track: AudioTrack,
    newTitle: String,
    newArtist: String,
    selectedImageUri: Uri?,
    removeCover: Boolean = false
): FileEditResult = withContext(Dispatchers.IO) {
    var tempAudioFile: File? = null
    var backupAudioFile: File? = null
    var tempCoverFile: File? = null
    var isOverwritingOriginal = false
    try {
        val ext = getExtensionFromUri(context, track.uri)
            ?: return@withContext FileEditResult.Error(context.getString(R.string.error_file_format))
        val timestamp = System.currentTimeMillis()
        tempAudioFile = File(context.cacheDir, "edit_${track.id}_$timestamp.$ext")
        val originalSize = context.contentResolver.openInputStream(track.uri)?.use { input ->
            tempAudioFile.outputStream().use { output -> input.copyTo(output) }
        } ?: return@withContext FileEditResult.Error(context.getString(R.string.error_read_file))
        if (originalSize <= 0L) {
            return@withContext FileEditResult.Error(context.getString(R.string.error_read_file))
        }
        if (context.cacheDir.usableSpace < originalSize * 2) {
            return@withContext FileEditResult.Error(context.getString(R.string.error_write_file))
        }
        backupAudioFile = File(context.cacheDir, "backup_${track.id}$timestamp.$ext")
        tempAudioFile.copyTo(backupAudioFile, overwrite = true)
        val audioFile = AudioFileIO.read(tempAudioFile)
        val tag = audioFile.tagOrCreateAndSetDefault
        tag.setField(FieldKey.TITLE, newTitle.trim())
        tag.setField(FieldKey.ARTIST, newArtist.trim())
        if (removeCover) {
            tag.deleteArtworkField()
        } else if (selectedImageUri != null) {
            tempCoverFile = File(context.cacheDir, "cover$timestamp.jpg")
            if (compressImageToFile(context, selectedImageUri, tempCoverFile)) {
                val artwork = ArtworkFactory.createArtworkFromFile(tempCoverFile)
                tag.deleteArtworkField()
                tag.setField(artwork)
            }
        }
        audioFile.commit()
        val modifiedSize = tempAudioFile.length()
        if (!tempAudioFile.exists() || modifiedSize == 0L) {
            return@withContext FileEditResult.Error(context.getString(R.string.error_write_file))
        }
        isOverwritingOriginal = true
        val bytesWritten = tempAudioFile.inputStream().use { input ->
            context.contentResolver.openOutputStream(track.uri, "wt")?.use { output ->
                val copied = input.copyTo(output)
                output.flush()
                copied
            } ?: return@withContext FileEditResult.Error(context.getString(R.string.error_write_file))
        }
        if (bytesWritten != modifiedSize) {
            throw IOException("Неполная запись файла: $bytesWritten из $modifiedSize")
        }
        isOverwritingOriginal = false
        try {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.TITLE, newTitle.trim())
                put(MediaStore.Audio.Media.ARTIST, newArtist.trim())
            }
            context.contentResolver.update(track.uri, values, null, null)
        } catch (_: Exception) {
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            getLegacyFilePathFromUri(context, track.uri)?.let { path ->
                MediaScannerConnection.scanFile(context, arrayOf(path), null, null)
            }
        }
        clearLocalTrackOverrideAfterFileWrite(context, track.id)
        FileEditResult.Success
    } catch (securityException: SecurityException) {
        val intentSender = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                MediaStore.createWriteRequest(context.contentResolver, listOf(track.uri)).intentSender
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && securityException is RecoverableSecurityException) {
                securityException.userAction.actionIntent.intentSender
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Не удалось запросить разрешение на запись для URI: ${track.uri}", e)
            null
        }
        if (intentSender != null) {
            FileEditResult.PermissionRequired(intentSender)
        } else {
            FileEditResult.Error(context.getString(R.string.error_file_denied))
        }
    } catch (e: Exception) {
        if (isOverwritingOriginal && backupAudioFile != null && backupAudioFile.exists()) {
            try {
                backupAudioFile.inputStream().use { input ->
                    context.contentResolver.openOutputStream(track.uri, "wt")?.use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }
            } catch (restoreError: Exception) {
                Log.e(TAG, "Не удалось восстановить файл из резервной копии", restoreError)
            }
        }
        Log.e(TAG, "Ошибка записи тегов в файл", e)
        FileEditResult.Error(e.localizedMessage ?: context.getString(R.string.error_file_format))
    } finally {
        tempAudioFile?.delete()
        backupAudioFile?.delete()
        tempCoverFile?.delete()
    }
}
internal fun compressImageToFile(context: Context, sourceUri: Uri, destFile: File): Boolean {
    return try {
        val maxSide = 800
        val decodedBitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, sourceUri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                if (width > maxSide || height > maxSide) {
                    val scale = minOf(maxSide.toFloat() / width, maxSide.toFloat() / height)
                    decoder.setTargetSize(
                        (width * scale).toInt().coerceAtLeast(1),
                        (height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOptions)
            }
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return false
            var sampleSize = 1
            while (boundsOptions.outWidth / sampleSize >= maxSide * 2 ||
                boundsOptions.outHeight / sampleSize >= maxSide * 2
            ) {
                sampleSize *= 2
            }
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOptions)
            } ?: return false
            val scale = minOf(maxSide.toFloat() / raw.width, maxSide.toFloat() / raw.height, 1f)
            if (scale < 1f) {
                val scaled = raw.scale(
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1)
                )
                if (scaled !== raw) raw.recycle()
                scaled
            } else {
                raw
            }
        }
        val opaqueBitmap = if (decodedBitmap.hasAlpha()) {
            val bg = createBitmap(decodedBitmap.width, decodedBitmap.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bg)
            canvas.drawColor(0xFF1C1C1E.toInt())
            canvas.drawBitmap(decodedBitmap, 0f, 0f, null)
            decodedBitmap.recycle()
            bg
        } else {
            decodedBitmap
        }
        try {
            destFile.outputStream().buffered().use { out ->
                opaqueBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
        } finally {
            opaqueBitmap.recycle()
        }
        true
    } catch (e: Exception) {
        Log.e(TAG, "Ошибка сжатия обложки", e)
        false
    }
}
private fun getExtensionFromUri(context: Context, uri: Uri): String? {
    val displayName = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }
    val extFromName = displayName?.substringAfterLast('.', "")?.lowercase()?.takeIf { it.isNotBlank() }
    if (extFromName in setOf("mp3", "flac", "m4a", "mp4", "ogg", "wav", "wma", "aiff")) {
        return extFromName
    }
    val mime = context.contentResolver.getType(uri)?.lowercase() ?: return null
    val rawExt = when {
        mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
        mime.contains("flac") -> "flac"
        mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") -> "m4a"
        mime.contains("ogg") || mime.contains("vorbis") -> "ogg"
        mime.contains("wav") || mime.contains("x-wav") -> "wav"
        else -> MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
    }
    return rawExt?.lowercase()?.replace(Regex("[^a-z0-9]"), "")?.takeIf { it.isNotEmpty() }
}
@Suppress("DEPRECATION")
private fun getLegacyFilePathFromUri(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(MediaStore.Audio.Media.DATA), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }
}
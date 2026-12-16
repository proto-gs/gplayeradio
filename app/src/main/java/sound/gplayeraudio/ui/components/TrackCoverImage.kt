package sound.gplayeraudio.ui.components

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object CoverMemoryCache {
    private const val MAX_CACHE_SIZE_KB = 20 * 1024

    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHE_SIZE_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return ((value.width * value.height * 4) / 1024).coerceAtLeast(1)
        }
    }

    fun get(key: String): ImageBitmap? = if (key.isNotEmpty()) cache.get(key) else null

    fun put(key: String, bitmap: ImageBitmap) {
        if (key.isNotEmpty()) cache.put(key, bitmap)
    }

    fun remove(key: String) {
        if (key.isNotEmpty()) cache.remove(key)
    }
}

fun invalidateTrackCoverCache(
    trackUri: Uri?,
    albumId: Long = 0L,
    customCoverUri: Uri? = null
) {
    customCoverUri?.toString()?.let { CoverMemoryCache.remove(it) }
    trackUri?.toString()?.let { CoverMemoryCache.remove(it) }
    if (albumId > 0L) CoverMemoryCache.remove("album_$albumId")
}

@Composable
fun TrackCoverImage(
    albumId: Long,
    trackUri: Uri? = null,
    customCoverUri: Uri? = null,
    showCover: Boolean,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp
) {
    val context = LocalContext.current
    val cacheKey = remember(trackUri, customCoverUri, albumId) {
        customCoverUri?.toString()
            ?: trackUri?.toString()
            ?: if (albumId > 0L) "album_$albumId" else ""
    }

    var bitmap by remember(cacheKey, showCover) {
        mutableStateOf(if (showCover) CoverMemoryCache.get(cacheKey) else null)
    }

    LaunchedEffect(cacheKey, showCover) {
        if (!showCover || cacheKey.isEmpty()) {
            bitmap = null
            return@LaunchedEffect
        }

        val cached = CoverMemoryCache.get(cacheKey)
        if (cached != null) {
            bitmap = cached
            return@LaunchedEffect
        }

        val loaded = withContext(Dispatchers.IO) {
            when {
                customCoverUri != null -> decodeSampledUriBitmap(context, customCoverUri, maxSize = 500)?.asImageBitmap()
                trackUri != null -> {
                    extractEmbeddedCoverBitmap(context, trackUri)?.asImageBitmap()
                        ?: if (albumId > 0L) loadAlbumArtBitmap(context, albumId)?.asImageBitmap() else null
                }
                albumId > 0L -> loadAlbumArtBitmap(context, albumId)?.asImageBitmap()
                else -> null
            }
        }
        if (loaded != null) {
            CoverMemoryCache.put(cacheKey, loaded)
        }
        bitmap = loaded
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (showCover && bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

private fun loadAlbumArtBitmap(context: Context, albumId: Long): Bitmap? {
    val albumArtUri = ContentUris.withAppendedId(
        Uri.parse("content://media/external/audio/albumart"),
        albumId
    )
    return decodeSampledUriBitmap(context, albumArtUri, maxSize = 300)
}

private fun extractEmbeddedCoverBitmap(context: Context, trackUri: Uri): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, trackUri)
        val embeddedBytes = retriever.embeddedPicture ?: return null

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(embeddedBytes, 0, embeddedBytes.size, boundsOptions)
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

        var inSampleSize = 1
        while (boundsOptions.outWidth / inSampleSize > 300 || boundsOptions.outHeight / inSampleSize > 300) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        BitmapFactory.decodeByteArray(embeddedBytes, 0, embeddedBytes.size, decodeOptions)
    } catch (_: Exception) {
        null
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}

private fun decodeSampledUriBitmap(context: Context, uri: Uri, maxSize: Int): Bitmap? {
    return try {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOptions)
        }
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

        var inSampleSize = 1
        while (boundsOptions.outWidth / inSampleSize > maxSize || boundsOptions.outHeight / inSampleSize > maxSize) {
            inSampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        }
    } catch (_: Exception) {
        null
    }
}
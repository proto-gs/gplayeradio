package sound.gplayeraudio.ui.components

import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import sound.gplayeraudio.model.CoverShape
import java.util.Collections

private object CoverMemoryCache {
    private const val MAX_CACHE_SIZE_KB = 20 * 1024

    val coverLoadDispatcher = Dispatchers.IO.limitedParallelism(3)

    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHE_SIZE_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return (value.asAndroidBitmap().allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    private val missingKeys: MutableSet<String> = Collections.synchronizedSet(
        Collections.newSetFromMap(
            object : LinkedHashMap<String, Boolean>(256, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean {
                    return size > 2000
                }
            }
        )
    )

    fun get(key: String): ImageBitmap? = if (key.isNotEmpty()) cache.get(key) else null

    fun isKnownMissing(key: String): Boolean = key.isNotEmpty() && missingKeys.contains(key)

    fun put(key: String, bitmap: ImageBitmap) {
        if (key.isNotEmpty()) {
            missingKeys.remove(key)
            cache.put(key, bitmap)
        }
    }

    fun markMissing(key: String) {
        if (key.isNotEmpty()) {
            missingKeys.add(key)
        }
    }

    fun removePrefix(prefix: String) {
        if (prefix.isEmpty()) return
        cache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { cache.remove(it) }
        synchronized(missingKeys) {
            missingKeys.removeAll { it.startsWith(prefix) }
        }
    }
}

fun invalidateTrackCoverCache(
    trackUri: Uri?,
    albumId: Long = 0L,
    customCoverUri: Uri? = null
) {
    customCoverUri?.toString()?.let { CoverMemoryCache.removePrefix(it) }
    trackUri?.toString()?.let { CoverMemoryCache.removePrefix(it) }
    if (albumId > 0L) CoverMemoryCache.removePrefix("album_$albumId")
}

@Composable
fun TrackCoverImage(
    albumId: Long,
    trackUri: Uri?,
    customCoverUri: Uri? = null,
    showCover: Boolean,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    maxDecodeSize: Int = 300,
    useShapedPlaceholder: Boolean = false,
    shapeSeed: Long = albumId
) {
    val context = LocalContext.current
    val baseKey = remember(customCoverUri, trackUri, albumId) {
        when {
            customCoverUri != null -> customCoverUri.toString()
            trackUri != null -> trackUri.toString()
            albumId > 0L -> "album_$albumId"
            else -> ""
        }
    }
    val cacheKey = remember(baseKey, maxDecodeSize) {
        if (baseKey.isNotEmpty()) "${baseKey}_$maxDecodeSize" else ""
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
        if (CoverMemoryCache.isKnownMissing(cacheKey)) {
            bitmap = null
            return@LaunchedEffect
        }
        val loaded = withContext(CoverMemoryCache.coverLoadDispatcher) {
            val rawBitmap = when {
                customCoverUri != null -> decodeSampledUriBitmap(context, customCoverUri, maxSize = maxDecodeSize.coerceAtLeast(600))
                trackUri != null -> {
                    if (maxDecodeSize <= 350) {
                        loadModernThumbnail(context, trackUri, maxDecodeSize)
                            ?: extractEmbeddedCoverBitmap(context, trackUri, maxDecodeSize)
                            ?: if (albumId > 0L) loadAlbumArtBitmap(context, albumId, maxDecodeSize) else null
                    } else {
                        extractEmbeddedCoverBitmap(context, trackUri, maxDecodeSize)
                            ?: loadModernThumbnail(context, trackUri, maxDecodeSize)
                            ?: if (albumId > 0L) loadAlbumArtBitmap(context, albumId, maxDecodeSize) else null
                    }
                }
                albumId > 0L -> loadAlbumArtBitmap(context, albumId, maxDecodeSize)
                else -> null
            }
            rawBitmap?.asImageBitmap()
        }
        if (loaded != null) {
            CoverMemoryCache.put(cacheKey, loaded)
        } else {
            CoverMemoryCache.markMissing(cacheKey)
        }
        bitmap = loaded
    }

    val currentBitmap = bitmap
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (showCover && currentBitmap != null) {
            Image(
                bitmap = currentBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (useShapedPlaceholder) {
            val chosenShape = remember(shapeSeed) {
                val shapes = CoverShape.entries
                val index = Math.floorMod(shapeSeed, shapes.size.toLong()).toInt()
                MaterialCoverShape(shapes[index])
            }
            Box(
                modifier = Modifier
                    .size(iconSize * 1.15f)
                    .clip(chosenShape)
                    .background(MaterialTheme.colorScheme.onPrimaryContainer)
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

private fun loadModernThumbnail(context: Context, trackUri: Uri, maxSize: Int): Bitmap? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    return try {
        context.contentResolver.loadThumbnail(trackUri, Size(maxSize, maxSize), null)
    } catch (_: Exception) {
        null
    }
}

private val ALBUM_ART_BASE_URI = "content://media/external/audio/albumart".toUri()

private fun loadAlbumArtBitmap(context: Context, albumId: Long, maxSize: Int): Bitmap? {
    val albumArtUri = ContentUris.withAppendedId(
        ALBUM_ART_BASE_URI,
        albumId
    )
    return decodeSampledUriBitmap(context, albumArtUri, maxSize = maxSize)
}


private fun extractEmbeddedCoverBitmap(context: Context, trackUri: Uri, maxSize: Int): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, trackUri)
        val embeddedBytes = retriever.embeddedPicture ?: return null

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(embeddedBytes, 0, embeddedBytes.size, boundsOptions)
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

        var inSampleSize = 1
        while (boundsOptions.outWidth / inSampleSize > maxSize || boundsOptions.outHeight / inSampleSize > maxSize) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            this.inPreferredConfig = Bitmap.Config.RGB_565
        }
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
        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            this.inPreferredConfig = Bitmap.Config.RGB_565
        }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        }
    } catch (_: Exception) {
        null
    }
}
package sound.gplayeraudio.ui.components

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object CoverMemoryCache {
    private val cache = object : LruCache<Long, ImageBitmap>(50) {}
    fun get(albumId: Long): ImageBitmap? = if (albumId > 0L) cache.get(albumId) else null
    fun put(albumId: Long, bitmap: ImageBitmap) {
        if (albumId > 0L) cache.put(albumId, bitmap)
    }
}

@Composable
fun TrackCoverImage(
    albumId: Long,
    trackUri: Uri? = null,
    showCover: Boolean,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp
) {
    val context = LocalContext.current
    var bitmap by remember(albumId, trackUri, showCover) {
        mutableStateOf(if (showCover) CoverMemoryCache.get(albumId) else null)
    }

    LaunchedEffect(albumId, trackUri, showCover) {
        if (!showCover || (albumId <= 0L && trackUri == null)) {
            bitmap = null
            return@LaunchedEffect
        }
        val cached = CoverMemoryCache.get(albumId)
        if (cached != null) {
            bitmap = cached
            return@LaunchedEffect
        }

        val loaded = withContext(Dispatchers.IO) {
            loadSafeCoverBitmap(context, albumId, trackUri)?.asImageBitmap()
        }
        if (loaded != null) {
            CoverMemoryCache.put(albumId, loaded)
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

private fun loadSafeCoverBitmap(context: Context, albumId: Long, trackUri: Uri?): Bitmap? {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && trackUri != null) {
            return context.contentResolver.loadThumbnail(trackUri, Size(300, 300), null)
        }
    } catch (_: Exception) {

    }

    if (albumId <= 0L) return null
    return try {
        val albumArtUri = ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"),
            albumId
        )
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(albumArtUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }

        var inSampleSize = 1
        while (boundsOptions.outWidth / inSampleSize > 300 || boundsOptions.outHeight / inSampleSize > 300) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        context.contentResolver.openInputStream(albumArtUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    } catch (_: Exception) {
        null
    }
}

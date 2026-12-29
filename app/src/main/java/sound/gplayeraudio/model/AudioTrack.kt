package sound.gplayeraudio.model

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class AudioTrack(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val duration: Long,
    val albumId: Long,
    val customCoverUri: Uri? = null,
    val folderPath: String = ""
)

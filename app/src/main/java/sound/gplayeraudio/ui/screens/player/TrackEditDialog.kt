package sound.gplayeraudio.ui.screens.player

import android.app.Activity
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import sound.gplayeraudio.R
import sound.gplayeraudio.data.FileEditResult
import sound.gplayeraudio.data.saveLocalTrackOverride
import sound.gplayeraudio.data.writeMetadataToAudioFile
import sound.gplayeraudio.model.AudioTrack
import sound.gplayeraudio.ui.components.TrackCoverImage
import sound.gplayeraudio.ui.components.invalidateTrackCoverCache
import sound.gplayeraudio.ui.theme.appString

@Composable
internal fun TrackEditDialog(
    track: AudioTrack,
    showCover: Boolean,
    onDismiss: () -> Unit,
    onTrackUpdated: (AudioTrack) -> Unit,
) {
    val savedMsg = appString(R.string.saved)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var selectedCoverUri by remember(track.id) { mutableStateOf<Uri?>(null) }
    var writeToFile by remember(track.id) { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val currentTrack by rememberUpdatedState(track)
    val currentTitle by rememberUpdatedState(title)
    val currentArtist by rememberUpdatedState(artist)
    val currentCoverUri by rememberUpdatedState(selectedCoverUri)
    val currentOnTrackUpdated by rememberUpdatedState(onTrackUpdated)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    val previewCoverUri = selectedCoverUri ?: track.customCoverUri

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedCoverUri = uri
        }
    }

    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                try {
                    val targetTrack = currentTrack
                    val finalTitle = currentTitle.trim().ifEmpty { targetTrack.title }
                    val finalArtist = currentArtist.trim().ifEmpty { targetTrack.artist }
                    val coverUri = currentCoverUri

                    val fileResult = writeMetadataToAudioFile(
                        context = context,
                        track = targetTrack,
                        newTitle = finalTitle,
                        newArtist = finalArtist,
                        selectedImageUri = coverUri
                    )
                    if (fileResult is FileEditResult.Error) {
                        Toast.makeText(context, fileResult.message, Toast.LENGTH_SHORT).show()
                        return@launch
                    }

                    val updated = saveLocalTrackOverride(
                        context = context,
                        track = targetTrack,
                        newTitle = finalTitle,
                        newArtist = finalArtist,
                        selectedImageUri = coverUri,
                        removeCover = false
                    )
                    invalidateTrackCoverCache(targetTrack.uri, targetTrack.albumId, targetTrack.customCoverUri)
                    currentOnTrackUpdated(updated)
                    Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
                    currentOnDismiss()
                } finally {
                    isSaving = false
                }
            }
        } else {
            isSaving = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = appString(R.string.edit_track_title),
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(124.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TrackCoverImage(
                        albumId = track.albumId,
                        trackUri = track.uri,
                        customCoverUri = previewCoverUri,
                        showCover = showCover,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(enabled = !isSaving) { imagePicker.launch("image/*") },
                        iconSize = 46.dp
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 4.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(enabled = !isSaving) { imagePicker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = appString(R.string.change_cover),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    enabled = !isSaving,
                    label = { Text(appString(R.string.track_title_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    enabled = !isSaving,
                    label = { Text(appString(R.string.artist_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = appString(R.string.save_mode_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isSaving) { writeToFile = false }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = !writeToFile,
                        enabled = !isSaving,
                        onClick = { writeToFile = false },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = MaterialTheme.colorScheme.primary,
                            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(R.string.save_in_player_only),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = appString(R.string.save_in_player_only_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isSaving) { writeToFile = true }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = writeToFile,
                        enabled = !isSaving,
                        onClick = { writeToFile = true },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = MaterialTheme.colorScheme.primary,
                            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(R.string.save_to_audio_file),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = appString(R.string.save_to_audio_file_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving && title.trim().isNotEmpty(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                onClick = {
                    isSaving = true
                    scope.launch {
                        var waitingForPermission = false
                        try {
                            val finalTitle = title.trim()
                            val finalArtist = artist.trim().ifEmpty { track.artist }
                            if (writeToFile) {
                                when (
                                    val editResult = writeMetadataToAudioFile(
                                        context = context,
                                        track = track,
                                        newTitle = finalTitle,
                                        newArtist = finalArtist,
                                        selectedImageUri = selectedCoverUri
                                    )
                                ) {
                                    is FileEditResult.PermissionRequired -> {
                                        waitingForPermission = true
                                        writePermissionLauncher.launch(
                                            IntentSenderRequest.Builder(editResult.intentSender).build()
                                        )
                                        return@launch
                                    }
                                    is FileEditResult.Error -> {
                                        Toast.makeText(context, editResult.message, Toast.LENGTH_SHORT).show()
                                        return@launch
                                    }
                                    FileEditResult.Success -> Unit
                                }
                            }
                            val updated = saveLocalTrackOverride(
                                context = context,
                                track = track,
                                newTitle = finalTitle,
                                newArtist = finalArtist,
                                selectedImageUri = selectedCoverUri,
                                removeCover = false
                            )
                            invalidateTrackCoverCache(track.uri, track.albumId, track.customCoverUri)
                            onTrackUpdated(updated)
                            Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
                            onDismiss()
                        } finally {
                            if (!waitingForPermission) {
                                isSaving = false
                            }
                        }
                    }
                }
            ) {
                Text(
                    text = appString(R.string.save),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSaving,
                onClick = onDismiss
            ) {
                Text(
                    text = appString(R.string.cancel),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    )
}
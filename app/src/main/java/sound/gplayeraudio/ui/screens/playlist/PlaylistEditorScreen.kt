package sound.gplayeraudio.ui.screens.playlist

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import sound.gplayeraudio.R
import sound.gplayeraudio.data.PlaylistsRepository
import sound.gplayeraudio.data.UserPlaylist
import sound.gplayeraudio.model.AudioTrack
import sound.gplayeraudio.ui.components.TrackCoverImage
import sound.gplayeraudio.ui.theme.appString
import java.io.File
import java.util.Locale
import androidx.compose.ui.platform.LocalLocale


@Composable
internal fun PlaylistEditorScreen(
    playlist: UserPlaylist,
    allTracks: List<AudioTrack>,
    showTrackCovers: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var name by remember(playlist.id) { mutableStateOf(playlist.name) }
    var description by remember(playlist.id) { mutableStateOf(playlist.description) }
    var selectedCoverUri by remember(playlist.id) { mutableStateOf<Uri?>(null) }
    val existingCoverUri = remember(playlist.customCoverPath) {
        playlist.customCoverPath?.let { Uri.fromFile(File(it)) }
    }
    val previewCoverUri = selectedCoverUri ?: existingCoverUri
    val tracksById = remember(allTracks) { allTracks.associateBy { it.id } }
    val initialTracks = remember(playlist.id, tracksById) {
        playlist.trackIds.mapNotNull { tracksById[it] }
    }
    var editableTracks by remember(playlist.id) {
        mutableStateOf(initialTracks)
    }

    var selectedForRemoval by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var isAddSongsOpen by remember { mutableStateOf(false) }

    val hasUnsavedChanges by remember(playlist, name, description, selectedCoverUri, editableTracks) {
        derivedStateOf {
            name.trim() != playlist.name ||
                    description.trim() != playlist.description ||
                    selectedCoverUri != null ||
                    editableTracks.map { it.id } != initialTracks.map { it.id }
        }
    }

    val handleExitAttempt = {
        if (hasUnsavedChanges) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(enabled = !isAddSongsOpen && !showDiscardDialog) {
        handleExitAttempt()
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(appString(R.string.cancel)) },
            text = { Text(appString(R.string.discard_changes_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    }
                ) {
                    Text(appString(R.string.discard), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(appString(R.string.keep_editing))
                }
            }
        )
    }

    var draggedItemId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val settleOffset = remember { Animatable(0f) }
    var settlingItemId by remember { mutableStateOf<Long?>(null) }
    val headerItemsCount = 3

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedCoverUri = uri
        }
    }

    if (isAddSongsOpen) {
        AddSongsToPlaylistSheet(
            allTracks = allTracks,
            alreadyAddedIds = editableTracks.map { it.id }.toSet(),
            showTrackCovers = showTrackCovers,
            onConfirmAdd = { chosenTracks ->
                val existingIds = editableTracks.map { it.id }.toSet()
                val newOnes = chosenTracks.filterNot { it.id in existingIds }
                editableTracks = editableTracks + newOnes
                isAddSongsOpen = false
            },
            onDismiss = { isAddSongsOpen = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = handleExitAttempt) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = appString(R.string.back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                title = {
                    Text(
                        text = appString(R.string.playlist_single),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                actions = {
                    if (selectedForRemoval.isNotEmpty() && draggedItemId == null) {
                        IconButton(
                            onClick = {
                                editableTracks = editableTracks.filterNot { it.id in selectedForRemoval }
                                selectedForRemoval = emptySet()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = appString(R.string.remove_selected),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    val isLibraryReady = playlist.trackIds.isEmpty() || allTracks.isNotEmpty()
                    val canSave = name.trim().isNotEmpty() && draggedItemId == null && isLibraryReady
                    val savedMsg = appString(R.string.playlist_saved)
                    IconButton(
                        enabled = canSave,
                        onClick = {
                            PlaylistsRepository.updatePlaylist(
                                context = context,
                                playlistId = playlist.id,
                                newName = name,
                                newDescription = description,
                                newTrackIds = editableTracks.map { it.id },
                                selectedCoverUri = selectedCoverUri
                            )
                            Toast.makeText(
                                context,
                                savedMsg,
                                Toast.LENGTH_SHORT
                            ).show()
                            onBack()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = appString(R.string.save),
                            tint = if (canSave) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            userScrollEnabled = draggedItemId == null,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 140.dp + paddingValues.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "editor_cover_and_title") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { imagePicker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (previewCoverUri != null) {
                            TrackCoverImage(
                                albumId = 0L,
                                trackUri = null,
                                customCoverUri = previewCoverUri,
                                showCover = true,
                                modifier = Modifier.fillMaxSize(),
                                iconSize = 32.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = appString(R.string.choose_cover),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(R.string.title_label),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            item(key = "editor_description") {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = {
                        Text(
                            text = appString(R.string.enter_description_hint),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
            item(key = "editor_add_song_button") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { isAddSongsOpen = true }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = appString(R.string.add_song),
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            itemsIndexed(
                items = editableTracks,
                key = { _, track -> track.id }
            ) { _, track ->
                val isDragging = draggedItemId == track.id
                val isSettling = settlingItemId == track.id
                val isMarked = track.id in selectedForRemoval
                val currentTranslationY = when {
                    isDragging -> dragOffsetY
                    isSettling -> settleOffset.value
                    else -> 0f
                }
                val itemModifier = if (isDragging || isSettling) {
                    Modifier
                } else {
                    Modifier.animateItem()
                }
                Row(
                    modifier = itemModifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging || isSettling) 2f else 0f)
                        .graphicsLayer {
                            translationY = currentTranslationY
                            scaleX = if (isDragging) 1.025f else 1f
                            scaleY = if (isDragging) 1.025f else 1f
                            shadowElevation = if (isDragging) 16f else 0f
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isDragging) MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.surface
                        )
                        .clickable(enabled = draggedItemId == null) {
                            selectedForRemoval = if (isMarked) {
                                selectedForRemoval - track.id
                            } else {
                                selectedForRemoval + track.id
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isMarked) {
                            Icons.Default.CheckCircle
                        } else {
                            Icons.Default.RadioButtonUnchecked
                        },
                        contentDescription = null,
                        tint = if (isMarked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    TrackCoverImage(
                        albumId = track.albumId,
                        trackUri = track.uri,
                        customCoverUri = track.customCoverUri,
                        showCover = showTrackCovers,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        iconSize = 20.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = track.artist,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .pointerInput(track.id) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggedItemId = track.id
                                        settlingItemId = null
                                        dragOffsetY = 0f
                                    },
                                    onDragEnd = {
                                        val finalOffset = dragOffsetY
                                        val finishedId = draggedItemId
                                        draggedItemId = null
                                        dragOffsetY = 0f
                                        if (finishedId != null) {
                                            settlingItemId = finishedId
                                            scope.launch {
                                                settleOffset.snapTo(finalOffset)
                                                settleOffset.animateTo(0f, tween(180))
                                                if (settlingItemId == finishedId) {
                                                    settlingItemId = null
                                                }
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        draggedItemId = null
                                        dragOffsetY = 0f
                                        settlingItemId = null
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        if (draggedItemId != track.id) return@detectDragGestures
                                        dragOffsetY += dragAmount.y
                                        val currentList = editableTracks
                                        val currentIdx = currentList.indexOfFirst { it.id == track.id }
                                        if (currentIdx == -1) return@detectDragGestures
                                        val visibleItems = listState.layoutInfo.visibleItemsInfo
                                        val currentItemInfo = visibleItems.find {
                                            it.index == headerItemsCount + currentIdx
                                        } ?: return@detectDragGestures
                                        val currentCenter =
                                            currentItemInfo.offset + dragOffsetY + currentItemInfo.size / 2f
                                        if (dragOffsetY > 0f && currentIdx + 1 in currentList.indices) {
                                            val nextItemInfo = visibleItems.find {
                                                it.index == headerItemsCount + currentIdx + 1
                                            }
                                            if (nextItemInfo != null) {
                                                val nextCenter = nextItemInfo.offset + nextItemInfo.size / 2f
                                                if (currentCenter > nextCenter) {
                                                    val step = nextItemInfo.offset - currentItemInfo.offset
                                                    val mutable = currentList.toMutableList()
                                                    val moved = mutable.removeAt(currentIdx)
                                                    mutable.add(currentIdx + 1, moved)
                                                    editableTracks = mutable
                                                    dragOffsetY -= step
                                                }
                                            }
                                        } else if (dragOffsetY < 0f && currentIdx - 1 in currentList.indices) {
                                            val prevItemInfo = visibleItems.find {
                                                it.index == headerItemsCount + currentIdx - 1
                                            }
                                            if (prevItemInfo != null) {
                                                val prevCenter = prevItemInfo.offset + prevItemInfo.size / 2f
                                                if (currentCenter < prevCenter) {
                                                    val step = currentItemInfo.offset - prevItemInfo.offset
                                                    val mutable = currentList.toMutableList()
                                                    val moved = mutable.removeAt(currentIdx)
                                                    mutable.add(currentIdx - 1, moved)
                                                    editableTracks = mutable
                                                    dragOffsetY += step
                                                }
                                            }
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSongsToPlaylistSheet(
    allTracks: List<AudioTrack>,
    alreadyAddedIds: Set<Long>,
    showTrackCovers: Boolean,
    onConfirmAdd: (List<AudioTrack>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val availableTracks = remember(allTracks, alreadyAddedIds) {
        allTracks.filterNot { it.id in alreadyAddedIds }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = appString(R.string.add_song),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(
                    enabled = selectedIds.isNotEmpty(),
                    shape = CircleShape,
                    onClick = {
                        val chosen = availableTracks.filter { it.id in selectedIds }
                        onConfirmAdd(chosen)
                    }
                ) {
                    Text(
                        text = String.format(
                            LocalLocale.current.platformLocale,
                            appString(R.string.add_count),
                            selectedIds.size
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (availableTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = appString(R.string.all_songs_already_added),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        bottom = 20.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(availableTracks, key = { it.id }) { track ->
                        val isSelected = track.id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable {
                                    selectedIds = if (isSelected) {
                                        selectedIds - track.id
                                    } else {
                                        selectedIds + track.id
                                    }
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackCoverImage(
                                albumId = track.albumId,
                                trackUri = track.uri,
                                customCoverUri = track.customCoverUri,
                                showCover = showTrackCovers,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                iconSize = 20.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = {
                                    selectedIds = if (isSelected) {
                                        selectedIds - track.id
                                    } else {
                                        selectedIds + track.id
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
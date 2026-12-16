package sound.gplayeraudio.ui.screens.playlists

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import sound.gplayeraudio.R
import sound.gplayeraudio.data.PlaylistsRepository
import sound.gplayeraudio.data.UserPlaylist
import sound.gplayeraudio.model.AppLanguage
import sound.gplayeraudio.model.AudioTrack
import sound.gplayeraudio.ui.components.TrackCoverImage
import sound.gplayeraudio.ui.screens.library.TrackListItem
import sound.gplayeraudio.ui.theme.appString
import java.io.File
import androidx.compose.ui.input.nestedscroll.nestedScroll
private sealed interface OpenedPlaylistView {
    data object Favorites : OpenedPlaylistView
    data object RecentlyAdded : OpenedPlaylistView
    data object MostPlayed : OpenedPlaylistView
    data class Custom(val playlistId: Long) : OpenedPlaylistView
}

private data class OpenedPlaylistMeta(
    val title: String,
    val subtitle: String,
    val description: String,
    val customCoverUri: Uri?,
    val fallbackIcon: ImageVector,
    val tracks: List<AudioTrack>,
    val customPlaylist: UserPlaylist?
)

private const val SMART_PLAYLIST_LIMIT = 25

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    allTracks: List<AudioTrack>,
    activeTrack: AudioTrack?,
    showTrackCovers: Boolean,
    hasMiniPlayer: Boolean,
    appLanguage: AppLanguage,
    isGridView: Boolean,
    hideAutoPlaylists: Boolean = false,
    onViewTypeChanged: (Boolean) -> Unit,
    addPlaylistButtonInHeader: Boolean = false,
    onPlayTracksList: (List<AudioTrack>, Int) -> Unit,
    onScrollDirectionChanged: (Boolean) -> Unit = {}
) {

    val isRu = appLanguage == AppLanguage.RUSSIAN
    val playlistsState by PlaylistsRepository.state.collectAsStateWithLifecycle()

    var openedView by remember { mutableStateOf<OpenedPlaylistView?>(null) }
    var lastOpenedView by remember { mutableStateOf<OpenedPlaylistView?>(null) }
    if (openedView != null) {
        lastOpenedView = openedView
    }

    var editingPlaylist by remember { mutableStateOf<UserPlaylist?>(null) }
    LaunchedEffect(openedView, playlistsState.playlists) {
        val current = openedView
        if (current is OpenedPlaylistView.Custom &&
            playlistsState.playlists.none { it.id == current.playlistId }
        ) {
            openedView = null
        }
    }
    val currentOnScrollDirectionChanged by rememberUpdatedState(onScrollDirectionChanged)

    LaunchedEffect(openedView, editingPlaylist) {
        currentOnScrollDirectionChanged(false)
    }

    val playlistsNestedScrollConnection = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                if (editingPlaylist == null) {
                    if (available.y < -10f) {
                        currentOnScrollDirectionChanged(true)
                    } else if (available.y > 10f) {
                        currentOnScrollDirectionChanged(false)
                    }
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }

    LaunchedEffect(editingPlaylist, playlistsState.playlists) {
        val current = editingPlaylist
        if (current != null &&
            playlistsState.playlists.none { it.id == current.id }
        ) {
            editingPlaylist = null
        }
    }

    var lastEditingPlaylist by remember { mutableStateOf<UserPlaylist?>(null) }
    if (editingPlaylist != null) {
        lastEditingPlaylist = editingPlaylist
    }

    var isCreateDialogOpen by remember { mutableStateOf(false) }
    var playlistToDelete by remember { mutableStateOf<UserPlaylist?>(null) }

    val tracksById = remember(allTracks) {
        allTracks.associateBy { it.id }
    }

    val favoriteTracks = remember(allTracks, playlistsState.favoriteTrackIds) {
        allTracks.filter { playlistsState.favoriteTrackIds.contains(it.id) }
    }

    val recentlyAddedTracks = remember(allTracks) {
        allTracks.take(SMART_PLAYLIST_LIMIT)
    }

    val mostPlayedTracks = remember(allTracks, playlistsState.playCounts) {
        allTracks
            .filter { (playlistsState.playCounts[it.id] ?: 0) > 0 }
            .sortedByDescending { playlistsState.playCounts[it.id] ?: 0 }
            .take(SMART_PLAYLIST_LIMIT)
    }

    BackHandler(enabled = openedView != null && editingPlaylist == null) {
        openedView = null
    }

    if (isCreateDialogOpen) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { isCreateDialogOpen = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(appString(R.string.create_playlist)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = {
                        Text(appString(R.string.playlist_name_hint))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        PlaylistsRepository.createPlaylist(newName)
                        isCreateDialogOpen = false
                    }
                ) {
                    Text(appString(R.string.create))
                }
            },
            dismissButton = {
                TextButton(onClick = { isCreateDialogOpen = false }) {
                    Text(appString(R.string.cancel))
                }
            }
        )
    }

    playlistToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = appString(R.string.delete_playlist_title),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = String.format(appString(R.string.delete_playlist_message), target.name),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        PlaylistsRepository.deletePlaylist(target.id)
                        playlistToDelete = null
                    }
                ) {
                    Text(appString(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) {
                    Text(appString(R.string.cancel))
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(playlistsNestedScrollConnection)
    ) {

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = appString(R.string.tab_playlists),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    actions = {
                        if (addPlaylistButtonInHeader) {
                            IconButton(onClick = { isCreateDialogOpen = true }) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = appString(R.string.add_playlist),
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                        IconButton(onClick = { onViewTypeChanged(!isGridView) }) {
                            Icon(
                                imageVector = if (isGridView) Icons.Default.List else Icons.Default.GridView,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                val bottomPadding = when {
                    addPlaylistButtonInHeader && hasMiniPlayer -> 170.dp
                    addPlaylistButtonInHeader -> 100.dp
                    hasMiniPlayer -> 230.dp
                    else -> 160.dp
                }
                if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = bottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Внутри LazyVerticalGrid:
                        if (!hideAutoPlaylists) {
                            item(key = "favorites_grid_card") {
                                SmartPlaylistGridCard(
                                    title = appString(R.string.favorites),
                                    subtitle = formatTracksCount(favoriteTracks.size),
                                    icon = Icons.Default.Favorite,
                                    highlighted = true,
                                    onClick = { openedView = OpenedPlaylistView.Favorites }
                                )
                            }
                            item(key = "recently_added_grid_card") {
                                SmartPlaylistGridCard(
                                    title = appString(R.string.recently_added),
                                    subtitle = formatTracksCount(recentlyAddedTracks.size),
                                    icon = Icons.Default.Schedule,
                                    highlighted = false,
                                    onClick = { openedView = OpenedPlaylistView.RecentlyAdded }
                                )
                            }
                            item(key = "most_played_grid_card") {
                                SmartPlaylistGridCard(
                                    title = appString(R.string.most_played),
                                    subtitle = formatTracksCount(mostPlayedTracks.size),
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    highlighted = false,
                                    onClick = { openedView = OpenedPlaylistView.MostPlayed }
                                )
                            }
                        }
                        gridItems(playlistsState.playlists, key = { it.id }) { playlist ->
                            val existingTracks = playlist.trackIds.mapNotNull { tracksById[it] }
                            val firstTrack = existingTracks.firstOrNull()
                            val customCoverUri = playlist.customCoverPath
                                ?.let { File(it) }
                                ?.takeIf { it.exists() }
                                ?.let { Uri.fromFile(it) }
                            UserPlaylistGridCard(
                                playlist = playlist,
                                tracksCountText = formatTracksCount(existingTracks.size),
                                firstTrack = firstTrack,
                                customCoverUri = customCoverUri,
                                showTrackCovers = showTrackCovers,
                                onClick = { openedView = OpenedPlaylistView.Custom(playlist.id) },
                                onDeleteClick = { playlistToDelete = playlist }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = bottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!hideAutoPlaylists) {
                            item(key = "favorites_card") {
                                SmartPlaylistCard(
                                    title = appString(R.string.favorites),
                                    subtitle = formatTracksCount(favoriteTracks.size),
                                    icon = Icons.Default.Favorite,
                                    highlighted = true,
                                    onClick = { openedView = OpenedPlaylistView.Favorites }
                                )
                            }
                            item(key = "recently_added_card") {
                                SmartPlaylistCard(
                                    title = appString(R.string.recently_added),
                                    subtitle = formatTracksCount(recentlyAddedTracks.size),
                                    icon = Icons.Default.Schedule,
                                    highlighted = false,
                                    onClick = { openedView = OpenedPlaylistView.RecentlyAdded }
                                )
                            }
                            item(key = "most_played_card") {
                                SmartPlaylistCard(
                                    title = appString(R.string.most_played),
                                    subtitle = formatTracksCount(mostPlayedTracks.size),
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    highlighted = false,
                                    onClick = { openedView = OpenedPlaylistView.MostPlayed }
                                )
                            }
                        }
                        items(playlistsState.playlists, key = { it.id }) { playlist ->
                            val existingTracks = playlist.trackIds.mapNotNull { tracksById[it] }
                            val firstTrack = existingTracks.firstOrNull()
                            val customCoverUri = playlist.customCoverPath
                                ?.let { File(it) }
                                ?.takeIf { it.exists() }
                                ?.let { Uri.fromFile(it) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable { openedView = OpenedPlaylistView.Custom(playlist.id) }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (customCoverUri != null) {
                                    TrackCoverImage(
                                        albumId = 0L,
                                        trackUri = null,
                                        customCoverUri = customCoverUri,
                                        showCover = true,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        iconSize = 24.dp
                                    )
                                } else if (firstTrack != null && showTrackCovers) {
                                    TrackCoverImage(
                                        albumId = firstTrack.albumId,
                                        trackUri = firstTrack.uri,
                                        customCoverUri = firstTrack.customCoverUri,
                                        showCover = true,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        iconSize = 24.dp
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = formatTracksCount(existingTracks.size),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.sp
                                    )
                                }
                                IconButton(onClick = { playlistToDelete = playlist }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = appString(R.string.delete),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                if (!addPlaylistButtonInHeader) {
                    val bottomOffset = if (hasMiniPlayer) 168.dp else 102.dp
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = bottomOffset)
                            .shadow(elevation = 8.dp, shape = CircleShape)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { isCreateDialogOpen = true }
                            .padding(horizontal = 22.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = appString(R.string.add_playlist),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = openedView != null,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            val targetView = openedView ?: lastOpenedView
            if (targetView != null) {
                val meta = when (targetView) {
                    is OpenedPlaylistView.Favorites -> OpenedPlaylistMeta(
                        title = appString(R.string.favorites),
                        subtitle = String.format(
                            appString(R.string.auto_playlist_subtitle),
                            formatTracksCount(favoriteTracks.size)
                        ),
                        description = "",
                        customCoverUri = null,
                        fallbackIcon = Icons.Default.Favorite,
                        tracks = favoriteTracks,
                        customPlaylist = null
                    )
                    is OpenedPlaylistView.RecentlyAdded -> OpenedPlaylistMeta(
                        title = appString(R.string.recently_added),
                        subtitle = String.format(
                            appString(R.string.auto_playlist_subtitle),
                            formatTracksCount(recentlyAddedTracks.size)
                        ),
                        description = "",
                        customCoverUri = null,
                        fallbackIcon = Icons.Default.Schedule,
                        tracks = recentlyAddedTracks,
                        customPlaylist = null
                    )
                    is OpenedPlaylistView.MostPlayed -> OpenedPlaylistMeta(
                        title = appString(R.string.most_played),
                        subtitle = String.format(
                            appString(R.string.auto_playlist_subtitle),
                            formatTracksCount(mostPlayedTracks.size)
                        ),
                        description = "",
                        customCoverUri = null,
                        fallbackIcon = Icons.AutoMirrored.Filled.TrendingUp,
                        tracks = mostPlayedTracks,
                        customPlaylist = null
                    )
                    is OpenedPlaylistView.Custom -> {
                        val pl = playlistsState.playlists.find { it.id == targetView.playlistId }
                        val resolved = pl?.trackIds?.mapNotNull { tracksById[it] } ?: emptyList()
                        val coverUri = pl?.customCoverPath
                            ?.let { File(it) }
                            ?.takeIf { it.exists() }
                            ?.let { Uri.fromFile(it) }
                        OpenedPlaylistMeta(
                            title = pl?.name ?: "",
                            subtitle = String.format(
                                appString(R.string.my_playlist_subtitle),
                                formatTracksCount(resolved.size)
                            ),
                            description = pl?.description ?: "",
                            customCoverUri = coverUri,
                            fallbackIcon = Icons.AutoMirrored.Filled.QueueMusic,
                            tracks = resolved,
                            customPlaylist = pl
                        )
                    }
                }
                OpenedPlaylistDetailContent(
                    openedView = targetView,
                    meta = meta,
                    activeTrack = activeTrack,
                    showTrackCovers = showTrackCovers,
                    hasMiniPlayer = hasMiniPlayer,
                    isRu = isRu,
                    onBack = { openedView = null },
                    onEditPlaylist = { pl -> editingPlaylist = pl },
                    onPlayTracksList = onPlayTracksList
                )
            }
        }
        AnimatedVisibility(
            visible = editingPlaylist != null,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            val targetEditorPlaylist = editingPlaylist ?: lastEditingPlaylist
            if (targetEditorPlaylist != null) {
                val freshPlaylist = playlistsState.playlists.find { it.id == targetEditorPlaylist.id }
                    ?: targetEditorPlaylist
                PlaylistEditorScreen(
                    playlist = freshPlaylist,
                    allTracks = allTracks,
                    showTrackCovers = showTrackCovers,
                    isRu = isRu,
                    onBack = { editingPlaylist = null }
                )
            }
        }
    }
}
@Composable
private fun SmartPlaylistGridCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val containerModifier = if (highlighted) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f))
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                RoundedCornerShape(16.dp)
            )
    } else {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
    }
    Column(
        modifier = containerModifier
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (highlighted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.primaryContainer
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(42.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
@Composable
private fun UserPlaylistGridCard(
    playlist: UserPlaylist,
    tracksCountText: String,
    firstTrack: AudioTrack?,
    customCoverUri: Uri?,
    showTrackCovers: Boolean,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .fillMaxWidth()
        ) {
            if (customCoverUri != null) {
                TrackCoverImage(
                    albumId = 0L,
                    trackUri = null,
                    customCoverUri = customCoverUri,
                    showCover = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp)),
                    iconSize = 40.dp
                )
            } else if (firstTrack != null && showTrackCovers) {
                TrackCoverImage(
                    albumId = firstTrack.albumId,
                    trackUri = firstTrack.uri,
                    customCoverUri = firstTrack.customCoverUri,
                    showCover = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp)),
                    iconSize = 40.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                    .clickable(onClick = onDeleteClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = appString(R.string.delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = playlist.name,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = tracksCountText,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
@Composable
private fun OpenedPlaylistDetailContent(
    openedView: OpenedPlaylistView,
    meta: OpenedPlaylistMeta,
    activeTrack: AudioTrack?,
    showTrackCovers: Boolean,
    hasMiniPlayer: Boolean,
    isRu: Boolean,
    onBack: () -> Unit,
    onEditPlaylist: (UserPlaylist) -> Unit,
    onPlayTracksList: (List<AudioTrack>, Int) -> Unit
) {
    val listState = rememberLazyListState()
    val headerBgColor = MaterialTheme.colorScheme.primary
    val headerContentColor = MaterialTheme.colorScheme.onPrimary
    val bottomBgColor = MaterialTheme.colorScheme.background
    val actionBtnBg = MaterialTheme.colorScheme.surface
    val actionBtnContent = MaterialTheme.colorScheme.onSurface
    val actionBtnBorder = MaterialTheme.colorScheme.surfaceVariant
    val scrollProgress by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 520f).coerceIn(0f, 1f)
        }
    }
    val topBarTitleAlpha = ((scrollProgress - 0.55f) / 0.45f).coerceIn(0f, 1f)
    val headerHeroAlpha = (1f - scrollProgress * 1.15f).coerceIn(0f, 1f)
    val coverTrack = meta.tracks.firstOrNull()
    val hasTracks = meta.tracks.isNotEmpty()
    val customPlaylist = meta.customPlaylist
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bottomBgColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(450.dp)
                .background(headerBgColor)
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                bottom = if (hasMiniPlayer) 180.dp else 110.dp
            )
        ) {
            item(key = "playlist_hero_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBgColor)
                        .statusBarsPadding()
                        .padding(top = 56.dp, bottom = 24.dp)
                        .graphicsLayer {
                            alpha = headerHeroAlpha
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (meta.customCoverUri != null) {
                        TrackCoverImage(
                            albumId = 0L,
                            trackUri = null,
                            customCoverUri = meta.customCoverUri,
                            showCover = true,
                            modifier = Modifier
                                .size(152.dp)
                                .shadow(elevation = 8.dp, shape = RoundedCornerShape(24.dp))
                                .clip(RoundedCornerShape(24.dp)),
                            iconSize = 54.dp
                        )
                    } else if (coverTrack != null && showTrackCovers) {
                        TrackCoverImage(
                            albumId = coverTrack.albumId,
                            trackUri = coverTrack.uri,
                            customCoverUri = coverTrack.customCoverUri,
                            showCover = true,
                            modifier = Modifier
                                .size(152.dp)
                                .shadow(elevation = 8.dp, shape = RoundedCornerShape(24.dp))
                                .clip(RoundedCornerShape(24.dp)),
                            iconSize = 54.dp
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(152.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(headerContentColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = meta.fallbackIcon,
                                contentDescription = null,
                                tint = headerContentColor,
                                modifier = Modifier.size(58.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = meta.title,
                        color = headerContentColor,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = meta.subtitle,
                        color = headerContentColor.copy(alpha = 0.75f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    if (meta.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = meta.description,
                            color = headerContentColor.copy(alpha = 0.65f),
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(72.dp)
                                .height(46.dp)
                                .shadow(elevation = 3.dp, shape = RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .background(actionBtnBg)
                                .border(1.dp, actionBtnBorder, RoundedCornerShape(14.dp))
                                .clickable(enabled = hasTracks) {
                                    onPlayTracksList(meta.tracks, 0)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = appString(R.string.listen),
                                tint = if (hasTracks) actionBtnContent else actionBtnContent.copy(
                                    alpha = 0.35f
                                ),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(72.dp)
                                .height(46.dp)
                                .shadow(elevation = 3.dp, shape = RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .background(actionBtnBg)
                                .border(1.dp, actionBtnBorder, RoundedCornerShape(14.dp))
                                .clickable(enabled = hasTracks) {
                                    val shuffled = meta.tracks.shuffled()
                                    if (shuffled.isNotEmpty()) {
                                        onPlayTracksList(shuffled, 0)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = appString(R.string.shuffle),
                                tint = if (hasTracks) actionBtnContent else actionBtnContent.copy(
                                    alpha = 0.35f
                                ),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        if (customPlaylist != null) {
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(46.dp)
                                    .shadow(elevation = 3.dp, shape = RoundedCornerShape(14.dp))
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(actionBtnBg)
                                    .border(1.dp, actionBtnBorder, RoundedCornerShape(14.dp))
                                    .clickable { onEditPlaylist(customPlaylist) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = appString(R.string.edit),
                                    tint = actionBtnContent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
            item(key = "tracks_sheet_header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBgColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .background(bottomBgColor)
                            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = appString(R.string.tracks_header),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = meta.tracks.size.toString(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            if (meta.tracks.isEmpty()) {
                item(key = "empty_playlist_state") {
                    val emptyText = when (openedView) {
                        is OpenedPlaylistView.Favorites -> appString(R.string.empty_favorites_hint)
                        is OpenedPlaylistView.RecentlyAdded -> appString(R.string.empty_recent_hint)
                        is OpenedPlaylistView.MostPlayed -> appString(R.string.empty_most_played_hint)
                        is OpenedPlaylistView.Custom -> appString(R.string.empty_custom_playlist_hint)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bottomBgColor)
                            .padding(horizontal = 32.dp, vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = emptyText,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = meta.tracks,
                    key = { index, item -> "${item.id}_$index" }
                ) { index, track ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bottomBgColor)
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                    ) {
                        TrackListItem(
                            track = track,
                            isCurrent = activeTrack?.id == track.id,
                            showCover = showTrackCovers,
                            onClick = { onPlayTracksList(meta.tracks, index) }
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBgColor.copy(alpha = scrollProgress))
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = appString(R.string.back),
                    tint = headerContentColor
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = meta.title,
                color = headerContentColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { alpha = topBarTitleAlpha }
            )
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistEditorScreen(
    playlist: UserPlaylist,
    allTracks: List<AudioTrack>,
    showTrackCovers: Boolean,
    isRu: Boolean,
    onBack: () -> Unit
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    BackHandler(enabled = true) {
        onBack()
    }
    var name by remember(playlist.id) { mutableStateOf(playlist.name) }
    var description by remember(playlist.id) { mutableStateOf(playlist.description) }
    var selectedCoverUri by remember(playlist.id) { mutableStateOf<Uri?>(null) }
    val existingCoverUri = remember(playlist.customCoverPath) {
        playlist.customCoverPath?.let { File(it) }?.takeIf { it.exists() }?.let { Uri.fromFile(it) }
    }
    val previewCoverUri = selectedCoverUri ?: existingCoverUri
    val tracksById = remember(allTracks) { allTracks.associateBy { it.id } }
    var editableTracks by remember(playlist.id) {
        mutableStateOf(playlist.trackIds.mapNotNull { tracksById[it] })
    }
    var selectedForRemoval by remember { mutableStateOf<Set<Long>>(emptySet()) }

    var isAddSongsOpen by remember { mutableStateOf(false) }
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
            isRu = isRu,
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
                    IconButton(onClick = onBack) {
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
                    if (selectedForRemoval.isNotEmpty()) {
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
                    val savedMsg = appString(R.string.playlist_saved)
                    IconButton(
                        enabled = name.trim().isNotEmpty(),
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
                            tint = if (name.trim().isNotEmpty()) {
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
                .padding(paddingValues),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 140.dp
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
            ) { index, track ->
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
                        .clickable {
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
                                        val currentIdx = editableTracks.indexOfFirst { it.id == track.id }
                                        if (currentIdx == -1) return@detectDragGestures
                                        val visibleItems = listState.layoutInfo.visibleItemsInfo
                                        val currentItemInfo = visibleItems.find {
                                            it.index == headerItemsCount + currentIdx
                                        } ?: return@detectDragGestures
                                        val currentCenter =
                                            currentItemInfo.offset + dragOffsetY + currentItemInfo.size / 2f
                                        if (dragOffsetY > 0f && currentIdx < editableTracks.lastIndex) {
                                            val nextItemInfo = visibleItems.find {
                                                it.index == headerItemsCount + currentIdx + 1
                                            }
                                            if (nextItemInfo != null) {
                                                val nextCenter = nextItemInfo.offset + nextItemInfo.size / 2f
                                                if (currentCenter > nextCenter) {
                                                    val step = nextItemInfo.offset - currentItemInfo.offset
                                                    val mutable = editableTracks.toMutableList()
                                                    val moved = mutable.removeAt(currentIdx)
                                                    mutable.add(currentIdx + 1, moved)
                                                    editableTracks = mutable
                                                    dragOffsetY -= step
                                                }
                                            }
                                        } else if (dragOffsetY < 0f && currentIdx > 0) {
                                            val prevItemInfo = visibleItems.find {
                                                it.index == headerItemsCount + currentIdx - 1
                                            }
                                            if (prevItemInfo != null) {
                                                val prevCenter = prevItemInfo.offset + prevItemInfo.size / 2f
                                                if (currentCenter < prevCenter) {
                                                    val step = currentItemInfo.offset - prevItemInfo.offset
                                                    val mutable = editableTracks.toMutableList()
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
    isRu: Boolean,
    onConfirmAdd: (List<AudioTrack>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val availableTracks = remember(allTracks, alreadyAddedIds) {
        allTracks.filterNot { it.id in alreadyAddedIds }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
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
                        text = String.format(appString(R.string.add_count), selectedIds.size)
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
@Composable
private fun SmartPlaylistCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val containerModifier = if (highlighted) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f))
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                RoundedCornerShape(18.dp)
            )
    } else {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
    }
    Row(
        modifier = containerModifier
            .clickable(onClick = onClick)
            .padding(if (highlighted) 16.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (highlighted) 54.dp else 52.dp)
                .clip(RoundedCornerShape(if (highlighted) 14.dp else 12.dp))
                .background(
                    if (highlighted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.primaryContainer
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(if (highlighted) 26.dp else 24.dp)
            )
        }
        Spacer(modifier = Modifier.width(if (highlighted) 16.dp else 14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                fontSize = if (highlighted) 17.sp else 16.sp,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(if (highlighted) 3.dp else 2.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
@Composable
private fun formatTracksCount(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    val resId = when {
        mod100 in 11..14 -> R.string.tracks_count_many
        mod10 == 1 -> R.string.tracks_count_one
        mod10 in 2..4 -> R.string.tracks_count_few
        else -> R.string.tracks_count_many
    }
    val template = appString(resId)
    return runCatching { String.format(template, count) }.getOrDefault("$count")

}
package sound.gplayeraudio.ui.screens.playlist

import android.annotation.SuppressLint
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sound.gplayeraudio.R
import sound.gplayeraudio.data.PlaylistsRepository
import sound.gplayeraudio.data.UserPlaylist
import sound.gplayeraudio.model.AppLanguage
import sound.gplayeraudio.model.AudioTrack
import sound.gplayeraudio.ui.components.DrawerMenuIconButton
import sound.gplayeraudio.ui.components.TrackCoverImage
import sound.gplayeraudio.ui.screens.player.formatLocalizedTracksCount
import sound.gplayeraudio.ui.theme.appString
import java.io.File
import java.util.Locale
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.ui.platform.LocalLocale

private const val SMART_PLAYLIST_LIMIT = 25

@SuppressLint("NonObservableLocale")
@Composable
fun PlaylistsScreen(
    allTracks: List<AudioTrack>,
    activeTrack: AudioTrack?,
    showTrackCovers: Boolean,
    hasMiniPlayer: Boolean,
    @Suppress("UNUSED_PARAMETER") appLanguage: AppLanguage = AppLanguage.RUSSIAN,
    isGridView: Boolean,
    useShapedPlaceholders: Boolean = false,
    hideAutoPlaylists: Boolean = false,
    onViewTypeChanged: (Boolean) -> Unit,
    addPlaylistButtonInHeader: Boolean = false,
    onPlayTracksList: (List<AudioTrack>, Int) -> Unit,
    onScrollDirectionChanged: (Boolean) -> Unit = {},
    onOpenDrawer: (() -> Unit)? = null
) {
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
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (editingPlaylist == null) {
                    if (available.y < -10f) {
                        currentOnScrollDirectionChanged(true)
                    } else if (available.y > 10f) {
                        currentOnScrollDirectionChanged(false)
                    }
                }
                return Offset.Zero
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
                    enabled = newName.trim().isNotEmpty(),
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
                    text = String.format(
                        Locale.getDefault(),
                        appString(R.string.delete_playlist_message),
                        target.name
                    ),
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
                    navigationIcon = {
                        if (onOpenDrawer != null) {
                            DrawerMenuIconButton(onClick = onOpenDrawer)
                        }
                    },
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
                                imageVector = if (isGridView) Icons.AutoMirrored.Filled.List else Icons.Default.GridView,
                                contentDescription = appString(R.string.change_view),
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
            val bottomSystemInset = paddingValues.calculateBottomPadding()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = paddingValues.calculateTopPadding())
            ) {
                val bottomPadding = when {
                    addPlaylistButtonInHeader && hasMiniPlayer -> 170.dp
                    addPlaylistButtonInHeader -> 100.dp
                    hasMiniPlayer -> 230.dp
                    else -> 160.dp
                } + bottomSystemInset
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
                        if (!hideAutoPlaylists) {
                            item(key = "favorites_grid_card") {
                                SmartPlaylistGridCard(
                                    title = appString(R.string.favorites),
                                    subtitle = formatLocalizedTracksCount(favoriteTracks.size),
                                    icon = Icons.Default.Favorite,
                                    highlighted = true,
                                    onClick = { openedView = OpenedPlaylistView.Favorites }
                                )
                            }
                            item(key = "recently_added_grid_card") {
                                SmartPlaylistGridCard(
                                    title = appString(R.string.recently_added),
                                    subtitle = formatLocalizedTracksCount(recentlyAddedTracks.size),
                                    icon = Icons.Default.Schedule,
                                    highlighted = false,
                                    onClick = { openedView = OpenedPlaylistView.RecentlyAdded }
                                )
                            }
                            item(key = "most_played_grid_card") {
                                SmartPlaylistGridCard(
                                    title = appString(R.string.most_played),
                                    subtitle = formatLocalizedTracksCount(mostPlayedTracks.size),
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    highlighted = false,
                                    onClick = { openedView = OpenedPlaylistView.MostPlayed }
                                )
                            }
                        }
                        gridItems(playlistsState.playlists, key = { it.id }) { playlist ->
                            val existingTracks = playlist.trackIds.mapNotNull { tracksById[it] }
                            val firstTrack = existingTracks.firstOrNull()
                            val customCoverUri = remember(playlist.customCoverPath) {
                                playlist.customCoverPath
                                    ?.takeIf { it.isNotEmpty() }
                                    ?.let { Uri.fromFile(File(it)) }
                            }
                            UserPlaylistGridCard(
                                playlist = playlist,
                                tracksCountText = formatLocalizedTracksCount(existingTracks.size),
                                firstTrack = firstTrack,
                                customCoverUri = customCoverUri,
                                showTrackCovers = showTrackCovers,
                                useShapedPlaceholders = useShapedPlaceholders,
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
                                    subtitle = formatLocalizedTracksCount(favoriteTracks.size),
                                    icon = Icons.Default.Favorite,
                                    highlighted = true,
                                    onClick = { openedView = OpenedPlaylistView.Favorites }
                                )
                            }
                            item(key = "recently_added_card") {
                                SmartPlaylistCard(
                                    title = appString(R.string.recently_added),
                                    subtitle = formatLocalizedTracksCount(recentlyAddedTracks.size),
                                    icon = Icons.Default.Schedule,
                                    highlighted = false,
                                    onClick = { openedView = OpenedPlaylistView.RecentlyAdded }
                                )
                            }
                            item(key = "most_played_card") {
                                SmartPlaylistCard(
                                    title = appString(R.string.most_played),
                                    subtitle = formatLocalizedTracksCount(mostPlayedTracks.size),
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    highlighted = false,
                                    onClick = { openedView = OpenedPlaylistView.MostPlayed }
                                )
                            }
                        }
                        items(playlistsState.playlists, key = { it.id }) { playlist ->
                            val existingTracks = playlist.trackIds.mapNotNull { tracksById[it] }
                            val firstTrack = existingTracks.firstOrNull()
                            val customCoverUri = remember(playlist.customCoverPath) {
                                playlist.customCoverPath
                                    ?.takeIf { it.isNotEmpty() }
                                    ?.let { Uri.fromFile(File(it)) }
                            }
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
                                        useShapedPlaceholder = useShapedPlaceholders,
                                        shapeSeed = playlist.id,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        iconSize = 24.dp
                                    )
                                } else {
                                    TrackCoverImage(
                                        albumId = 0L,
                                        trackUri = null,
                                        customCoverUri = null,
                                        showCover = false,
                                        useShapedPlaceholder = useShapedPlaceholders,
                                        shapeSeed = playlist.id,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        iconSize = 24.dp
                                    )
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
                                        text = formatLocalizedTracksCount(existingTracks.size),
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
                            LocalLocale.current.platformLocale,
                            appString(R.string.auto_playlist_subtitle),
                            formatLocalizedTracksCount(favoriteTracks.size)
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
                            LocalLocale.current.platformLocale,
                            appString(R.string.auto_playlist_subtitle),
                            formatLocalizedTracksCount(recentlyAddedTracks.size)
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
                            LocalLocale.current.platformLocale,
                            appString(R.string.auto_playlist_subtitle),
                            formatLocalizedTracksCount(mostPlayedTracks.size)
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
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { Uri.fromFile(File(it)) }
                        OpenedPlaylistMeta(
                            title = pl?.name ?: "",
                            subtitle = String.format(
                                LocalLocale.current.platformLocale,
                                appString(R.string.my_playlist_subtitle),
                                formatLocalizedTracksCount(resolved.size)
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
                    useShapedPlaceholders = useShapedPlaceholders,
                    hasMiniPlayer = hasMiniPlayer,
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
    useShapedPlaceholders: Boolean = false,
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
                    useShapedPlaceholder = useShapedPlaceholders,
                    shapeSeed = playlist.id,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp)),
                    iconSize = 40.dp
                )
            } else {
                TrackCoverImage(
                    albumId = 0L,
                    trackUri = null,
                    customCoverUri = null,
                    showCover = false,
                    useShapedPlaceholder = useShapedPlaceholders,
                    shapeSeed = playlist.id,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp)),
                    iconSize = 40.dp
                )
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
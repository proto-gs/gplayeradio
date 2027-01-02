package sound.gplayeraudio.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sound.gplayeraudio.R
import sound.gplayeraudio.model.AudioTrack
import sound.gplayeraudio.model.TrackSortOrder
import sound.gplayeraudio.ui.components.DrawerMenuIconButton
import sound.gplayeraudio.ui.components.TrackCoverImage
import sound.gplayeraudio.ui.theme.appString
import sound.gplayeraudio.util.formatTime

@Composable
fun MediaLibraryScreen(
    tracks: List<AudioTrack>,
    activeTrack: AudioTrack? = null,
    hasPermission: Boolean,
    listState: LazyListState,
    gridState: LazyGridState,
    isGridView: Boolean,
    showTrackCovers: Boolean = true,
    showSearchButton: Boolean = true,
    isSearchActive: Boolean = false,
    onSearchActiveChanged: (Boolean) -> Unit = {},
    searchQuery: String = "",
    onSearchQueryChanged: (String) -> Unit = {},
    showRefreshButton: Boolean = true,
    isRefreshing: Boolean = false,
    onRefreshClick: () -> Unit = {},
    currentSortOrder: TrackSortOrder = TrackSortOrder.DATE_ADDED,
    onSortOrderChanged: (TrackSortOrder) -> Unit = {},
    onViewTypeChanged: (Boolean) -> Unit,
    onTrackSelected: (AudioTrack) -> Unit,
    onRequestPermissionAgain: () -> Unit,
    useShapedPlaceholders: Boolean = false,
    onOpenDrawer: (() -> Unit)? = null
) {
    var isSortMenuExpanded by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val activeTrackId = activeTrack?.id
    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    BackHandler(enabled = isSearchActive) {
        onSearchActiveChanged(false)
        onSearchQueryChanged("")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (isSearchActive) {
                        IconButton(
                            onClick = {
                                onSearchActiveChanged(false)
                                onSearchQueryChanged("")
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = appString(R.string.back),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    } else if (onOpenDrawer != null) {
                        DrawerMenuIconButton(onClick = onOpenDrawer)
                    }
                },
                title = {
                    if (isSearchActive) {
                        TextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChanged,
                            placeholder = {
                                Text(
                                    text = appString(R.string.search_hint),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 16.sp
                                )
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                cursorColor = MaterialTheme.colorScheme.primary,
                                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                                unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    } else {
                        Text(
                            text = appString(R.string.tab_library),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    if (isSearchActive) {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChanged("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = appString(R.string.clear_search),
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    } else {
                        if (showSearchButton) {
                            IconButton(onClick = { onSearchActiveChanged(true) }) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = appString(R.string.search_tracks),
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }

                        if (showRefreshButton) {
                            if (isRefreshing) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else {
                                IconButton(onClick = onRefreshClick) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = appString(R.string.refresh_library),
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }

                        Box {
                            IconButton(onClick = { isSortMenuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = appString(R.string.sort_tracks),
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            DropdownMenu(
                                expanded = isSortMenuExpanded,
                                onDismissRequest = { isSortMenuExpanded = false },
                                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                            ) {
                                TrackSortOrder.entries.forEach { order ->
                                    val isSelected = order == currentSortOrder
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = appString(order.titleRes),
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        trailingIcon = {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        },
                                        onClick = {
                                            onSortOrderChanged(order)
                                            isSortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { onViewTypeChanged(!isGridView) }) {
                            Icon(
                                imageVector = if (isGridView) Icons.AutoMirrored.Filled.List else Icons.Default.GridView,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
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
        if (!hasPermission) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = appString(R.string.permission_required),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onRequestPermissionAgain) {
                    Text(text = appString(R.string.grant_access))
                }
            }
        } else if (tracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                val emptyText = if (isSearchActive && searchQuery.isNotBlank()) {
                    appString(R.string.nothing_found)
                } else {
                    appString(R.string.no_music_found)
                }
                Text(
                    text = emptyText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {

            if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    state = gridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = paddingValues.calculateTopPadding()),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 175.dp + bottomSystemInset
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(tracks, key = { it.id }) { track ->
                        TrackGridItem(
                            track = track,
                            isCurrent = activeTrackId == track.id,
                            showCover = showTrackCovers,
                            useShapedPlaceholders = useShapedPlaceholders,
                            onClick = { onTrackSelected(track) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = paddingValues.calculateTopPadding()),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 175.dp + bottomSystemInset
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(tracks, key = { it.id }) { track ->
                        TrackListItem(
                            track = track,
                            isCurrent = activeTrackId == track.id,
                            showCover = showTrackCovers,
                            useShapedPlaceholders = useShapedPlaceholders,
                            onClick = { onTrackSelected(track) }
                        )
                    }
                }
            }
        }
    }
}
@Composable
fun TrackListItem(
    track: AudioTrack,
    isCurrent: Boolean,
    showCover: Boolean,
    useShapedPlaceholders: Boolean = false, // <--- добавить сюда
    onClick: () -> Unit
){
    val formattedDuration = remember(track.duration) { formatTime(track.duration) }

    val containerColor = if (isCurrent) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderModifier = if (isCurrent) {
        Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .then(borderModifier)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrackCoverImage(
            albumId = track.albumId,
            trackUri = track.uri,
            customCoverUri = track.customCoverUri,
            showCover = showCover,
            useShapedPlaceholder = useShapedPlaceholders,
            shapeSeed = track.id,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp)),
            iconSize = 24.dp
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(16.dp)
                            .padding(end = 4.dp)
                    )
                }
                Text(
                    text = track.title,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track.artist,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = formattedDuration,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}


@Composable
private fun TrackGridItem(
    track: AudioTrack,
    isCurrent: Boolean,
    showCover: Boolean,
    useShapedPlaceholders: Boolean = false, // <--- добавить сюда
    onClick: () -> Unit
){
    val formattedDuration = remember(track.duration) { formatTime(track.duration) }

    val containerColor = if (isCurrent) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderModifier = if (isCurrent) {
        Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
    } else {
        Modifier
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .then(borderModifier)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TrackCoverImage(
            albumId = track.albumId,
            trackUri = track.uri,
            customCoverUri = track.customCoverUri,
            showCover = showCover,
            useShapedPlaceholder = useShapedPlaceholders,
            shapeSeed = track.id,
            modifier = Modifier
                .aspectRatio(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp)),
            iconSize = 42.dp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (isCurrent) "▶ $formattedDuration" else track.artist,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
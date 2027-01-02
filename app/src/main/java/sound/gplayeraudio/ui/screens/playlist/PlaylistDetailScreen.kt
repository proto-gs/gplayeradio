package sound.gplayeraudio.ui.screens.playlist

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sound.gplayeraudio.R
import sound.gplayeraudio.data.UserPlaylist
import sound.gplayeraudio.model.AudioTrack
import sound.gplayeraudio.ui.components.TrackCoverImage
import sound.gplayeraudio.ui.screens.library.TrackListItem
import sound.gplayeraudio.ui.theme.appString

internal sealed interface OpenedPlaylistView {
    data object Favorites : OpenedPlaylistView
    data object RecentlyAdded : OpenedPlaylistView
    data object MostPlayed : OpenedPlaylistView
    data class Custom(val playlistId: Long) : OpenedPlaylistView
}

internal data class OpenedPlaylistMeta(
    val title: String,
    val subtitle: String,
    val description: String,
    val customCoverUri: Uri?,
    val fallbackIcon: ImageVector,
    val tracks: List<AudioTrack>,
    val customPlaylist: UserPlaylist?
)

@Composable
internal fun OpenedPlaylistDetailContent(
    openedView: OpenedPlaylistView,
    meta: OpenedPlaylistMeta,
    activeTrack: AudioTrack?,
    showTrackCovers: Boolean,
    hasMiniPlayer: Boolean,
    useShapedPlaceholders: Boolean = false,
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
    val activeTrackId = activeTrack?.id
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
                bottom = (if (hasMiniPlayer) 180.dp else 110.dp) +
                        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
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
                            isCurrent = activeTrackId == track.id,
                            showCover = showTrackCovers,
                            useShapedPlaceholders = useShapedPlaceholders,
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
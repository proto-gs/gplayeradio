package sound.gplayeraudio.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sound.gplayeraudio.R
import sound.gplayeraudio.model.CoverShape
import sound.gplayeraudio.model.PlayerSliderStyle
import sound.gplayeraudio.ui.components.MaterialCoverShape
import sound.gplayeraudio.ui.components.PlayerProgressSlider
import sound.gplayeraudio.ui.components.SideArchShape
import sound.gplayeraudio.ui.theme.appString
import sound.gplayeraudio.ui.theme.getLocalizedTitle

@ExperimentalMaterial3Api
@Composable
fun PlayerAppearanceScreen(
    currentStyle: PlayerSliderStyle,
    onStyleSelected: (PlayerSliderStyle) -> Unit,
    currentShape: CoverShape,
    onShapeSelected: (CoverShape) -> Unit,
    rotateCover: Boolean,
    onRotateCoverChanged: (Boolean) -> Unit,
    useMarquee: Boolean,
    onUseMarqueeChanged: (Boolean) -> Unit,
    showLyricsButton: Boolean,
    onShowLyricsButtonChanged: (Boolean) -> Unit,
    showQueueButton: Boolean,
    onShowQueueButtonChanged: (Boolean) -> Unit,
    framedControls: Boolean,
    onFramedControlsChanged: (Boolean) -> Unit,
    framedGrayFill: Boolean,
    onFramedGrayFillChanged: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(enabled = true) {
        onBack()
    }

    var previewProgress by remember { mutableFloatStateOf(0.45f) }
    var previewRotation by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(rotateCover) {
        if (rotateCover) {
            var lastTime = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dt = ((now - lastTime) / 1_000_000_000f).coerceAtMost(0.1f)
                lastTime = now
                previewRotation = (previewRotation + 24f * dt) % 360f
            }
        } else {
            previewRotation = 0f
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = appString(R.string.settings_player_appearance),
                        fontWeight = FontWeight.Normal,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = appString(R.string.back),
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(
                    top = 8.dp,
                    bottom = 32.dp + paddingValues.calculateBottomPadding()
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val resolvedCoverShape = remember(currentShape) { MaterialCoverShape(currentShape) }
                val basePreviewModifier = Modifier
                    .size(130.dp)
                    .graphicsLayer {
                        rotationZ = if (rotateCover) previewRotation else 0f
                    }

                val previewWrapperModifier = if (framedControls) {
                    if (framedGrayFill) {
                        basePreviewModifier
                            .clip(resolvedCoverShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(8.dp)
                    } else {
                        basePreviewModifier
                            .clip(resolvedCoverShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                shape = resolvedCoverShape
                            )
                            .padding(8.dp)
                    }
                } else {
                    basePreviewModifier
                }

                Box(
                    modifier = previewWrapperModifier,
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(resolvedCoverShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(50.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                PlayerProgressSlider(
                    value = previewProgress,
                    onValueChange = { previewProgress = it },
                    style = currentStyle,
                    isPlaying = true
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PreviewTimeBadge("01:24", framedControls, framedGrayFill)
                    PreviewTimeBadge("03:15", framedControls, framedGrayFill)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val fillColor = if (framedGrayFill) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }

                    val circleMod = if (framedControls) {
                        if (framedGrayFill) {
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(fillColor)
                        } else {
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(fillColor)
                                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        }
                    } else {
                        Modifier.size(34.dp)
                    }

                    val prevArch = SideArchShape(flatOnLeft = false)
                    val nextArch = SideArchShape(flatOnLeft = true)

                    val prevMod = if (framedControls) {
                        if (framedGrayFill) {
                            Modifier
                                .width(44.dp)
                                .height(52.dp)
                                .clip(prevArch)
                                .background(fillColor)
                        } else {
                            Modifier
                                .width(44.dp)
                                .height(52.dp)
                                .clip(prevArch)
                                .background(fillColor)
                                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, prevArch)
                        }
                    } else {
                        Modifier.size(38.dp)
                    }
                    val nextMod = if (framedControls) {
                        if (framedGrayFill) {
                            Modifier
                                .width(44.dp)
                                .height(52.dp)
                                .clip(nextArch)
                                .background(fillColor)
                        } else {
                            Modifier
                                .width(44.dp)
                                .height(52.dp)
                                .clip(nextArch)
                                .background(fillColor)
                                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, nextArch)
                        }
                    } else {
                        Modifier.size(38.dp)
                    }
                    Box(modifier = circleMod, contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(modifier = prevMod, contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.FastRewind,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    val previewPlayShape = RoundedCornerShape(18.dp)
                    val previewPlayMod = if (framedControls && !framedGrayFill) {
                        Modifier
                            .size(52.dp)
                            .clip(previewPlayShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, previewPlayShape)
                    } else {
                        Modifier
                            .size(52.dp)
                            .clip(previewPlayShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    }
                    val previewPlayTint = if (framedControls && !framedGrayFill) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    Box(
                        modifier = previewPlayMod,
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = previewPlayTint,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Box(modifier = nextMod, contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Box(modifier = circleMod, contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            PlayerSwitchRow(
                title = appString(R.string.rotate_cover),
                subtitle = appString(R.string.rotate_cover_subtitle),
                checked = rotateCover,
                onCheckedChange = onRotateCoverChanged
            )
            PlayerSwitchRow(
                title = appString(R.string.mini_marquee),
                subtitle = appString(R.string.mini_marquee_subtitle),
                checked = useMarquee,
                onCheckedChange = onUseMarqueeChanged
            )
            PlayerSwitchRow(
                title = appString(R.string.show_lyrics_button),
                subtitle = appString(R.string.show_lyrics_button_subtitle),
                checked = showLyricsButton,
                onCheckedChange = onShowLyricsButtonChanged
            )
            PlayerSwitchRow(
                title = appString(R.string.show_queue_button),
                subtitle = appString(R.string.show_queue_button_subtitle),
                checked = showQueueButton,
                onCheckedChange = onShowQueueButtonChanged
            )

            PlayerSwitchRow(
                title = appString(R.string.framed_player_controls),
                subtitle = appString(R.string.framed_player_controls_subtitle),
                checked = framedControls,
                onCheckedChange = onFramedControlsChanged
            )
            AnimatedVisibility(visible = framedControls) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
                ) {
                    Text(
                        text = appString(R.string.framed_fill_title),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val options = listOf(
                            false to appString(R.string.framed_fill_outlined),
                            true to appString(R.string.framed_fill_gray)
                        )

                        options.forEach { [isGray, label] ->
                            val selected = framedGrayFill == isGray
                            val bg = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                            val border = if (selected) {
                                Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                            } else {
                                Modifier.border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bg)
                                    .then(border)
                                    .clickable { onFramedGrayFillChanged(isGray) }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
            Text(
                text = appString(R.string.cover_shape_title),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 4.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(CoverShape.entries) { shape ->
                    val isSelected = shape == currentShape
                    val cardBg = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                    val borderMod = if (isSelected) {
                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                    } else {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                    }
                    Column(
                        modifier = Modifier
                            .width(96.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardBg)
                            .then(borderMod)
                            .clickable { onShapeSelected(shape) }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val itemCoverShape = remember(shape) { MaterialCoverShape(shape) }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(itemCoverShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = shape.getLocalizedTitle(),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Text(
                text = appString(R.string.player_slider_style_title),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp)
            )
            PlayerSliderStyle.entries.forEach { style ->
                val isSelected = style == currentStyle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStyleSelected(style) }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = MaterialTheme.colorScheme.primary,
                            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.width(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(style.titleRes),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = appString(style.subtitleRes),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun PlayerSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}
@Composable
private fun PreviewTimeBadge(
    timeText: String,
    framed: Boolean,
    grayFill: Boolean
) {
    if (framed) {
        val mod = if (grayFill) {
            Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        } else {
            Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        }
        Box(
            modifier = mod,
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = timeText,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    } else {
        Text(
            text = timeText,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
        )
    }
}
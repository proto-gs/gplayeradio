package sound.gplayeraudio.ui.screens.player

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import sound.gplayeraudio.R
import sound.gplayeraudio.data.getTrackLyrics
import sound.gplayeraudio.model.AudioTrack
import sound.gplayeraudio.ui.components.TrackCoverImage
import sound.gplayeraudio.ui.theme.appString
import kotlin.math.abs

@Composable
internal fun PlayerBottomTabsSheet(
    tracks: List<AudioTrack>,
    activeTrack: AudioTrack,
    showCover: Boolean,
    showQueueTab: Boolean,
    showLyricsTab: Boolean,
    onExpandedStateChanged: (Boolean) -> Unit = {},
    onTrackClick: (Int) -> Unit,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier
) {
    if (!showQueueTab && !showLyricsTab) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember(showQueueTab, showLyricsTab) {
        mutableIntStateOf(if (showQueueTab) 0 else 1)
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val collapsedHeight = 58.dp + navBarBottom
    val halfExpandedFraction = 0.52f

    val sheetFraction = remember { Animatable(0f) }

    val isExpandedNow = sheetFraction.value > 0.02f
    LaunchedEffect(isExpandedNow) {
        onExpandedStateChanged(isExpandedNow)
    }

    val smoothSpec = remember {
        tween<Float>(
            durationMillis = 340,
            easing = FastOutSlowInEasing
        )
    }

    fun animateTo(target: Float) {
        scope.launch {
            sheetFraction.animateTo(targetValue = target, animationSpec = smoothSpec)
        }
    }

    fun resolveTargetFraction(current: Float, start: Float, velocityY: Float): Float {
        val delta = current - start
        return when {
            velocityY < -750f -> 1f
            velocityY < -120f -> if (start < halfExpandedFraction - 0.05f) halfExpandedFraction else 1f
            velocityY > 750f -> 0f
            velocityY > 120f -> if (start > halfExpandedFraction + 0.05f) halfExpandedFraction else 0f
            delta > 0.025f -> {
                if (start < halfExpandedFraction - 0.05f && current < halfExpandedFraction + 0.14f) {
                    halfExpandedFraction
                } else {
                    1f
                }
            }
            delta < -0.025f -> {
                if (start > halfExpandedFraction + 0.05f && current > halfExpandedFraction - 0.14f) {
                    halfExpandedFraction
                } else {
                    0f
                }
            }
            else -> listOf(0f, halfExpandedFraction, 1f).minByOrNull { abs(it - current) } ?: 0f
        }
    }

    BackHandler(enabled = sheetFraction.value > 0.02f) {
        animateTo(0f)
    }

    val lyricsText by produceState<String?>(
        initialValue = null,
        key1 = activeTrack.id,
        key2 = activeTrack.uri
    ) {
        value = getTrackLyrics(context, activeTrack) ?: ""
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullHeight = maxHeight
        val currentFraction = sheetFraction.value
        val currentHeight = collapsedHeight + (fullHeight - collapsedHeight) * currentFraction
        val maxDragPx = remember(density, fullHeight, collapsedHeight) {
            with(density) { (fullHeight - collapsedHeight).toPx().coerceAtLeast(1f) }
        }

        val sheetNestedScroll = remember(maxDragPx) {
            var nestedStartFraction = 0f
            var isNestedDragging = false

            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val deltaY = available.y
                    if (source == NestedScrollSource.UserInput && !isNestedDragging) {
                        nestedStartFraction = sheetFraction.value
                        isNestedDragging = true
                    }
                    if (deltaY < 0f && sheetFraction.value < 1f) {
                        val next = (sheetFraction.value - deltaY / maxDragPx).coerceIn(0f, 1f)
                        scope.launch { sheetFraction.snapTo(next) }
                        return Offset(0f, deltaY)
                    }
                    if (sheetFraction.value > 0f && sheetFraction.value < 0.999f) {
                        val next = (sheetFraction.value - deltaY / maxDragPx).coerceIn(0f, 1f)
                        scope.launch { sheetFraction.snapTo(next) }
                        return Offset(0f, deltaY)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    val unconsumedY = available.y
                    if (unconsumedY > 0f && sheetFraction.value > 0f) {
                        if (source == NestedScrollSource.UserInput && !isNestedDragging) {
                            nestedStartFraction = sheetFraction.value
                            isNestedDragging = true
                        }
                        val next = (sheetFraction.value - unconsumedY / maxDragPx).coerceIn(0f, 1f)
                        scope.launch { sheetFraction.snapTo(next) }
                        return Offset(0f, unconsumedY)
                    }
                    return Offset.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    isNestedDragging = false
                    if (sheetFraction.value > 0f && sheetFraction.value < 1f) {
                        val target = resolveTargetFraction(
                            current = sheetFraction.value,
                            start = nestedStartFraction,
                            velocityY = available.y
                        )
                        animateTo(target)
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(currentHeight)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                )
                .nestedScroll(sheetNestedScroll)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .pointerInput(maxDragPx) {
                        val velocityTracker = VelocityTracker()
                        var startY: Float
                        var startFraction: Float
                        var isVerticalDrag: Boolean

                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                startY = down.position.y
                                startFraction = sheetFraction.value
                                isVerticalDrag = false
                                velocityTracker.resetTracking()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)

                                do {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (change.pressed) {
                                        val dy = change.position.y - startY
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        if (!isVerticalDrag && abs(dy) > 6.dp.toPx()) {
                                            isVerticalDrag = true
                                        }
                                        if (isVerticalDrag) {
                                            change.consume()
                                            val next = (startFraction - dy / maxDragPx).coerceIn(0f, 1f)
                                            scope.launch { sheetFraction.snapTo(next) }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                                if (isVerticalDrag) {
                                    val velocityY = velocityTracker.calculateVelocity().y
                                    val movedUp = sheetFraction.value > startFraction
                                    val shouldOpen = when {
                                        velocityY < -100f -> true
                                        velocityY > 100f -> false
                                        startFraction < 0.5f -> movedUp && (sheetFraction.value - startFraction) > 0.015f
                                        else -> sheetFraction.value > 0.85f
                                    }
                                    animateTo(if (shouldOpen) 1f else 0f)
                                }
                            }
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 4.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showQueueTab) {
                        val isQueueSelected = selectedTab == 0
                        val isHighlighted = isQueueSelected && currentFraction > 0.15f
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (isQueueSelected && sheetFraction.value > 0.2f) {
                                        animateTo(0f)
                                    } else {
                                        selectedTab = 0
                                        animateTo(1f)
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = appString(R.string.queue),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isHighlighted) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tracks.size.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (showLyricsTab) {
                        val isLyricsSelected = selectedTab == 1
                        val isHighlighted = isLyricsSelected && currentFraction > 0.15f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (isLyricsSelected && sheetFraction.value > 0.2f) {
                                        animateTo(0f)
                                    } else {
                                        selectedTab = 1
                                        animateTo(1f)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = appString(R.string.lyrics),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isHighlighted) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
            if (currentFraction > 0.01f) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
                when (selectedTab) {
                    0 -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .graphicsLayer { alpha = (currentFraction * 3f).coerceIn(0f, 1f) },
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = 24.dp + navBarBottom
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(tracks, key = { index, item -> "${item.id}_$index" }) { index, item ->
                                val isCurrent = item.id == activeTrack.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isCurrent) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            } else {
                                                MaterialTheme.colorScheme.background
                                            }
                                        )
                                        .then(
                                            if (isCurrent) {
                                                Modifier.border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                                    RoundedCornerShape(14.dp)
                                                )
                                            } else Modifier
                                        )
                                        .clickable {
                                            onTrackClick(index)
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TrackCoverImage(
                                        albumId = item.albumId,
                                        trackUri = item.uri,
                                        customCoverUri = item.customCoverUri,
                                        showCover = showCover,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                        iconSize = 20.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .graphicsLayer { alpha = (currentFraction * 3f).coerceIn(0f, 1f) }
                        ) {
                            when (val text = lyricsText) {
                                null -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                                "" -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = appString(R.string.lyrics_not_found),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                else -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(
                                                start = 24.dp,
                                                end = 24.dp,
                                                top = 16.dp,
                                                bottom = 28.dp + navBarBottom
                                            )
                                    ) {
                                        Text(
                                            text = text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            lineHeight = 26.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
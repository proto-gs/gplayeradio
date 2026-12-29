package sound.gplayeraudio.ui.components

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import sound.gplayeraudio.R
import sound.gplayeraudio.model.MainTab
import sound.gplayeraudio.ui.theme.appString
import sound.gplayeraudio.ui.theme.filledIcon
import sound.gplayeraudio.ui.theme.getLocalizedTitle
import sound.gplayeraudio.ui.theme.outlinedIcon
import kotlin.math.roundToInt

@Composable
fun FloatingBottomIsland(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    scale: Float = 1.0f,
    showLabels: Boolean = true,
    springBounce: Boolean = true,
    showSearchButton: Boolean = false,
    isSearchActive: Boolean = false,
    onSearchClick: () -> Unit = {},
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier
) {
    val tabs = MainTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var pillSize by remember { mutableStateOf(IntSize.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    val indicatorIndex = remember { Animatable(selectedIndex.toFloat()) }

    val currentOnTabSelected by rememberUpdatedState(onTabSelected)

    LaunchedEffect(selectedIndex, isDragging, springBounce) {
        if (!isDragging) {
            if (springBounce) {
                indicatorIndex.animateTo(
                    targetValue = selectedIndex.toFloat(),
                    animationSpec = spring(
                        dampingRatio = 0.65f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            } else {
                indicatorIndex.snapTo(selectedIndex.toFloat())
            }
        }
    }

    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "IndicatorDragScale"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy((8 * scale).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = ((if (showLabels) 280f else 220f) * scale).dp)
                .shadow(elevation = 12.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                .padding((6 * scale).dp)
                .onSizeChanged { pillSize = it }
                .pointerInput(tabs.size) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val slotWidth = (pillSize.width.toFloat() / tabs.size).coerceAtLeast(1f)
                            val targetPos = ((offset.x / slotWidth) - 0.5f)
                                .coerceIn(0f, (tabs.size - 1).toFloat())
                            scope.launch { indicatorIndex.snapTo(targetPos) }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val slotWidth = (pillSize.width.toFloat() / tabs.size).coerceAtLeast(1f)
                            val targetPos = ((change.position.x / slotWidth) - 0.5f)
                                .coerceIn(0f, (tabs.size - 1).toFloat())
                            scope.launch { indicatorIndex.snapTo(targetPos) }
                        },
                        onDragEnd = {
                            val finalIdx = indicatorIndex.value.roundToInt().coerceIn(0, tabs.size - 1)
                            isDragging = false
                            currentOnTabSelected(tabs[finalIdx])
                        },
                        onDragCancel = {
                            isDragging = false
                        }
                    )
                }
        ) {
            if (pillSize.width > 0 && pillSize.height > 0) {
                val gapPx = with(density) { (4 * scale).dp.toPx() }
                val totalGaps = gapPx * (tabs.size - 1)
                val tabWidthPx = (pillSize.width - totalGaps) / tabs.size
                val offsetXPx = indicatorIndex.value * (tabWidthPx + gapPx)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetXPx.roundToInt(), 0) }
                        .width(with(density) { tabWidthPx.toDp() })
                        .height(with(density) { pillSize.height.toDp() })
                        .graphicsLayer {
                            scaleX = dragScale
                            scaleY = dragScale
                        }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy((4 * scale).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = if (isDragging) {
                        indicatorIndex.value.roundToInt() == index
                    } else {
                        tab == selectedTab
                    }
                    val contentColor = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (springBounce && isPressed && !isDragging) 0.88f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "NavPressScale"
                    )

                    val tabLabel = tab.getLocalizedTitle()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { onTabSelected(tab) }
                            .padding(
                                horizontal = (6 * scale).dp,
                                vertical = ((if (showLabels) 10f else 12f) * scale).dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.filledIcon else tab.outlinedIcon,
                            contentDescription = tabLabel,
                            tint = contentColor,
                            modifier = Modifier.size((21 * scale).dp)
                        )
                        if (showLabels) {
                            Spacer(modifier = Modifier.height((4 * scale).dp))
                            Text(
                                text = tabLabel,
                                color = contentColor,
                                fontSize = (10.5f * scale).sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSearchButton,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f)
        ) {
            val searchInteraction = remember { MutableInteractionSource() }
            val isSearchPressed by searchInteraction.collectIsPressedAsState()
            val searchPressScale by animateFloatAsState(
                targetValue = if (springBounce && isSearchPressed) 0.85f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "SearchIslandPressScale"
            )
            val circleSize = ((if (showLabels) 66f else 57f) * scale).dp
            val circleBg = if (isSearchActive) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
            val iconTint = if (isSearchActive) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = searchPressScale
                        scaleY = searchPressScale
                    }
                    .size(circleSize)
                    .shadow(elevation = 12.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(circleBg)
                    .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                    .clickable(
                        interactionSource = searchInteraction,
                        indication = null,
                        onClick = onSearchClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = appString(R.string.search_tracks),
                    tint = iconTint,
                    modifier = Modifier.size((23 * scale).dp)
                )
            }
        }
    }
}

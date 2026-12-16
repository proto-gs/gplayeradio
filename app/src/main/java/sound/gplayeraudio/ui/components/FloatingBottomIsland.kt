package sound.gplayeraudio.ui.components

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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sound.gplayeraudio.R
import sound.gplayeraudio.model.AppLanguage
import sound.gplayeraudio.model.MainTab
import sound.gplayeraudio.ui.theme.appString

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
    appLanguage: AppLanguage = AppLanguage.RUSSIAN,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy((8 * scale).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .shadow(elevation = 12.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                .padding((6 * scale).dp),
            horizontalArrangement = Arrangement.spacedBy((4 * scale).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val backgroundColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val pressScale by animateFloatAsState(
                    targetValue = if (springBounce && isPressed) 0.85f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "NavPressScale"
                )

                val popScale = remember { Animatable(1f) }
                LaunchedEffect(isSelected, springBounce) {
                    if (isSelected && springBounce) {
                        popScale.snapTo(0.86f)
                        popScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = 0.45f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    } else {
                        popScale.snapTo(1f)
                    }
                }

                val totalScale = pressScale * popScale.value
                val tabLabel = tab.getLocalizedTitle()


                Column(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = totalScale
                            scaleY = totalScale
                        }
                        .clip(CircleShape)
                        .background(backgroundColor)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { onTabSelected(tab) }
                        .padding(
                            horizontal = (15 * scale).dp,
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
                            maxLines = 1
                        )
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

package sound.gplayeraudio.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sound.gplayeraudio.R
import sound.gplayeraudio.model.AppLanguage
import sound.gplayeraudio.model.MainTab
import sound.gplayeraudio.model.NavigationStyle
import sound.gplayeraudio.ui.components.ClassicBottomNavBar
import sound.gplayeraudio.ui.components.FloatingBottomIsland
import sound.gplayeraudio.ui.theme.appString
import sound.gplayeraudio.ui.theme.filledIcon
import sound.gplayeraudio.ui.theme.getLocalizedTitle
import sound.gplayeraudio.ui.theme.outlinedIcon

@ExperimentalMaterial3Api
@Composable
fun NavigationAppearanceScreen(
    navigationStyle: NavigationStyle,
    onNavigationStyleChanged: (NavigationStyle) -> Unit,
    hideNavOnScroll: Boolean,
    onHideNavOnScrollChanged: (Boolean) -> Unit,
    navScale: Float,
    onNavScaleChanged: (Float) -> Unit,
    showNavLabels: Boolean,
    onShowNavLabelsChanged: (Boolean) -> Unit,
    springBounce: Boolean,
    onSpringBounceChanged: (Boolean) -> Unit,
    showNavSearchButton: Boolean,
    onShowNavSearchButtonChanged: (Boolean) -> Unit,
    @Suppress("UNUSED_PARAMETER") appLanguage: AppLanguage = AppLanguage.RUSSIAN,
    onBack: () -> Unit
) {
    BackHandler(enabled = true) {
        onBack()
    }

    var previewSelectedTab by rememberSaveable { mutableStateOf(MainTab.LIBRARY) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = appString(R.string.settings_navigation_appearance),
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .height(145.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                when (navigationStyle) {
                    NavigationStyle.CAPSULE -> {
                        FloatingBottomIsland(
                            selectedTab = previewSelectedTab,
                            onTabSelected = { previewSelectedTab = it },
                            scale = navScale,
                            showLabels = showNavLabels,
                            springBounce = springBounce,
                            showSearchButton = showNavSearchButton
                        )
                    }

                    NavigationStyle.BOTTOM_BAR -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (showNavSearchButton) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 8.dp, end = 16.dp)
                                        .size(52.dp)
                                        .shadow(elevation = 6.dp, shape = RoundedCornerShape(14.dp))
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            RoundedCornerShape(14.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            }

                            ClassicBottomNavBar(
                                selectedTab = previewSelectedTab,
                                onTabSelected = { previewSelectedTab = it },
                                showLabels = showNavLabels,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }

                    NavigationStyle.DRAWER -> {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(155.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (showNavSearchButton) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CircleShape)
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = appString(R.string.search_tracks),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }

                                MainTab.entries.forEach { tab ->
                                    val isSelected = tab == previewSelectedTab
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surface
                                            )
                                            .clickable { previewSelectedTab = tab }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) tab.filledIcon else tab.outlinedIcon,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = tab.getLocalizedTitle(),
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = previewSelectedTab.getLocalizedTitle(),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Text(
                text = appString(R.string.nav_style_title),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 4.dp)
            )
            NavigationStyle.entries.forEach { style ->
                val isSelected = style == navigationStyle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigationStyleChanged(style) }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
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
                    Text(
                        text = appString(style.titleRes),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp
                    )
                }
            }
            AnimatedVisibility(visible = navigationStyle != NavigationStyle.DRAWER) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSwitchRow(
                        title = appString(R.string.hide_nav_on_scroll),
                        subtitle = appString(R.string.hide_nav_on_scroll_subtitle),
                        checked = hideNavOnScroll,
                        onCheckedChange = onHideNavOnScrollChanged
                    )
                    SettingsSwitchRow(
                        title = appString(R.string.show_nav_labels),
                        subtitle = appString(R.string.show_nav_labels_subtitle),
                        checked = showNavLabels,
                        onCheckedChange = onShowNavLabelsChanged
                    )
                }
            }
            AnimatedVisibility(visible = navigationStyle == NavigationStyle.CAPSULE) {
                SettingsSwitchRow(
                    title = appString(R.string.nav_spring_bounce),
                    subtitle = appString(R.string.nav_spring_bounce_subtitle),
                    checked = springBounce,
                    onCheckedChange = onSpringBounceChanged
                )
            }
            SettingsSwitchRow(
                title = appString(R.string.nav_search_button),
                subtitle = appString(R.string.nav_search_button_subtitle),
                checked = showNavSearchButton,
                onCheckedChange = onShowNavSearchButtonChanged
            )
            AnimatedVisibility(visible = navigationStyle == NavigationStyle.CAPSULE) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = appString(R.string.nav_size),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "${(navScale * 100).toInt()}%",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        state = rememberSliderState(
                            value = navScale,
                            trackRange = 0.75f..1.15f
                        ),
                        onValueChange = onNavScaleChanged,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }
            }
        }
    }
}
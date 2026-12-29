package sound.gplayeraudio.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import sound.gplayeraudio.model.ActiveTrackClickAction
import sound.gplayeraudio.model.CoverShape
import sound.gplayeraudio.model.FolderFilterMode
import sound.gplayeraudio.model.MainTab
import sound.gplayeraudio.model.MinTrackDurationFilter

@Composable
fun CoverShape.getLocalizedTitle(): String = appString(titleRes)

@Composable
fun MainTab.getLocalizedTitle(): String = appString(titleRes)

@Composable
fun ActiveTrackClickAction.getLocalizedTitle(): String = appString(titleRes)

@Composable
fun MinTrackDurationFilter.getLocalizedTitle(): String = appString(titleRes)

@Composable
fun FolderFilterMode.getLocalizedTitle(): String = appString(titleRes)

val MainTab.filledIcon: ImageVector
    get() = when (this) {
        MainTab.LIBRARY -> Icons.Filled.LibraryMusic
        MainTab.PLAYLISTS -> Icons.AutoMirrored.Filled.QueueMusic
        MainTab.SETTINGS -> Icons.Filled.Settings
    }

val MainTab.outlinedIcon: ImageVector
    get() = when (this) {
        MainTab.LIBRARY -> Icons.Outlined.LibraryMusic
        MainTab.PLAYLISTS -> Icons.AutoMirrored.Outlined.QueueMusic
        MainTab.SETTINGS -> Icons.Outlined.Settings
    }

package sound.gplayeraudio.model

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import sound.gplayeraudio.R
import sound.gplayeraudio.ui.theme.appString

enum class AppLanguage(val code: String, @StringRes val titleRes: Int) {
    RUSSIAN("ru", R.string.lang_russian),
    ENGLISH("en", R.string.lang_english)
}

enum class AppThemeMode(@StringRes val titleRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark)
}

enum class PlayerSliderStyle(@StringRes val titleRes: Int, @StringRes val subtitleRes: Int) {
    WAVY(R.string.slider_wavy_title, R.string.slider_wavy_subtitle),
    CLASSIC(R.string.slider_classic_title, R.string.slider_classic_subtitle),
    MINIMAL(R.string.slider_minimal_title, R.string.slider_minimal_subtitle)
}

enum class CoverShape(@StringRes val titleRes: Int) {
    ROUNDED(R.string.shape_rounded),
    CIRCLE(R.string.shape_circle),
    SQUIRCLE(R.string.shape_squircle),
    COOKIE(R.string.shape_cookie),
    CLOVER(R.string.shape_clover),
    FLOWER(R.string.shape_flower),
    BURST(R.string.shape_burst),
    WAVE(R.string.shape_wave),
    DROP(R.string.shape_drop),
    SQUARE(R.string.shape_square),
    DIAMOND(R.string.shape_diamond),
    HEXAGON(R.string.shape_hexagon),
    HEART(R.string.shape_heart),
    ARCH(R.string.shape_arch),
    PENTAGON(R.string.shape_pentagon);

    @Composable
    fun getLocalizedTitle(): String = appString(titleRes)
}

enum class MainTab(
    @StringRes val titleRes: Int,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector
) {
    LIBRARY(R.string.tab_library, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
    PLAYLISTS(R.string.tab_playlists, Icons.AutoMirrored.Filled.QueueMusic, Icons.AutoMirrored.Outlined.QueueMusic),
    SETTINGS(R.string.tab_settings, Icons.Filled.Settings, Icons.Outlined.Settings);

    @Composable
    fun getLocalizedTitle(): String = appString(titleRes)
}

enum class TrackSortOrder(@StringRes val titleRes: Int) {
    DATE_ADDED(R.string.sort_date_added),
    TITLE(R.string.sort_title),
    ARTIST(R.string.sort_artist),
    DURATION(R.string.sort_duration)
}

enum class ActiveTrackClickAction(@StringRes val titleRes: Int) {
    PAUSE_RESUME(R.string.action_pause_resume),
    OPEN_PLAYER(R.string.action_open_player),
    RESTART(R.string.action_restart),
    DO_NOTHING(R.string.action_do_nothing);

    @Composable
    fun getLocalizedTitle(): String = appString(titleRes)
}

package sound.gplayeraudio.model

import android.content.Context
import androidx.annotation.StringRes
import sound.gplayeraudio.MainActivity
import sound.gplayeraudio.R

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
    PENTAGON(R.string.shape_pentagon)
}

enum class MainTab(@StringRes val titleRes: Int) {
    LIBRARY(R.string.tab_library),
    PLAYLISTS(R.string.tab_playlists),
    SETTINGS(R.string.tab_settings)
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
    DO_NOTHING(R.string.action_do_nothing)
}

enum class AppIconType(
    @StringRes val titleRes: Int,
    private val aliasSuffix: String
) {
    DARK(R.string.app_icon_dark, ".MainActivityDark"),
    LIGHT(R.string.app_icon_light, ".MainActivityLight");

    fun resolveClassName(context: Context): String {
        val basePackage = MainActivity::class.java.`package`?.name ?: context.packageName
        return "$basePackage$aliasSuffix"
    }
}

enum class NavigationStyle(@StringRes val titleRes: Int) {
    CAPSULE(R.string.nav_style_capsule),
    BOTTOM_BAR(R.string.nav_style_bottom_bar),
    DRAWER(R.string.nav_style_drawer)
}

enum class AppAccentPalette(@StringRes val titleRes: Int) {
    MONOCHROME(R.string.accent_monochrome),
    SLATE(R.string.accent_slate),
    OCEAN(R.string.accent_ocean),
    INDIGO(R.string.accent_indigo),
    MINT(R.string.accent_mint),
    EMERALD(R.string.accent_emerald),
    OLIVE(R.string.accent_olive),
    VIOLET(R.string.accent_violet),
    SAKURA(R.string.accent_sakura),
    CORAL(R.string.accent_coral),
    TERRACOTTA(R.string.accent_terracotta),
    AMBER(R.string.accent_amber)
}

enum class MinTrackDurationFilter(val seconds: Int, @StringRes val titleRes: Int) {
    OFF(0, R.string.duration_filter_off),
    SEC_15(15, R.string.duration_filter_15s),
    SEC_30(30, R.string.duration_filter_30s),
    SEC_60(60, R.string.duration_filter_60s)
}

enum class FolderFilterMode(@StringRes val titleRes: Int) {
    ALL(R.string.folder_mode_all),
    WHITELIST(R.string.folder_mode_whitelist),
    BLACKLIST(R.string.folder_mode_blacklist)
}

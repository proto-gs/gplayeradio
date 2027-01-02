package sound.gplayeraudio.ui.theme

import android.os.Build
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import sound.gplayeraudio.model.AppAccentPalette
import sound.gplayeraudio.model.AppThemeMode

fun getPalettePreviewColor(palette: AppAccentPalette): Color = when (palette) {
    AppAccentPalette.MONOCHROME -> Color(0xFF9E9E9E)
    AppAccentPalette.SLATE -> Color(0xFF78909C)
    AppAccentPalette.OCEAN -> Color(0xFF4C9AFF)
    AppAccentPalette.INDIGO -> Color(0xFF5C6BC0)
    AppAccentPalette.MINT -> Color(0xFF26A69A)
    AppAccentPalette.EMERALD -> Color(0xFF34C77B)
    AppAccentPalette.OLIVE -> Color(0xFF9CCC65)
    AppAccentPalette.VIOLET -> Color(0xFFA77BFF)
    AppAccentPalette.SAKURA -> Color(0xFFF48FB1)
    AppAccentPalette.CORAL -> Color(0xFFFF6B6B)
    AppAccentPalette.TERRACOTTA -> Color(0xFFD87A56)
    AppAccentPalette.AMBER -> Color(0xFFFFB74D)
}

private fun buildDarkPaletteScheme(palette: AppAccentPalette): ColorScheme = when (palette) {
    AppAccentPalette.MONOCHROME -> darkColorScheme(
        primary = Color(0xFFFFFFFF),
        onPrimary = Color(0xFF000000),
        primaryContainer = Color(0xFF282828),
        onPrimaryContainer = Color(0xFFFFFFFF),
        secondary = Color(0xFFB0B0B0),
        onSecondary = Color(0xFF000000),
        background = Color(0xFF0A0A0A),
        onBackground = Color(0xFFF5F5F5),
        surface = Color(0xFF141414),
        onSurface = Color(0xFFF5F5F5),
        surfaceVariant = Color(0xFF242424),
        onSurfaceVariant = Color(0xFF8E8E8E)
    )
    AppAccentPalette.SLATE -> darkColorScheme(
        primary = Color(0xFFB0BEC5),
        onPrimary = Color(0xFF1C272C),
        primaryContainer = Color(0xFF263238),
        onPrimaryContainer = Color(0xFFECEFF1),
        secondary = Color(0xFF90A4AE),
        onSecondary = Color(0xFF1C272C),
        background = Color(0xFF0B0E10),
        onBackground = Color(0xFFE6EBEE),
        surface = Color(0xFF13181B),
        onSurface = Color(0xFFE6EBEE),
        surfaceVariant = Color(0xFF21292E),
        onSurfaceVariant = Color(0xFF8E9CA3)
    )
    AppAccentPalette.OCEAN -> darkColorScheme(
        primary = Color(0xFF82B1FF),
        onPrimary = Color(0xFF002E69),
        primaryContainer = Color(0xFF163560),
        onPrimaryContainer = Color(0xFFD6E3FF),
        secondary = Color(0xFFAAC7FF),
        onSecondary = Color(0xFF0E2F5A),
        background = Color(0xFF0B0E14),
        onBackground = Color(0xFFE3E8F2),
        surface = Color(0xFF131822),
        onSurface = Color(0xFFE3E8F2),
        surfaceVariant = Color(0xFF212938),
        onSurfaceVariant = Color(0xFF8D99AE)
    )
    AppAccentPalette.INDIGO -> darkColorScheme(
        primary = Color(0xFF9FA8DA),
        onPrimary = Color(0xFF1A237E),
        primaryContainer = Color(0xFF252E66),
        onPrimaryContainer = Color(0xFFE0E5FF),
        secondary = Color(0xFFB3BCE6),
        onSecondary = Color(0xFF21295C),
        background = Color(0xFF0B0C14),
        onBackground = Color(0xFFE4E6F3),
        surface = Color(0xFF131522),
        onSurface = Color(0xFFE4E6F3),
        surfaceVariant = Color(0xFF212438),
        onSurfaceVariant = Color(0xFF8F94B2)
    )
    AppAccentPalette.MINT -> darkColorScheme(
        primary = Color(0xFF80CBC4),
        onPrimary = Color(0xFF003733),
        primaryContainer = Color(0xFF134843),
        onPrimaryContainer = Color(0xFFCCF5F0),
        secondary = Color(0xFFA0DAD4),
        onSecondary = Color(0xFF0A3834),
        background = Color(0xFF091110),
        onBackground = Color(0xFFE0F0EE),
        surface = Color(0xFF111C1B),
        onSurface = Color(0xFFE0F0EE),
        surfaceVariant = Color(0xFF1E2F2D),
        onSurfaceVariant = Color(0xFF86A19E)
    )
    AppAccentPalette.EMERALD -> darkColorScheme(
        primary = Color(0xFF6EE7A8),
        onPrimary = Color(0xFF00391F),
        primaryContainer = Color(0xFF12472E),
        onPrimaryContainer = Color(0xFFC4F9DA),
        secondary = Color(0xFF9CD6B5),
        onSecondary = Color(0xFF0D3823),
        background = Color(0xFF0A110E),
        onBackground = Color(0xFFE2EFE8),
        surface = Color(0xFF121C17),
        onSurface = Color(0xFFE2EFE8),
        surfaceVariant = Color(0xFF1F2E27),
        onSurfaceVariant = Color(0xFF88A094)
    )
    AppAccentPalette.OLIVE -> darkColorScheme(
        primary = Color(0xFFC5E1A5),
        onPrimary = Color(0xFF253612),
        primaryContainer = Color(0xFF33471D),
        onPrimaryContainer = Color(0xFFE4F4D1),
        secondary = Color(0xFFD2E5BC),
        onSecondary = Color(0xFF2A3B17),
        background = Color(0xFF0E110A),
        onBackground = Color(0xFFE9EFE2),
        surface = Color(0xFF171C12),
        onSurface = Color(0xFFE9EFE2),
        surfaceVariant = Color(0xFF262E1F),
        onSurfaceVariant = Color(0xFF96A18B)
    )
    AppAccentPalette.VIOLET -> darkColorScheme(
        primary = Color(0xFFCBB2FF),
        onPrimary = Color(0xFF34146B),
        primaryContainer = Color(0xFF3E2273),
        onPrimaryContainer = Color(0xFFEBDDFF),
        secondary = Color(0xFFD0BCFF),
        onSecondary = Color(0xFF381E72),
        background = Color(0xFF0E0B14),
        onBackground = Color(0xFFEBE4F5),
        surface = Color(0xFF171321),
        onSurface = Color(0xFFEBE4F5),
        surfaceVariant = Color(0xFF272036),
        onSurfaceVariant = Color(0xFF9B90B0)
    )
    AppAccentPalette.SAKURA -> darkColorScheme(
        primary = Color(0xFFF8BBD0),
        onPrimary = Color(0xFF56122D),
        primaryContainer = Color(0xFF591F37),
        onPrimaryContainer = Color(0xFFFFD9E4),
        secondary = Color(0xFFF4C7D6),
        onSecondary = Color(0xFF4F182F),
        background = Color(0xFF130B0F),
        onBackground = Color(0xFFF4E4EB),
        surface = Color(0xFF1E1318),
        onSurface = Color(0xFFF4E4EB),
        surfaceVariant = Color(0xFF322129),
        onSurfaceVariant = Color(0xFFAB8F9B)
    )
    AppAccentPalette.CORAL -> darkColorScheme(
        primary = Color(0xFFFF9E9E),
        onPrimary = Color(0xFF5F0A14),
        primaryContainer = Color(0xFF5C1D24),
        onPrimaryContainer = Color(0xFFFFDAD9),
        secondary = Color(0xFFFFB3B4),
        onSecondary = Color(0xFF561D22),
        background = Color(0xFF130B0C),
        onBackground = Color(0xFFF5E4E5),
        surface = Color(0xFF1E1314),
        onSurface = Color(0xFFF5E4E5),
        surfaceVariant = Color(0xFF332123),
        onSurfaceVariant = Color(0xFFAC8F91)
    )
    AppAccentPalette.TERRACOTTA -> darkColorScheme(
        primary = Color(0xFFFFB59D),
        onPrimary = Color(0xFF571E0B),
        primaryContainer = Color(0xFF5A2A1A),
        onPrimaryContainer = Color(0xFFFFDBD0),
        secondary = Color(0xFFE7BDB0),
        onSecondary = Color(0xFF442A21),
        background = Color(0xFF130D0B),
        onBackground = Color(0xFFF4E6E2),
        surface = Color(0xFF1E1613),
        onSurface = Color(0xFFF4E6E2),
        surfaceVariant = Color(0xFF322520),
        onSurfaceVariant = Color(0xFFAA938C)
    )
    AppAccentPalette.AMBER -> darkColorScheme(
        primary = Color(0xFFFFCC80),
        onPrimary = Color(0xFF4A2800),
        primaryContainer = Color(0xFF54350C),
        onPrimaryContainer = Color(0xFFFFE0B2),
        secondary = Color(0xFFE6C18D),
        onSecondary = Color(0xFF422C06),
        background = Color(0xFF120F0A),
        onBackground = Color(0xFFF3ECE1),
        surface = Color(0xFF1C1811),
        onSurface = Color(0xFFF3ECE1),
        surfaceVariant = Color(0xFF2E271C),
        onSurfaceVariant = Color(0xFFA69986)
    )
}

private fun buildLightPaletteScheme(palette: AppAccentPalette): ColorScheme = when (palette) {
    AppAccentPalette.MONOCHROME -> lightColorScheme(
        primary = Color(0xFF121212),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE5E5E5),
        onPrimaryContainer = Color(0xFF000000),
        secondary = Color(0xFF555555),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFF7F7F7),
        onBackground = Color(0xFF121212),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF121212),
        surfaceVariant = Color(0xFFE8E8E8),
        onSurfaceVariant = Color(0xFF666666)
    )
    AppAccentPalette.SLATE -> lightColorScheme(
        primary = Color(0xFF37474F),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCFD8DC),
        onPrimaryContainer = Color(0xFF102027),
        secondary = Color(0xFF546E7A),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFF5F7F8),
        onBackground = Color(0xFF141B1F),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF141B1F),
        surfaceVariant = Color(0xFFE1E7EA),
        onSurfaceVariant = Color(0xFF5A6870)
    )
    AppAccentPalette.OCEAN -> lightColorScheme(
        primary = Color(0xFF1A5FB4),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD6E4FF),
        onPrimaryContainer = Color(0xFF001B3E),
        secondary = Color(0xFF4A607A),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFF5F8FD),
        onBackground = Color(0xFF121822),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF121822),
        surfaceVariant = Color(0xFFE1E8F5),
        onSurfaceVariant = Color(0xFF58657A)
    )
    AppAccentPalette.INDIGO -> lightColorScheme(
        primary = Color(0xFF3949AB),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDCE1FF),
        onPrimaryContainer = Color(0xFF0A165E),
        secondary = Color(0xFF535B7A),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFF6F7FD),
        onBackground = Color(0xFF131522),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF131522),
        surfaceVariant = Color(0xFFE2E5F5),
        onSurfaceVariant = Color(0xFF5A5F78)
    )
    AppAccentPalette.MINT -> lightColorScheme(
        primary = Color(0xFF006A62),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC2F2EC),
        onPrimaryContainer = Color(0xFF00201D),
        secondary = Color(0xFF4A6360),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFF4FAF9),
        onBackground = Color(0xFF101D1C),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF101D1C),
        surfaceVariant = Color(0xFFDEECEA),
        onSurfaceVariant = Color(0xFF536B68)
    )
    AppAccentPalette.EMERALD -> lightColorScheme(
        primary = Color(0xFF157A4B),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC4F5DA),
        onPrimaryContainer = Color(0xFF002111),
        secondary = Color(0xFF476655),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFF4FAF7),
        onBackground = Color(0xFF111D17),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF111D17),
        surfaceVariant = Color(0xFFDFEDE5),
        onSurfaceVariant = Color(0xFF556B5F)
    )
    AppAccentPalette.OLIVE -> lightColorScheme(
        primary = Color(0xFF4C662B),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCDEDA3),
        onPrimaryContainer = Color(0xFF102000),
        secondary = Color(0xFF586249),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFF7FAF3),
        onBackground = Color(0xFF171D11),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF171D11),
        surfaceVariant = Color(0xFFE4ECE0),
        onSurfaceVariant = Color(0xFF5E6952)
    )
    AppAccentPalette.VIOLET -> lightColorScheme(
        primary = Color(0xFF6339B5),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE9DDFF),
        onPrimaryContainer = Color(0xFF21005D),
        secondary = Color(0xFF625B71),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFF8F5FC),
        onBackground = Color(0xFF191422),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF191422),
        surfaceVariant = Color(0xFFE8E0F5),
        onSurfaceVariant = Color(0xFF645B75)
    )
    AppAccentPalette.SAKURA -> lightColorScheme(
        primary = Color(0xFFAD2E62),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFD9E4),
        onPrimaryContainer = Color(0xFF3E001D),
        secondary = Color(0xFF745661),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFFCF6F8),
        onBackground = Color(0xFF22141A),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF22141A),
        surfaceVariant = Color(0xFFF3E1E7),
        onSurfaceVariant = Color(0xFF745A63)
    )
    AppAccentPalette.CORAL -> lightColorScheme(
        primary = Color(0xFFB82937),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDAD9),
        onPrimaryContainer = Color(0xFF410008),
        secondary = Color(0xFF775658),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFFCF6F6),
        onBackground = Color(0xFF221415),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF221415),
        surfaceVariant = Color(0xFFF4E1E2),
        onSurfaceVariant = Color(0xFF755A5C)
    )
    AppAccentPalette.TERRACOTTA -> lightColorScheme(
        primary = Color(0xFF9C4226),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDBD0),
        onPrimaryContainer = Color(0xFF3A0B00),
        secondary = Color(0xFF77574D),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFFCF7F5),
        onBackground = Color(0xFF221613),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF221613),
        surfaceVariant = Color(0xFFF3E2DC),
        onSurfaceVariant = Color(0xFF745C55)
    )
    AppAccentPalette.AMBER -> lightColorScheme(
        primary = Color(0xFF8C5000),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDDB5),
        onPrimaryContainer = Color(0xFF2D1600),
        secondary = Color(0xFF725A41),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFFCF8F3),
        onBackground = Color(0xFF211A11),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF211A11),
        surfaceVariant = Color(0xFFF2E6D8),
        onSurfaceVariant = Color(0xFF706150)
    )
}
@Composable
fun MonochromePlayerTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    useDynamicColors: Boolean = false,
    accentPalette: AppAccentPalette = AppAccentPalette.MONOCHROME,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val targetScheme = if (useDynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (isDark) buildDarkPaletteScheme(accentPalette) else buildLightPaletteScheme(accentPalette)
    }

    val animSpec = androidx.compose.animation.core.tween<Color>(durationMillis = 350)

    val animatedColorScheme = targetScheme.copy(
        primary = androidx.compose.animation.animateColorAsState(targetScheme.primary, animSpec, label = "primary").value,
        onPrimary = androidx.compose.animation.animateColorAsState(targetScheme.onPrimary, animSpec, label = "onPrimary").value,
        primaryContainer = androidx.compose.animation.animateColorAsState(targetScheme.primaryContainer, animSpec, label = "primaryContainer").value,
        onPrimaryContainer = androidx.compose.animation.animateColorAsState(targetScheme.onPrimaryContainer, animSpec, label = "onPrimaryContainer").value,
        secondary = androidx.compose.animation.animateColorAsState(targetScheme.secondary, animSpec, label = "secondary").value,
        onSecondary = androidx.compose.animation.animateColorAsState(targetScheme.onSecondary, animSpec, label = "onSecondary").value,
        background = androidx.compose.animation.animateColorAsState(targetScheme.background, animSpec, label = "background").value,
        onBackground = androidx.compose.animation.animateColorAsState(targetScheme.onBackground, animSpec, label = "onBackground").value,
        surface = androidx.compose.animation.animateColorAsState(targetScheme.surface, animSpec, label = "surface").value,
        onSurface = androidx.compose.animation.animateColorAsState(targetScheme.onSurface, animSpec, label = "onSurface").value,
        surfaceVariant = androidx.compose.animation.animateColorAsState(targetScheme.surfaceVariant, animSpec, label = "surfaceVariant").value,
        onSurfaceVariant = androidx.compose.animation.animateColorAsState(targetScheme.onSurfaceVariant, animSpec, label = "onSurfaceVariant").value,
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? androidx.activity.ComponentActivity
            if (activity != null) {
                val style = if (isDark) {
                    androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    androidx.activity.SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                activity.enableEdgeToEdge(
                    statusBarStyle = style,
                    navigationBarStyle = style
                )
            }
        }
    }

    MaterialTheme(
        colorScheme = animatedColorScheme,
        content = content
    )
}

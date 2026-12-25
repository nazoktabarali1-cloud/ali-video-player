package com.videoplayer.pro.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.videoplayer.pro.model.AppAccentTheme
import com.videoplayer.pro.model.AppLanguage

private val PureBlack = Color(0xFF000000)
private val GlassSurface = Color(0xFF0D0D10)
private val GlassSurfaceVariant = Color(0xFF16161C)

private fun accentColor(accent: AppAccentTheme): Color = when (accent) {
    AppAccentTheme.BLUE -> Color(0xFF3B82F6)
    AppAccentTheme.EMERALD -> Color(0xFF10B981)
    AppAccentTheme.VIOLET -> Color(0xFF8B5CF6)
    AppAccentTheme.AMBER -> Color(0xFFF59E0B)
    AppAccentTheme.ROSE -> Color(0xFFF43F5E)
}

@Composable
fun VideoPlayerTheme(
    darkTheme: Boolean = true,
    language: AppLanguage = AppLanguage.FA,
    accentTheme: AppAccentTheme = AppAccentTheme.BLUE,
    content: @Composable () -> Unit
) {
    val primary = accentColor(accentTheme)

    // Always favor pure AMOLED black in dark mode
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color.White,
            secondary = primary.copy(alpha = 0.85f),
            background = PureBlack,
            onBackground = Color.White,
            surface = GlassSurface,
            onSurface = Color.White,
            surfaceVariant = GlassSurfaceVariant,
            onSurfaceVariant = Color(0xFFD0D4DC),
            outline = Color.White.copy(alpha = 0.14f)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            background = Color(0xFFF6F7FB),
            onBackground = Color(0xFF111318),
            surface = Color.White,
            onSurface = Color(0xFF111318)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = if (darkTheme) PureBlack.toArgb() else Color.Transparent.toArgb()
            window.navigationBarColor = if (darkTheme) PureBlack.toArgb() else Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val layoutDirection = if (language == AppLanguage.FA) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

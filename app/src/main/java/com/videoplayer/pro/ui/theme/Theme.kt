package com.videoplayer.pro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.videoplayer.pro.model.AppAccentTheme
import com.videoplayer.pro.model.AppLanguage

private fun accentColorFor(accent: AppAccentTheme, darkTheme: Boolean): Color {
    return when (accent) {
        AppAccentTheme.BLUE -> if (darkTheme) Color(0xFF7C9CFF) else Color(0xFF2D5BFF)
        AppAccentTheme.EMERALD -> if (darkTheme) Color(0xFF4ADE80) else Color(0xFF059669)
        AppAccentTheme.VIOLET -> if (darkTheme) Color(0xFFA78BFA) else Color(0xFF7C3AED)
        AppAccentTheme.AMBER -> if (darkTheme) Color(0xFFFBBF24) else Color(0xFFD97706)
        AppAccentTheme.ROSE -> if (darkTheme) Color(0xFFFB7185) else Color(0xFFE11D48)
    }
}

@Composable
fun VideoPlayerTheme(
    darkTheme: Boolean,
    language: AppLanguage,
    accentTheme: AppAccentTheme = AppAccentTheme.BLUE,
    content: @Composable () -> Unit
) {
    val primary = accentColorFor(accentTheme, darkTheme)
    val colors = if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF0A1226),
            secondary = Color(0xFF5CE1E6),
            background = Color(0xFF0F1117),
            surface = Color(0xFF171A23),
            surfaceVariant = Color(0xFF222634),
            onBackground = Color(0xFFECEEF4),
            onSurface = Color(0xFFECEEF4)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            secondary = Color(0xFF008C9E),
            background = Color(0xFFF6F7FB),
            surface = Color.White,
            surfaceVariant = Color(0xFFE9ECF5),
            onBackground = Color(0xFF12151C),
            onSurface = Color(0xFF12151C)
        )
    }

    val direction = if (language == AppLanguage.FA) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = colors,
            content = content
        )
    }
}

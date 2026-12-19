package com.videoplayer.pro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.videoplayer.pro.model.AppLanguage

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7C9CFF),
    onPrimary = Color(0xFF0A1B4D),
    secondary = Color(0xFF5CE1E6),
    background = Color(0xFF0F1117),
    surface = Color(0xFF171A23),
    surfaceVariant = Color(0xFF222634),
    onBackground = Color(0xFFECEEF4),
    onSurface = Color(0xFFECEEF4)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2D5BFF),
    onPrimary = Color.White,
    secondary = Color(0xFF008C9E),
    background = Color(0xFFF6F7FB),
    surface = Color.White,
    surfaceVariant = Color(0xFFE9ECF5),
    onBackground = Color(0xFF12151C),
    onSurface = Color(0xFF12151C)
)

@Composable
fun VideoPlayerTheme(
    darkTheme: Boolean,
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val direction = if (language == AppLanguage.FA) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content
        )
    }
}

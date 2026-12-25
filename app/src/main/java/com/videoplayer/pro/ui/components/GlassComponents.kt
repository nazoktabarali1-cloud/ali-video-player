package com.videoplayer.pro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object GlassDefaults {
    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.05f)
        )
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.28f),
            Color.White.copy(alpha = 0.06f)
        )
    )
    val subtleBorderColor = Color.White.copy(alpha = 0.15f)
    val darkTint = Color(0xCC0A0A0D)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Box(
        modifier = modifier
            .clip(shape)
            .background(GlassDefaults.fillBrush, shape)
            .border(BorderStroke(1.dp, GlassDefaults.borderBrush), shape)
            .then(clickModifier)
    ) {
        Column(content = content)
    }
}

@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    accentGlow: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = if (accentGlow) {
        val accent = MaterialTheme.colorScheme.primary
        Brush.verticalGradient(
            listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.20f))
        )
    } else {
        GlassDefaults.fillBrush
    }
    val borderColor = if (accentGlow) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    } else {
        GlassDefaults.subtleBorderColor
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(bgBrush, shape)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            content()
        }
    }
}

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    active: Boolean = false,
    content: @Composable () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val bgColor = if (active) accent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.10f)
    val borderColor = if (active) accent.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.20f)

    Surface(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides if (active) accent else Color.White) {
                content()
            }
        }
    }
}

@Composable
fun GlassPillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    val accent = MaterialTheme.colorScheme.primary
    val bgColor = if (selected) accent.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.08f)
    val borderColor = if (selected) accent.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.16f)

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor, shape)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.82f),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

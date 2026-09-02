package com.example.topografia.ui.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TopoFieldDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF4DA8FF),
    onPrimary = Color(0xFF06101B),
    primaryContainer = Color(0xFF12395C),
    onPrimaryContainer = Color(0xFFD9ECFF),
    secondary = Color(0xFF3DD6A1),
    onSecondary = Color(0xFF031A12),
    secondaryContainer = Color(0xFF0C4131),
    onSecondaryContainer = Color(0xFFC9FFE7),
    tertiary = Color(0xFF6D65FF),
    onTertiary = Color(0xFFF7F5FF),
    error = Color(0xFFFF667A),
    onError = Color(0xFF2C0610),
    background = Color(0xFF08111C),
    onBackground = Color(0xFFEAF2FF),
    surface = Color(0xFF101C29),
    onSurface = Color(0xFFEAF2FF),
    surfaceVariant = Color(0xFF17283A),
    onSurfaceVariant = Color(0xFFAABCD0),
    outline = Color(0xFF2B4258)
)

@Composable
fun TopoFieldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TopoFieldDarkColors,
        typography = MaterialTheme.typography,
        content = content
    )
}

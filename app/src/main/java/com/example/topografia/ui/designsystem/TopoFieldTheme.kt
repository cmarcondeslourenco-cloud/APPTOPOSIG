package com.example.topografia.ui.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val TopoFieldDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF20D3EE),
    onPrimary = Color(0xFF041115),
    primaryContainer = Color(0xFF083B45),
    onPrimaryContainer = Color(0xFFC9F8FF),
    secondary = Color(0xFFFFC400),
    onSecondary = Color(0xFF151000),
    secondaryContainer = Color(0xFF4B3B00),
    onSecondaryContainer = Color(0xFFFFE991),
    tertiary = Color(0xFFA78BFA),
    onTertiary = Color(0xFF160A2B),
    error = Color(0xFFFF5A67),
    onError = Color(0xFF2A050A),
    background = Color(0xFF0B1117),
    onBackground = Color(0xFFF5F8FB),
    surface = Color(0xFF121B24),
    onSurface = Color(0xFFF5F8FB),
    surfaceVariant = Color(0xFF17232E),
    onSurfaceVariant = Color(0xFFB8C7D6),
    outline = Color(0xFF4B6983)
)

private val TopoTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
)

@Composable
fun TopoFieldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TopoFieldDarkColors,
        typography = TopoTypography,
        content = content
    )
}

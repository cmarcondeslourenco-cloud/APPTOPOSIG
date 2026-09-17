package com.example.topografia.ui.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Tokens visuais do TopSIG para operação em campo.
 *
 * A paleta privilegia contraste sob luz solar. Estados GNSS nunca devem ser
 * comunicados somente por cor: os componentes também exibem rótulo e ícone.
 */
object TopoColors {
    val Background = Color(0xFF0B1117)
    val BackgroundDarker = Color(0xFF060A0E)
    val Surface = Color(0xFF121B24)
    val SurfaceRaised = Color(0xFF1B2935)
    val SurfaceBorder = Color(0xFF35506A)

    val IndustrialAmber = Color(0xFFFFC400)
    val IndustrialAmberHover = Color(0xFFFFA800)
    val TechnicalBlue = Color(0xFF3BA7FF)
    val TechnicalCyan = Color(0xFF20D3EE)

    val RtkFix = Color(0xFF168D58)
    val RtkFixLight = Color(0xFF21C77A)
    val RtkFloat = Color(0xFFFF9F1C)
    val SingleDgps = Color(0xFF3BA7FF)
    val NoFix = Color(0xFFFF5A67)

    val TextPrimary = Color(0xFFF5F8FB)
    val TextSecondary = Color(0xFFB8C7D6)
    val TextMuted = Color(0xFF8FA3B5)
    val TextOnAccent = Color(0xFF101317)
}

object TopoDimens {
    val RadiusSmall = 6.dp
    val RadiusMedium = 12.dp
    val RadiusLarge = 16.dp

    val BorderWidth = 1.dp
    val BorderWidthFocus = 2.dp

    val ToolButtonSize = 52.dp
    val SideToolButtonSize = 34.dp
    val SideToolIconSize = 19.dp
    val SideMapButtonSize = 32.dp
    val SideMapIconSize = 18.dp
    val ActionButtonHeight = 64.dp
    val TopBarHeight = 64.dp
    val BottomDockHeight = 78.dp
}

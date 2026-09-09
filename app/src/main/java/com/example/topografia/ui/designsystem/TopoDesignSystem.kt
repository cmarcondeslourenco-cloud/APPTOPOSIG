package com.example.topografia.ui.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object TopoColors {
    // Fundos Principais (Grafite Técnico & Instrumento Digital)
    val Background = Color(0xFF15181C)
    val BackgroundDarker = Color(0xFF0F1215)
    val Surface = Color(0xFF1F242C)
    val SurfaceRaised = Color(0xFF282F3A)
    val SurfaceBorder = Color(0xFF333C48)

    // Cores de Ação de Alta Visibilidade (Campo / Industrial)
    val IndustrialAmber = Color(0xFFFFB900)
    val IndustrialAmberHover = Color(0xFFFFA000)
    val TechnicalBlue = Color(0xFF1E88E5)
    val TechnicalCyan = Color(0xFF00E5FF)

    // Estados e Solução GNSS (Tríade: Cor + Ícone + Texto)
    val RtkFix = Color(0xFF2E7D32)
    val RtkFixLight = Color(0xFF4CAF50)
    val RtkFloat = Color(0xFFF57C00)
    val SingleDgps = Color(0xFF0288D1)
    val NoFix = Color(0xFFD32F2F)

    // Textos de Alto Contraste para Luz Solar
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xFFB0BAC5)
    val TextMuted = Color(0xFF7A8694)
    val TextOnAccent = Color(0xFF101317)
}

object TopoDimens {
    val RadiusSmall = 4.dp
    val RadiusMedium = 8.dp
    val RadiusLarge = 12.dp

    val BorderWidth = 1.dp
    val BorderWidthFocus = 2.dp

    val ToolButtonSize = 52.dp
    // Controles laterais da tela operacional: 40% menores que o tamanho padrão.
    val SideToolButtonSize = 31.dp
    val SideToolIconSize = 18.dp
    // Controles circulares da tela UnifiedMap: 40% menores que os 48 dp originais.
    val SideMapButtonSize = 29.dp
    val SideMapIconSize = 17.dp
    val ActionButtonHeight = 64.dp
    val TopBarHeight = 64.dp
    val BottomDockHeight = 78.dp
}

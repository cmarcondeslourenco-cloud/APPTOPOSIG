package com.example.topografia.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Color as AndroidColor
import android.content.res.Configuration
import com.example.topografia.EstadoSolucaoGnss
import com.example.topografia.ModuloOperacional
import com.example.topografia.ui.designsystem.TopoDimens
import com.example.topografia.ui.designsystem.TopoFieldTheme
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date

enum class RoverCursorMode { CENTRALIZADO, LIVRE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedMapScreen(
    modifier: Modifier = Modifier,
    modulo: ModuloOperacional,
    projectName: String = "Obra Central",
    // GNSS State
    solucao: EstadoSolucaoGnss = EstadoSolucaoGnss.SEM_SOLUCAO,
    precisaoH: Double = 0.0,
    precisaoV: Double = 0.0,
    gdop: Double = 0.0,
    satelites: Int = 0,
    pontoAtual: Int = 100,
    codigoAtual: String = "",
    alturaBastao: String = "1.800",
    onCodigoChange: (String) -> Unit = {},
    onAlturaBastaoChange: (String) -> Unit = {},
    roverPosition: LatLng? = null,
    // Actions
    onBack: () -> Unit = {},
    onSigCollect: () -> Unit = {},
    onSigCodes: () -> Unit = {},
    onSigAttributes: () -> Unit = {},
    pontos: List<Pair<String, LatLng>> = emptyList(),
    onTools: () -> Unit = {},
    onMeasurement: () -> Unit = {}
) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(-15.78, -47.92), 15f)
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var mostrarCamadas by remember { mutableStateOf(false) }
    var mostrarPontos by remember { mutableStateOf(true) }
    var tipoMapa by remember { mutableStateOf(MapType.HYBRID) }
    var cursorMode by remember { mutableStateOf(RoverCursorMode.LIVRE) }
    var mapReady by remember { mutableStateOf(false) }
    var enquadrouPrimeiraPosicao by remember { mutableStateOf(false) }
    val roverCursorIcon = remember(solucao, mapReady) {
        if (mapReady) createRoverCursorIcon(if (solucao == EstadoSolucaoGnss.RTK_FIX) AndroidColor.rgb(30, 136, 229) else AndroidColor.rgb(211, 47, 47)) else null
    }
    val centralizarMapa: () -> Unit = {
        cursorMode = RoverCursorMode.CENTRALIZADO
        if (roverPosition != null) cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(roverPosition, 18f))
        else if (pontos.isEmpty()) android.widget.Toast.makeText(context, "Sem posição do rover ou pontos da obra para centralizar.", android.widget.Toast.LENGTH_LONG).show()
        else if (pontos.size == 1) cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(pontos.first().second, 18f))
        else {
            val limites = com.google.android.gms.maps.model.LatLngBounds.builder()
            pontos.forEach { limites.include(it.second) }
            cameraPositionState.move(CameraUpdateFactory.newLatLngBounds(limites.build(), 80))
        }
    }

    LaunchedEffect(roverPosition, cursorMode, mapReady) {
        if (mapReady && roverPosition != null) {
            if (!enquadrouPrimeiraPosicao) {
                cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(roverPosition, 18f))
                enquadrouPrimeiraPosicao = true
            } else if (cursorMode == RoverCursorMode.CENTRALIZADO) {
                cameraPositionState.move(CameraUpdateFactory.newLatLng(roverPosition))
            }
        }
    }
    if (mostrarCamadas) AlertDialog(
        onDismissRequest = { mostrarCamadas = false },
        title = { Text("Camadas do mapa") },
        text = { Column {
            listOf("Satélite" to MapType.HYBRID, "Ruas" to MapType.NORMAL, "Terreno" to MapType.TERRAIN).forEach { (nome, tipo) ->
                TextButton(onClick = { tipoMapa = tipo }) { Text(nome + if (tipoMapa == tipo) " ✓" else "") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = mostrarPontos, onCheckedChange = { mostrarPontos = it })
                Text("Pontos da obra (${pontos.size})")
            }
        } },
        confirmButton = { TextButton(onClick = { mostrarCamadas = false }) { Text("Fechar") } }
    )
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (!isLandscape) Column {
                CodexTopBar(projectName)
                CodexGpsStatusBar(solucao, precisaoH, precisaoV, gdop, satelites)
            }
        },
        bottomBar = {
            if (!isLandscape) CodexBottomPanel(
                modulo = modulo,
                ponto = pontoAtual,
                codigo = codigoAtual,
                alturaBastao = alturaBastao,
                onCodigoChange = onCodigoChange,
                onAlturaBastaoChange = onAlturaBastaoChange,
                onBack = onBack,
                onSigCollect = onSigCollect,
                onSigCodes = onSigCodes,
                onSigAttributes = onSigAttributes,
                onTools = onTools,
                onMeasurement = onMeasurement
            )
        },
        containerColor = Color(0xFF1A1A1B)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            // Real Google Map
            GoogleMap(
                modifier = Modifier.fillMaxSize().then(
                    if (isLandscape) Modifier.padding(end = 164.dp) else Modifier
                ),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    mapType = tipoMapa,
                    isMyLocationEnabled = false
                ),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false
                ),
                onMapLoaded = { mapReady = true }
            ) {
                if (mostrarPontos) pontos.forEach { (nome, posicao) ->
                    Marker(state = MarkerState(position = posicao), title = nome)
                }
                roverPosition?.let { posicao ->
                    if (roverCursorIcon == null) return@let
                    Marker(
                        state = MarkerState(position = posicao),
                        title = "Rover · ${solucao.rotulo}",
                        icon = roverCursorIcon,
                        anchor = Offset(0.5f, 0.5f),
                        flat = true,
                        zIndex = 10f
                    )
                }
            }

            // O Google pode manter o mapa utilizável sem disparar onMapLoaded
            // quando os mosaicos estão sem rede. Nesse intervalo o Rover ainda
            // precisa permanecer visível para a operação de campo.
            if (roverPosition != null && !mapReady) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(30.dp)
                ) {
                    val cor = if (solucao == EstadoSolucaoGnss.RTK_FIX) Color(0xFF1E88E5) else Color(0xFFD32F2F)
                    val seta = androidx.compose.ui.graphics.Path().apply {
                        moveTo(size.width / 2f, 1f)
                        lineTo(size.width - 2f, size.height - 2f)
                        lineTo(size.width / 2f, size.height * 0.72f)
                        lineTo(2f, size.height - 2f)
                        close()
                    }
                    drawPath(seta, Color.White)
                    drawPath(seta, cor, style = Stroke(width = 4f))
                }
            }

            CursorModeSelector(
                mode = cursorMode,
                onModeChange = { cursorMode = it },
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            )

            // Floating Map Controls
            if (!isLandscape) Column(
                modifier = Modifier.align(Alignment.CenterEnd).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MapFloatingButton(Icons.Default.Add, "Zoom In", onClick = { cameraPositionState.move(CameraUpdateFactory.zoomIn()) })
                MapFloatingButton(Icons.Default.Remove, "Zoom Out", onClick = { cameraPositionState.move(CameraUpdateFactory.zoomOut()) })
                MapFloatingButton(Icons.Default.MyLocation, "Centralizar", containerColor = MaterialTheme.colorScheme.primaryContainer, onClick = centralizarMapa)
                MapFloatingButton(Icons.Default.Layers, "Camadas", onClick = { mostrarCamadas = true })
            }
            if (isLandscape) {
                LandscapeRightPanel(
                    projectName, solucao, precisaoH, precisaoV, gdop, satelites,
                    pontoAtual, codigoAtual, alturaBastao, onCodigoChange,
                    onAlturaBastaoChange, onSigCodes, onBack, onTools,
                    onMeasurement, onSigCollect,
                    { cameraPositionState.move(CameraUpdateFactory.zoomIn()) },
                    { cameraPositionState.move(CameraUpdateFactory.zoomOut()) },
                    centralizarMapa, { mostrarCamadas = true },
                    Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}

@Composable
fun MapFloatingButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color = Color.White,
    size: androidx.compose.ui.unit.Dp = TopoDimens.SideMapButtonSize,
    iconSize: androidx.compose.ui.unit.Dp = TopoDimens.SideMapIconSize,
    onClick: () -> Unit = {}
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor.copy(alpha = 0.9f),
        shadowElevation = 4.dp,
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
private fun LandscapeRightPanel(
    projectName: String,
    solucao: EstadoSolucaoGnss,
    precisaoH: Double,
    precisaoV: Double,
    gdop: Double,
    satelites: Int,
    ponto: Int,
    codigo: String,
    alturaBastao: String,
    onCodigoChange: (String) -> Unit,
    onAlturaChange: (String) -> Unit,
    onCodes: () -> Unit,
    onBack: () -> Unit,
    onTools: () -> Unit,
    onMeasurement: () -> Unit,
    onCollect: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onCenter: () -> Unit,
    onLayers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val h = if (precisaoH > 0 && solucao != EstadoSolucaoGnss.SEM_SOLUCAO) String.format(Locale.US, "%.3f", precisaoH) else "—"
    val v = if (precisaoV > 0 && solucao != EstadoSolucaoGnss.SEM_SOLUCAO) String.format(Locale.US, "%.3f", precisaoV) else "—"
    val g = if (gdop > 0) String.format(Locale.US, "%.2f", gdop) else "—"
    val statusColor = when (solucao) {
        EstadoSolucaoGnss.RTK_FIX -> Color(0xFF27AE60)
        EstadoSolucaoGnss.RTK_FLOAT -> Color(0xFFF2C94C)
        else -> Color(0xFFEB5757)
    }
    Column(
        modifier = modifier.width(164.dp).fillMaxHeight().background(Color(0xFF2C2C2E)).padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(projectName.uppercase(), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Box(Modifier.size(7.dp).background(statusColor, CircleShape)); Spacer(Modifier.width(4.dp))
            Text(solucao.rotulo, color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Row(Modifier.fillMaxWidth().height(38.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            LandscapeMetric("H", h, Modifier.weight(1f)); LandscapeMetric("V", v, Modifier.weight(1f))
            LandscapeMetric("SAT", satelites.toString(), Modifier.weight(1f)); LandscapeMetric("GDOP", g, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().height(38.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            LandscapeMiniAction(Icons.Default.Add, "Zoom +", onZoomIn, Modifier.weight(1f))
            LandscapeMiniAction(Icons.Default.Remove, "Zoom −", onZoomOut, Modifier.weight(1f))
            LandscapeMiniAction(Icons.Default.MyLocation, "Centro", onCenter, Modifier.weight(1f))
            LandscapeMiniAction(Icons.Default.Layers, "Camadas", onLayers, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().height(34.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            LandscapeMiniAction(Icons.Default.GridView, "Ferramentas", onTools, Modifier.weight(0.72f))
            LandscapeMiniAction(Icons.Default.Undo, "Fechar", onBack, Modifier.weight(0.28f))
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.weight(0.72f)) {
                LandscapeFieldLabel("ALTURA DO BASTÃO (m)")
                Box(Modifier.fillMaxWidth().height(32.dp).background(Color.White, RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                    BasicTextField(alturaBastao, onAlturaChange, Modifier.fillMaxWidth().padding(horizontal = 8.dp), singleLine = true, textStyle = TextStyle(Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
            }
            Column(Modifier.weight(0.28f)) {
                LandscapeFieldLabel("PONTO")
                Box(Modifier.fillMaxWidth().height(32.dp).background(Color.White, RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                    Text(if (ponto > 0) ponto.toString() else "—", color = Color(0xFF27AE60), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
        LandscapeFieldLabel("CÓDIGO")
        Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).fillMaxHeight().background(Color.White, RoundedCornerShape(4.dp)), contentAlignment = Alignment.CenterStart) {
                BasicTextField(codigo, onCodigoChange, Modifier.fillMaxWidth().padding(horizontal = 8.dp), singleLine = true, textStyle = TextStyle(Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii))
            }
            Spacer(Modifier.width(4.dp))
            Box(Modifier.size(36.dp).background(Color(0xFFF2C94C), RoundedCornerShape(4.dp)).clickable(onClick = onCodes), contentAlignment = Alignment.Center) { Icon(Icons.Default.List, "Abrir lista de códigos", tint = Color.Black, modifier = Modifier.size(18.dp)) }
        }
        Row(Modifier.fillMaxWidth().height(50.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            LandscapePrimaryAction(Icons.Default.Adjust, "MEDIR / SALVAR", onCollect, Modifier.weight(0.75f), true)
            LandscapePrimaryAction(Icons.Default.RadioButtonChecked, "Medição", onMeasurement, Modifier.weight(0.25f), false)
        }
    }
}

@Composable
private fun LandscapeMiniAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier) {
    Column(modifier.clickable(onClick = onClick).background(Color(0xFF444446), RoundedCornerShape(4.dp)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, label, tint = Color.White, modifier = Modifier.size(15.dp))
        Text(label, color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun LandscapePrimaryAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier, primary: Boolean) {
    val actionModifier = modifier
        .fillMaxHeight()
        .clickable(onClick = onClick)
        .background(if (primary) Color(0xFF4B4530) else Color(0xFF444446), RoundedCornerShape(5.dp))
    if (primary) {
        Row(actionModifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(icon, label, tint = Color(0xFFF2C94C), modifier = Modifier.size(23.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
        }
    } else {
        Column(actionModifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, label, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(2.dp))
            Text(label, color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

@Composable
private fun LandscapeInformationRail(
    projectName: String,
    solucao: EstadoSolucaoGnss,
    precisaoH: Double,
    precisaoV: Double,
    gdop: Double,
    satelites: Int,
    ponto: Int,
    codigo: String,
    alturaBastao: String,
    onCodigoChange: (String) -> Unit,
    onAlturaChange: (String) -> Unit,
    onCodes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val h = if (precisaoH > 0 && solucao != EstadoSolucaoGnss.SEM_SOLUCAO) String.format(Locale.US, "%.3f m", precisaoH) else "—"
    val v = if (precisaoV > 0 && solucao != EstadoSolucaoGnss.SEM_SOLUCAO) String.format(Locale.US, "%.3f m", precisaoV) else "—"
    val g = if (gdop > 0) String.format(Locale.US, "%.2f", gdop) else "—"
    val statusColor = when (solucao) {
        EstadoSolucaoGnss.RTK_FIX -> Color(0xFF27AE60)
        EstadoSolucaoGnss.RTK_FLOAT -> Color(0xFFF2C94C)
        else -> Color(0xFFEB5757)
    }
    Column(
        modifier = modifier.width(176.dp).fillMaxHeight().background(Color(0xFF2C2C2E)).padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(projectName.uppercase(), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(statusColor, CircleShape))
            Spacer(Modifier.width(6.dp))
            Text(solucao.rotulo, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            LandscapeMetric("H", h, Modifier.weight(1f))
            LandscapeMetric("V", v, Modifier.weight(1f))
            LandscapeMetric("SAT", satelites.toString(), Modifier.weight(1f))
            LandscapeMetric("GDOP", g, Modifier.weight(1f))
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.18f), modifier = Modifier.padding(vertical = 1.dp))
        LandscapeFieldLabel("PONTO")
        Text(if (ponto > 0) ponto.toString() else "—", color = Color(0xFF27AE60), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        LandscapeFieldLabel("CÓDIGO")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(codigo, onCodigoChange, Modifier.weight(1f).background(Color.White, RoundedCornerShape(3.dp)).padding(6.dp), singleLine = true, textStyle = TextStyle(Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii))
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onCodes, modifier = Modifier.size(26.dp).background(Color(0xFFF2C94C), RoundedCornerShape(3.dp))) {
                Icon(Icons.Default.List, "Abrir lista de códigos", tint = Color.Black, modifier = Modifier.size(17.dp))
            }
        }
        LandscapeFieldLabel("ALTURA (m)")
        BasicTextField(alturaBastao, onAlturaChange, Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(3.dp)).padding(6.dp), singleLine = true, textStyle = TextStyle(Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
    }
}

@Composable
private fun LandscapeMetric(label: String, value: String, modifier: Modifier) {
    Column(modifier.background(Color(0xFF505052), RoundedCornerShape(3.dp)).padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.White.copy(alpha = 0.7f), fontSize = 7.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun LandscapeFieldLabel(text: String) = Text(text, color = Color.White.copy(alpha = 0.72f), fontSize = 8.sp, fontWeight = FontWeight.Bold)

@Composable
private fun LandscapeToolsRail(
    onBack: () -> Unit,
    onTools: () -> Unit,
    onMeasurement: () -> Unit,
    onCollect: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onCenter: () -> Unit,
    onLayers: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.width(76.dp).fillMaxHeight().background(Color(0xFF2C2C2E)).padding(4.dp)) {
        RailAction(Icons.Default.Add, "Zoom +", onZoomIn, Modifier.weight(1f))
        RailAction(Icons.Default.Remove, "Zoom −", onZoomOut, Modifier.weight(1f))
        RailAction(Icons.Default.MyLocation, "Centro", onCenter, Modifier.weight(1f))
        RailAction(Icons.Default.Layers, "Camadas", onLayers, Modifier.weight(1f))
        RailAction(Icons.Default.GridView, "Ferram.", onTools, Modifier.weight(1f))
        RailAction(Icons.Default.RadioButtonChecked, "Medição", onMeasurement, Modifier.weight(1f))
        RailAction(Icons.Default.Adjust, "MEDIR/SALVAR", onCollect, Modifier.weight(1.25f), true)
        RailAction(Icons.Default.Undo, "Fechar", onBack, Modifier.weight(1f))
    }
}

@Composable
private fun RailAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier, highlight: Boolean = false) {
    Column(
        modifier.clickable(onClick = onClick).background(if (highlight) Color(0x33F2C94C) else Color.Transparent, RoundedCornerShape(4.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, label, tint = if (highlight) Color(0xFFF2C94C) else Color.White, modifier = Modifier.size(if (highlight) 20.dp else 17.dp))
        Text(label, color = Color.White, fontSize = if (highlight) 5.5.sp else 7.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = if (highlight) 1 else 2)
    }
}

@Composable
private fun CursorModeSelector(
    mode: RoverCursorMode,
    onModeChange: (RoverCursorMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(104.dp)
            .height(20.dp),
        color = Color(0xDD2C2C2E),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 1.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CursorModeChip("CENTRO", mode == RoverCursorMode.CENTRALIZADO, Modifier.weight(1f)) { onModeChange(RoverCursorMode.CENTRALIZADO) }
            CursorModeChip("LIVRE", mode == RoverCursorMode.LIVRE, Modifier.weight(1f)) { onModeChange(RoverCursorMode.LIVRE) }
        }
    }
}

@Composable
private fun CursorModeChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) Color(0xFF1976D2) else Color.Transparent,
        shape = RoundedCornerShape(4.dp),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(label, color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp))
        }
    }
}

private fun createRoverCursorIcon(color: Int): BitmapDescriptor {
    val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val path = Path().apply {
        moveTo(32f, 4f)
        lineTo(55f, 56f)
        lineTo(32f, 45f)
        lineTo(9f, 56f)
        close()
    }
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = AndroidColor.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    canvas.drawPath(path, fill)
    canvas.drawPath(path, stroke)
    return BitmapDescriptorFactory.fromBitmap(bitmap)
}

@Composable
fun CodexTopBar(projectName: String) {
    Surface(
        color = Color(0xFF2C2C2E),
        modifier = Modifier.fillMaxWidth().height(32.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(0.68f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = android.R.drawable.ic_menu_compass),
                    contentDescription = null,
                    tint = Color(0xFFF2994A),
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = projectName.uppercase(),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.weight(0.32f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Icon(Icons.Default.BatteryStd, "Bateria do receptor", tint = Color(0xFFEB5757), modifier = Modifier.size(11.dp))
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Default.BatteryChargingFull, "Carga", tint = Color.White, modifier = Modifier.size(11.dp))
                Spacer(Modifier.width(8.dp))

                val time = remember { SimpleDateFormat("H:mm", Locale.getDefault()).format(Date()) }
                Text(text = time, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
fun CodexGpsStatusBar(
    solucao: EstadoSolucaoGnss,
    precisaoH: Double,
    precisaoV: Double,
    gdop: Double,
    satelites: Int
) {
    Surface(
        color = Color(0xFF4F4F4F),
        modifier = Modifier.fillMaxWidth().height(39.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
                val horizontal = if (precisaoH > 0 && solucao != EstadoSolucaoGnss.SEM_SOLUCAO) String.format(Locale.US, "%.3f m", precisaoH) else "—"
                val vertical = if (precisaoV > 0 && solucao != EstadoSolucaoGnss.SEM_SOLUCAO) String.format(Locale.US, "%.3f m", precisaoV) else "—"
                val diluicao = if (gdop > 0) String.format(Locale.US, "%.2f", gdop) else "—"

                GpsMetric("H", horizontal, Modifier.weight(0.18f))
                GpsMetric("V", vertical, Modifier.weight(0.18f))
                GpsMetric("SAT", satelites.toString(), Modifier.weight(0.20f))
                GpsMetric("GDOP", diluicao, Modifier.weight(0.22f))

                val ledColor = when (solucao) {
                    EstadoSolucaoGnss.RTK_FIX -> Color(0xFF27AE60)
                    EstadoSolucaoGnss.RTK_FLOAT -> Color(0xFFF2C94C)
                    else -> Color(0xFFEB5757)
                }
                Row(
                    modifier = Modifier.weight(0.22f).height(27.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(modifier = Modifier.size(8.dp).background(ledColor, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Default.SatelliteAlt, "Satélites GNSS", tint = Color.White, modifier = Modifier.size(14.dp))
                }
        }
    }
}

@Composable
private fun GpsMetric(label: String, value: String, modifier: Modifier) {
    Surface(
        modifier = modifier.height(27.dp),
        color = Color(0xFF5A5A5A),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$label ", color = Color.White.copy(alpha = 0.72f), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(value, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
fun CodexBottomPanel(
    modulo: ModuloOperacional,
    ponto: Int,
    codigo: String,
    alturaBastao: String,
    onCodigoChange: (String) -> Unit,
    onAlturaBastaoChange: (String) -> Unit,
    onBack: () -> Unit,
    onSigCollect: () -> Unit,
    onSigCodes: () -> Unit,
    onSigAttributes: () -> Unit,
    onTools: () -> Unit,
    onMeasurement: () -> Unit
) {
    Column(
        modifier = Modifier.background(Color(0xFF2C2C2E))
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).height(50.dp),
            color = Color.White,
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, Color(0xFFBDBDBD))
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CollectionPointCell(if (ponto > 0) ponto.toString() else "—", Modifier.weight(0.22f))
                CollectionDivider()
                CollectionCodeCell(codigo, onCodigoChange, onSigCodes, Modifier.weight(0.48f))
                CollectionDivider()
                CollectionHeightCell(alturaBastao, onAlturaBastaoChange, Modifier.weight(0.30f))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(31.dp).background(Color(0xFF1A1A1B)).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
             Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                 Icon(Icons.Default.KeyboardArrowDown, null, tint = Color(0xFFF2C94C), modifier = Modifier.size(17.dp))
             }
             Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                 Icon(Icons.Default.CenterFocusStrong, null, tint = Color.White, modifier = Modifier.size(15.dp))
             }
             Text("PONTO · CAMPOS DE COLETA", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(57.dp).padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            CodexActionButton(Icons.Default.Undo, "Fechar", onBack, Modifier.weight(0.20f))
            CodexActionButton(Icons.Default.GridView, "Ferram.", onTools, Modifier.weight(0.22f))
            CodexActionButton(Icons.Default.RadioButtonChecked, "Medição", onMeasurement, Modifier.weight(0.22f))
            CodexActionButton(Icons.Default.Adjust, "MEDIR / SALVAR", onSigCollect, Modifier.weight(0.36f), highlight = true)
        }
    }
}

@Composable
private fun CollectionPointCell(value: String, modifier: Modifier) {
    Column(modifier.fillMaxHeight().padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        CollectionLabel("PONTO")
        Spacer(Modifier.height(2.dp))
        Text(value, color = Color(0xFF27AE60), fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun CollectionCodeCell(value: String, onValueChange: (String) -> Unit, onSelect: () -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxHeight().padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        CollectionLabel("CÓDIGO")
        Spacer(Modifier.height(1.dp))
        Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                if (value.isBlank()) Text("Digite ou selecione", color = Color(0xFF8A8A8A), fontSize = 8.sp, maxLines = 1)
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = TextStyle(color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
                )
            }
            Spacer(Modifier.width(5.dp))
            Box(
                modifier = Modifier.size(24.dp).background(Color(0xFFF2C94C), RoundedCornerShape(5.dp)).clickable(onClick = onSelect),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.List, "Abrir lista de códigos", tint = Color(0xFF1A1A1B), modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun CollectionHeightCell(value: String, onValueChange: (String) -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxHeight().padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        CollectionLabel("ALTURA (m)")
        Spacer(Modifier.height(2.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = TextStyle(color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
    }
}

@Composable
private fun CollectionLabel(text: String) = Text(text, color = Color(0xFF5D5D5D), fontSize = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)

@Composable
private fun CollectionDivider() = Box(Modifier.width(1.dp).height(32.dp).background(Color(0xFFD6D6D6)))

@Composable
fun CodexActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 2.dp)
            .background(if (highlight) Color(0x22F2C94C) else Color.Transparent, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (highlight) Color(0xFFF2C94C) else Color.White,
            modifier = Modifier.size(if (highlight) 24.dp else 20.dp)
        )
        Text(label, color = Color.White, fontSize = if (highlight) 9.sp else 8.sp, fontWeight = FontWeight.Bold, maxLines = 2, textAlign = TextAlign.Center)
    }
}

@Preview(showBackground = true)
@Composable
fun UnifiedMapCodexPreview() {
    TopoFieldTheme {
        UnifiedMapScreen(
            modulo = ModuloOperacional.TOPOGRAFIA,
            projectName = "CODEX",
            solucao = EstadoSolucaoGnss.RTK_FIX,
            precisaoH = 0.008,
            precisaoV = 0.012,
            gdop = 1.45,
            satelites = 24,
            alturaBastao = "1.800"
        )
    }
}

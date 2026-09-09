package com.example.topografia.ui.operacional

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.topografia.*
import com.example.topografia.ui.designsystem.TopoColors
import com.example.topografia.ui.designsystem.TopoDimens
import com.example.topografia.ui.map.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.*
import com.google.maps.android.compose.*
import java.util.Locale

@Composable
fun OperationalColetaScreen(
    viewModel: FieldMapViewModel,
    onBack: () -> Unit,
    onImportShp: () -> Unit = {},
    onImportZip: () -> Unit = {},
    onSelectCode: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    var mostrarOpcoesMedicao by remember { mutableStateOf(false) }
    var mostrarMenuFerramentas by remember { mutableStateOf(false) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(-15.78, -47.92), 16f)
    }

    // Diálogos de Medição e Ferramentas
    if (mostrarOpcoesMedicao) {
        AlertDialog(
            onDismissRequest = { mostrarOpcoesMedicao = false },
            containerColor = TopoColors.Surface,
            title = { Text("FERRAMENTA DE MEDIÇÃO", color = TopoColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.startDrawing(DrawingTool.MEASURE); mostrarOpcoesMedicao = false },
                        colors = ButtonDefaults.buttonColors(containerColor = TopoColors.SurfaceRaised),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Medir Distância (2+ Vértices)", color = TopoColors.TextPrimary)
                    }
                    Button(
                        onClick = { viewModel.startDrawing(DrawingTool.AREA); mostrarOpcoesMedicao = false },
                        colors = ButtonDefaults.buttonColors(containerColor = TopoColors.SurfaceRaised),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Calcular Área & Perímetro (3+ Vértices)", color = TopoColors.TextPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarOpcoesMedicao = false }) { Text("CANCELAR", color = TopoColors.TextMuted) }
            }
        )
    }

    if (mostrarMenuFerramentas) {
        AlertDialog(
            onDismissRequest = { mostrarMenuFerramentas = false },
            containerColor = TopoColors.Surface,
            title = { Text("FERRAMENTAS DE CAMPO", color = TopoColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "Caderneta da Obra" to { context.startActivity(Intent(context, CadernetaObraActivity::class.java)) },
                        "Configuração Base / Rover" to { context.startActivity(Intent(context, ConfiguracaoBaseRoverActivity::class.java)) },
                        "Biblioteca de Códigos" to { context.startActivity(Intent(context, ListaCodigosActivity::class.java)) },
                        "Importar Shapefile (.shp)" to onImportShp,
                        "Importar Shapefile (.zip)" to onImportZip
                    ).forEach { (rotulo, acao) ->
                        TextButton(
                            onClick = { mostrarMenuFerramentas = false; acao() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(rotulo, color = TopoColors.TextPrimary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarMenuFerramentas = false }) { Text("FECHAR", color = TopoColors.TextMuted) }
            }
        )
    }

    if (state.mostrarDialogoPontoManual) DialogPontoManual(viewModel)
    if (state.mostrarDialogoListaPontos) DialogListaPontos(viewModel)

    LaunchedEffect(Unit) {
        viewModel.actions.collect { action ->
            when (action) {
                FieldMapAction.CentralizarGps -> {
                    val atual = viewModel.state.value.gnss
                    if (atual?.latitude == null || atual.longitude == null) {
                        Toast.makeText(context, "Sem posição GNSS para centralizar.", Toast.LENGTH_LONG).show()
                    }
                    atual?.let { g ->
                        if (g.latitude != null && g.longitude != null) {
                            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(LatLng(g.latitude, g.longitude), 19f))
                        }
                    }
                }
                is FieldMapAction.Zoom -> {
                    cameraPositionState.animate(CameraUpdateFactory.zoomBy(action.delta))
                }
                FieldMapAction.IniciarMedicao -> { mostrarOpcoesMedicao = true }
                FieldMapAction.MostrarMenuContexto -> { mostrarMenuFerramentas = true }
            }
        }
    }

    val resultMedicao = remember(state.drawing.vertices) {
        val v = state.drawing.vertices
        when (state.drawing.active) {
            DrawingTool.MEASURE -> "Distância: %.3f m".format(DrawingGeometryEngine.polylineLength(v))
            DrawingTool.AREA -> "Área: %.2f m² | Perímetro: %.2f m".format(DrawingGeometryEngine.area(v), DrawingGeometryEngine.perimeter(v))
            else -> ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TopoColors.Background)
    ) {
        // 1. BARRA SUPERIOR DE TELEMETRIA GNSS
        GnssTechnicalStatusBar(state, onBack)

        // 2. CENTRO OPERACIONAL: MAPA + BARRAS LATERAIS ERGONÔMICAS
        Box(modifier = Modifier.weight(1f)) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(mapType = MapType.HYBRID),
                uiSettings = MapUiSettings(zoomControlsEnabled = false, compassEnabled = false),
                onMapClick = { latLng ->
                    if (state.drawing.active != null) {
                        viewModel.addDrawingVertex(latLng.latitude, latLng.longitude)
                    }
                }
            ) {
                val points = state.drawing.vertices.mapNotNull { v ->
                    if (v.lat != null && v.lon != null) LatLng(v.lat, v.lon) else null
                }

                if (points.isNotEmpty()) {
                    points.forEach { p ->
                        Marker(state = MarkerState(position = p), icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
                    }
                    if (state.drawing.active == DrawingTool.AREA && points.size >= 3) {
                        Polygon(points = points, fillColor = TopoColors.IndustrialAmber.copy(alpha = 0.35f), strokeColor = TopoColors.IndustrialAmber, strokeWidth = 3f)
                    } else if (points.size >= 2) {
                        Polyline(points = points, color = TopoColors.IndustrialAmber, width = 4f)
                    }
                }
            }

            // BARRA LATERAL ESQUERDA (Ferramentas de Navegação do Mapa)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolMapButton(Icons.Outlined.Add, "Zoom +", viewModel::zoomIn, size = TopoDimens.SideToolButtonSize, iconSize = TopoDimens.SideToolIconSize)
                ToolMapButton(Icons.Outlined.Remove, "Zoom -", viewModel::zoomOut, size = TopoDimens.SideToolButtonSize, iconSize = TopoDimens.SideToolIconSize)
                ToolMapButton(Icons.Outlined.MyLocation, "Centralizar GNSS", viewModel::centralizarGps, tint = TopoColors.TechnicalCyan, size = TopoDimens.SideToolButtonSize, iconSize = TopoDimens.SideToolIconSize)
                ToolMapButton(Icons.Outlined.Explore, "Norte", viewModel::toggleNorth, size = TopoDimens.SideToolButtonSize, iconSize = TopoDimens.SideToolIconSize)
            }

            // BARRA LATERAL DIREITA (Ferramentas Topográficas de Campo)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolMapButton(Icons.Outlined.EditLocationAlt, "Ponto Manual", { viewModel.setMostrarDialogoPontoManual(true) }, size = TopoDimens.SideToolButtonSize, iconSize = TopoDimens.SideToolIconSize)
                ToolMapButton(Icons.Outlined.FormatListNumbered, "Lista Pontos", { viewModel.setMostrarDialogoListaPontos(true) }, size = TopoDimens.SideToolButtonSize, iconSize = TopoDimens.SideToolIconSize)
                ToolMapButton(Icons.Outlined.Straighten, "Medir", { mostrarOpcoesMedicao = true }, size = TopoDimens.SideToolButtonSize, iconSize = TopoDimens.SideToolIconSize)
                ToolMapButton(Icons.Outlined.Tune, "Ferramentas", { mostrarMenuFerramentas = true }, size = TopoDimens.SideToolButtonSize, iconSize = TopoDimens.SideToolIconSize)
            }

            // PAINEL FLUTUANTE DE MEDIÇÃO
            if (state.drawing.active != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .fillMaxWidth(0.9f),
                    shape = RoundedCornerShape(TopoDimens.RadiusMedium),
                    color = TopoColors.Surface.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, TopoColors.IndustrialAmber)
                ) {
                    Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.drawing.active?.label?.uppercase() ?: "", color = TopoColors.IndustrialAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(resultMedicao, color = TopoColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextButton(onClick = viewModel::undoLastVertex) { Text("DESFAZER", color = TopoColors.TextSecondary, fontSize = 12.sp) }
                            TextButton(onClick = viewModel::clearDrawing) { Text("LIMPAR", color = TopoColors.TextSecondary, fontSize = 12.sp) }
                            Button(
                                onClick = viewModel::cancelDrawing,
                                colors = ButtonDefaults.buttonColors(containerColor = TopoColors.IndustrialAmber)
                            ) { Text("CONCLUIR", color = TopoColors.TextOnAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        }
                    }
                }
            }
        }

        // 3. BARRA INFERIOR INTEGRADA: DADOS TÉCNICOS + BOTÃO MESTRE DE COLETA
        TechnicalFieldDock(state, viewModel, onSelectCode)
    }
}

data class GnssBadgeInfo(val bg: Color, val border: Color, val icon: String, val text: String)

@Composable
fun GnssTechnicalStatusBar(state: CampoMapUiState, onBack: () -> Unit) {
    val gnss = state.gnss
    val solucao = gnss?.solucao ?: EstadoSolucaoGnss.SEM_SOLUCAO
    val satelites = (gnss?.satelites ?: 0).toString()
    val horizontal = gnss?.precisaoHorizontalMetros?.let { String.format(Locale.US, "%.3f m", it) } ?: "—"
    val vertical = gnss?.precisaoVerticalMetros?.let { String.format(Locale.US, "%.3f m", it) } ?: "—"
    val pdop = gnss?.pdop?.let { String.format(Locale.US, "%.1f", it) } ?: "—"

    val badge = when (solucao) {
        EstadoSolucaoGnss.RTK_FIX -> GnssBadgeInfo(TopoColors.RtkFix, TopoColors.RtkFixLight, "✓", "RTK FIX")
        EstadoSolucaoGnss.RTK_FLOAT -> GnssBadgeInfo(TopoColors.RtkFloat.copy(alpha = 0.3f), TopoColors.RtkFloat, "△", "RTK FLOAT")
        EstadoSolucaoGnss.AUTONOMA, EstadoSolucaoGnss.DGPS -> GnssBadgeInfo(TopoColors.SingleDgps.copy(alpha = 0.3f), TopoColors.SingleDgps, "●", solucao.rotulo)
        else -> GnssBadgeInfo(TopoColors.NoFix.copy(alpha = 0.3f), TopoColors.NoFix, "!", "SEM FIX")
    }

    Surface(
        color = TopoColors.BackgroundDarker,
        modifier = Modifier
            .fillMaxWidth()
            .height(TopoDimens.TopBarHeight),
        border = BorderStroke(1.dp, TopoColors.SurfaceBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Voltar", tint = TopoColors.TextSecondary, modifier = Modifier.size(20.dp))
            }

            // TRÍADE GNSS: Cor + Ícone + Texto
            Surface(
                color = badge.bg,
                shape = RoundedCornerShape(TopoDimens.RadiusSmall),
                border = BorderStroke(1.dp, badge.border),
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(badge.icon, color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    Spacer(Modifier.width(4.dp))
                    Text(badge.text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                }
            }

            Spacer(Modifier.width(4.dp))

            // Indicadores técnicos em cartões separados para manter H e V legíveis.
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GnssMetric("SAT", satelites, Modifier.weight(0.9f), TopoColors.TextSecondary)
                GnssMetric("H", horizontal, Modifier.weight(1f), TopoColors.TextPrimary)
                GnssMetric("V", vertical, Modifier.weight(1f), TopoColors.TextPrimary)
                GnssMetric("PDOP", pdop, Modifier.weight(1.1f), TopoColors.TextSecondary)
            }

            // Status da Antena / Bluetooth
            Icon(
                Icons.Outlined.SettingsInputAntenna,
                contentDescription = "Status Bluetooth GNSS",
                tint = if (state.estadoConexao == EstadoConexaoBluetooth.CONECTADO) TopoColors.TechnicalCyan else TopoColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun GnssMetric(label: String, value: String, modifier: Modifier, valueColor: Color) {
    Surface(
        modifier = modifier.height(44.dp),
        color = TopoColors.Surface,
        shape = RoundedCornerShape(TopoDimens.RadiusSmall),
        border = BorderStroke(1.dp, TopoColors.SurfaceBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(label, color = TopoColors.TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(value, color = valueColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
fun TechnicalFieldDock(state: CampoMapUiState, viewModel: FieldMapViewModel, onSelectCode: () -> Unit = {}) {
    val context = LocalContext.current
    Surface(
        color = TopoColors.Surface,
        modifier = Modifier
            .fillMaxWidth()
            .height(TopoDimens.BottomDockHeight),
        border = BorderStroke(1.dp, TopoColors.SurfaceBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Bloco de Identificação e Ponto
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("PONTO", color = TopoColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(TopoColors.SurfaceRaised, RoundedCornerShape(4.dp))
                            .border(1.dp, TopoColors.SurfaceBorder, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        BasicTextField(
                            value = state.pontoOverride.ifEmpty { state.proximoPonto.toString() },
                            onValueChange = viewModel::setPontoOverride,
                            textStyle = TextStyle(color = TopoColors.IndustrialAmber, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = FontFamily.Monospace),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Text("CÓD", color = TopoColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(TopoColors.SurfaceRaised, RoundedCornerShape(4.dp))
                            .border(1.dp, TopoColors.SurfaceBorder, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            BasicTextField(
                                value = state.codigoAtual,
                                onValueChange = viewModel::setCodigo,
                                textStyle = TextStyle(color = TopoColors.TextPrimary, fontSize = 14.sp),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            IconButton(onClick = onSelectCode, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Outlined.FormatListNumbered, contentDescription = "Abrir lista de códigos", tint = TopoColors.TechnicalCyan, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Linha de Parâmetros Técnicos (Altura Bastão & Operador)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("H BASTÃO: ", color = TopoColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    BasicTextField(
                        value = state.alturaBastao,
                        onValueChange = viewModel::setAlturaBastao,
                        textStyle = TextStyle(color = TopoColors.TextSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                        modifier = Modifier.width(60.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("OP: ", color = TopoColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        state.operador.ifBlank { "NÃO INF." },
                        color = TopoColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            // BOTÃO PRINCIPAL DE MEDIÇÃO E SALVAMENTO (Alta Visibilidade para Campo)
            Button(
                onClick = {
                    viewModel.salvarPonto(
                        context = context,
                        onSucesso = { Toast.makeText(context, "✓ P${it.numeroPonto} SALVO!", Toast.LENGTH_SHORT).show() },
                        onErro = { Toast.makeText(context, "! $it", Toast.LENGTH_LONG).show() }
                    )
                },
                modifier = Modifier
                    .width(140.dp)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(TopoDimens.RadiusSmall),
                colors = ButtonDefaults.buttonColors(containerColor = TopoColors.IndustrialAmber)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.CenterFocusStrong, contentDescription = null, tint = TopoColors.TextOnAccent, modifier = Modifier.size(24.dp))
                    Text("COLETAR", color = TopoColors.TextOnAccent, fontWeight = FontWeight.Black, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun ToolMapButton(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    tint: Color = TopoColors.TextPrimary,
    size: androidx.compose.ui.unit.Dp = TopoDimens.ToolButtonSize,
    iconSize: androidx.compose.ui.unit.Dp = 26.dp
) {
    Surface(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(TopoDimens.RadiusMedium))
            .clickable(onClick = onClick),
        color = TopoColors.Surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(TopoDimens.RadiusMedium),
        border = BorderStroke(1.dp, TopoColors.SurfaceBorder),
        shadowElevation = 4.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
fun DialogPontoManual(viewModel: FieldMapViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    var num by remember { mutableStateOf(state.pontoOverride.ifEmpty { state.proximoPonto.toString() }) }
    var norte by remember { mutableStateOf("") }
    var este by remember { mutableStateOf("") }
    var cota by remember { mutableStateOf("") }
    var codigo by remember { mutableStateOf(state.codigoAtual) }
    var obs by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { viewModel.setMostrarDialogoPontoManual(false) },
        containerColor = TopoColors.Surface,
        title = { Text("INSERIR PONTO MANUAL", color = TopoColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = num, onValueChange = { num = it },
                    label = { Text("Número do Ponto", color = TopoColors.TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = norte, onValueChange = { norte = it },
                    label = { Text("Coordenada Norte (Y)", color = TopoColors.TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = este, onValueChange = { este = it },
                    label = { Text("Coordenada Este (X)", color = TopoColors.TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = cota, onValueChange = { cota = it },
                    label = { Text("Cota / Altitude (Z)", color = TopoColors.TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = codigo, onValueChange = { codigo = it },
                    label = { Text("Código", color = TopoColors.TextSecondary) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = obs, onValueChange = { obs = it },
                    label = { Text("Observação", color = TopoColors.TextSecondary) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val n = norte.toDoubleOrNull()
                    val e = este.toDoubleOrNull()
                    val z = cota.toDoubleOrNull()
                    val pNum = num.toIntOrNull()

                    if (n != null && e != null && z != null && pNum != null) {
                        viewModel.salvarPontoManual(context, pNum, n, e, z, codigo, obs,
                            onSucesso = { Toast.makeText(context, "✓ Ponto manual P$pNum salvo!", Toast.LENGTH_SHORT).show() },
                            onErro = { Toast.makeText(context, "! $it", Toast.LENGTH_LONG).show() }
                        )
                    } else {
                        Toast.makeText(context, "Preencha as coordenadas corretamente.", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TopoColors.IndustrialAmber)
            ) { Text("SALVAR PONTO", color = TopoColors.TextOnAccent, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.setMostrarDialogoPontoManual(false) }) { Text("CANCELAR", color = TopoColors.TextMuted) }
        }
    )
}

@Composable
fun DialogListaPontos(viewModel: FieldMapViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val obra = SessaoSIG.projetoAtivo

    AlertDialog(
        onDismissRequest = { viewModel.setMostrarDialogoListaPontos(false) },
        containerColor = TopoColors.Surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("CADERNETA DE PONTOS", modifier = Modifier.weight(1f), color = TopoColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                IconButton(onClick = {
                    context.startActivity(Intent(context, CadernetaObraActivity::class.java))
                    viewModel.setMostrarDialogoListaPontos(false)
                }) {
                    Icon(Icons.Outlined.TableChart, "Abrir Caderneta Completa", tint = TopoColors.IndustrialAmber)
                }
            }
        },
        text = {
            val todos = mutableListOf<Point>()
            obra?.pontos?.let { todos.addAll(it) }

            val coletados: List<Point> = obra?.pontosColetados?.map { pc ->
                Point(
                    name = pc.numeroPonto.toString(),
                    norte = pc.norte,
                    este = pc.este,
                    elevation = pc.altitude,
                    code = pc.codigo
                )
            } ?: emptyList()

            todos.addAll(coletados)

            if (todos.isEmpty()) {
                Text("Nenhum ponto registrado nesta obra.", color = TopoColors.TextSecondary, modifier = Modifier.fillMaxWidth().padding(16.dp), textAlign = TextAlign.Center)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(todos) { ponto ->
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("P${ponto.name} · ${ponto.code}", color = TopoColors.TextPrimary, fontWeight = FontWeight.Bold) },
                            supportingContent = {
                                Text(
                                    "E: %.3f  N: %.3f  Z: %.3f".format(ponto.este, ponto.norte, ponto.elevation),
                                    color = TopoColors.TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp
                                )
                            },
                            trailingContent = {
                                IconButton(onClick = {
                                    viewModel.emitAction(FieldMapAction.CentralizarGps)
                                    viewModel.setMostrarDialogoListaPontos(false)
                                    Toast.makeText(context, "Localizando ponto ${ponto.name}...", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Outlined.MyLocation, null, tint = TopoColors.TechnicalCyan)
                                }
                            }
                        )
                        HorizontalDivider(color = TopoColors.SurfaceBorder)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.setMostrarDialogoListaPontos(false) }) { Text("FECHAR", color = TopoColors.TextMuted) }
        }
    )
}

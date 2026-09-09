package com.example.topografia.ui.map

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.topografia.EstadoConexaoBluetooth
import com.example.topografia.GerenciadorDados
import com.example.topografia.ListaCodigosActivity
import com.example.topografia.ObservacaoGnss

data class CampoMapUiState(
    val menu: CampoMenu? = null,
    val panel: FieldMapPanel = FieldMapPanel.ROOT,
    val controlsVisible: Boolean = true,
    val northUp: Boolean = true,
    val fullscreen: Boolean = false,
    val layers: FieldLayerVisibility = FieldLayerVisibility(),
    val drawing: DrawingToolState = DrawingToolState(),
    val editing: EditToolState = EditToolState(),
    val info: InfoToolState = InfoToolState(),
    // Novos campos para coleta e GNSS ao vivo
    val gnss: ObservacaoGnss? = null,
    val estadoConexao: EstadoConexaoBluetooth = EstadoConexaoBluetooth.DESCONECTADO,
    val modoColetaAtivo: Boolean = false,
    val proximoPonto: Int = 1,
    val pontoOverride: String = "",
    val codigoAtual: String = "",
    val alturaBastao: String = "1.800",
    val operador: String = "",
    // Estados de Diálogos e Modos
    val mostrarDialogoPontoManual: Boolean = false,
    val mostrarDialogoListaPontos: Boolean = false
)
enum class CampoMenu(val label: String, val icon: ImageVector) { DADO("Dado", Icons.Outlined.Folder), PONTOS("Pontos", Icons.Outlined.AddLocationAlt), DESENHO("Desenho", Icons.Outlined.Draw), EDITAR("Editar", Icons.Outlined.Edit), INFORMACOES("Informações", Icons.Outlined.Info) }
enum class FieldMapPanel { ROOT, LAYERS, PROJECT, BACKUP }
sealed interface CampoDestino { data object AssistenteIa : CampoDestino; data class Placeholder(val name: String) : CampoDestino }

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TopographyMapScreen(
    projectName: String?, 
    projectSummary: FieldMapProjectSummary?, 
    lastBackup: String, 
    viewModel: FieldMapViewModel, 
    onDataAction: (FieldMapDataAction) -> String, 
    onAssistant: () -> Unit, 
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    fun notify(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    fun navigate(destination: CampoDestino) { viewModel.closeDataMenu(); if (destination == CampoDestino.AssistenteIa) onAssistant() else notify("${(destination as CampoDestino.Placeholder).name}: integração pendente.") }
    Box(Modifier.fillMaxSize()) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceVariant) { Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Outlined.Map, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary); Text("MAPA DE CAMPO", style = MaterialTheme.typography.titleLarge); Text(projectName ?: "Nenhuma obra selecionada", color = MaterialTheme.colorScheme.onSurfaceVariant); Text(layerCaption(state.layers), modifier = Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        
        // Barra Superior de Instrumentos (Fotos 1, 2, 4)
        AnimatedVisibility(state.controlsVisible && !state.fullscreen, Modifier.align(Alignment.TopCenter)) { 
            InstrumentStatusBar(state, onBack) 
        }

        AnimatedVisibility(state.controlsVisible, Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)) { 
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { 
                MapButton(Icons.Outlined.Add, "Zoom +", viewModel::zoomIn)
                MapButton(Icons.Outlined.Remove, "Zoom −", viewModel::zoomOut)
                MapButton(Icons.Outlined.CenterFocusStrong, "Centralizar GPS", viewModel::centralizarGps)
                MapButton(Icons.Outlined.Explore, if (state.northUp) "Modo Norte" else "Modo Rotacionar", viewModel::toggleNorth)
                MapButton(Icons.Outlined.Fullscreen, "Tela cheia", viewModel::toggleFullscreen) 
            } 
        }
        AnimatedVisibility(state.controlsVisible && !state.fullscreen, Modifier.align(Alignment.CenterStart).padding(start = 12.dp)) { MapButton(Icons.Outlined.AddLocationAlt, "Pontos") { viewModel.openMenu(CampoMenu.PONTOS) } }
        AnimatedVisibility(!state.controlsVisible || state.fullscreen, Modifier.align(Alignment.TopEnd)) { IconButton(onClick = viewModel::showControls) { Icon(Icons.Outlined.MoreHoriz, "Mostrar controles") } }
        
        state.drawing.active?.let { DrawingContextBar(it, viewModel::cancelDrawing, Modifier.align(Alignment.BottomCenter).padding(bottom = if (state.modoColetaAtivo) 220.dp else 82.dp)) }
        state.editing.active?.let { EditingContextBar(it, viewModel::cancelEditing, Modifier.align(Alignment.BottomCenter).padding(bottom = if (state.modoColetaAtivo) 220.dp else 82.dp)) }
        state.info.active?.let { InfoContextBar(it, viewModel::cancelInfo, Modifier.align(Alignment.BottomCenter).padding(bottom = if (state.modoColetaAtivo) 220.dp else 82.dp)) }
        
        Column(Modifier.align(Alignment.BottomCenter)) {
            // Painel de Coleta (Foto 1, 2, 4)
            AnimatedVisibility(state.modoColetaAtivo) {
                CollectionPanel(state, viewModel)
            }
            if (!state.fullscreen) BottomModules(viewModel::openMenu, viewModel::hideControls, Modifier)
        }

        state.menu?.let { menu -> ModalBottomSheet(onDismissRequest = viewModel::closeDataMenu, sheetState = sheet) { if (menu == CampoMenu.DADO) DataPanel(state, viewModel, projectSummary, lastBackup, onDataAction, ::notify) else GeneralMenuSheet(menu, viewModel, ::navigate) { viewModel.toggleModoColeta(); viewModel.closeDataMenu() } } }
    }
}

private fun layerCaption(layers: FieldLayerVisibility): String { val visible = FieldLayer.entries.filter(layers::isVisible).joinToString { it.label }; return if (visible.isBlank()) "Nenhuma camada visível." else "Visível agora: $visible" }

@Composable private fun InstrumentStatusBar(state: CampoMapUiState, onBack: () -> Unit) = Surface(
    Modifier.fillMaxWidth(), 
    color = MaterialTheme.colorScheme.surface.copy(alpha = .98f),
    tonalElevation = 4.dp
) {
    val gnss = state.gnss
    val solucao = gnss?.solucao ?: com.example.topografia.EstadoSolucaoGnss.SEM_SOLUCAO
    val corStatus = when(solucao) {
        com.example.topografia.EstadoSolucaoGnss.RTK_FIX -> androidx.compose.ui.graphics.Color(0xFF2E7D32)
        com.example.topografia.EstadoSolucaoGnss.RTK_FLOAT -> androidx.compose.ui.graphics.Color(0xFFF97316)
        else -> androidx.compose.ui.graphics.Color(0xFFC62828)
    }

    Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, "Voltar", tint = MaterialTheme.colorScheme.primary) }
            Column {
                MetricItem("H ${gnss?.precisaoHorizontalMetros?.let { "%.3fm".format(it) } ?: "0.000m"}")
                MetricItem("V ${gnss?.precisaoVerticalMetros?.let { "%.3fm".format(it) } ?: "0.000m"}")
            }
        }
        
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Surface(shape = androidx.compose.foundation.shape.CircleShape, color = corStatus, modifier = Modifier.size(16.dp)) {}
            Text(solucao.rotulo.uppercase(), fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = corStatus)
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(horizontalAlignment = Alignment.End) {
                MetricItem("GDOP")
                MetricItem(gnss?.pdop?.let { "%.2f".format(it) } ?: "0.00")
            }
            Icon(Icons.Outlined.SettingsInputAntenna, null, Modifier.size(28.dp), tint = if (state.estadoConexao == EstadoConexaoBluetooth.CONECTADO) androidx.compose.ui.graphics.Color(0xFF3B82F6) else MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable private fun MetricItem(text: String) = Text(text, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, maxLines = 1)

@Composable private fun CollectionPanel(state: CampoMapUiState, viewModel: FieldMapViewModel) = Surface(
    Modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 8.dp,
    shadowElevation = 12.dp
) {
    val context = LocalContext.current
    Column(Modifier.padding(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Campo PONTO (Editável)
            Surface(Modifier.weight(1.5f).height(64.dp), color = androidx.compose.ui.graphics.Color(0xFFD97706), shape = MaterialTheme.shapes.small) {
                Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Ponto", color = androidx.compose.ui.graphics.Color.White, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = state.pontoOverride.ifEmpty { state.proximoPonto.toString() },
                        onValueChange = viewModel::setPontoOverride,
                        textStyle = androidx.compose.ui.text.TextStyle(color = androidx.compose.ui.graphics.Color(0xFF4ADE80), fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                        modifier = Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.2f), MaterialTheme.shapes.extraSmall).padding(horizontal = 6.dp),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                    )
                }
            }
            // Altura H (Bastão - Editável)
            Surface(Modifier.weight(1f).height(64.dp), color = androidx.compose.ui.graphics.Color(0xFF1E293B), border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f)), shape = MaterialTheme.shapes.small) {
                Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Straighten, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    BasicTextField(
                        value = state.alturaBastao,
                        onValueChange = viewModel::setAlturaBastao,
                        textStyle = androidx.compose.ui.text.TextStyle(color = androidx.compose.ui.graphics.Color.White, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                    )
                }
            }
        }
        
        var menuCodigosExpandido by remember { mutableStateOf(false) }
        val codigosBiblioteca: List<String> = remember { GerenciadorDados.obterBibliotecaCodigos(context) }

        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                OutlinedTextField(
                    value = state.codigoAtual,
                    onValueChange = viewModel::setCodigo,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Código") },
                    placeholder = { Text("Selecione ou digite") },
                    singleLine = true,
                    trailingIcon = { 
                        IconButton(onClick = { menuCodigosExpandido = true }) {
                            Icon(Icons.Outlined.ArrowDropDown, null)
                        }
                    }
                )
                DropdownMenu(
                    expanded = menuCodigosExpandido,
                    onDismissRequest = { menuCodigosExpandido = false },
                    modifier = Modifier.fillMaxWidth(0.8f)
                ) {
                    codigosBiblioteca.forEach { cod ->
                        DropdownMenuItem(
                            text = { Text(cod) },
                            onClick = { 
                                viewModel.setCodigo(cod)
                                menuCodigosExpandido = false 
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("EDITAR BIBLIOTECA…") },
                        onClick = { 
                            context.startActivity(Intent(context, ListaCodigosActivity::class.java))
                            menuCodigosExpandido = false
                        }
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val btnMod = Modifier.weight(1f).height(52.dp)
            OutlinedButton(onClick = viewModel::toggleModoColeta, modifier = btnMod, shape = MaterialTheme.shapes.small) { Text("FECHAR", fontSize = 11.sp) }
            OutlinedButton(onClick = {
                context.startActivity(Intent(context, ListaCodigosActivity::class.java))
            }, modifier = btnMod, shape = MaterialTheme.shapes.small) { Text("FERRAM.", fontSize = 11.sp) }
            Button(onClick = {}, modifier = btnMod, shape = MaterialTheme.shapes.small, colors = ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF334155))) { Text("MEDIÇÃO", fontSize = 11.sp) }
            Button(
                onClick = { 
                    viewModel.salvarPonto(
                        context = context,
                        onSucesso = { Toast.makeText(context, "Ponto P${it.numeroPonto} salvo!", Toast.LENGTH_SHORT).show() },
                        onErro = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                    )
                }, 
                modifier = btnMod, 
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF1E293B))
            ) { Text("MEDIR-SALVAR", fontSize = 10.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        }
    }
}
@Composable private fun MapButton(icon: ImageVector, description: String, action: () -> Unit) = FloatingActionButton(onClick = action, modifier = Modifier.size(52.dp), containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .94f)) { Icon(icon, description) }
@Composable private fun BottomModules(select: (CampoMenu) -> Unit, hide: () -> Unit, modifier: Modifier) = Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface.copy(alpha = .98f), tonalElevation = 8.dp) { Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { CampoMenu.entries.filter { it != CampoMenu.PONTOS }.forEach { item -> FilledTonalButton(onClick = { select(item) }, modifier = Modifier.weight(1f).height(60.dp), contentPadding = PaddingValues(horizontal = 3.dp)) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) { Icon(item.icon, null, Modifier.size(22.dp)); Text(if (item == CampoMenu.INFORMACOES) "Info" else item.label, fontSize = 10.sp, maxLines = 1, softWrap = false) } } }; IconButton(onClick = hide, modifier = Modifier.size(42.dp)) { Icon(Icons.Outlined.VisibilityOff, "Ocultar barras") } } }
@Composable private fun DrawingContextBar(tool: DrawingTool, cancel: () -> Unit, modifier: Modifier) = Surface(modifier, shape = MaterialTheme.shapes.large, tonalElevation = 6.dp) { Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Text("${tool.label.uppercase()} ATIVA", style = MaterialTheme.typography.labelLarge); Spacer(Modifier.width(10.dp)); Text("Toque no mapa para informar vértices", fontSize = 11.sp); TextButton(onClick = cancel) { Text("Cancelar") } } }
@Composable private fun EditingContextBar(tool: EditTool, cancel: () -> Unit, modifier: Modifier) = Surface(modifier, shape = MaterialTheme.shapes.large, tonalElevation = 6.dp) { Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Text("${tool.label.uppercase()} ATIVO", style = MaterialTheme.typography.labelLarge); Spacer(Modifier.width(10.dp)); Text("Selecione uma entidade no mapa", fontSize = 11.sp); TextButton(onClick = cancel) { Text("Cancelar") } } }
@Composable private fun InfoContextBar(tool: InfoTool, cancel: () -> Unit, modifier: Modifier) = Surface(modifier, shape = MaterialTheme.shapes.large, tonalElevation = 6.dp) { Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Outlined.Info, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("${tool.label.uppercase()} · SOMENTE LEITURA", style = MaterialTheme.typography.labelLarge); TextButton(onClick = cancel) { Text("Fechar") } } }

private data class DataTile(val title: String, val icon: ImageVector, val action: FieldMapDataAction? = null, val panel: FieldMapPanel? = null)
@Composable private fun DataPanel(state: CampoMapUiState, viewModel: FieldMapViewModel, project: FieldMapProjectSummary?, lastBackup: String, action: (FieldMapDataAction) -> String, notify: (String) -> Unit) = when (state.panel) {
    FieldMapPanel.ROOT -> { val tiles = listOf(DataTile("Configurações", Icons.Outlined.Settings, FieldMapDataAction.OpenSettings), DataTile("Camadas", Icons.Outlined.Layers, panel = FieldMapPanel.LAYERS), DataTile("Importar DXF", Icons.Outlined.FileOpen, FieldMapDataAction.ImportDxf), DataTile("Exportar DXF", Icons.Outlined.UploadFile, FieldMapDataAction.ExportDxf), DataTile("Documentos", Icons.Outlined.AttachFile, FieldMapDataAction.OpenDocuments), DataTile("Mapas offline", Icons.Outlined.DownloadForOffline, FieldMapDataAction.OpenOfflineMaps), DataTile("Projeto", Icons.Outlined.FolderOpen, panel = FieldMapPanel.PROJECT), DataTile("Backup", Icons.Outlined.Backup, panel = FieldMapPanel.BACKUP)); Column(Modifier.fillMaxWidth().padding(20.dp)) { Text("Dado", style = MaterialTheme.typography.titleLarge); Text("Central de dados do campo", color = MaterialTheme.colorScheme.onSurfaceVariant); LazyVerticalGrid(columns = GridCells.Adaptive(140.dp), modifier = Modifier.heightIn(max = 440.dp).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(tiles) { tile -> ElevatedButton(onClick = { tile.panel?.let(viewModel::openPanel) ?: tile.action?.let { notify(action(it)) } }, modifier = Modifier.height(84.dp), contentPadding = PaddingValues(8.dp)) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(tile.icon, null); Text(tile.title, fontSize = 12.sp, maxLines = 2) } } } } } }
    FieldMapPanel.LAYERS -> LayersPanel(state.layers, viewModel)
    FieldMapPanel.PROJECT -> ProjectPanel(project, viewModel::backToDataMenu)
    FieldMapPanel.BACKUP -> BackupPanel(lastBackup, viewModel::backToDataMenu) { notify(action(FieldMapDataAction.CreateLocalBackup)) }
}
@Composable private fun PanelHeader(title: String, onBack: () -> Unit) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, "Voltar ao menu Dado") }; Text(title, style = MaterialTheme.typography.titleLarge) }
@Composable private fun LayersPanel(layers: FieldLayerVisibility, viewModel: FieldMapViewModel) = Column(Modifier.fillMaxWidth().heightIn(max = 620.dp).padding(16.dp)) { PanelHeader("Camadas", viewModel::backToDataMenu); Text("A visibilidade é aplicada imediatamente ao mapa.", color = MaterialTheme.colorScheme.onSurfaceVariant); Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { AssistChip(onClick = viewModel::showAllLayers, label = { Text("Mostrar tudo") }); AssistChip(onClick = viewModel::hideAllLayers, label = { Text("Ocultar tudo") }); AssistChip(onClick = viewModel::applyFieldPreset, label = { Text("Padrão de campo") }) }; LazyVerticalGrid(columns = GridCells.Adaptive(170.dp), verticalArrangement = Arrangement.spacedBy(2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(FieldLayer.entries.toList()) { layer -> Row(verticalAlignment = Alignment.CenterVertically) { Switch(checked = layers.isVisible(layer), onCheckedChange = { viewModel.setLayer(layer, it) }); Text(layer.label, modifier = Modifier.padding(start = 6.dp), fontSize = 13.sp) } } } }
@Composable private fun ProjectPanel(project: FieldMapProjectSummary?, back: () -> Unit) = Column(Modifier.fillMaxWidth().padding(16.dp)) { PanelHeader("Projeto", back); if (project == null) Text("Nenhuma obra está selecionada.") else listOf("Obra" to project.name, "Sistema" to project.coordinateSystem, "Datum" to project.datum, "Fuso" to project.zone, "Unidade" to project.unit, "Pontos" to project.pointCount.toString(), "Arquivos associados" to project.associatedFiles.toString(), "Última alteração" to project.lastUpdated).forEach { (name, value) -> ListItem(headlineContent = { Text(name) }, supportingContent = { Text(value) }) } }
@Composable private fun BackupPanel(lastBackup: String, back: () -> Unit, create: () -> Unit) = Column(Modifier.fillMaxWidth().padding(16.dp)) { PanelHeader("Backup / sincronização", back); Text("Último backup: $lastBackup", modifier = Modifier.padding(vertical = 12.dp)); Button(onClick = create, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Backup, null); Spacer(Modifier.width(8.dp)); Text("Criar backup local") }; Text("A sincronização em nuvem será integrada quando houver um serviço configurado.", modifier = Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
private fun toolIcon(name: String): ImageVector = when (name) { "Linha" -> Icons.Outlined.HorizontalRule; "Polilinha" -> Icons.Outlined.Polyline; "Arco" -> Icons.Outlined.Crop169; "Círculo" -> Icons.Outlined.Circle; "Texto" -> Icons.Outlined.TextFields; "Offset" -> Icons.Outlined.SwapHoriz; "Medir" -> Icons.Outlined.Straighten; "Área" -> Icons.Outlined.SquareFoot; "Dividir" -> Icons.Outlined.CallSplit; "Estender" -> Icons.Outlined.OpenInFull; "Explodir" -> Icons.Outlined.Flare; "Ponto gráfico" -> Icons.Outlined.LocationOn; "Selecionar" -> Icons.Outlined.NearMe; "Mover" -> Icons.Outlined.OpenWith; "Copiar" -> Icons.Outlined.ContentCopy; "Apagar" -> Icons.Outlined.DeleteOutline; "Rotacionar" -> Icons.Outlined.RotateRight; "Escalar" -> Icons.Outlined.ZoomOutMap; "Aparar" -> Icons.Outlined.ContentCut; "Editar vértice" -> Icons.Outlined.Edit; "Propriedades" -> Icons.Outlined.Tune; "Juntar" -> Icons.Outlined.JoinInner; else -> Icons.Outlined.Undo }
@Composable private fun GeneralMenuSheet(menu: CampoMenu, viewModel: FieldMapViewModel, navigate: (CampoDestino) -> Unit, onCollect: () -> Unit) {
    val context = LocalContext.current
    if (menu == CampoMenu.PONTOS) {
        val actions = listOf("Coletar", "Ponto manual", "Lista", "Códigos", "Implantar", "Reocupar", "Coleta contínua", "Média", "Altura antena", "Qualidade GNSS", "Importar pontos", "Exportar pontos")
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text("Pontos", style = MaterialTheme.typography.titleLarge)
            Text("Coleta e gestão de pontos da obra", color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyVerticalGrid(columns = GridCells.Adaptive(112.dp), modifier = Modifier.heightIn(max = 430.dp).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(actions) { name ->
                    ElevatedButton(
                        onClick = {
                            when (name) {
                                "Coletar" -> onCollect()
                                "Ponto manual" -> {
                                    viewModel.setMostrarDialogoPontoManual(true)
                                    viewModel.closeDataMenu()
                                }
                                "Lista" -> {
                                    viewModel.setMostrarDialogoListaPontos(true)
                                    viewModel.closeDataMenu()
                                }
                                "Códigos" -> {
                                    context.startActivity(Intent(context, ListaCodigosActivity::class.java))
                                    viewModel.closeDataMenu()
                                }
                                else -> navigate(CampoDestino.Placeholder(name))
                            }
                        },
                        modifier = Modifier.height(78.dp),
                        contentPadding = PaddingValues(5.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(if (name == "Coletar") Icons.Outlined.GpsFixed else if (name == "Ponto manual") Icons.Outlined.EditLocation else if (name == "Lista") Icons.Outlined.FormatListNumbered else Icons.Outlined.LocationOn, null)
                            Text(name, fontSize = 12.sp, maxLines = 2)
                        }
                    }
                }
            }
        }
    } else {
val tools: List<String> = when(menu) { CampoMenu.DESENHO -> DrawingTool.entries.map { it.label }; CampoMenu.EDITAR -> EditTool.entries.map { it.label }; CampoMenu.INFORMACOES -> InfoTool.entries.map { it.label }; else -> emptyList() }; if (tools.isNotEmpty()) { Column(Modifier.fillMaxWidth().padding(20.dp)) { Text(menu.label, style = MaterialTheme.typography.titleLarge); Text(when(menu) { CampoMenu.DESENHO -> "Ferramentas CAD de campo"; CampoMenu.EDITAR -> "Edição segura de entidades"; else -> "Consulta segura · não altera dados" }, color = MaterialTheme.colorScheme.onSurfaceVariant); LazyVerticalGrid(columns = GridCells.Adaptive(112.dp), modifier = Modifier.heightIn(max = 430.dp).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { items(tools) { name -> ElevatedButton(onClick = { when(menu) { CampoMenu.DESENHO -> viewModel.startDrawing(DrawingTool.entries.first { it.label == name }); CampoMenu.EDITAR -> viewModel.startEditing(EditTool.entries.first { it.label == name }); else -> viewModel.startInfo(InfoTool.entries.first { it.label == name }) } }, modifier = Modifier.height(78.dp), contentPadding = PaddingValues(5.dp), colors = ButtonDefaults.elevatedButtonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) { Icon(if(menu == CampoMenu.INFORMACOES) Icons.Outlined.Info else toolIcon(name), null, Modifier.size(22.dp)); Text(name, fontSize = 12.sp, maxLines = 2) } } } } } } } }

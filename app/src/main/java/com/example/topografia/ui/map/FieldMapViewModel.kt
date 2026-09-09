package com.example.topografia.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.topografia.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface FieldMapAction {
    data object CentralizarGps : FieldMapAction
    data class Zoom(val delta: Float) : FieldMapAction
    data object MostrarMenuContexto : FieldMapAction
    data object IniciarMedicao : FieldMapAction
}

/** Preparado para navegação/estado integrado com GNSS e gestão de obra. */
class FieldMapViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(CampoMapUiState())
    val state = mutableState.asStateFlow()
    
    private val _actions = MutableSharedFlow<FieldMapAction>()
    val actions: SharedFlow<FieldMapAction> = _actions.asSharedFlow()
    
    private val probeRover = GnssBluetoothProbe()
    private var obraAtiva: Obra? = null

    fun emitAction(action: FieldMapAction) {
        viewModelScope.launch { _actions.emit(action) }
    }

    fun centralizarGps() = emitAction(FieldMapAction.CentralizarGps)
    fun zoomIn() = emitAction(FieldMapAction.Zoom(1f))
    fun zoomOut() = emitAction(FieldMapAction.Zoom(-1f))
    fun iniciarMedicao() = emitAction(FieldMapAction.IniciarMedicao)
    fun abrirMenuContexto() = emitAction(FieldMapAction.MostrarMenuContexto)

    fun configurarObra(context: android.content.Context, obra: Obra) {
        obraAtiva = obra
        val prefs = context.getSharedPreferences("COLETA_OPERACIONAL", android.content.Context.MODE_PRIVATE)
        val op = prefs.getString("ULTIMO_OPERADOR", "") ?: ""
        update { it.copy(proximoPonto = obra.proximoNumeroPontoColetado(), operador = op) }
    }

    fun conectarRover(mac: String) {
        probeRover.conectarObservacoes(mac, 
            onObservacao = { obs ->
                update { it.copy(gnss = obs) }
            },
            onEstado = { estado, detalhe ->
                update { it.copy(estadoConexao = estado) }
            }
        )
    }

    override fun onCleared() {
        probeRover.desconectar()
        super.onCleared()
    }

    fun openMenu(menu: CampoMenu?) = update { it.copy(menu = menu, panel = FieldMapPanel.ROOT) }
    fun openPanel(panel: FieldMapPanel) = update { it.copy(panel = panel) }
    fun backToDataMenu() = update { it.copy(panel = FieldMapPanel.ROOT) }
    fun closeDataMenu() = update { it.copy(menu = null, panel = FieldMapPanel.ROOT) }
    fun hideControls() = update { it.copy(controlsVisible = false) }
    fun showControls() = update { it.copy(controlsVisible = true, fullscreen = false) }
    fun toggleNorth() = update { it.copy(northUp = !it.northUp) }
    fun toggleFullscreen() = update { it.copy(fullscreen = !it.fullscreen) }
    fun setMostrarDialogoPontoManual(show: Boolean) = update { it.copy(mostrarDialogoPontoManual = show) }
    fun setMostrarDialogoListaPontos(show: Boolean) = update { it.copy(mostrarDialogoListaPontos = show) }
    fun setLayer(layer: FieldLayer, visible: Boolean) = update { state -> state.copy(layers = state.layers.copy(values = state.layers.values + (layer to visible))) }
    fun showAllLayers() = update { it.copy(layers = FieldLayerVisibility(FieldLayer.entries.associateWith { true })) }
    fun hideAllLayers() = update { it.copy(layers = FieldLayerVisibility(FieldLayer.entries.associateWith { false })) }
    fun applyFieldPreset() = update { it.copy(layers = FieldLayerVisibility(FieldLayerVisibility.fieldPreset())) }
    fun startDrawing(tool: DrawingTool) = update { it.copy(menu = null, drawing = DrawingToolState(active = tool)) }
    fun cancelDrawing() = update { it.copy(drawing = DrawingToolState()) }
    
    fun addDrawingVertex(lat: Double, lon: Double) {
        val obra = obraAtiva ?: return
        val sistema = obra.configuracaoRtk.sistema
        val utm = TransformaUTM.converterParaUtm(lat, lon, sistema.fusoUtm, sistema.datum.name)
        val vertex = DrawingCoordinate(utm.norte, utm.este, lat = lat, lon = lon)
        update { it.copy(drawing = it.drawing.copy(vertices = it.drawing.vertices + vertex)) }
    }

    fun undoLastVertex() = update { 
        if (it.drawing.vertices.isEmpty()) it 
        else it.copy(drawing = it.drawing.copy(vertices = it.drawing.vertices.dropLast(1)))
    }

    fun clearDrawing() = update { it.copy(drawing = it.drawing.copy(vertices = emptyList())) }

    fun startEditing(tool: EditTool) = update { it.copy(menu = null, editing = EditToolState(active = tool)) }
    fun cancelEditing() = update { it.copy(editing = EditToolState()) }
    fun startInfo(tool: InfoTool) = update { it.copy(menu = null, info = InfoToolState(active = tool)) }
    fun cancelInfo() = update { it.copy(info = InfoToolState()) }

    // Comandos de Coleta
    fun toggleModoColeta() = update { it.copy(modoColetaAtivo = !it.modoColetaAtivo) }
    fun setCodigo(codigo: String) = update { it.copy(codigoAtual = codigo) }
    fun setAlturaBastao(altura: String) = update { it.copy(alturaBastao = altura) }
    fun setOperador(nome: String) = update { it.copy(operador = nome) }
    fun setPontoOverride(num: String) = update { it.copy(pontoOverride = num) }

    fun salvarPonto(context: android.content.Context, onSucesso: (PontoColetado) -> Unit, onErro: (String) -> Unit) {
        val obra = obraAtiva ?: return onErro("Nenhuma obra ativa.")
        val st = state.value
        val gnss = st.gnss ?: return onErro("Aguardando posição GNSS.")
        PreparacaoSessaoRtkValidacao.validarParaColeta(obra.configuracaoRtk)?.let { return onErro(it) }
        val lat = gnss.latitude
        val lon = gnss.longitude
        val alt = gnss.altitude
        if (lat == null || lon == null || alt == null || !lat.isFinite() || !lon.isFinite() ||
            !alt.isFinite() || lat !in -80.0..84.0 || lon !in -180.0..180.0) {
            return onErro("Posição GNSS incompleta ou inválida.")
        }
        
        if (st.operador.isBlank()) return onErro("Informe o operador no campo da coleta.")
        
        val hBastao = st.alturaBastao.replace(',', '.').toDoubleOrNull() ?: return onErro("Altura do bastão inválida.")
        val numeroPonto = if (st.pontoOverride.isBlank()) st.proximoPonto else st.pontoOverride.toIntOrNull()
        ColetaDadosValidacao.validarNumeroPonto(numeroPonto, obra.pontosColetados.map { it.numeroPonto })?.let { return onErro(it) }

        val sistema = obra.configuracaoRtk.sistema
        val utm = TransformaUTM.converterParaUtm(lat, lon, sistema.fusoUtm, sistema.datum.name)
        val coordenada = CoordenadaColetaDados(utm.norte, utm.este, alt)
        
        val erroForm = ColetaDadosValidacao.validarFormulario(st.codigoAtual, hBastao, st.operador)
        if (erroForm != null) return onErro(erroForm)

        ColetaDadosValidacao.validarManual(coordenada)?.let { return onErro(it) }
        val tolerancias = GerenciadorDados.obterTolerancias(context)
        val avaliacao = AvaliadorQualidadeColeta.avaliar(
            FontePosicaoColeta.ROVER_PASSIVO, coordenada, gnss,
            CriterioQualidadeColeta(true, tolerancias.verificarPrecisao, tolerancias.limiteH,
                tolerancias.limiteV, tolerancias.verificarGdop, tolerancias.limiteGdop)
        )
        if (!avaliacao.podeSalvarDireto) return onErro(avaliacao.resumo)
        val ponto = ColetaDadosValidacao.criarPonto(
            obra = obra,
            coordenada = coordenada,
            codigo = st.codigoAtual,
            camada = "GERAL",
            observacao = "",
            origemManual = false,
            alturaAntenaMetros = hBastao,
            operador = st.operador,
            equipamento = obra.configuracaoRtk.receptorRover?.nome ?: "Rover",
            observacaoGnss = gnss
        ).copy(numeroPonto = numeroPonto!!)
        
        obra.pontosColetados.add(ponto)
        if (GerenciadorArquivosObra.salvarObra(context, obra)) {
            SessaoSIG.projetoAtivo = obra
            context.getSharedPreferences("COLETA_OPERACIONAL", android.content.Context.MODE_PRIVATE)
                .edit().putString("ULTIMO_OPERADOR", st.operador.trim()).apply()
            VozAssistente.falar("Ponto ${ponto.numeroPonto} coletado.")
            update { it.copy(
                proximoPonto = obra.proximoNumeroPontoColetado(),
                pontoOverride = "" 
            ) }
            onSucesso(ponto)
        } else {
            obra.pontosColetados.remove(ponto)
            onErro("Falha ao salvar a obra.")
        }
    }

    fun salvarPontoManual(
        context: android.content.Context,
        numero: Int,
        norte: Double,
        este: Double,
        cota: Double,
        codigo: String,
        obs: String,
        onSucesso: (PontoColetado) -> Unit,
        onErro: (String) -> Unit
    ) {
        val obra = obraAtiva ?: return onErro("Nenhuma obra ativa.")
        
        ColetaDadosValidacao.validarNumeroPonto(numero, obra.pontosColetados.map { it.numeroPonto })?.let { return onErro(it) }
        val coordenada = CoordenadaColetaDados(norte, este, cota)
        ColetaDadosValidacao.validarManual(coordenada)?.let { return onErro(it) }
        
        val ponto = ColetaDadosValidacao.criarPonto(
            obra = obra,
            coordenada = coordenada,
            codigo = codigo,
            camada = "GERAL",
            observacao = obs,
            origemManual = true,
            operador = state.value.operador,
            equipamento = "MANUAL"
        ).copy(numeroPonto = numero)

        obra.pontosColetados.add(ponto)
        if (GerenciadorArquivosObra.salvarObra(context, obra)) {
            SessaoSIG.projetoAtivo = obra
            VozAssistente.falar("Ponto manual $numero salvo.")
            update { it.copy(
                proximoPonto = obra.proximoNumeroPontoColetado(),
                mostrarDialogoPontoManual = false
            ) }
            onSucesso(ponto)
        } else {
            obra.pontosColetados.remove(ponto)
            onErro("Falha ao salvar a obra.")
        }
    }

    fun importarShp(context: android.content.Context, uri: android.net.Uri, onSucesso: (Int) -> Unit, onErro: (String) -> Unit) {
        val obra = obraAtiva ?: return onErro("Nenhuma obra ativa.")
        val sistema = obra.configuracaoRtk.sistema
        val entidades = SpatialImportHelper.carregarShapefileNativo(context, uri, sistema.fusoUtm, sistema.datum.name)
        
        if (entidades.isEmpty()) return onErro("Falha na leitura ou arquivo vazio. Verifique se o CRS é compatível.")
        
        obra.entidadesSig.addAll(entidades)
        if (GerenciadorArquivosObra.salvarObra(context, obra)) {
            SessaoSIG.projetoAtivo = obra
            onSucesso(entidades.size)
        } else {
            obra.entidadesSig.removeAll(entidades.toSet())
            onErro("Erro ao persistir importação.")
        }
    }

    fun importarZipShp(context: android.content.Context, uri: android.net.Uri, onSucesso: (Int) -> Unit, onErro: (String) -> Unit) {
        val obra = obraAtiva ?: return onErro("Nenhuma obra ativa.")
        val sistema = obra.configuracaoRtk.sistema
        val entidades = SpatialImportHelper.importarShapefileZip(context, uri, sistema.fusoUtm, sistema.datum.name)
        
        if (entidades.isEmpty()) return onErro("ZIP inválido ou sem Shapefile compatível.")
        
        obra.entidadesSig.addAll(entidades)
        if (GerenciadorArquivosObra.salvarObra(context, obra)) {
            SessaoSIG.projetoAtivo = obra
            onSucesso(entidades.size)
        } else {
            obra.entidadesSig.removeAll(entidades.toSet())
            onErro("Erro ao persistir importação.")
        }
    }

    private fun update(reducer: (CampoMapUiState) -> CampoMapUiState) { mutableState.value = reducer(mutableState.value) }
}

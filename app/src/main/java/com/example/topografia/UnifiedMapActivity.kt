package com.example.topografia

import android.os.Bundle
import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import com.example.topografia.ui.designsystem.TopoFieldTheme
import com.example.topografia.ui.map.UnifiedMapScreen
import com.google.android.gms.maps.model.LatLng

class UnifiedMapActivity : ComponentActivity() {
    companion object {
        const val EXTRA_MODULO = "extra_modulo"
    }

    private var solucao by mutableStateOf(EstadoSolucaoGnss.SEM_SOLUCAO)
    private var precisaoH by mutableDoubleStateOf(0.0)
    private var precisaoV by mutableDoubleStateOf(0.0)
    private var gdop by mutableDoubleStateOf(0.0)
    private var satelites by mutableIntStateOf(0)
    private var codigoAtual by mutableStateOf("")
    private var alturaBastao by mutableStateOf("1.800")
    private var roverPosition by mutableStateOf<LatLng?>(null)
    private var ultimaObservacao by mutableStateOf<ObservacaoGnss?>(null)
    private var revisaoPontos by mutableIntStateOf(0)
    private val observadorSessao = SessaoLevantamentoGnss.Observador { estado ->
        runOnUiThread { aplicarObservacao(estado.observacao) }
    }

    private val selecionarCodigo = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.getStringExtra(ListaCodigosActivity.EXTRA_CODIGO_SELECIONADO)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { codigoAtual = it }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val moduloNome = intent.getStringExtra(EXTRA_MODULO)
        val modulo = ModuloOperacional.values().find { it.name == moduloNome } ?: ModuloOperacional.TOPOGRAFIA
        val obraAtiva = SessaoSIG.projetoAtivo
        val obraNome = obraAtiva?.nome ?: "Sem Projeto Ativo"

        // A Activity observa a sessão existente; não cria uma conexão paralela.
        obraAtiva?.configuracaoRtk?.receptorRover?.macBluetooth?.let { mac ->
            if (mac.isNotBlank()) {
                SessaoLevantamentoGnss.conectarRover(mac)
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finalizar()
            }
        })

        setContent {
            @Suppress("UNUSED_EXPRESSION") revisaoPontos
            TopoFieldTheme {
                UnifiedMapScreen(
                    modulo = modulo,
                    projectName = obraNome,
                    solucao = solucao,
                    precisaoH = precisaoH,
                    precisaoV = precisaoV,
                    gdop = gdop,
                    satelites = satelites,
                    codigoAtual = codigoAtual,
                    alturaBastao = alturaBastao,
                    onCodigoChange = { codigoAtual = it },
                    onAlturaBastaoChange = { alturaBastao = it },
                    roverPosition = roverPosition,
                    onBack = { finalizar() },
                    pontoAtual = obraAtiva?.proximoNumeroPontoColetado() ?: 0,
                    pontos = pontosDaObra(obraAtiva),
                    onTools = { abrirFerramentas() },
                    onMeasurement = { coletarPontoAtual() },
                    onSigCollect = { coletarPontoAtual() },
                    onSigCodes = { abrirListaCodigos() },
                    onSigAttributes = { abrirColetaSig() }
                )
            }
        }
    }

    private fun aplicarObservacao(observacao: ObservacaoGnss?) {
        if (observacao == null) return
        ultimaObservacao = observacao
        solucao = observacao.solucao
        precisaoH = observacao.precisaoHorizontalMetros ?: observacao.hdop ?: 0.0
        precisaoV = observacao.precisaoVerticalMetros ?: observacao.vdop ?: 0.0
        gdop = observacao.pdop ?: 0.0
        satelites = observacao.satelites ?: 0
        val lat = observacao.latitude
        val lon = observacao.longitude
        if (lat?.isFinite() == true && lon?.isFinite() == true) roverPosition = LatLng(lat, lon)
    }

    private fun abrirListaCodigos() {
        selecionarCodigo.launch(
            Intent(this, ListaCodigosActivity::class.java)
                .putExtra(ListaCodigosActivity.EXTRA_MODO_SELECAO, true)
        )
    }

    private fun finalizar() {
        finish()
    }

    override fun onStart() {
        super.onStart()
        SessaoLevantamentoGnss.observar(observadorSessao)
    }

    override fun onStop() {
        SessaoLevantamentoGnss.removerObservador(observadorSessao)
        super.onStop()
    }

    private fun pontosDaObra(obra: Obra?): List<Pair<String, com.google.android.gms.maps.model.LatLng>> {
        if (obra == null) return emptyList()
        val sistema = obra.configuracaoRtk.sistema
        return obra.pontosColetados.mapNotNull { ponto ->
            runCatching {
                val pos = TransformaUTM.converterParaGeografica(ponto.norte, ponto.este, sistema.fusoUtm, sistema.hemisferio, sistema.datum.name)
                "P${ponto.numeroPonto}" to com.google.android.gms.maps.model.LatLng(pos.latitude, pos.longitude)
            }.getOrNull()
        } + obra.pontos.mapNotNull { ponto ->
            runCatching {
                val pos = TransformaUTM.converterParaGeografica(ponto.norte, ponto.este, sistema.fusoUtm, sistema.hemisferio, sistema.datum.name)
                ponto.name to com.google.android.gms.maps.model.LatLng(pos.latitude, pos.longitude)
            }.getOrNull()
        }
    }

    private fun abrirFerramentas() {
        android.app.AlertDialog.Builder(this).setTitle("Ferramentas do mapa")
            .setItems(arrayOf("Projetos e importação", "Caderneta", "Visor offline", "Base / Rover", "Configurações")) { _, indice ->
                val destino = when (indice) {
                    0 -> SigActivity::class.java
                    1 -> CadernetaObraActivity::class.java
                    2 -> VisorOfflineActivity::class.java
                    3 -> ConfiguracaoBaseRoverActivity::class.java
                    else -> SettingsActivity::class.java
                }
                startActivity(Intent(this, destino).putExtra("abrir_projetos", true)
                    .putExtra("OBRA_ID", SessaoSIG.projetoAtivo?.id ?: -1L))
            }.setNegativeButton("Fechar", null).show()
    }

    private fun coletarPontoAtual() {
        val obra = SessaoSIG.projetoAtivo ?: return aviso("Abra uma obra antes de coletar.")
        val observacao = ultimaObservacao ?: return aviso("Aguardando uma época NMEA válida do Rover.")
        if (observacao.solucao != EstadoSolucaoGnss.RTK_FIX || observacao.qualidadeGga != 4) {
            return aviso("Coleta bloqueada: Rover sem RTK FIX.")
        }
        if (!observacao.possuiPosicaoGeografica()) return aviso("A época NMEA não contém posição válida.")
        val altura = alturaBastao.replace(',', '.').toDoubleOrNull()
        ColetaDadosValidacao.validarFormulario(codigoAtual, altura, "Operador de campo")?.let { return aviso(it) }
        val sistema = obra.configuracaoRtk.sistema
        val utm = TransformaUTM.converterParaUtm(observacao.latitude!!, observacao.longitude!!, sistema.fusoUtm, sistema.datum.name)
        val ponto = ColetaDadosValidacao.criarPonto(
            obra = obra,
            coordenada = CoordenadaColetaDados(utm.norte, utm.este, observacao.altitude!!),
            codigo = codigoAtual,
            camada = "LEVANTAMENTO_GNSS",
            observacao = "Coleta no Mapa Operacional",
            origemManual = false,
            alturaAntenaMetros = altura,
            operador = "Operador de campo",
            equipamento = obra.configuracaoRtk.receptorRover?.nome,
            observacaoGnss = observacao
        )
        obra.pontosColetados.add(ponto)
        if (!GerenciadorArquivosObra.salvarObra(this, obra)) {
            obra.pontosColetados.remove(ponto)
            return aviso("Não foi possível salvar o ponto; a caderneta foi preservada.")
        }
        revisaoPontos++
        aviso("P${ponto.numeroPonto} · ${ponto.codigo} salvo com RTK FIX.")
    }

    private fun aviso(texto: String) = Toast.makeText(this, texto, Toast.LENGTH_LONG).show()

    private fun abrirColetaSig() {
        val intent = Intent(this, ColetaSigActivity::class.java)
        SessaoSIG.projetoAtivo?.configuracaoRtk?.receptorRover?.macBluetooth
            ?.takeIf { it.isNotBlank() }
            ?.let { intent.putExtra(ColetaSigActivity.EXTRA_ROVER_MAC, it) }
        startActivity(intent)
    }
}

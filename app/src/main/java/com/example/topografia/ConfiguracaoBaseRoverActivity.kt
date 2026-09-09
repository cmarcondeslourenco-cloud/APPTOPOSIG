package com.example.topografia

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import java.util.Locale

class ConfiguracaoBaseRoverActivity : AppCompatActivity() {
    private lateinit var obra: Obra
    private val probeBase = GnssBluetoothProbe()
    private val probeRover = GnssBluetoothProbe()
    private val estatistica = BaseEstatistica()
    private val monitorBase = Handler(Looper.getMainLooper())
    private val monitorRover = Handler(Looper.getMainLooper())
    private var recebeuEpocaBase = false
    private var recebeuLinhaNmeaRover = false
    private var recebeuGgaRover = false
    private var mediaVisivel: MediaBaseGnssConfirmada? = null
    private var ultimaPersistenciaConferenciaRoverMillis = 0L
    private val observadorSessaoRover = SessaoLevantamentoGnss.Observador { estadoSessao ->
        val observacao = estadoSessao.observacao ?: return@Observador
        val receptor = obra.configuracaoRtk.receptorRover ?: return@Observador
        if (!receptor.macBluetooth.equals(estadoSessao.macRover, ignoreCase = true)) return@Observador
        runOnUiThread { registrarConferenciaRover(receptor.nome, receptor.macBluetooth, observacao) }
    }
    private val avisarSemGgaBase = Runnable {
        if (!recebeuEpocaBase && estatistica.quantidade() == 0) {
            status.text = "BASE conectada por SPP, porém nenhum byte NMEA chegou. Configure a saída NMEA GGA a 1 Hz PARA O Bluetooth SPP usado pelo celular e mantenha esta tela aberta."
        }
    }
    private val avisarSemNmeaRover = Runnable {
        if (!recebeuLinhaNmeaRover) {
            status.text = "ROVER conectado por SPP, porém sem NMEA em 15 s. No controlador, ative NMEA Output do Rover e mantenha apenas este app conectado."
        }
    }

    private lateinit var nomeBase: EditText
    private lateinit var alturaAntena: EditText
    private lateinit var norte: EditText
    private lateinit var este: EditText
    private lateinit var altitude: EditText
    private lateinit var metodo: RadioGroup
    private lateinit var status: TextView
    private lateinit var resumo: TextView
    private lateinit var epocasBase: TextView
    private lateinit var tituloMediaBase: TextView
    private lateinit var mediaNorteBase: TextView
    private lateinit var mediaEsteBase: TextView
    private lateinit var mediaAltitudeBase: TextView
    private lateinit var qualidadeMediaBase: TextView
    private lateinit var spinnerBase: Spinner
    private lateinit var spinnerRover: Spinner
    private lateinit var spinnerDatum: Spinner
    private lateinit var spinnerFuso: Spinner
    private lateinit var spinnerHemisferio: Spinner
    private lateinit var spinnerPerfilBase: Spinner
    private lateinit var spinnerBaseCadastrada: Spinner
    private lateinit var codigoBase: EditText
    private lateinit var registrarBruto: CheckBox
    private lateinit var confirmarControlador: CheckBox
    private lateinit var idBaseRtk: EditText
    private lateinit var confirmarPerfilRadio: CheckBox
    private lateinit var spinnerCanalUhf: Spinner
    private lateinit var spinnerProtocoloBase: Spinner
    private lateinit var spinnerProtocoloRover: Spinner
    private lateinit var modeloAntena: EditText
    private lateinit var modeloRadio: EditText
    private lateinit var mascaraElevacao: EditText
    private lateinit var usarGlonass: CheckBox
    private lateinit var usarBeiDou: CheckBox
    private lateinit var usarGalileo: CheckBox
    private lateinit var usarSbas: CheckBox
    private lateinit var frequenciaPosicao: Spinner
    private lateinit var registrarPosProcessamento: CheckBox
    private lateinit var taxaRegistroPp: Spinner
    private lateinit var tipoArquivoPp: Spinner
    private lateinit var botaoFixarBase: Button
    private lateinit var botaoEntrarColeta: Button

    private data class ItemBaseCadastrada(val base: BaseObraRtk?) {
        override fun toString(): String = base?.let {
            "${it.nomePonto} · ${it.origemCoordenada.rotulo}"
        } ?: "Nova Base / informar coordenadas"
    }

    private val abrirBasesTxt = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(::importarBasesConhecidas)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_configuracao_base_rover)
        val id = intent.getLongExtra(EXTRA_OBRA_ID, -1L)
        obra = GerenciadorArquivosObra.carregarObra(this, id)
            ?: SessaoSIG.listaProjetos.firstOrNull { it.id == id }
            ?: run { finish(); return }
        SessaoSIG.projetoAtivo = obra

        nomeBase = findViewById(R.id.edtNomeBase)
        alturaAntena = findViewById(R.id.edtAlturaAntena)
        norte = findViewById(R.id.edtNorteBase)
        este = findViewById(R.id.edtEsteBase)
        altitude = findViewById(R.id.edtAltitudeBase)
        metodo = findViewById(R.id.rgMetodoBase)
        status = findViewById(R.id.txtStatusConexao)
        resumo = findViewById(R.id.txtResumoBase)
        epocasBase = findViewById(R.id.txtEpocasBase)
        tituloMediaBase = findViewById(R.id.txtTituloMediaBase)
        mediaNorteBase = findViewById(R.id.txtMediaNorteBase)
        mediaEsteBase = findViewById(R.id.txtMediaEsteBase)
        mediaAltitudeBase = findViewById(R.id.txtMediaAltitudeBase)
        qualidadeMediaBase = findViewById(R.id.txtQualidadeMediaBase)
        spinnerBase = findViewById(R.id.spReceptorBase)
        spinnerRover = findViewById(R.id.spReceptorRover)
        spinnerDatum = findViewById(R.id.spDatum)
        spinnerFuso = findViewById(R.id.spFuso)
        spinnerHemisferio = findViewById(R.id.spHemisferio)
        spinnerPerfilBase = findViewById(R.id.spPerfilBase)
        spinnerBaseCadastrada = findViewById(R.id.spBaseCadastrada)
        codigoBase = findViewById(R.id.edtCodigoBase)
        registrarBruto = findViewById(R.id.chkArquivoBruto)
        confirmarControlador = findViewById(R.id.chkConfirmarControlador)
        idBaseRtk = findViewById(R.id.edtIdBaseRtk)
        confirmarPerfilRadio = findViewById(R.id.chkConfirmarPerfilRadio)
        spinnerCanalUhf = findViewById(R.id.spCanalUhf)
        spinnerProtocoloBase = findViewById(R.id.spProtocoloBase)
        spinnerProtocoloRover = findViewById(R.id.spProtocoloRover)
        modeloAntena = findViewById(R.id.edtModeloAntena)
        modeloRadio = findViewById(R.id.edtModeloRadio)
        mascaraElevacao = findViewById(R.id.edtMascaraElevacao)
        usarGlonass = findViewById(R.id.chkGlonass)
        usarBeiDou = findViewById(R.id.chkBeiDou)
        usarGalileo = findViewById(R.id.chkGalileo)
        usarSbas = findViewById(R.id.chkSbas)
        frequenciaPosicao = findViewById(R.id.spFrequenciaPosicao)
        registrarPosProcessamento = findViewById(R.id.chkPosProcessamento)
        taxaRegistroPp = findViewById(R.id.spTaxaRegistroPp)
        tipoArquivoPp = findViewById(R.id.spTipoArquivoPp)
        botaoFixarBase = findViewById(R.id.btnFixarBase)
        botaoEntrarColeta = findViewById(R.id.btnEntrarColeta)

        findViewById<TextView>(R.id.txtTituloObra).text = "OBRA ATIVA · ${obra.nome.uppercase()}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ActivityCompat.checkSelfPermission(this, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.BLUETOOTH_CONNECT), REQUEST_BLUETOOTH)
        }
        configurarSpinners()
        preencherConfiguracaoExistente()
        if (obra.configuracaoRtk.base == null) {
            restaurarConfiguracaoPersistida()
        }
        metodo.setOnCheckedChangeListener { _, _ -> atualizarModo() }
        nomeBase.onFocusChangeListener = View.OnFocusChangeListener { _, comFoco ->
            if (!comFoco) atualizarReferenciaDoMarcoDigitado()
        }
        findViewById<Button>(R.id.btnConectarBase).setOnClickListener { conectarBase() }
        botaoFixarBase.setOnClickListener { fixarBase() }
        findViewById<Button>(R.id.btnAtivarBaseCadastrada).setOnClickListener { ativarBaseCadastrada() }
        findViewById<Button>(R.id.btnImportarBasesTxt).setOnClickListener { abrirBasesTxt.launch(arrayOf("text/plain", "text/csv", "text/comma-separated-values", "*/*")) }
        findViewById<Button>(R.id.btnTestarNmeaRover).setOnClickListener { testarNmeaRover() }
        findViewById<Button>(R.id.btnConectarRover).setOnClickListener { conectarRover() }
        botaoEntrarColeta.setOnClickListener { entrarColeta() }
        findViewById<View>(R.id.btnVoltarConfiguracao).setOnClickListener { finish() }
        atualizarModo()
        atualizarRotuloConfirmacaoRadio()
        atualizarEpocasBase()
        atualizarEstadoBotaoColeta(rtkFix = false)

        obra.configuracaoRtk.receptorBase?.macBluetooth?.let {
            selecionarMacNoSpinner(spinnerBase, it)
        }
        obra.configuracaoRtk.receptorRover?.macBluetooth?.let {
            selecionarMacNoSpinner(spinnerRover, it)
        }
    }

    @SuppressLint("MissingPermission")
    private fun configurarSpinners() {
        spinnerDatum.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, DatumObra.values().map { it.name })
        spinnerFuso.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, (18..25).map { "$it" })
        spinnerHemisferio.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("S (Sul)", "N (Norte)"))
        spinnerPerfilBase.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Base · rádio interno", "Base · rádio externo"))
        spinnerCanalUhf.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, CatalogoRadioUhfZenith25.opcoes())
        val protocolos = listOf(ProtocolosUhfZenith25.PACIFIC, ProtocolosUhfZenith25.TRIMTALK)
        spinnerProtocoloBase.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, protocolos)
        spinnerProtocoloRover.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, protocolos)
        frequenciaPosicao.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("1 Hz", "5 Hz", "10 Hz"))
        taxaRegistroPp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("1 segundo", "5 segundos", "10 segundos"))
        tipoArquivoPp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Default (M00)", "RINEX 2"))
        val dispositivos = try {
            BluetoothAdapter.getDefaultAdapter()?.bondedDevices?.sortedBy { it.name } ?: emptySet()
        } catch (_: SecurityException) { emptySet() }
        val opcoes = listOf("Selecione um receptor pareado") + dispositivos.map { "${it.name ?: "Sem nome"} | ${it.address}" }
        spinnerBase.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, opcoes)
        spinnerRover.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, opcoes)
        atualizarSpinnerBases()
        spinnerCanalUhf.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                atualizarRotuloConfirmacaoRadio()
            }
        }
        val atualizarProtocolos = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                atualizarRotuloConfirmacaoRadio()
            }
        }
        spinnerProtocoloBase.onItemSelectedListener = atualizarProtocolos
        spinnerProtocoloRover.onItemSelectedListener = atualizarProtocolos
    }

    private fun atualizarSpinnerBases(preferida: String? = obra.configuracaoRtk.base?.nomePonto) {
        val itens = listOf(ItemBaseCadastrada(null)) + RedeBasesGeodesicas.listar(obra.configuracaoRtk).map(::ItemBaseCadastrada)
        spinnerBaseCadastrada.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, itens)
        val codigo = preferida?.let(ReferenciaBaseObra::normalizarNome)
        val indice = itens.indexOfFirst { item -> item.base?.nomePonto?.let(ReferenciaBaseObra::normalizarNome) == codigo }
        spinnerBaseCadastrada.setSelection(indice.coerceAtLeast(0))
    }

    private fun salvarConfiguracaoAtual() {
        val config = GerenciadorDados.ConfiguracaoBaseRoverPersistida(
            datum = (spinnerDatum.selectedItem?.toString() ?: DatumObra.SIRGAS2000.name),
            fuso = spinnerFuso.selectedItem?.toString()?.toIntOrNull() ?: 22,
            hemisferio = if (spinnerHemisferio.selectedItemPosition == 1) "N" else "S",
            metodo = when (metodo.checkedRadioButtonId) {
                R.id.rbCoordenadaConhecida -> "COORDENADA_CONHECIDA"
                R.id.rbOrigemLocal -> "ORIGEM_LOCAL"
                else -> "MEDIA_GNSS"
            },
            perfilBase = spinnerPerfilBase.selectedItemPosition,
            codigoBase = codigoBase.text.toString().trim(),
            idBaseRtk = idBaseRtk.text.toString().trim(),
            registrarBruto = registrarBruto.isChecked,
            canalUhf = spinnerCanalUhf.selectedItemPosition,
            modeloAntena = modeloAntena.text.toString().trim(),
            modeloRadio = modeloRadio.text.toString().trim(),
            mascaraElevacao = mascaraElevacao.text.toString().trim(),
            usarGlonass = usarGlonass.isChecked,
            usarBeiDou = usarBeiDou.isChecked,
            usarGalileo = usarGalileo.isChecked,
            usarSbas = usarSbas.isChecked,
            frequenciaPosicao = frequenciaPosicao.selectedItemPosition,
            registrarPosProcessamento = registrarPosProcessamento.isChecked,
            taxaRegistroPp = taxaRegistroPp.selectedItemPosition,
            tipoArquivoPp = tipoArquivoPp.selectedItem?.toString() ?: "Default (M00)"
        )
        GerenciadorDados.salvarUltimaConfiguracaoBaseRover(this, config)
    }

    private fun restaurarConfiguracaoPersistida() {
        val config = GerenciadorDados.obterUltimaConfiguracaoBaseRover(this) ?: return
        if (config.datum.isNotBlank()) {
            val indiceDatum = DatumObra.values().indexOfFirst { it.name == config.datum }
            if (indiceDatum >= 0) spinnerDatum.setSelection(indiceDatum)
        }
        spinnerFuso.setSelection((config.fuso - 18).coerceIn(0, 7))
        spinnerHemisferio.setSelection(if (config.hemisferio.equals("N", ignoreCase = true)) 1 else 0)
        when (config.metodo) {
            "COORDENADA_CONHECIDA" -> metodo.check(R.id.rbCoordenadaConhecida)
            "ORIGEM_LOCAL" -> metodo.check(R.id.rbOrigemLocal)
            else -> metodo.check(R.id.rbMediaGnss)
        }
        spinnerPerfilBase.setSelection(config.perfilBase.coerceIn(0, 1))
        codigoBase.setText(config.codigoBase)
        idBaseRtk.setText(config.idBaseRtk)
        registrarBruto.isChecked = config.registrarBruto
        spinnerCanalUhf.setSelection(config.canalUhf.coerceIn(0, CatalogoRadioUhfZenith25.opcoes().size - 1))
        modeloAntena.setText(config.modeloAntena)
        modeloRadio.setText(config.modeloRadio)
        mascaraElevacao.setText(config.mascaraElevacao)
        usarGlonass.isChecked = config.usarGlonass
        usarBeiDou.isChecked = config.usarBeiDou
        usarGalileo.isChecked = config.usarGalileo
        usarSbas.isChecked = config.usarSbas
        frequenciaPosicao.setSelection(config.frequenciaPosicao.coerceIn(0, 2))
        registrarPosProcessamento.isChecked = config.registrarPosProcessamento
        taxaRegistroPp.setSelection(config.taxaRegistroPp.coerceIn(0, 2))
        tipoArquivoPp.setSelection(if (config.tipoArquivoPp == "RINEX 2") 1 else 0)
        nomeBase.text?.clear()
        alturaAntena.text?.clear()
        norte.text?.clear()
        este.text?.clear()
        altitude.text?.clear()
        confirmarControlador.isChecked = false
        confirmarPerfilRadio.isChecked = false
        atualizarModo()
    }

    private fun selecionarMacNoSpinner(spinner: Spinner, mac: String) {
        if (mac.isBlank()) return
        for (indice in 0 until spinner.adapter.count) {
            val texto = spinner.adapter.getItem(indice)?.toString().orEmpty()
            if (texto.contains(mac, ignoreCase = true)) {
                spinner.setSelection(indice)
                return
            }
        }
    }

    private fun selecionarTextoNoSpinner(spinner: Spinner, valor: String) {
        for (indice in 0 until spinner.adapter.count) {
            if (spinner.adapter.getItem(indice)?.toString().equals(valor, ignoreCase = true)) {
                spinner.setSelection(indice)
                return
            }
        }
    }

    private fun preencherConfiguracaoExistente() {
        val config = obra.configuracaoRtk
        spinnerDatum.setSelection(DatumObra.values().indexOf(config.sistema.datum).coerceAtLeast(0))
        spinnerFuso.setSelection((config.sistema.fusoUtm - 18).coerceIn(0, 7))
        spinnerHemisferio.setSelection(if (config.sistema.hemisferio == 'N') 1 else 0)
        val perfilRadio = CatalogoRadioUhfZenith25.corrigirPerfilLegado(config.perfilRadioUhf)
        confirmarPerfilRadio.isChecked = perfilRadio.confirmadoNoReceptor
        spinnerCanalUhf.setSelection(CatalogoRadioUhfZenith25.indiceDoCanal(perfilRadio.canal))
        // Cada Zenith usa os dois protocolos em sentidos opostos. Os campos
        // representam o protocolo transmitido pelo equipamento indicado.
        selecionarTextoNoSpinner(spinnerProtocoloBase, ProtocolosUhfZenith25.PACIFIC)
        selecionarTextoNoSpinner(spinnerProtocoloRover, ProtocolosUhfZenith25.TRIMTALK)
        val observacao = config.perfilObservacaoGnss
        modeloAntena.setText(observacao.modeloAntena)
        modeloRadio.setText(observacao.modeloRadioInterno)
        mascaraElevacao.setText(observacao.mascaraElevacaoGraus.toString())
        usarGlonass.isChecked = observacao.usarGlonass
        usarBeiDou.isChecked = observacao.usarBeiDou
        usarGalileo.isChecked = observacao.usarGalileo
        usarSbas.isChecked = observacao.usarSbas
        frequenciaPosicao.setSelection(indiceFrequencia(observacao.frequenciaPosicaoHz))
        registrarPosProcessamento.isChecked = observacao.registrarPosProcessamento
        taxaRegistroPp.setSelection(indiceTaxaRegistro(observacao.taxaRegistroSegundos))
        tipoArquivoPp.setSelection(if (observacao.tipoArquivoBruto == "RINEX 2") 1 else 0)
        config.base?.let { base ->
            nomeBase.setText(base.nomePonto)
            alturaAntena.setText(base.alturaAntenaMetros.toString())
            base.utm?.let { c ->
                norte.setText(c.norte.toString()); este.setText(c.este.toString()); altitude.setText(c.altitude.toString())
            }
            spinnerPerfilBase.setSelection(if (base.perfil == PerfilBase.RADIO_INTERNO) 0 else 1)
            codigoBase.setText(base.codigo)
            registrarBruto.isChecked = base.registrarArquivoBruto
            confirmarControlador.isChecked = base.confirmadaNoControlador
            idBaseRtk.setText(base.idBaseRtk.toString())
            when (base.metodo) {
                MetodoBase.MEDIA_GNSS -> metodo.check(R.id.rbMediaGnss)
                MetodoBase.COORDENADA_CONHECIDA -> metodo.check(R.id.rbCoordenadaConhecida)
                MetodoBase.ORIGEM_LOCAL -> metodo.check(R.id.rbOrigemLocal)
            }
            exibirResumo(base)
            preencherReferenciaEstavel(
                titulo = if (ReferenciaBaseObra.ehMarcoPermanente(base)) "MARCO PERMANENTE · ${base.nomePonto.uppercase()}" else "REFERÊNCIA DE SESSÃO · ${base.nomePonto.uppercase()}",
                coordenada = base.utm,
                detalhe = if (ReferenciaBaseObra.ehMarcoPermanente(base)) "N/E/Z preservados no marco cadastrado" else "Coordenada informada para esta sessão; revalidar antes de cada novo início"
            )
            if (ReferenciaBaseObra.ehMarcoPermanente(base)) {
                botaoFixarBase.text = "REOCUPAR ${base.nomePonto.uppercase()} · COORDENADA FIXA"
                status.text = "${base.nomePonto.uppercase()} está fixada nesta obra. N/E/Z serão reutilizados ao reocupar o marco."
            } else if (base.utm != null) {
                botaoFixarBase.text = "PREPARAR SESSÃO · ${base.nomePonto.uppercase()}"
                status.text = "${base.nomePonto.uppercase()} é referência de sessão; ela não é um marco permanente da obra."
            }
        }
        config.mediaBaseGnssConfirmada?.takeIf { config.base == null }?.let { media ->
            preencherCoordenadaMedia(media)
            epocasBase.text = "ÉPOCAS DA BASE: ${media.epocas}/${ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE} VÁLIDAS · MÉDIA RESTAURADA"
            if (config.base == null) {
                resumo.text = resumoMedia(media)
                status.text = "Média da Base restaurada. Informe nome, altura e confirmações para fixar a Base."
            }
        }
    }

    private fun atualizarModo() {
        val coleta = metodo.checkedRadioButtonId == R.id.rbMediaGnss
        val local = metodo.checkedRadioButtonId == R.id.rbOrigemLocal
        findViewById<View>(R.id.cardCoordenadaManual).visibility = View.VISIBLE
        val permitirEdicaoManual = !coleta
        norte.isEnabled = permitirEdicaoManual
        este.isEnabled = permitirEdicaoManual
        altitude.isEnabled = permitirEdicaoManual
        findViewById<Button>(R.id.btnConectarBase).isEnabled = true
        botaoFixarBase.text = when {
            coleta -> "REGISTRAR MÉDIA GNSS PARA DIAGNÓSTICO"
            local -> "ORIGEM LOCAL NÃO LIBERA SESSÃO RTK"
            else -> "PREPARAR REFERÊNCIA DE SESSÃO"
        }
        if (local) {
            if (coleta) {
                botaoFixarBase.text = "FIXAR BASE COM MEDIA DE 30 EPOCAS"
            }
            norte.setText("0.000"); este.setText("0.000"); altitude.setText("0.000")
        }
    }

    private fun atualizarRotuloConfirmacaoRadio() {
        val canal = CatalogoRadioUhfZenith25.canalDaPosicao(spinnerCanalUhf.selectedItemPosition)
        val frequencia = CatalogoRadioUhfZenith25.frequencia(canal) ?: return
        val protocoloBase = spinnerProtocoloBase.selectedItem?.toString().orEmpty()
        val protocoloRover = spinnerProtocoloRover.selectedItem?.toString().orEmpty()
        confirmarPerfilRadio.text = String.format(
            Locale.US,
            "Confirmo: canal %d · %.3f MHz · 25 kHz · Base TX/Rover RX %s · Rover TX/Base RX %s",
            canal,
            frequencia,
            protocoloBase,
            protocoloRover
        )
    }

    private fun sistema(): SistemaCoordenadasObra {
        val datum = DatumObra.valueOf(spinnerDatum.selectedItem.toString())
        val fuso = spinnerFuso.selectedItem.toString().toInt()
        val hemisferio = if (spinnerHemisferio.selectedItemPosition == 1) 'N' else 'S'
        return SistemaCoordenadasObra(datum, fuso, hemisferio)
    }

    private fun macSelecionado(spinner: Spinner): String? {
        val texto = spinner.selectedItem?.toString() ?: return null
        return texto.substringAfter("|", "").trim().takeIf { it.matches(Regex("([0-9A-F]{2}:){5}[0-9A-F]{2}", RegexOption.IGNORE_CASE)) }
    }

    private fun nomeSelecionado(spinner: Spinner): String = spinner.selectedItem?.toString()?.substringBefore("|")?.trim().orEmpty()

    // -------------------------------------------------------------------------
    // CONEXÃO BASE — corrigido: mostra qualidade em texto e garante diagnóstico
    // mesmo quando receptor transmite autônomo (q=1) em vez de RTK FIX (q=4).
    // A base não recebe RTCM, então qualidade autônoma é o esperado aqui.
    // -------------------------------------------------------------------------
    private fun conectarBase() {
        val marco = ReferenciaBaseObra.normalizarNome(nomeBase.text.toString())
        if (marco.isBlank()) return mensagem("Informe o código da Base antes de iniciar a média GNSS.")
        val mac = macSelecionado(spinnerBase) ?: return mensagem("Selecione a Base pareada.")
        val s = sistema()
        encerrarRoverAntesDaBase(mac)
        estatistica.limpar()
        recebeuEpocaBase = false
        monitorBase.removeCallbacks(avisarSemGgaBase)
        monitorBase.postDelayed(avisarSemGgaBase, 10_000L)
        status.text = "Conectando à Base por SPP; aguardando GGA válido…"

        probeBase.conectar(mac, { linha ->
            val gga = NmeaGga.interpretar(linha)
            if (gga == null) {
                val tipo = linha.substringBefore(',').take(16)
                runOnUiThread { resumo.text = "Última NMEA: $tipo" }
                return@conectar
            }

            // Rótulo de qualidade legível — mostrado mesmo para épocas rejeitadas
            val qualidadeLabel = when (gga.qualidade) {
                0 -> "SEM SOLUÇÃO"
                1 -> "AUTÔNOMA"
                2 -> "DGPS"
                4 -> "RTK FIX"
                5 -> "RTK FLOAT"
                else -> "Q${gga.qualidade}"
            }

            if (!NmeaGga.ehEpocaValida(gga)) {
                runOnUiThread {
                    status.text = "BASE: GGA recebido · $qualidadeLabel (qualidade ${gga.qualidade}) · época não contabilizada."
                    atualizarEpocasBase()
                }
                return@conectar
            }

            val utm = TransformaUTM.converterParaUtm(
                gga.latitude, gga.longitude, s.fusoUtm, s.datum.name
            )
            estatistica.adicionar(CoordenadaUtm(utm.norte, utm.este, gga.altitude))

            runOnUiThread {
                if (!recebeuEpocaBase) {
                    VozAssistente.falar("Sinal da base recebido.")
                }
                recebeuEpocaBase = true
                monitorBase.removeCallbacks(avisarSemGgaBase)

                val r = estatistica.resultado() ?: return@runOnUiThread
                val confirmada = r.epocas >= ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE

                status.text = String.format(
                    Locale.US,
                    "BASE: %d/%d épocas válidas · %s%s",
                    r.epocas,
                    ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE,
                    qualidadeLabel,
                    if (confirmada) " · MÉDIA DISPONÍVEL PARA REFERÊNCIA" else " · aguardando"
                )

                if (mediaDoMarco(nomeBase.text.toString()) == null &&
                    !ReferenciaBaseObra.ehMesmoMarco(obra.configuracaoRtk.base, nomeBase.text.toString())
                ) {
                    resumo.text = String.format(
                        Locale.US,
                        "LEITURA AO VIVO · AINDA NÃO FIXADA\nN %.3f m · E %.3f m · Z %.3f m\nσH %.3f m · σV %.3f m · %s",
                        r.media.norte, r.media.este, r.media.altitude,
                        r.desvioHorizontal, r.desvioVertical, qualidadeLabel
                    )
                }

                obra.configuracaoRtk.receptorBase = ReceptorObraRtk(
                    nomeSelecionado(spinnerBase), mac, System.currentTimeMillis()
                )
                registrarMediaConfirmadaSeNecessario(r)
                atualizarEpocasBase()
            }
        }, { estado -> runOnUiThread { status.text = estado } }, dono = "ConfiguracaoBase")
    }

    private fun atualizarEpocasBase() {
        val quantidade = estatistica.quantidade()
        val minimo = ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE
        val baseFixada = obra.configuracaoRtk.base
        val mediaPersistida = mediaDoMarco(nomeBase.text.toString())
        epocasBase.text = when {
            ReferenciaBaseObra.ehMesmoMarco(baseFixada, nomeBase.text.toString()) -> "REFERÊNCIA FIXA: ${baseFixada?.nomePonto?.uppercase()} · ${baseFixada?.epocas} ÉPOCAS ORIGINAIS · RASTREIO ATUAL: $quantidade"
            mediaPersistida != null -> "MÉDIA ESTÁVEL: ${mediaPersistida.epocas}/$minimo · RASTREIO ATUAL: $quantidade"
            quantidade >= minimo -> "ÉPOCAS DA BASE: $quantidade/$minimo VÁLIDAS · PRONTA PARA ACEITAR"
            else -> "ÉPOCAS DA BASE: $quantidade/$minimo VÁLIDAS · AGUARDANDO GGA VÁLIDO"
        }
    }

    private fun registrarMediaConfirmadaSeNecessario(resultado: ResultadoBaseEstatistica) {
        val baseFixada = obra.configuracaoRtk.base
        val marco = ReferenciaBaseObra.normalizarNome(nomeBase.text.toString())
        val baseReocupada = baseFixada?.takeIf { ReferenciaBaseObra.ehMesmoMarco(it, marco) }
        if (baseReocupada != null) {
            preencherCoordenadaFixa(baseReocupada)
            status.text = "${baseReocupada.nomePonto.uppercase()} reocupada: a nova média é somente diagnóstica e não altera a coordenada fixa da obra."
            return
        }
        if (marco.isBlank() || resultado.epocas < ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE || mediaDoMarco(marco) != null) return
        val media = MediaBaseGnssConfirmada(
            utm = resultado.media,
            epocas = resultado.epocas,
            desvioHorizontal = resultado.desvioHorizontal,
            desvioVertical = resultado.desvioVertical,
            registradaEm = System.currentTimeMillis(),
            nomeMarco = marco
        )
        val medias = obra.configuracaoRtk.mediasBaseGnssConfirmadas
            .filterNot { ReferenciaBaseObra.normalizarNome(it.nomeMarco) == marco }
            .toMutableList()
            .apply { add(media) }
        obra.configuracaoRtk = obra.configuracaoRtk.copy(
            mediaBaseGnssConfirmada = media,
            mediasBaseGnssConfirmadas = medias
        )
        GerenciadorDados.salvarObra(this, obra)
        preencherCoordenadaMedia(media)
        resumo.text = resumoMedia(media)
        status.text = "BASE: média de ${media.epocas} épocas aceita como referência. Confira os dados e toque em FIXAR BASE."
    }

    private fun preencherCoordenadaMedia(media: MediaBaseGnssConfirmada) {
        mediaVisivel = media
        norte.setText(media.utm.norte.toString())
        este.setText(media.utm.este.toString())
        altitude.setText(media.utm.altitude.toString())
        preencherReferenciaEstavel(
            titulo = "REFERÊNCIA POR MÉDIA GNSS · ${media.nomeMarco.ifBlank { "BASE PENDENTE" }} · ${media.epocas} ÉPOCAS VÁLIDAS",
            coordenada = media.utm,
            detalhe = String.format(Locale.US, "Origem: média GNSS — %d épocas · σH %.3f m · σV %.3f m", media.epocas, media.desvioHorizontal, media.desvioVertical)
        )
    }

    private fun preencherCoordenadaFixa(base: BaseObraRtk) {
        mediaVisivel = null
        base.utm?.let { coordenada ->
            norte.setText(coordenada.norte.toString())
            este.setText(coordenada.este.toString())
            altitude.setText(coordenada.altitude.toString())
        }
        preencherReferenciaEstavel(
            titulo = if (ReferenciaBaseObra.ehMarcoPermanente(base)) "MARCO PERMANENTE · ${base.nomePonto.uppercase()}" else "REFERÊNCIA DE SESSÃO · ${base.nomePonto.uppercase()}",
            coordenada = base.utm,
            detalhe = if (ReferenciaBaseObra.ehMarcoPermanente(base)) "N/E/Z preservados no marco cadastrado" else "Coordenada conhecida para esta sessão; exige nova conferência no próximo início"
        )
        resumo.text = String.format(
            Locale.US,
            "%s\n%s\nN %.3f m · E %.3f m · Z %.3f m\nMédia GNSS não substitui esta referência",
            if (ReferenciaBaseObra.ehMarcoPermanente(base)) "MARCO PERMANENTE" else "REFERÊNCIA DE SESSÃO",
            base.nomePonto.uppercase(), base.utm?.norte ?: 0.0, base.utm?.este ?: 0.0, base.utm?.altitude ?: 0.0
        )
    }

    private fun preencherReferenciaEstavel(titulo: String, coordenada: CoordenadaUtm?, detalhe: String) {
        tituloMediaBase.text = titulo
        mediaNorteBase.text = String.format(Locale.US, "N: %.3f m", coordenada?.norte ?: 0.0)
        mediaEsteBase.text = String.format(Locale.US, "E: %.3f m", coordenada?.este ?: 0.0)
        mediaAltitudeBase.text = String.format(Locale.US, "Z: %.3f m", coordenada?.altitude ?: 0.0)
        qualidadeMediaBase.text = detalhe
    }

    private fun atualizarReferenciaDoMarcoDigitado() {
        val marco = ReferenciaBaseObra.normalizarNome(nomeBase.text.toString())
        if (marco.isBlank()) return
        val base = RedeBasesGeodesicas.listar(obra.configuracaoRtk).firstOrNull {
            ReferenciaBaseObra.normalizarNome(it.nomePonto) == marco
        }
        val media = mediaDoMarco(marco)
        when {
            base?.utm != null -> preencherCoordenadaFixa(base)
            media != null -> preencherCoordenadaMedia(media)
            else -> {
                tituloMediaBase.text = "MÉDIA PENDENTE · $marco"
                mediaNorteBase.text = "N: —"
                mediaEsteBase.text = "E: —"
                mediaAltitudeBase.text = "Z: —"
                qualidadeMediaBase.text = "Nenhuma média desta Base foi registrada. Conecte e obtenha 30 épocas, ou selecione coordenadas manuais."
            }
        }
        atualizarEpocasBase()
    }

    private fun resumoMedia(media: MediaBaseGnssConfirmada): String = String.format(
        Locale.US,
        "REFERÊNCIA POR MÉDIA GNSS\nN %.3f m · E %.3f m · Z %.3f m\nσH %.3f m · σV %.3f m · %d épocas",
        media.utm.norte,
        media.utm.este,
        media.utm.altitude,
        media.desvioHorizontal,
        media.desvioVertical,
        media.epocas
    )

    private fun mediaDoMarco(nome: String): MediaBaseGnssConfirmada? {
        val marco = ReferenciaBaseObra.normalizarNome(nome)
        obra.configuracaoRtk.mediasBaseGnssConfirmadas.lastOrNull {
            ReferenciaBaseObra.normalizarNome(it.nomeMarco) == marco
        }?.let { return it }
        val media = obra.configuracaoRtk.mediaBaseGnssConfirmada ?: return null
        return media.takeIf {
            if (it.nomeMarco.isBlank()) ReferenciaBaseObra.ehMesmoMarco(obra.configuracaoRtk.base, marco)
            else ReferenciaBaseObra.normalizarNome(it.nomeMarco) == marco
        }
    }

    private fun ativarBaseCadastrada() {
        val base = (spinnerBaseCadastrada.selectedItem as? ItemBaseCadastrada)?.base
            ?: return mensagem("Selecione uma Base cadastrada ou informe uma nova Base.")
        val anterior = obra.configuracaoRtk
        obra.configuracaoRtk = anterior.copy(
            base = base,
            bases = RedeBasesGeodesicas.incluirOuAtualizar(RedeBasesGeodesicas.listar(anterior), base),
            mediaBaseGnssConfirmada = anterior.mediaBaseGnssConfirmada
        )
        if (!GerenciadorArquivosObra.salvarObra(this, obra)) {
            obra.configuracaoRtk = anterior
            return mensagem("Falha ao ativar a Base; o cadastro foi preservado.")
        }
        estatistica.limpar()
        nomeBase.setText(base.nomePonto)
        alturaAntena.setText(base.alturaAntenaMetros.takeIf { it > 0.0 }?.toString().orEmpty())
        base.utm?.let { coordenada ->
            norte.setText(coordenada.norte.toString()); este.setText(coordenada.este.toString()); altitude.setText(coordenada.altitude.toString())
        }
        codigoBase.setText(base.codigo)
        when (base.metodo) {
            MetodoBase.MEDIA_GNSS -> metodo.check(R.id.rbMediaGnss)
            MetodoBase.COORDENADA_CONHECIDA -> metodo.check(R.id.rbCoordenadaConhecida)
            MetodoBase.ORIGEM_LOCAL -> metodo.check(R.id.rbOrigemLocal)
        }
        preencherCoordenadaFixa(base)
        botaoFixarBase.text = "CONFIRMAR ${base.nomePonto.uppercase()} PARA A SESSÃO"
        atualizarEpocasBase()
        status.text = "${base.nomePonto.uppercase()} ativada do cadastro. Confira altura e confirme a configuração manual no controlador."
    }

    private fun importarBasesConhecidas(uri: android.net.Uri) {
        val texto = try {
            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        } catch (_: Exception) { null } ?: return mensagem("Não foi possível ler o TXT de Bases.")
        val importacao = ImportadorBasesGeodesicasTxt.importar(texto)
        val configuracaoAnterior = obra.configuracaoRtk
        val (rede, recusadasPorDuplicidade) = RedeBasesGeodesicas.importarSemSobrescrever(
            RedeBasesGeodesicas.listar(configuracaoAnterior), importacao.bases
        )
        if (rede.size == RedeBasesGeodesicas.listar(configuracaoAnterior).size) {
            return mensagem("Nenhuma Base foi importada. ${importacao.recusadas.size + recusadasPorDuplicidade.size} linha(s) recusada(s).")
        }
        obra.configuracaoRtk = configuracaoAnterior.copy(bases = rede)
        if (!GerenciadorArquivosObra.salvarObra(this, obra)) {
            obra.configuracaoRtk = configuracaoAnterior
            return mensagem("Falha ao salvar a rede de Bases importada.")
        }
        atualizarSpinnerBases()
        mensagem("${importacao.bases.size - recusadasPorDuplicidade.size} Base(s) conhecida(s) cadastrada(s). ${importacao.recusadas.size + recusadasPorDuplicidade.size} linha(s) recusada(s).")
    }

    private fun fixarBase() {
        val altura = alturaAntena.text.toString().replace(',', '.').toDoubleOrNull()
        val nome = ReferenciaBaseObra.normalizarNome(nomeBase.text.toString())
        if (nome.isBlank()) {
            VozAssistente.falar("Informe o nome da base e a altura da antena.")
            return mensagem("Informe o ponto da base e uma altura de antena maior que zero.")
        }
        if (altura == null || altura <= 0.0) {
            return mensagem("Informe a altura da antena da Base em metros.")
        }
        val metodoSelecionado = when (metodo.checkedRadioButtonId) {
            R.id.rbMediaGnss -> MetodoBase.MEDIA_GNSS
            R.id.rbCoordenadaConhecida -> MetodoBase.COORDENADA_CONHECIDA
            else -> MetodoBase.ORIGEM_LOCAL
        }
        if (metodoSelecionado == MetodoBase.ORIGEM_LOCAL) {
            return mensagem("A sessão Base/Rover RTK exige N, E e Z UTM reais. A origem local 0,0,0 não pode liberar coleta RTK.")
        }
        if (metodoSelecionado == MetodoBase.MEDIA_GNSS &&
            (mediaDoMarco(nome)?.epocas ?: estatistica.quantidade()) < ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE) {
            return mensagem("Aguarde ${ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE} épocas válidas para usar a média como referência da Base.")
        }
        val resultado = estatistica.resultado()
        val idRtk = idBaseRtk.text.toString().trim().toIntOrNull() ?: run {
            VozAssistente.falar("Informe o ID da base.")
            return mensagem("Informe o ID RTK da Base entre 0 e 4095.")
        }
        val canalUhf = CatalogoRadioUhfZenith25.canalDaPosicao(spinnerCanalUhf.selectedItemPosition)
        val frequenciaUhf = CatalogoRadioUhfZenith25.frequencia(canalUhf) ?: run {
            VozAssistente.falar("Canal UHF inválido.")
            return mensagem("Selecione um canal UHF válido.")
        }
        val perfilRadio = PerfilRadioUhf(
            canal = canalUhf,
            frequenciaMhz = frequenciaUhf,
            protocoloRadio = spinnerProtocoloBase.selectedItem?.toString().orEmpty(),
            idBaseRtk = idRtk,
            confirmadoNoReceptor = confirmarPerfilRadio.isChecked
        )
        ValidacaoSessaoRtk.validarPerfilRadio(perfilRadio)?.let {
            VozAssistente.falar(it)
            return mensagem(it)
        }
        val perfilObservacao = PerfilObservacaoGnss(
            modeloAntena = modeloAntena.text.toString().trim(),
            modeloRadioInterno = modeloRadio.text.toString().trim(),
            mascaraElevacaoGraus = mascaraElevacao.text.toString().trim().toIntOrNull()
                ?: return mensagem("Informe a máscara de elevação em graus."),
            usarGlonass = usarGlonass.isChecked,
            usarBeiDou = usarBeiDou.isChecked,
            usarGalileo = usarGalileo.isChecked,
            usarSbas = usarSbas.isChecked,
            frequenciaPosicaoHz = valorHz(frequenciaPosicao),
            registrarPosProcessamento = registrarPosProcessamento.isChecked,
            taxaRegistroSegundos = valorSegundos(taxaRegistroPp),
            tipoArquivoBruto = tipoArquivoPp.selectedItem.toString()
        )
        ValidacaoSessaoRtk.validarPerfilObservacao(perfilObservacao)?.let {
            VozAssistente.falar(it)
            return mensagem(it)
        }
        val baseExistente = RedeBasesGeodesicas.listar(obra.configuracaoRtk).firstOrNull {
            ReferenciaBaseObra.normalizarNome(it.nomePonto) == nome
        }
        val reocupacao = ReferenciaBaseObra.ehMarcoPermanente(baseExistente) && ReferenciaBaseObra.ehMesmoMarco(baseExistente, nome)
        val mediaConfirmada = mediaDoMarco(nome)
            ?: mediaVisivel?.takeIf { ReferenciaBaseObra.normalizarNome(it.nomeMarco) == nome }
            ?: resultado?.takeIf { it.epocas >= ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE }?.let {
                MediaBaseGnssConfirmada(
                    utm = it.media,
                    epocas = it.epocas,
                    desvioHorizontal = it.desvioHorizontal,
                    desvioVertical = it.desvioVertical,
                    registradaEm = System.currentTimeMillis(),
                    nomeMarco = nome
                )
            }
        val coordenadaObservada = if (reocupacao) {
            baseExistente?.utm
        } else when (metodoSelecionado) {
            MetodoBase.MEDIA_GNSS -> mediaConfirmada?.utm ?: when {
                resultado == null -> return mensagem("Conecte a Base e aguarde 30 épocas GGA válidas para gerar a coordenada automaticamente.")
                resultado.epocas < ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE -> return mensagem("Aguardando ${resultado.epocas}/${ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE} épocas GGA válidas da Base.")
                else -> return mensagem("A média GNSS válida será usada como coordenada da Base. Toque novamente em FIXAR BASE.")
            }
            else -> lerCoordenadaManual() ?: return mensagem("Informe N, E e Z válidos em metros.")
        }
        val coordenada = ReferenciaBaseObra.coordenadaParaFixacao(baseExistente, nome, coordenadaObservada)
        Log.i(
            "BASE_FIXACAO",
            "marco=$nome metodo=$metodoSelecionado epocas=${resultado?.epocas ?: 0} " +
                "mediaPersistida=${mediaDoMarco(nome)?.nomeMarco ?: "nenhuma"} " +
                "mediaVisivel=${mediaVisivel?.nomeMarco ?: "nenhuma"} coordenada=${coordenada != null}"
        )
        if (coordenada == null) {
            VozAssistente.falar("Coordenada da base pendente.")
            return mensagem("A referência de $nome não está disponível para fixação. Não será usada coordenada de outra Base.")
        }
        val baseAnterior = if (reocupacao) baseExistente else null
        val base = BaseObraRtk(
            nomePonto = nome, alturaAntenaMetros = altura, metodo = metodoSelecionado, utm = coordenada,
            epocas = baseAnterior?.epocas ?: mediaConfirmada?.epocas ?: resultado?.epocas ?: 0,
            desvioPadraoHorizontal = baseAnterior?.desvioPadraoHorizontal ?: mediaConfirmada?.desvioHorizontal ?: resultado?.desvioHorizontal,
            desvioPadraoVertical = baseAnterior?.desvioPadraoVertical ?: mediaConfirmada?.desvioVertical ?: resultado?.desvioVertical,
            perfil = if (spinnerPerfilBase.selectedItemPosition == 0) PerfilBase.RADIO_INTERNO else PerfilBase.RADIO_EXTERNO,
            codigo = codigoBase.text.toString().trim(), registrarArquivoBruto = registrarBruto.isChecked,
            idBaseRtk = idRtk,
            confirmadaNoControlador = confirmarControlador.isChecked,
            registradaEm = baseAnterior?.registradaEm ?: System.currentTimeMillis(),
            coordenadaFixada = baseAnterior?.coordenadaFixada == true || metodoSelecionado == MetodoBase.MEDIA_GNSS,
            origemCoordenada = baseAnterior?.origemCoordenada ?: if (metodoSelecionado == MetodoBase.MEDIA_GNSS) OrigemCoordenadaBase.MEDIA_GNSS_30_EPOCAS else OrigemCoordenadaBase.MANUAL_CONHECIDA,
            coordenadaOriginalCampo = baseAnterior?.coordenadaOriginalCampo ?: coordenada,
            coordenadaCorrigida = baseAnterior?.coordenadaCorrigida,
            vetorShiftBase = baseAnterior?.vetorShiftBase
        )
        ValidacaoSessaoRtk.validarBase(base)?.let { return mensagem(it) }
        val configuracaoAnterior = obra.configuracaoRtk
        // Base e Rover podem usar rótulos/protocolos complementares. Mantemos o
        // protocolo já observado no Rover, mas exigimos canal, frequência,
        // espaçamento, RTCM e ID coerentes para a mesma sessão.
        val radioRover = configuracaoAnterior.perfilRadioUhfRover.copy(
            canal = perfilRadio.canal,
            frequenciaMhz = perfilRadio.frequenciaMhz,
            larguraBandaKhz = perfilRadio.larguraBandaKhz,
            protocoloRadio = spinnerProtocoloRover.selectedItem?.toString().orEmpty(),
            formatoCorrecao = perfilRadio.formatoCorrecao,
            idBaseRtk = perfilRadio.idBaseRtk,
            confirmadoNoReceptor = confirmarPerfilRadio.isChecked
        )
        val preparacao = PreparacaoSessaoRtk(
            nomeBase = base.nomePonto,
            coordenadaBase = base.utm,
            baseConfirmadaEmMillis = System.currentTimeMillis(),
            radioBase = perfilRadio,
            radioRover = radioRover,
            ehContinuacao = ReferenciaBaseObra.ehMarcoPermanente(baseExistente)
        )
        val estado = if (base.confirmadaNoControlador) {
            when {
                ReferenciaBaseObra.ehMarcoPermanente(base) && preparacao.ehContinuacao -> "BASE REOCUPADA — CONFERÊNCIA DO ROVER PENDENTE"
                ReferenciaBaseObra.ehMarcoPermanente(base) -> "BASE INICIADA — CONFERÊNCIA DO ROVER PENDENTE"
                else -> "REFERÊNCIA DE SESSÃO PREPARADA — CONFERÊNCIA DO ROVER PENDENTE"
            }
        } else "BASE FIXADA — CONFIRMAÇÃO DO CONTROLADOR PENDENTE"
        obra.configuracaoRtk = obra.configuracaoRtk.copy(
            sistema = sistema(), base = base,
            mediaBaseGnssConfirmada = mediaConfirmada ?: obra.configuracaoRtk.mediaBaseGnssConfirmada,
            bases = RedeBasesGeodesicas.incluirOuAtualizar(RedeBasesGeodesicas.listar(obra.configuracaoRtk), base),
            perfilRadioUhf = perfilRadio,
            perfilRadioUhfRover = radioRover,
            perfilObservacaoGnss = perfilObservacao,
            preparacaoSessao = preparacao,
            estado = estado
        )
        val pontoBase = RegistroBaseCaderneta.criarSeAusente(
            obra = obra,
            base = base,
            equipamento = obra.configuracaoRtk.receptorBase?.let { "${it.nome} · ${it.macBluetooth}" }
        )
        pontoBase?.let { obra.pontosColetados.add(it) }
        if (!GerenciadorArquivosObra.salvarObra(this, obra)) {
            pontoBase?.let { obra.pontosColetados.remove(it) }
            obra.configuracaoRtk = configuracaoAnterior
            return mensagem("Falha ao registrar a Base; a configuração e a caderneta foram preservadas.")
        }
        salvarConfiguracaoAtual()
        exibirResumo(base)
        atualizarSpinnerBases(base.nomePonto)
        botaoFixarBase.text = if (ReferenciaBaseObra.ehMarcoPermanente(base)) {
            "REOCUPAR ${base.nomePonto.uppercase()} · COORDENADA FIXA"
        } else {
            "PREPARAR SESSÃO · ${base.nomePonto.uppercase()}"
        }
        VozAssistente.falar(if (ReferenciaBaseObra.ehMarcoPermanente(base)) "Marco permanente reocupado." else "Referência de sessão registrada.")
        status.text = if (reocupacao) {
            "${base.nomePonto.uppercase()} reocupada com N/E/Z fixos. Agora conecte o Rover e aguarde RTK FIX para continuar."
        } else if (base.confirmadaNoControlador) {
            "Referência preparada. A configuração física da Base foi preservada; agora conecte o Rover e aguarde RTK FIX."
        } else {
            "Base registrada. Confirme no receptor/controlador que ela está iniciada antes de conectar o Rover."
        }
        mensagem(if (pontoBase == null) "${base.nomePonto} já está registrada na caderneta; nenhuma coordenada permanente foi alterada." else "Referência de sessão registrada como P${pontoBase.numeroPonto} · ${pontoBase.codigo} na caderneta.")
    }

    private fun lerCoordenadaManual(): CoordenadaUtm? {
        fun valor(campo: EditText) = campo.text.toString().replace(',', '.').toDoubleOrNull()
        return CoordenadaUtm(valor(norte) ?: return null, valor(este) ?: return null, valor(altitude) ?: return null)
    }

    private fun indiceFrequencia(hz: Int) = listOf(1, 5, 10).indexOf(hz).coerceAtLeast(0)
    private fun indiceTaxaRegistro(segundos: Int) = listOf(1, 5, 10).indexOf(segundos).coerceAtLeast(0)
    private fun valorHz(spinner: Spinner) = spinner.selectedItem.toString().substringBefore(' ').toInt()
    private fun valorSegundos(spinner: Spinner) = spinner.selectedItem.toString().substringBefore(' ').toInt()

    private fun conectarRover() {
        val base = obra.configuracaoRtk.base ?: return mensagem("Fixe primeiro a Base desta obra.")
        ValidacaoSessaoRtk.validarBase(base)?.let { return mensagem(it) }
        if (!base.confirmadaNoControlador) return mensagem("Confirme que a Base foi iniciada no controlador antes de conectar o Rover.")
        if (!obra.configuracaoRtk.perfilRadioUhf.confirmadoNoReceptor) return mensagem("Confirme o canal e o perfil UHF aplicados no receptor antes de conectar o Rover.")
        if (obra.configuracaoRtk.preparacaoSessao == null) return mensagem("Fixe ou reocupe a Base para iniciar a preparação desta sessão.")
        val mac = macSelecionado(spinnerRover) ?: run {
            VozAssistente.falar("Receptor não selecionado.")
            return mensagem("Selecione o Rover pareado.")
        }
        val nomeRover = nomeSelecionado(spinnerRover)
        obra.configuracaoRtk.receptorRover = ReceptorObraRtk(nomeRover, mac, System.currentTimeMillis())
        obra.configuracaoRtk.estado = "ROVER CONECTADO — AGUARDANDO RTK FIX"
        if (!GerenciadorArquivosObra.salvarObra(this, obra)) {
            return mensagem("Não foi possível registrar o Rover desta obra.")
        }
        atualizarEstadoBotaoColeta(rtkFix = false)
        encerrarBaseAntesDoRover(mac)
        probeRover.desconectar()
        SessaoLevantamentoGnss.conectarRover(mac)
    }

    private fun registrarConferenciaRover(nomeRover: String, mac: String, observacao: ObservacaoGnss) {
        val conferencia = ConferenciaRoverRtk(
            nomeReceptor = nomeRover,
            macBluetooth = mac,
            qualidadeGga = observacao.qualidadeGga,
            solucao = observacao.solucao,
            satelites = observacao.satelites,
            pdop = observacao.pdop,
            hdop = observacao.hdop,
            vdop = observacao.vdop,
            precisaoHorizontalMetros = observacao.precisaoHorizontalMetros,
            precisaoVerticalMetros = observacao.precisaoVerticalMetros,
            recebidaEmMillis = observacao.recebidaEmMillis
        )
        val anterior = obra.configuracaoRtk.preparacaoSessao ?: return
        val mudouSolucao = anterior.conferenciaRover?.solucao != conferencia.solucao
        obra.configuracaoRtk.preparacaoSessao = anterior.copy(conferenciaRover = conferencia)
        atualizarEstadoBotaoColeta(conferencia.solucao == EstadoSolucaoGnss.RTK_FIX)
        obra.configuracaoRtk.estado = if (conferencia.solucao == EstadoSolucaoGnss.RTK_FIX) {
            "ROVER RTK FIX VALIDADO — PRONTO PARA COLETA"
        } else "ROVER CONECTADO — AGUARDANDO RTK FIX"
        status.text = resumoConferenciaRover(conferencia)
        val devePersistir = mudouSolucao || (
            conferencia.solucao == EstadoSolucaoGnss.RTK_FIX &&
                conferencia.recebidaEmMillis - ultimaPersistenciaConferenciaRoverMillis >= 30_000L
            )
        if (devePersistir && GerenciadorArquivosObra.salvarObra(this, obra)) {
            ultimaPersistenciaConferenciaRoverMillis = conferencia.recebidaEmMillis
        }
    }

    private fun resumoConferenciaRover(conferencia: ConferenciaRoverRtk): String = buildString {
        append("ROVER: ${conferencia.solucao.rotulo} · GGA ${conferencia.qualidadeGga ?: "—"}")
        append(" · satélites ${conferencia.satelites ?: "—"}")
        append(" · PDOP/HDOP/VDOP ${numero(conferencia.pdop)} / ${numero(conferencia.hdop)} / ${numero(conferencia.vdop)}")
        append("\nPrecisão H/V: ${metros(conferencia.precisaoHorizontalMetros)} / ${metros(conferencia.precisaoVerticalMetros)}")
        append(if (conferencia.solucao == EstadoSolucaoGnss.RTK_FIX) " · LIBERADO" else " · aguarde RTK FIX")
    }

    private fun numero(valor: Double?): String = valor?.let { String.format(Locale.US, "%.2f", it) } ?: "—"
    private fun metros(valor: Double?): String = valor?.let { String.format(Locale.US, "%.3f m", it) } ?: "não informado"

    private fun atualizarEstadoBotaoColeta(rtkFix: Boolean) {
        botaoEntrarColeta.text = "INICIAR COLETA"
        botaoEntrarColeta.isEnabled = rtkFix
        botaoEntrarColeta.alpha = if (rtkFix) 1.0f else 0.72f
        botaoEntrarColeta.backgroundTintList = ColorStateList.valueOf(
            Color.parseColor(if (rtkFix) "#16A34A" else "#EAB308")
        )
    }

    private fun testarNmeaRover() {
        val mac = macSelecionado(spinnerRover) ?: return mensagem("Selecione o Rover pareado para testar NMEA.")
        encerrarBaseAntesDoRover(mac)
        recebeuLinhaNmeaRover = false
        recebeuGgaRover = false
        monitorRover.removeCallbacks(avisarSemNmeaRover)
        monitorRover.postDelayed(avisarSemNmeaRover, 15_000L)
        status.text = "Testando NMEA passivo do Rover; aguardando GGA…"
        probeRover.conectar(mac, { linha ->
            runOnUiThread {
                recebeuLinhaNmeaRover = true
                monitorRover.removeCallbacks(avisarSemNmeaRover)
                val gga = NmeaGga.interpretar(linha)
                if (gga != null) {
                    recebeuGgaRover = true
                    status.text = "ROVER: GGA recebido · qualidade ${gga.qualidade}. Transporte NMEA confirmado; isto não declara RTK FIX."
                } else if (!recebeuGgaRover) {
                    status.text = "ROVER: mensagem NMEA recebida; aguardando GGA para posição e qualidade."
                }
            }
        }, { estado -> runOnUiThread { status.text = estado } })
    }

    private fun encerrarBaseAntesDoRover(macRover: String) {
        monitorBase.removeCallbacks(avisarSemGgaBase)
        val macBase = macSelecionado(spinnerBase) ?: obra.configuracaoRtk.receptorBase?.macBluetooth
        Log.i("GNSS_SPP", "SPP_TROCA_BASE_ROVER base=${macBase ?: "desconhecida"} rover=$macRover")
        probeBase.desconectar()
    }

    private fun encerrarRoverAntesDaBase(macBase: String) {
        monitorRover.removeCallbacks(avisarSemNmeaRover)
        val macRover = macSelecionado(spinnerRover) ?: obra.configuracaoRtk.receptorRover?.macBluetooth
        Log.i("GNSS_SPP", "SPP_TROCA_ROVER_BASE rover=${macRover ?: "desconhecido"} base=$macBase")
        probeRover.desconectar()
        SessaoLevantamentoGnss.desconectarRover()
    }

    private fun entrarColeta() {
        val config = obra.configuracaoRtk
        PreparacaoSessaoRtkValidacao.validarParaColeta(config)?.let { return mensagem(it) }
        config.estado = "SESSÃO ROVER ABERTA"
        if (!GerenciadorArquivosObra.salvarObra(this, obra)) return mensagem("Não foi possível registrar a abertura da sessão de coleta.")
        startActivity(Intent(this, UnifiedMapActivity::class.java)
            .putExtra(UnifiedMapActivity.EXTRA_MODULO, ModuloOperacional.TOPOGRAFIA.name))
    }

    private fun exibirResumo(base: BaseObraRtk) {
        val c = base.utm ?: return
        val radio = obra.configuracaoRtk.perfilRadioUhf
        val obs = obra.configuracaoRtk.perfilObservacaoGnss
        resumo.text = String.format(
            Locale.US,
            "%s · %s · %s\nUTM N %.3f · E %.3f · Z %.3f\nAntena %s · %.3f m · %d épocas · ID RTK %d\nUHF canal %d · %.3f MHz · %s\n%s · máscara %d° · %d Hz · PP %s",
            base.nomePonto, base.metodo.name, base.perfil.name,
            c.norte, c.este, c.altitude,
            obs.modeloAntena, base.alturaAntenaMetros, base.epocas, base.idBaseRtk,
            radio.canal, radio.frequenciaMhz,
            if (radio.confirmadoNoReceptor) "receptor confirmado" else "confirmação pendente",
            obs.modeloRadioInterno, obs.mascaraElevacaoGraus, obs.frequenciaPosicaoHz,
            if (obs.registrarPosProcessamento) obs.tipoArquivoBruto else "desligado"
        )
    }

    private fun mensagem(texto: String) = Toast.makeText(this, texto, Toast.LENGTH_LONG).show()

    override fun onPause() {
        super.onPause()
    }

    override fun onStart() {
        super.onStart()
        SessaoLevantamentoGnss.observar(observadorSessaoRover)
    }

    override fun onStop() {
        SessaoLevantamentoGnss.removerObservador(observadorSessaoRover)
        super.onStop()
    }

    override fun onDestroy() {
        monitorBase.removeCallbacks(avisarSemGgaBase)
        monitorRover.removeCallbacks(avisarSemNmeaRover)
        probeBase.desconectar()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_OBRA_ID = "OBRA_ID_CONFIG_RTK"
        private const val REQUEST_BLUETOOTH = 301
    }
}

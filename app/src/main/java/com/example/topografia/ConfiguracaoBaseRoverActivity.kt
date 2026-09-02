package com.example.topografia

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
    /** Última média mostrada nesta tela; evita perder a referência no clique de fixação. */
    private var mediaVisivel: MediaBaseGnssConfirmada? = null
    private val avisarSemGgaBase = Runnable {
        if (!recebeuEpocaBase && estatistica.quantidade() == 0) {
            status.text = "BASE conectada por SPP, porém sem GGA. Ative a saída NMEA GGA a 1 Hz no controlador e mantenha esta tela aberta."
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
    private lateinit var spinnerPerfilBase: Spinner
    private lateinit var spinnerBaseCadastrada: Spinner
    private lateinit var codigoBase: EditText
    private lateinit var registrarBruto: CheckBox
    private lateinit var confirmarControlador: CheckBox
    private lateinit var idBaseRtk: EditText
    private lateinit var confirmarPerfilRadio: CheckBox
    private lateinit var spinnerCanalUhf: Spinner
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
        spinnerPerfilBase = findViewById(R.id.spPerfilBase)
        spinnerBaseCadastrada = findViewById(R.id.spBaseCadastrada)
        codigoBase = findViewById(R.id.edtCodigoBase)
        registrarBruto = findViewById(R.id.chkArquivoBruto)
        confirmarControlador = findViewById(R.id.chkConfirmarControlador)
        idBaseRtk = findViewById(R.id.edtIdBaseRtk)
        confirmarPerfilRadio = findViewById(R.id.chkConfirmarPerfilRadio)
        spinnerCanalUhf = findViewById(R.id.spCanalUhf)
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

        findViewById<TextView>(R.id.txtTituloObra).text = "OBRA ATIVA · ${obra.nome.uppercase()}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ActivityCompat.checkSelfPermission(this, android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.BLUETOOTH_CONNECT), REQUEST_BLUETOOTH)
        }
        configurarSpinners()
        preencherConfiguracaoExistente()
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
        findViewById<Button>(R.id.btnEntrarColeta).setOnClickListener { entrarColeta() }
        findViewById<View>(R.id.btnVoltarConfiguracao).setOnClickListener { finish() }
        atualizarModo()
        atualizarEpocasBase()
    }

    @SuppressLint("MissingPermission")
    private fun configurarSpinners() {
        spinnerDatum.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, DatumObra.values().map { it.name })
        spinnerFuso.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, (18..25).map { "$it S" })
        spinnerPerfilBase.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Base · rádio interno", "Base · rádio externo"))
        spinnerCanalUhf.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, CatalogoRadioUhfZenith25.opcoes())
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
    }

    private fun atualizarSpinnerBases(preferida: String? = obra.configuracaoRtk.base?.nomePonto) {
        val itens = listOf(ItemBaseCadastrada(null)) + RedeBasesGeodesicas.listar(obra.configuracaoRtk).map(::ItemBaseCadastrada)
        spinnerBaseCadastrada.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, itens)
        val codigo = preferida?.let(ReferenciaBaseObra::normalizarNome)
        val indice = itens.indexOfFirst { item -> item.base?.nomePonto?.let(ReferenciaBaseObra::normalizarNome) == codigo }
        spinnerBaseCadastrada.setSelection(indice.coerceAtLeast(0))
    }

    private fun preencherConfiguracaoExistente() {
        val config = obra.configuracaoRtk
        spinnerDatum.setSelection(DatumObra.values().indexOf(config.sistema.datum).coerceAtLeast(0))
        spinnerFuso.setSelection((config.sistema.fusoUtm - 18).coerceIn(0, 7))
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
            confirmarPerfilRadio.isChecked = config.perfilRadioUhf.confirmadoNoReceptor
            spinnerCanalUhf.setSelection(CatalogoRadioUhfZenith25.indiceDoCanal(config.perfilRadioUhf.canal))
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
            when (base.metodo) {
                MetodoBase.MEDIA_GNSS -> metodo.check(R.id.rbMediaGnss)
                MetodoBase.COORDENADA_CONHECIDA -> metodo.check(R.id.rbCoordenadaConhecida)
                MetodoBase.ORIGEM_LOCAL -> metodo.check(R.id.rbOrigemLocal)
            }
            exibirResumo(base)
            preencherReferenciaEstavel(
                titulo = "REFERÊNCIA FIXA DA OBRA · ${base.nomePonto.uppercase()}",
                coordenada = base.utm,
                detalhe = "N/E/Z bloqueados na primeira fixação · ${base.epocas} épocas"
            )
            if (base.coordenadaFixada || base.utm != null) {
                botaoFixarBase.text = "REOCUPAR ${base.nomePonto.uppercase()} · COORDENADA FIXA"
                status.text = "${base.nomePonto.uppercase()} está fixada nesta obra. N/E/Z serão reutilizados ao reocupar o marco."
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
        findViewById<View>(R.id.cardCoordenadaManual).visibility = if (coleta) View.GONE else View.VISIBLE
        findViewById<Button>(R.id.btnConectarBase).isEnabled = coleta
        botaoFixarBase.text = when {
            coleta -> "FIXAR BASE COM MÉDIA DE 30 ÉPOCAS"
            local -> "FIXAR ORIGEM LOCAL 0,0,0"
            else -> "FIXAR BASE COM COORDENADAS MANUAIS"
        }
        if (local) {
            norte.setText("0.000"); este.setText("0.000"); altitude.setText("0.000")
        }
    }

    private fun sistema(): SistemaCoordenadasObra {
        val datum = DatumObra.valueOf(spinnerDatum.selectedItem.toString())
        val fuso = spinnerFuso.selectedItem.toString().substringBefore(' ').toInt()
        return SistemaCoordenadasObra(datum, fuso, 'S')
    }

    private fun macSelecionado(spinner: Spinner): String? {
        val texto = spinner.selectedItem?.toString() ?: return null
        return texto.substringAfter("|", "").trim().takeIf { it.matches(Regex("([0-9A-F]{2}:){5}[0-9A-F]{2}", RegexOption.IGNORE_CASE)) }
    }

    private fun nomeSelecionado(spinner: Spinner): String = spinner.selectedItem?.toString()?.substringBefore("|")?.trim().orEmpty()

    private fun conectarBase() {
        val marco = ReferenciaBaseObra.normalizarNome(nomeBase.text.toString())
        if (marco.isBlank()) return mensagem("Informe ou ative o código da Base antes de iniciar a média GNSS.")
        val mac = macSelecionado(spinnerBase) ?: return mensagem("Selecione a Base pareada.")
        val s = sistema()
        estatistica.limpar()
        recebeuEpocaBase = false
        monitorBase.removeCallbacks(avisarSemGgaBase)
        monitorBase.postDelayed(avisarSemGgaBase, 10_000L)
        status.text = "Conectando à Base por SPP; aguardando GGA válido…"
        probeBase.conectar(mac, { linha ->
            val gga = NmeaGga.interpretar(linha) ?: return@conectar
            if (!NmeaGga.ehEpocaValida(gga)) {
                runOnUiThread {
                    status.text = "BASE: GGA recebido com qualidade ${gga.qualidade}; época não contabilizada."
                    atualizarEpocasBase()
                }
                return@conectar
            }
            val utm = TransformaUTM.converterParaUtm(gga.latitude, gga.longitude, s.fusoUtm, s.datum.name)
            estatistica.adicionar(CoordenadaUtm(utm.norte, utm.este, gga.altitude))
            runOnUiThread {
                recebeuEpocaBase = true
                monitorBase.removeCallbacks(avisarSemGgaBase)
                val r = estatistica.resultado() ?: return@runOnUiThread
                val confirmada = r.epocas >= ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE
                status.text = String.format(
                    Locale.US,
                    "BASE: %d/%d épocas GGA válidas · qualidade %d%s",
                    r.epocas,
                    ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE,
                    gga.qualidade,
                    if (confirmada) " · REGISTRO CONFIRMADO" else " · aguardando"
                )
                if (mediaDoMarco(nomeBase.text.toString()) == null && !ReferenciaBaseObra.ehMesmoMarco(obra.configuracaoRtk.base, nomeBase.text.toString())) {
                    resumo.text = String.format(Locale.US, "LEITURA AO VIVO · AINDA NÃO FIXADA\nN %.3f m · E %.3f m · Z %.3f m\nσH %.3f m · σV %.3f m", r.media.norte, r.media.este, r.media.altitude, r.desvioHorizontal, r.desvioVertical)
                }
                obra.configuracaoRtk.receptorBase = ReceptorObraRtk(nomeSelecionado(spinnerBase), mac, System.currentTimeMillis())
                registrarMediaConfirmadaSeNecessario(r)
                atualizarEpocasBase()
            }
        }, { estado -> runOnUiThread { status.text = estado } })
    }

    private fun atualizarEpocasBase() {
        val quantidade = estatistica.quantidade()
        val minimo = ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE
        val baseFixada = obra.configuracaoRtk.base
        val mediaPersistida = mediaDoMarco(nomeBase.text.toString())
        epocasBase.text = when {
            ReferenciaBaseObra.ehMesmoMarco(baseFixada, nomeBase.text.toString()) -> "REFERÊNCIA FIXA: ${baseFixada?.nomePonto?.uppercase()} · ${baseFixada?.epocas} ÉPOCAS ORIGINAIS · RASTREIO ATUAL: $quantidade"
            mediaPersistida != null -> "MÉDIA ESTÁVEL: ${mediaPersistida.epocas}/$minimo · RASTREIO ATUAL: $quantidade"
            quantidade >= minimo -> {
            "ÉPOCAS DA BASE: $quantidade/$minimo VÁLIDAS · REGISTRO CONFIRMADO"
            }
            else -> {
            "ÉPOCAS DA BASE: $quantidade/$minimo VÁLIDAS · AGUARDANDO GGA VÁLIDO"
            }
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
        obra.configuracaoRtk = obra.configuracaoRtk.copy(mediaBaseGnssConfirmada = media)
        GerenciadorDados.salvarObra(this, obra)
        preencherCoordenadaMedia(media)
        resumo.text = resumoMedia(media)
        status.text = "BASE: média de 30 épocas GGA válidas registrada na obra. Informe nome, altura e confirmações para fixar."
    }

    private fun preencherCoordenadaMedia(media: MediaBaseGnssConfirmada) {
        mediaVisivel = media
        norte.setText(media.utm.norte.toString())
        este.setText(media.utm.este.toString())
        altitude.setText(media.utm.altitude.toString())
        preencherReferenciaEstavel(
            titulo = "MÉDIA ESTÁVEL · ${media.nomeMarco.ifBlank { "BASE PENDENTE" }} · ${media.epocas} ÉPOCAS VÁLIDAS",
            coordenada = media.utm,
            detalhe = String.format(Locale.US, "σH %.3f m · σV %.3f m · não acompanha a leitura de 1 Hz", media.desvioHorizontal, media.desvioVertical)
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
            titulo = "REFERÊNCIA FIXA DA OBRA · ${base.nomePonto.uppercase()}",
            coordenada = base.utm,
            detalhe = "N/E/Z preservados da primeira fixação · ${base.epocas} épocas"
        )
        resumo.text = String.format(
            Locale.US,
            "BASE FIXADA NA OBRA\n%s\nN %.3f m · E %.3f m · Z %.3f m\nMédia nova não substitui esta referência",
            base.nomePonto.uppercase(), base.utm?.norte ?: 0.0, base.utm?.este ?: 0.0, base.utm?.altitude ?: 0.0
        )
    }

    /** Campo estável: atualizado apenas por uma média confirmada ou Base já fixada. */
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
        "MÉDIA GNSS CONFIRMADA\nN %.3f m · E %.3f m · Z %.3f m\nσH %.3f m · σV %.3f m · %d épocas",
        media.utm.norte,
        media.utm.este,
        media.utm.altitude,
        media.desvioHorizontal,
        media.desvioVertical,
        media.epocas
    )

    private fun mediaDoMarco(nome: String): MediaBaseGnssConfirmada? {
        val media = obra.configuracaoRtk.mediaBaseGnssConfirmada ?: return null
        val marco = ReferenciaBaseObra.normalizarNome(nome)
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
        if (nome.isBlank() || altura == null || altura <= 0.0) return mensagem("Informe o ponto da base e uma altura de antena maior que zero.")
        val metodoSelecionado = when (metodo.checkedRadioButtonId) {
            R.id.rbMediaGnss -> MetodoBase.MEDIA_GNSS
            R.id.rbCoordenadaConhecida -> MetodoBase.COORDENADA_CONHECIDA
            else -> MetodoBase.ORIGEM_LOCAL
        }
        val resultado = estatistica.resultado()
        val idRtk = idBaseRtk.text.toString().trim().toIntOrNull() ?: return mensagem("Informe o ID RTK da Base entre 0 e 4095.")
        val canalUhf = spinnerCanalUhf.selectedItemPosition
        val frequenciaUhf = CatalogoRadioUhfZenith25.frequencia(canalUhf) ?: return mensagem("Selecione um canal UHF válido.")
        val perfilRadio = PerfilRadioUhf(canal = canalUhf, frequenciaMhz = frequenciaUhf, idBaseRtk = idRtk, confirmadoNoReceptor = confirmarPerfilRadio.isChecked)
        ValidacaoSessaoRtk.validarPerfilRadio(perfilRadio)?.let { return mensagem(it) }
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
        ValidacaoSessaoRtk.validarPerfilObservacao(perfilObservacao)?.let { return mensagem(it) }
        val baseExistente = RedeBasesGeodesicas.listar(obra.configuracaoRtk).firstOrNull {
            ReferenciaBaseObra.normalizarNome(it.nomePonto) == nome
        }
        val reocupacao = ReferenciaBaseObra.ehMesmoMarco(baseExistente, nome)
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
            // A média confirmada É a coordenada N/E/Z da Base: não há entrada manual neste modo.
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
            coordenadaFixada = true,
            origemCoordenada = baseAnterior?.origemCoordenada ?: if (metodoSelecionado == MetodoBase.MEDIA_GNSS) OrigemCoordenadaBase.MEDIA_GNSS_30_EPOCAS else OrigemCoordenadaBase.MANUAL_CONHECIDA
        )
        ValidacaoSessaoRtk.validarBase(base)?.let { return mensagem(it) }
        val configuracaoAnterior = obra.configuracaoRtk
        val estado = if (base.confirmadaNoControlador) "BASE CONFIRMADA NO CONTROLADOR" else "BASE FIXADA — CONFIRMAÇÃO DO CONTROLADOR PENDENTE"
        obra.configuracaoRtk = obra.configuracaoRtk.copy(
            sistema = sistema(), base = base,
            mediaBaseGnssConfirmada = mediaConfirmada ?: obra.configuracaoRtk.mediaBaseGnssConfirmada,
            bases = RedeBasesGeodesicas.incluirOuAtualizar(RedeBasesGeodesicas.listar(obra.configuracaoRtk), base),
            perfilRadioUhf = perfilRadio,
            perfilObservacaoGnss = perfilObservacao,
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
        exibirResumo(base)
        atualizarSpinnerBases(base.nomePonto)
        botaoFixarBase.text = "REOCUPAR ${base.nomePonto.uppercase()} · COORDENADA FIXA"
        status.text = if (reocupacao) {
            "${base.nomePonto.uppercase()} reocupada com a coordenada fixa da primeira medição."
        } else if (base.confirmadaNoControlador) {
            "Base registrada e confirmada pelo operador. Conecte o Rover para validar a solução."
        } else {
            "Base registrada. Configure/inicie a transmissão no controlador e marque a confirmação antes do Rover."
        }
        mensagem(if (pontoBase == null) "${base.nomePonto} já está registrada na caderneta; a coordenada fixa foi preservada." else "Base fixada e registrada como P${pontoBase.numeroPonto} · ${pontoBase.codigo} na caderneta. Nenhum comando UHF foi enviado pelo aplicativo.")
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
        val mac = macSelecionado(spinnerRover) ?: return mensagem("Selecione o Rover pareado.")
        probeRover.conectar(mac, { linha ->
            val gga = NmeaGga.interpretar(linha) ?: return@conectar
            runOnUiThread { status.text = "ROVER conectado · qualidade GGA ${gga.qualidade}. Verifique RTK FIX no controlador." }
        }, { estado -> runOnUiThread { status.text = estado } })
        obra.configuracaoRtk.receptorRover = ReceptorObraRtk(nomeSelecionado(spinnerRover), mac, System.currentTimeMillis())
        obra.configuracaoRtk.estado = "ROVER CONECTADO — AGUARDANDO SOLUÇÃO RTK"
        GerenciadorDados.salvarObra(this, obra)
    }

    /** Diagnóstico de transporte: não persiste o Rover nem inicia sessão de coleta. */
    private fun testarNmeaRover() {
        val mac = macSelecionado(spinnerRover) ?: return mensagem("Selecione o Rover pareado para testar NMEA.")
        recebeuLinhaNmeaRover = false
        monitorRover.removeCallbacks(avisarSemNmeaRover)
        monitorRover.postDelayed(avisarSemNmeaRover, 15_000L)
        status.text = "Testando NMEA passivo do Rover; aguardando GGA…"
        probeRover.conectar(mac, { linha ->
            runOnUiThread {
                recebeuLinhaNmeaRover = true
                monitorRover.removeCallbacks(avisarSemNmeaRover)
                val gga = NmeaGga.interpretar(linha)
                status.text = if (gga != null) {
                    "ROVER: GGA recebido · qualidade ${gga.qualidade}. Transporte NMEA confirmado; isto não declara RTK FIX."
                } else {
                    "ROVER: mensagem NMEA recebida; aguardando GGA para posição e qualidade."
                }
            }
        }, { estado -> runOnUiThread { status.text = estado } })
    }

    private fun entrarColeta() {
        val config = obra.configuracaoRtk
        if (config.base == null || !config.base!!.confirmadaNoControlador || !config.perfilRadioUhf.confirmadoNoReceptor || config.receptorRover == null) return mensagem("Valide Base e perfil UHF no receptor, então conecte o Rover antes da coleta.")
        config.estado = "SESSÃO ROVER ABERTA"
        GerenciadorDados.salvarObra(this, obra)
        probeRover.desconectar()
        startActivity(Intent(this, ColetaDadosActivity::class.java)
            .putExtra(ColetaDadosActivity.EXTRA_OBRA_ID, obra.id)
            .putExtra(ColetaDadosActivity.EXTRA_ROVER_MAC, config.receptorRover?.macBluetooth))
    }

    private fun exibirResumo(base: BaseObraRtk) {
        val c = base.utm ?: return
        val radio = obra.configuracaoRtk.perfilRadioUhf
        val obs = obra.configuracaoRtk.perfilObservacaoGnss
        resumo.text = String.format(Locale.US, "%s · %s · %s\nUTM N %.3f · E %.3f · Z %.3f\nAntena %s · %.3f m · %d épocas · ID RTK %d\nUHF canal %d · %.3f MHz · %s\n%s · máscara %d° · %d Hz · PP %s", base.nomePonto, base.metodo.name, base.perfil.name, c.norte, c.este, c.altitude, obs.modeloAntena, base.alturaAntenaMetros, base.epocas, base.idBaseRtk, radio.canal, radio.frequenciaMhz, if (radio.confirmadoNoReceptor) "receptor confirmado" else "confirmação pendente", obs.modeloRadioInterno, obs.mascaraElevacaoGraus, obs.frequenciaPosicaoHz, if (obs.registrarPosProcessamento) obs.tipoArquivoBruto else "desligado")
    }

    private fun mensagem(texto: String) = Toast.makeText(this, texto, Toast.LENGTH_LONG).show()

    override fun onDestroy() {
        monitorBase.removeCallbacks(avisarSemGgaBase)
        monitorRover.removeCallbacks(avisarSemNmeaRover)
        probeBase.desconectar()
        probeRover.desconectar()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_OBRA_ID = "OBRA_ID_CONFIG_RTK"
        private const val REQUEST_BLUETOOTH = 301
    }
}

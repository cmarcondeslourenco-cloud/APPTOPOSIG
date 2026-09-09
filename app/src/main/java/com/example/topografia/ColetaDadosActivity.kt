package com.example.topografia

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import java.util.Locale

/** Tela operacional única. O receptor é observado passivamente e nunca configurado. */
class ColetaDadosActivity : AppCompatActivity() {
    private lateinit var obra: Obra
    private val probeRover = GnssBluetoothProbe()
    private val relogio = Handler(Looper.getMainLooper())
    private var observacaoGnss: ObservacaoGnss? = null
    private var coordenadaRover: CoordenadaColetaDados? = null
    private var estadoConexao = EstadoConexaoBluetooth.DESCONECTADO
    private var detalheConexao = "Rover não iniciado."
    private var leituraPausada = false
    private var conexaoIniciada = false
    private var macRover: String? = null

    private lateinit var fonte: RadioGroup
    private lateinit var blocoManual: View
    private lateinit var numero: TextView
    private lateinit var codigo: AutoCompleteTextView
    private lateinit var observacao: EditText
    private lateinit var altura: EditText
    private lateinit var operador: EditText
    private lateinit var camada: Spinner
    private lateinit var norteManual: EditText
    private lateinit var esteManual: EditText
    private lateinit var cotaManual: EditText
    private lateinit var txtBluetooth: TextView
    private lateinit var txtFonte: TextView
    private lateinit var txtSolucao: TextView
    private lateinit var txtIdade: TextView
    private lateinit var txtQualidade: TextView
    private lateinit var txtPosicaoGeo: TextView
    private lateinit var txtPosicaoUtm: TextView
    private lateinit var txtSrc: TextView
    private lateinit var txtPrevia: TextView
    private lateinit var txtMotivoSalvar: TextView
    private lateinit var btnSalvar: Button
    private lateinit var btnPausar: Button

    private val atualizador = object : Runnable {
        override fun run() {
            atualizarPainel()
            relogio.postDelayed(this, 1_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_coleta_dados)
        val obraId = intent.getLongExtra(EXTRA_OBRA_ID, -1L)
        // GARANTIA P0: Carregamento mandatório do arquivo completo. 
        // Nunca usar o resumo da lista de projetos para operação ativa.
        obra = GerenciadorArquivosObra.carregarObra(this, obraId)
            ?: run {
                mensagem("Erro ao carregar os dados da obra. O arquivo pode estar corrompido.")
                finish()
                return
            }
        SessaoSIG.projetoAtivo = obra
        macRover = intent.getStringExtra(EXTRA_ROVER_MAC)
            ?: obra.configuracaoRtk.receptorRover?.macBluetooth?.takeIf { it.isNotBlank() }

        vincularCampos()
        configurarFormulario()
        configurarAcoes()
        atualizarPainel()
        relogio.post(atualizador)
    }

    private fun vincularCampos() {
        fonte = findViewById(R.id.rgFonteColetaDados)
        blocoManual = findViewById(R.id.cardCoordenadaManualColetaDados)
        numero = findViewById(R.id.txtNumeroColetaDados)
        codigo = findViewById(R.id.edtCodigoColetaDados)
        observacao = findViewById(R.id.edtObservacaoColetaDados)
        altura = findViewById(R.id.edtAlturaColetaDados)
        operador = findViewById(R.id.edtOperadorColetaDados)
        camada = findViewById(R.id.spCamadaColetaDados)
        norteManual = findViewById(R.id.edtNorteColetaDados)
        esteManual = findViewById(R.id.edtEsteColetaDados)
        cotaManual = findViewById(R.id.edtCotaColetaDados)
        txtBluetooth = findViewById(R.id.txtBluetoothColetaDados)
        txtFonte = findViewById(R.id.txtFonteColetaDados)
        txtSolucao = findViewById(R.id.txtSolucaoColetaDados)
        txtIdade = findViewById(R.id.txtIdadeColetaDados)
        txtQualidade = findViewById(R.id.txtQualidadeColetaDados)
        txtPosicaoGeo = findViewById(R.id.txtPosicaoGeoColetaDados)
        txtPosicaoUtm = findViewById(R.id.txtPosicaoUtmColetaDados)
        txtSrc = findViewById(R.id.txtSrcColetaDados)
        txtPrevia = findViewById(R.id.txtPreviaColetaDados)
        txtMotivoSalvar = findViewById(R.id.txtMotivoSalvarColetaDados)
        btnSalvar = findViewById(R.id.btnSalvarColetaDados)
        btnPausar = findViewById(R.id.btnPausarColetaDados)
    }

    private fun configurarFormulario() {
        findViewById<TextView>(R.id.txtObraColetaDados).text = obra.nome
        numero.text = "P${obra.proximoNumeroPontoColetado()}"
        val sistema = obra.configuracaoRtk.sistema
        txtSrc.text = "SRC UTM · ${sistema.datum} · fuso ${sistema.fusoUtm}${sistema.hemisferio}"

        val nomesCamadas = GerenciadorCamadasSig.listaCamadas.map { it.nome }.ifEmpty { listOf("GERAL") }
        camada.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, nomesCamadas)
        val codigosRecentes = (obra.pontosColetados.asReversed().map { it.codigo } +
            obra.pontos.asReversed().map { it.code } + GerenciadorDados.obterBibliotecaCodigos(this)).distinct().take(20)
        codigo.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, codigosRecentes))
        intent.getStringExtra(EXTRA_CODIGO_PRE_PREENCHIDO)?.takeIf { it.isNotBlank() }?.let(codigo::setText)
        intent.getStringExtra(EXTRA_ALTURA_BASTAO_PRE_PREENCHIDA)?.let(altura::setText)
        operador.setText(getSharedPreferences(PREFS_COLETA, MODE_PRIVATE).getString(KEY_OPERADOR, "").orEmpty())

        if (macRover == null) {
            findViewById<RadioButton>(R.id.rbRoverColetaDados).isEnabled = false
            fonte.check(R.id.rbManualColetaDados)
            detalheConexao = "Rover não informado na obra."
        }
        fonte.setOnCheckedChangeListener { _, _ ->
            blocoManual.visibility = if (fonteAtual() == FontePosicaoColeta.MANUAL) View.VISIBLE else View.GONE
            atualizarPainel()
        }
        val observador = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = atualizarPainel()
            override fun afterTextChanged(s: Editable?) = Unit
        }
        listOf(codigo, observacao, altura, operador, norteManual, esteManual, cotaManual).forEach { it.addTextChangedListener(observador) }
        blocoManual.visibility = if (fonteAtual() == FontePosicaoColeta.MANUAL) View.VISIBLE else View.GONE
    }

    private fun configurarAcoes() {
        findViewById<View>(R.id.btnVoltarColetaDados).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnAssistenteColetaDados).setOnClickListener {
            startActivity(Intent(this, AssistenteOperacionalActivity::class.java)
                .putExtra(AssistenteOperacionalActivity.EXTRA_INTENCAO, "COLETA_DADOS")
                .putExtra(AssistenteOperacionalActivity.EXTRA_MODULO, ModuloOperacional.LEVANTAMENTO_TOPOGRAFICO.name))
        }
        btnSalvar.setOnClickListener { prepararSalvamento() }
        btnPausar.setOnClickListener {
            leituraPausada = !leituraPausada
            if (leituraPausada) {
                probeRover.desconectar()
                conexaoIniciada = false
                estadoConexao = EstadoConexaoBluetooth.PAUSADO
                detalheConexao = "Leitura passiva pausada pelo operador."
            } else iniciarLeituraSePossivel()
            atualizarPainel()
        }
        findViewById<Button>(R.id.btnCadernetaColetaDados).setOnClickListener {
            startActivity(Intent(this, CadernetaObraActivity::class.java).putExtra(CadernetaObraActivity.EXTRA_OBRA_ID, obra.id))
        }
        findViewById<Button>(R.id.btnAbrirMapaColetaDados).setOnClickListener {
            startActivity(Intent(this, SigActivity::class.java).putExtra("abrir_mapa", true))
        }
        findViewById<Button>(R.id.btnBaseRoverColetaDados).setOnClickListener {
            startActivity(Intent(this, ConfiguracaoBaseRoverActivity::class.java)
                .putExtra(ConfiguracaoBaseRoverActivity.EXTRA_OBRA_ID, obra.id))
        }
    }

    override fun onResume() {
        super.onResume()
        if (!leituraPausada) iniciarLeituraSePossivel()
    }

    override fun onPause() {
        probeRover.desconectar()
        conexaoIniciada = false
        if (!leituraPausada) {
            estadoConexao = EstadoConexaoBluetooth.DESCONECTADO
            detalheConexao = "Leitura suspensa enquanto a tela não está ativa."
        }
        super.onPause()
    }

    private fun iniciarLeituraSePossivel() {
        val mac = macRover ?: return
        if (conexaoIniciada) return
        if (!temPermissaoBluetooth()) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.BLUETOOTH_CONNECT), REQUEST_BLUETOOTH)
            detalheConexao = "Autorize Bluetooth para observar o Rover."
            return
        }
        conexaoIniciada = true
        estadoConexao = EstadoConexaoBluetooth.CONECTANDO
        probeRover.conectarObservacoes(
            mac,
            onObservacao = { nova ->
                val sistema = obra.configuracaoRtk.sistema
                val coordenada = if (nova.possuiPosicaoGeografica()) {
                    val utm = TransformaUTM.converterParaUtm(nova.latitude!!, nova.longitude!!, sistema.fusoUtm, sistema.datum.name)
                    CoordenadaColetaDados(utm.norte, utm.este, nova.altitude!!)
                } else null
                runOnUiThread {
                    observacaoGnss = nova
                    coordenadaRover = coordenada
                    atualizarPainel()
                }
            },
            onEstado = { estado, detalhe ->
                runOnUiThread {
                    estadoConexao = estado
                    detalheConexao = detalhe
                    if (estado == EstadoConexaoBluetooth.ERRO || estado == EstadoConexaoBluetooth.DESCONECTADO) conexaoIniciada = false
                    atualizarPainel()
                }
            }
        )
    }

    private fun atualizarPainel() {
        if (!::fonte.isInitialized) return
        val fonteAtual = fonteAtual()
        val observada = if (fonteAtual == FontePosicaoColeta.ROVER_PASSIVO) observacaoGnss else null
        val coordenada = if (fonteAtual == FontePosicaoColeta.MANUAL) lerManual() else coordenadaRover
        val avaliacao = AvaliadorQualidadeColeta.avaliar(fonteAtual, coordenada, observada, criterioAtual())
        val idade = observada?.let { (System.currentTimeMillis() - it.recebidaEmMillis).coerceAtLeast(0L) }

        txtBluetooth.text = "Bluetooth\n${estadoConexao.rotulo}"
        txtFonte.text = "Fonte\n${fonteAtual.rotulo}"
        txtSolucao.text = "Solução\n${observada?.solucao?.rotulo ?: "Não informado"}"
        txtIdade.text = "Idade\n${idade?.let { String.format(Locale.US, "%.1f s", it / 1000.0) } ?: "não informada"}"
        txtQualidade.text = buildString {
            append("${avaliacao.indicador} · ${avaliacao.resumo}\n")
            append("Satélites: ${observada?.satelites ?: "não informado"} · ")
            append("PDOP/HDOP/VDOP: ${decimal(observada?.pdop)} / ${decimal(observada?.hdop)} / ${decimal(observada?.vdop)}\n")
            append("Precisão H/V: ${metros(observada?.precisaoHorizontalMetros)} / ${metros(observada?.precisaoVerticalMetros)}")
        }
        txtQualidade.setBackgroundColor(when (avaliacao.indicador) {
            IndicadorQualidade.ADEQUADA -> Color.rgb(4, 120, 87)
            IndicadorQualidade.ATENCAO -> Color.rgb(146, 92, 10)
            IndicadorQualidade.BLOQUEADA -> Color.rgb(153, 27, 27)
        })
        txtPosicaoGeo.text = if (observada?.possuiPosicaoGeografica() == true) {
            String.format(Locale.US, "Lat %.8f° · Lon %.8f°", observada.latitude, observada.longitude)
        } else "Latitude/longitude: não informadas para esta fonte"
        txtPosicaoUtm.text = coordenada?.let {
            String.format(Locale.US, "N %.3f m · E %.3f m · Z %.3f m", it.norte, it.este, it.altitude)
        } ?: "N/E/Z: posição válida não informada"
        btnPausar.text = if (leituraPausada) "Retomar leitura" else "Pausar leitura"

        val erroFormulario = ColetaDadosValidacao.validarFormulario(codigo.text.toString(), lerAltura(), operador.text.toString())
            ?: if (fonteAtual == FontePosicaoColeta.MANUAL) coordenada?.let(ColetaDadosValidacao::validarManual) else null
        val podeAcionar = erroFormulario == null && (avaliacao.podeSalvarDireto || avaliacao.permiteExcecaoJustificada)
        btnSalvar.isEnabled = podeAcionar
        btnSalvar.text = if (avaliacao.permiteExcecaoJustificada && erroFormulario == null) "SALVAR COM JUSTIFICATIVA" else "REVISAR E SALVAR PONTO"
        txtMotivoSalvar.text = erroFormulario ?: when {
            avaliacao.podeSalvarDireto -> "Pronto para revisar. ${avaliacao.resumo}"
            avaliacao.permiteExcecaoJustificada -> "Fora do critério: a justificativa será obrigatória."
            else -> "Coletar bloqueado: ${avaliacao.resumo}"
        }
        txtPrevia.text = montarPrevia(fonteAtual, coordenada, observada, avaliacao)
        txtBluetooth.contentDescription = detalheConexao
    }

    private fun prepararSalvamento() {
        val fonteAtual = fonteAtual()
        val coordenada = if (fonteAtual == FontePosicaoColeta.MANUAL) lerManual() else coordenadaRover
        val observada = if (fonteAtual == FontePosicaoColeta.ROVER_PASSIVO) observacaoGnss else null
        val erro = ColetaDadosValidacao.validarFormulario(codigo.text.toString(), lerAltura(), operador.text.toString())
            ?: coordenada?.let { if (fonteAtual == FontePosicaoColeta.MANUAL) ColetaDadosValidacao.validarManual(it) else null }
        if (erro != null || coordenada == null) return mensagem(erro ?: "Posição válida não informada.")
        val avaliacao = AvaliadorQualidadeColeta.avaliar(fonteAtual, coordenada, observada, criterioAtual())
        if (!avaliacao.podeSalvarDireto && !avaliacao.permiteExcecaoJustificada) return mensagem(avaliacao.resumo)
        if (avaliacao.permiteExcecaoJustificada) {
            val motivo = EditText(this).apply { hint = "Motivo técnico obrigatório"; minLines = 2 }
            AlertDialog.Builder(this)
                .setTitle("Salvar fora do critério?")
                .setMessage(avaliacao.resumo)
                .setView(motivo)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Confirmar e salvar", null)
                .create().also { dialogo ->
                    dialogo.setOnShowListener {
                        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                            val texto = motivo.text.toString().trim()
                            if (texto.isBlank()) motivo.error = "Informe o motivo." else {
                                dialogo.dismiss()
                                persistir(coordenada, observada, texto)
                            }
                        }
                    }
                    dialogo.show()
                }
        } else {
            AlertDialog.Builder(this)
                .setTitle("Confirmar ponto P${obra.proximoNumeroPontoColetado()}")
                .setMessage(montarPrevia(fonteAtual, coordenada, observada, avaliacao))
                .setNegativeButton("Voltar e revisar", null)
                .setPositiveButton("Salvar na caderneta") { _, _ -> persistir(coordenada, observada, null) }
                .show()
        }
    }

    private fun persistir(coordenada: CoordenadaColetaDados, observada: ObservacaoGnss?, motivoExcecao: String?) {
        val manual = fonteAtual() == FontePosicaoColeta.MANUAL
        val ponto = ColetaDadosValidacao.criarPonto(
            obra = obra,
            coordenada = coordenada,
            codigo = codigo.text.toString(),
            camada = camada.selectedItem?.toString().orEmpty(),
            observacao = observacao.text.toString(),
            origemManual = manual,
            alturaAntenaMetros = lerAltura(),
            operador = operador.text.toString(),
            equipamento = equipamentoAtual(manual),
            observacaoGnss = observada,
            salvoForaCriterio = motivoExcecao != null,
            motivoExcecaoQualidade = motivoExcecao
        )
        obra.pontosColetados += ponto
        if (!GerenciadorArquivosObra.salvarObra(this, obra)) {
            obra.pontosColetados.remove(ponto)
            return mensagem("Falha ao persistir o ponto; nenhum dado foi confirmado.")
        }
        VozAssistente.falar("Ponto ${ponto.numeroPonto} salvo.")
        getSharedPreferences(PREFS_COLETA, MODE_PRIVATE).edit().putString(KEY_OPERADOR, operador.text.toString().trim()).apply()
        codigo.text.clear()
        observacao.text.clear()
        if (manual) {
            norteManual.text.clear()
            esteManual.text.clear()
            cotaManual.text.clear()
        }
        numero.text = "P${obra.proximoNumeroPontoColetado()}"
        mensagem("P${ponto.numeroPonto} salvo e disponível na caderneta.")
        atualizarPainel()
    }

    private fun criterioAtual(): CriterioQualidadeColeta {
        val config = GerenciadorDados.obterTolerancias(this)
        return CriterioQualidadeColeta(
            exigirRtkFix = GerenciadorDados.obterConfiguracaoRTK(this).exigirRTKFix,
            verificarPrecisao = config.verificarPrecisao,
            limiteHorizontalMetros = config.limiteH,
            limiteVerticalMetros = config.limiteV,
            verificarDop = config.verificarGdop,
            limiteDop = config.limiteGdop
        )
    }

    private fun fonteAtual(): FontePosicaoColeta =
        if (fonte.checkedRadioButtonId == R.id.rbManualColetaDados) FontePosicaoColeta.MANUAL else FontePosicaoColeta.ROVER_PASSIVO

    private fun lerManual(): CoordenadaColetaDados? {
        fun valor(campo: EditText) = campo.text.toString().trim().replace(',', '.').toDoubleOrNull()
        return CoordenadaColetaDados(valor(norteManual) ?: return null, valor(esteManual) ?: return null, valor(cotaManual) ?: return null)
    }

    private fun lerAltura(): Double? = altura.text.toString().trim().replace(',', '.').toDoubleOrNull()

    private fun equipamentoAtual(manual: Boolean): String = if (manual) {
        "Entrada manual em ${Build.MODEL}"
    } else {
        val receptor = obra.configuracaoRtk.receptorRover
        listOfNotNull(receptor?.nome?.takeIf { it.isNotBlank() }, receptor?.macBluetooth?.takeIf { it.isNotBlank() })
            .joinToString(" · ").ifBlank { "Rover não identificado" }
    }

    private fun montarPrevia(
        fonte: FontePosicaoColeta,
        coordenada: CoordenadaColetaDados?,
        observada: ObservacaoGnss?,
        avaliacao: AvaliacaoQualidadeColeta
    ): String = buildString {
        append("P${obra.proximoNumeroPontoColetado()} · ${codigo.text.toString().ifBlank { "código pendente" }} · ${fonte.rotulo}\n")
        append(coordenada?.let { String.format(Locale.US, "N %.3f · E %.3f · Z %.3f m", it.norte, it.este, it.altitude) } ?: "Coordenada pendente")
        append("\nOperador: ${operador.text.toString().ifBlank { "não informado" }} · Altura: ${metros(lerAltura())}")
        append("\nSolução: ${observada?.solucao?.rotulo ?: "não informada"} · Qualidade: ${avaliacao.indicador}")
        append("\nEquipamento: ${equipamentoAtual(fonte == FontePosicaoColeta.MANUAL)}")
    }

    private fun decimal(valor: Double?): String = valor?.let { String.format(Locale.US, "%.2f", it) } ?: "não informado"
    private fun metros(valor: Double?): String = valor?.let { String.format(Locale.US, "%.3f m", it) } ?: "não informado"
    private fun temPermissaoBluetooth() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_BLUETOOTH) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) iniciarLeituraSePossivel()
            else {
                estadoConexao = EstadoConexaoBluetooth.ERRO
                detalheConexao = "Permissão Bluetooth negada; use MANUAL ou autorize nas configurações."
                atualizarPainel()
            }
        }
    }

    private fun mensagem(texto: String) = Toast.makeText(this, texto, Toast.LENGTH_LONG).show()

    override fun onDestroy() {
        relogio.removeCallbacks(atualizador)
        probeRover.desconectar()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_OBRA_ID = "OBRA_ID_COLETA_DADOS"
        const val EXTRA_ROVER_MAC = "ROVER_MAC_COLETA_DADOS"
        const val EXTRA_CODIGO_PRE_PREENCHIDO = "CODIGO_PRE_PREENCHIDO"
        const val EXTRA_ALTURA_BASTAO_PRE_PREENCHIDA = "ALTURA_BASTAO_PRE_PREENCHIDA"
        private const val REQUEST_BLUETOOTH = 402
        private const val PREFS_COLETA = "COLETA_OPERACIONAL"
        private const val KEY_OPERADOR = "ULTIMO_OPERADOR"
    }
}

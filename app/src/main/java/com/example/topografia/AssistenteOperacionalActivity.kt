package com.example.topografia

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.topografia.assistente.AcaoAssistente
import com.example.topografia.assistente.AssistenteOperacionalEspecializado
import com.example.topografia.assistente.AuditoriaAssistente
import com.example.topografia.assistente.ContextoOperacional
import com.example.topografia.assistente.DestinoFerramenta
import com.example.topografia.assistente.ExecutorFerramentasOperacionais
import com.example.topografia.assistente.InterpretadorComandoVoz
import com.example.topografia.assistente.IntencaoOperacional
import com.example.topografia.assistente.PlanejadorFechamentoTurno
import com.example.topografia.assistente.RespostaAssistente
import com.example.topografia.assistente.ToolManager
import com.example.topografia.assistente.ResultadoFerramenta
import android.speech.tts.TextToSpeech
import androidx.appcompat.widget.SwitchCompat
import java.util.Locale

class AssistenteOperacionalActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    private lateinit var seletorIntencao: Spinner
    private lateinit var textoResposta: TextView
    private lateinit var switchVoz: SwitchCompat
    private lateinit var botaoFalar: Button
    private lateinit var estadoVoz: TextView
    private lateinit var tts: TextToSpeech
    private lateinit var resposta: RespostaAssistente
    private var reconhecedor: SpeechRecognizer? = null
    private val moduloAtual: ModuloOperacional by lazy {
        intent.getStringExtra(EXTRA_MODULO)
            ?.let { valor -> ModuloOperacional.entries.firstOrNull { it.name == valor } }
            ?: ModuloOperacional.SIG
    }
    private val intencoesDisponiveis: List<IntencaoOperacional> by lazy {
        when (moduloAtual) {
            ModuloOperacional.LEVANTAMENTO_TOPOGRAFICO,
            ModuloOperacional.TOPOGRAFIA,
            ModuloOperacional.AGRIMENSURA -> listOf(
                IntencaoOperacional.COLETA_DADOS,
                IntencaoOperacional.LOCACAO_PONTOS,
                IntencaoOperacional.AUDITORIA_SESSAO
            )
            ModuloOperacional.SIG -> listOf(IntencaoOperacional.AUDITORIA_SESSAO)
            ModuloOperacional.TERRAPLENAGEM -> listOf(
                IntencaoOperacional.TERRAPLENAGEM,
                IntencaoOperacional.DRENAGEM,
                IntencaoOperacional.PAVIMENTACAO,
                IntencaoOperacional.AUDITORIA_SESSAO
            )
            ModuloOperacional.DIVISAO_DE_AREAS -> listOf(IntencaoOperacional.AUDITORIA_SESSAO)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_assistente_operacional)
        seletorIntencao = findViewById(R.id.spinnerIntencaoAssistente)
        textoResposta = findViewById(R.id.textRespostaAssistente)
        switchVoz = findViewById(R.id.switchModoMaosLivres)
        botaoFalar = findViewById(R.id.btnFalarComAssistente)
        estadoVoz = findViewById(R.id.textEstadoVozAssistente)
        
        tts = TextToSpeech(this, this)

        findViewById<TextView>(R.id.textModoAssistente).text = "Modo ativo: ${moduloAtual.titulo}"
        seletorIntencao.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, intencoesDisponiveis.map { it.titulo })
        intent.getStringExtra(EXTRA_INTENCAO)
            ?.let { valor -> intencoesDisponiveis.indexOfFirst { it.name == valor } }
            ?.takeIf { it >= 0 }
            ?.let { seletorIntencao.setSelection(it) }
        findViewById<Button>(R.id.btnAnalisarOperacao).setOnClickListener { analisar() }
        findViewById<Button>(R.id.btnExecutarAcaoAssistente).setOnClickListener { executarAcaoPrincipal() }
        findViewById<Button>(R.id.btnVoltarAssistente).setOnClickListener { finish() }
        botaoFalar.setOnClickListener { iniciarComandoPorVoz() }
        analisar()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts.language = Locale("pt", "BR")
    }

    private fun falar(texto: String) {
        if (switchVoz.isChecked) tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    private fun analisar() {
        val intencao = intencoesDisponiveis[seletorIntencao.selectedItemPosition]
        resposta = AssistenteOperacionalEspecializado.analisar(
            intencao,
            ContextoOperacional.de(SessaoSIG.projetoAtivo, moduloAtual)
        )
        textoResposta.text = resposta.paraExibicao()
        falar(resposta.resumo)
        AuditoriaAssistente.registrar(this, "Análise solicitada: ${intencao.titulo}")
    }

    private fun iniciarComandoPorVoz() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            atualizarEstadoVoz("Voz: reconhecimento indisponível neste aparelho.")
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), REQUISICAO_MICROFONE)
            return
        }
        iniciarEscuta()
    }

    private fun iniciarEscuta() {
        val escuta = reconhecedor ?: SpeechRecognizer.createSpeechRecognizer(this).also { criado ->
            reconhecedor = criado
            criado.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = atualizarEstadoVoz("Voz: ouvindo comando de campo…")
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = atualizarEstadoVoz("Voz: interpretando comando…")
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit

                override fun onResults(results: Bundle?) {
                    val frase = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                    if (frase.isNullOrBlank()) {
                        atualizarEstadoVoz("Voz: não foi possível entender. Tente novamente.")
                        return
                    }
                    aplicarComandoReconhecido(frase)
                }

                override fun onError(error: Int) {
                    val mensagem = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "erro de áudio"
                        SpeechRecognizer.ERROR_CLIENT -> "interrompida"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "sem permissão de microfone"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "sem conexão para o reconhecimento"
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "nenhum comando compreendido"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "serviço de voz ocupado"
                        SpeechRecognizer.ERROR_SERVER -> "erro do serviço de voz"
                        else -> "erro de reconhecimento"
                    }
                    atualizarEstadoVoz("Voz: $mensagem.")
                }
            })
        }
        atualizarEstadoVoz("Voz: preparando microfone…")
        escuta.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Diga uma operação disponível neste modo: ${intencoesDisponiveis.joinToString { it.titulo }}.")
        })
    }

    private fun aplicarComandoReconhecido(frase: String) {
        val intencao = InterpretadorComandoVoz.interpretar(frase)
        if (intencao == null) {
            atualizarEstadoVoz("Voz: ‘$frase’. Comando não reconhecido; selecione uma operação ou tente novamente.")
            AuditoriaAssistente.registrar(this, "Comando por voz não reconhecido: $frase")
            return
        }
        val indice = intencoesDisponiveis.indexOf(intencao)
        if (indice < 0) {
            atualizarEstadoVoz("Voz: ‘$frase’. ${intencao.titulo} não pertence ao modo ${moduloAtual.titulo}.")
            AuditoriaAssistente.registrar(this, "Comando por voz incompatível com ${moduloAtual.name}: ${intencao.name}")
            return
        }
        seletorIntencao.setSelection(indice)
        atualizarEstadoVoz("Voz: ‘$frase’. Operação entendida: ${intencao.titulo}.")
        AuditoriaAssistente.registrar(this, "Comando por voz entendido: ${intencao.titulo}")
        analisar()
    }

    private fun atualizarEstadoVoz(mensagem: String) {
        estadoVoz.text = mensagem
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUISICAO_MICROFONE) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            iniciarComandoPorVoz()
        } else {
            atualizarEstadoVoz("Voz: permissão de microfone não concedida.")
        }
    }

    private fun executarAcaoPrincipal() {
        val acao = resposta.acoesDisponiveis.firstOrNull() ?: return
        val contexto = ContextoOperacional.de(SessaoSIG.projetoAtivo, moduloAtual)
        
        // No SIG, usamos o ToolManager para orquestrar a execução segura
        val tentativa = ToolManager.executarFerramenta(
            this, acao, SessaoSIG.projetoAtivo, moduloAtual, confirmada = false
        )
        
        if (tentativa.resultado == ResultadoFerramenta.VALIDACAO_REPROVADA ||
            tentativa.resultado == ResultadoFerramenta.PERMISSAO_NEGADA) {
            AuditoriaAssistente.registrar(this, "Ação bloqueada pelo SIG: ${acao.name} - ${tentativa.mensagem}")
            Toast.makeText(this, tentativa.mensagem, Toast.LENGTH_LONG).show()
        } else if (acao.exigeConfirmacao) {
            AlertDialog.Builder(this)
                .setTitle("Confirmação de Segurança SIG")
                .setMessage("Executar ${acao.name}?\n\nO Agente Inteligente solicita sua autorização para prosseguir.")
                .setPositiveButton("Autorizar") { _, _ -> executar(acao, contexto) }
                .setNegativeButton("Negar", null)
                .show()
        } else executar(acao, contexto)
    }

    private fun executar(acao: AcaoAssistente, contexto: ContextoOperacional) {
        val retorno = ToolManager.executarFerramenta(
            this, acao, SessaoSIG.projetoAtivo, moduloAtual, confirmada = true
        )
        AuditoriaAssistente.registrar(this, "Agente Executou: ${acao.name}")
        
        when (retorno.destino) {
            DestinoFerramenta.MAPA_TOPOGRAFIA -> {
                startActivity(Intent(this, UnifiedMapActivity::class.java)
                    .putExtra(UnifiedMapActivity.EXTRA_MODULO, ModuloOperacional.TOPOGRAFIA.name))
                Toast.makeText(this, "Mapa topográfico pronto para a jornada de campo.", Toast.LENGTH_LONG).show()
            }
            DestinoFerramenta.MAPA_SIG -> {
                startActivity(Intent(this, SigActivity::class.java).putExtra("abrir_mapa", true))
                Toast.makeText(this, "Mapa SIG pronto para camadas e feições.", Toast.LENGTH_LONG).show()
            }
            DestinoFerramenta.PROJETOS -> {
                startActivity(Intent(this, SigActivity::class.java).putExtra("abrir_projetos", true))
                Toast.makeText(this, "Agente Administrativo: Revisão de projetos aberta.", Toast.LENGTH_SHORT).show()
            }
            DestinoFerramenta.FECHAMENTO_TURNO -> {
                val plano = PlanejadorFechamentoTurno.planejar(contexto)
                AlertDialog.Builder(this)
                    .setTitle("Plano de fechamento")
                    .setMessage(plano.resumo + "\n\nNenhum arquivo foi gerado automaticamente.")
                    .setPositiveButton("Entendi", null)
                    .show()
            }
            null -> Toast.makeText(this, retorno.mensagem, Toast.LENGTH_LONG).show()
        }
    }

    private fun descricao(acao: AcaoAssistente): String = when (acao) {
        AcaoAssistente.ABRIR_MAPA_TOPOGRAFICO -> "Abrir mapa topográfico"
        AcaoAssistente.ABRIR_MAPA_SIG -> "Abrir mapa SIG"
        AcaoAssistente.ABRIR_PROJETOS -> "Abrir projetos"
        AcaoAssistente.PREPARAR_COLETA -> "Preparar coleta"
        AcaoAssistente.REVISAR_DADOS -> "Revisar dados"
        AcaoAssistente.FECHAR_TURNO -> "Fechar turno"
    }

    override fun onDestroy() {
        reconhecedor?.destroy()
        tts.stop()
        tts.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_INTENCAO = "INTENCAO_ASSISTENTE"
        const val EXTRA_MODULO = "MODULO_ASSISTENTE"
        private const val REQUISICAO_MICROFONE = 401
    }
}

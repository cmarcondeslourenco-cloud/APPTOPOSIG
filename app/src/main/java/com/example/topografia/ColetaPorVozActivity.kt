package com.example.topografia

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.topografia.assistente.ComandoVozColeta
import com.example.topografia.assistente.InterpretadorComandoVozColeta
import java.util.Locale

/** Pré-preenche a coleta topográfica por voz; não mede, salva nem controla o receptor. */
class ColetaPorVozActivity : AppCompatActivity() {
    private var obraId: Long = -1L
    private var escuta: SpeechRecognizer? = null
    private var voz: TextToSpeech? = null
    private var vozPronta = false
    private var escutaPendente = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_coleta_por_voz)
        obraId = intent.getLongExtra(EXTRA_OBRA_ID, -1L)
        findViewById<Button>(R.id.btnOuvirColeta).setOnClickListener { iniciarEscuta() }
        findViewById<Button>(R.id.btnAbrirColetaPreenchida).setOnClickListener { abrirColeta() }
        findViewById<Button>(R.id.btnVoltarColetaVoz).setOnClickListener { finish() }
        voz = TextToSpeech(applicationContext) { status ->
            vozPronta = status == TextToSpeech.SUCCESS
            if (vozPronta) voz?.language = Locale("pt", "BR")
        }
    }

    private fun iniciarEscuta() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            informar("Reconhecimento por voz indisponível neste aparelho.")
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            escutaPendente = true
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_MICROFONE)
            return
        }
        escutaPendente = false
        val reconhecimento = escuta ?: SpeechRecognizer.createSpeechRecognizer(this).also { criado ->
            escuta = criado
            criado.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = informar("Ouvindo comando de coleta.")
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onResults(results: Bundle?) {
                    val frase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    aplicarComando(frase)
                }
                override fun onError(error: Int) {
                    informar(if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) "Não entendi o comando de coleta." else "Não foi possível ouvir o comando agora.")
                }
            })
        }
        reconhecimento.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Diga altura, código ou coletar o ponto.")
        })
    }

    private fun aplicarComando(frase: String?) {
        when (val comando = frase?.let(InterpretadorComandoVozColeta::interpretar)) {
            is ComandoVozColeta.DefinirAltura -> {
                findViewById<EditText>(R.id.edtAlturaColetaVoz).setText(comando.metrosFormatados)
                informar("Altura do bastão ajustada para ${comando.metrosFormatados.replace('.', ',')} metros.")
            }
            is ComandoVozColeta.DefinirCodigo -> {
                findViewById<EditText>(R.id.edtCodigoColetaVoz).setText(comando.codigo)
                informar("Código alterado para ${comando.codigo}.")
            }
            ComandoVozColeta.ColetarPonto -> abrirColeta()
            null -> informar("Comando não reconhecido. Diga altura, código ou coletar o ponto.")
        }
    }

    private fun abrirColeta() {
        if (obraId <= 0L) {
            informar("Obra não disponível para a coleta.")
            return
        }
        startActivity(Intent(this, ColetaDadosActivity::class.java)
            .putExtra(ColetaDadosActivity.EXTRA_OBRA_ID, obraId)
            .putExtra(ColetaDadosActivity.EXTRA_CODIGO_PRE_PREENCHIDO, findViewById<EditText>(R.id.edtCodigoColetaVoz).text.toString().trim())
            .putExtra(ColetaDadosActivity.EXTRA_ALTURA_BASTAO_PRE_PREENCHIDA, findViewById<EditText>(R.id.edtAlturaColetaVoz).text.toString().trim()))
    }

    private fun informar(mensagem: String) {
        findViewById<TextView>(R.id.txtStatusColetaVoz).text = mensagem
        Toast.makeText(this, mensagem, Toast.LENGTH_SHORT).show()
        if (vozPronta) voz?.speak(mensagem, TextToSpeech.QUEUE_FLUSH, null, "COLETA_VOZ")
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_MICROFONE) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED && escutaPendente) iniciarEscuta()
            else informar("Permissão de microfone não concedida.")
            escutaPendente = false
        }
    }

    override fun onDestroy() {
        escuta?.destroy()
        voz?.stop()
        voz?.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_OBRA_ID = "OBRA_ID_COLETA_VOZ"
        private const val REQUEST_MICROFONE = 451
    }
}

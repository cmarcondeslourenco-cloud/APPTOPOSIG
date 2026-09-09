package com.example.topografia

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Utilitário global para assistência de voz por TTS.
 * Garante uma única instância do motor de voz e facilita confirmações operacionais.
 */
object VozAssistente {
    private var tts: TextToSpeech? = null
    private var pronto = false
    private val filaPendente = mutableListOf<String>()

    fun inicializar(context: Context) {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("pt", "BR")
                pronto = true
                filaPendente.forEach { falar(it) }
                filaPendente.clear()
            }
        }
    }

    fun falar(mensagem: String, flush: Boolean = true) {
        if (!pronto) {
            filaPendente.add(mensagem)
            return
        }
        val modo = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts?.speak(mensagem, modo, null, "VOZ_TOPOGRAFIA")
    }

    fun encerrar() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        pronto = false
    }
}

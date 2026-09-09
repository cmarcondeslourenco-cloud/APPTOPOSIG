package com.example.topografia

import android.media.AudioManager
import android.media.ToneGenerator

object AudioFeedback {
    private val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
    
    /** Ativa ou desativa todos os sons do aplicativo */
    var enabled: Boolean = true

    private var lastBipTime: Long = 0

    fun bipSucesso() {
        if (!enabled) return
        // Bipe duplo agudo (Padrão Coletora)
        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 150)
    }

    fun bipErro() {
        if (!enabled) return
        // Som de erro grave
        toneGen.startTone(ToneGenerator.TONE_PROP_NACK, 300)
    }

    fun bipConectado() {
        if (!enabled) return
        // Confirmação de Link
        toneGen.startTone(ToneGenerator.TONE_PROP_ACK, 200)
    }

    fun bipEpoca() {
        if (!enabled) return
        // Som curto para cada época (Tick)
        toneGen.startTone(ToneGenerator.TONE_CDMA_PIP, 50)
    }

    fun bipClick() {
        if (!enabled) return
        // Som sutil de interface
        toneGen.startTone(ToneGenerator.TONE_DTMF_1, 50)
    }

    fun bipFixPerdido() {
        if (!enabled) return
        // Alerta de perda de RTK FIX (Bip descendente ou alternado)
        toneGen.startTone(ToneGenerator.TONE_CDMA_SOFT_ERROR_LITE, 400)
    }

    fun bipForaTolerancia() {
        if (!enabled) return
        // Alerta intermitente de precisão ruim
        toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 200)
    }

    fun bipAlvoProximo(distancia: Double) {
        if (!enabled) return
        
        val now = System.currentTimeMillis()
        
        // Determina o intervalo entre bips baseado na distância (sensor de ré)
        val intervalo = when {
            distancia < 0.05 -> 100L // Quase em cima (0-5cm): Bip muito rápido
            distancia < 0.20 -> 300L // Perto (5-20cm): Rápido
            distancia < 0.50 -> 600L // Aproximando (20-50cm): Médio
            distancia < 1.00 -> 1000L // Longe (50cm-1m): Lento
            else -> return // Acima de 1m não bipa para não irritar
        }

        if (now - lastBipTime > intervalo) {
            if (distancia < 0.05) {
                // Som contínuo ou bip duplo para "Ponto Alcançado"
                toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 100)
            } else {
                toneGen.startTone(ToneGenerator.TONE_CDMA_PIP, 70)
            }
            lastBipTime = now
        }
    }
}

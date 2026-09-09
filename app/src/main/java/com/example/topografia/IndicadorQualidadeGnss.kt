package com.example.topografia

import android.graphics.Color
import android.view.View
import android.widget.TextView

/**
 * Indicador semáforo de qualidade GNSS — RF-024.
 *
 * Função pura: mapeia [EstadoSolucaoGnss] → (cor, texto) e aplica na [view].
 * Não possui estado interno; não conecta nem consulta Bluetooth/GNSS.
 * Testável em JVM puro (não depende de contexto Android nos mapeamentos).
 */
object IndicadorQualidadeGnss {

    /** Resultado de mapeamento — testável sem View. */
    data class MapaIndicador(
        val corFundo: Int,
        val texto: String
    )

    fun rgb(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    /**
     * Calcula a representação visual para o estado da solução.
     * Separado de [atualizarBarra] para facilitar testes unitários JVM.
     */
    fun mapear(solucao: EstadoSolucaoGnss?, fonteManual: Boolean = false): MapaIndicador = when {
        fonteManual -> MapaIndicador(
            corFundo = rgb(55, 65, 81),   // cinza #374151
            texto    = "⚫ Entrada manual"
        )
        solucao == EstadoSolucaoGnss.RTK_FIX -> MapaIndicador(
            corFundo = rgb(4, 120, 87),    // verde #047857
            texto    = "🟢 RTK FIX"
        )
        solucao == EstadoSolucaoGnss.RTK_FLOAT -> MapaIndicador(
            corFundo = rgb(146, 64, 14),   // âmbar #92400E
            texto    = "🟡 RTK FLOAT"
        )
        solucao == EstadoSolucaoGnss.DGPS -> MapaIndicador(
            corFundo = rgb(194, 65, 12),   // laranja #C2410C
            texto    = "🟠 DGPS"
        )
        solucao == EstadoSolucaoGnss.AUTONOMA -> MapaIndicador(
            corFundo = rgb(153, 27, 27),   // vermelho #991B1B
            texto    = "🔴 Autônoma"
        )
        else -> MapaIndicador(
            corFundo = rgb(55, 65, 81),    // cinza #374151
            texto    = "⚫ Sem sinal"
        )
    }

    /**
     * Aplica o mapeamento visual na [view].
     * [view] deve ser um [TextView] identificado no layout como [R.id.barraQualidadeGnss].
     */
    fun atualizarBarra(
        solucao: EstadoSolucaoGnss?,
        view: View,
        fonteManual: Boolean = false
    ) {
        val mapa = mapear(solucao, fonteManual)
        view.setBackgroundColor(mapa.corFundo)
        (view as? TextView)?.text = mapa.texto
    }
}

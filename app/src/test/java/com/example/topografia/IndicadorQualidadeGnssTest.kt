package com.example.topografia

import android.graphics.Color
import org.junit.Assert.*
import org.junit.Test

/**
 * Testes unitários para [IndicadorQualidadeGnss.mapear] — RF-024.
 * Usa apenas [mapear] (JVM puro) — [atualizarBarra] depende de View e é
 * verificado manualmente em dispositivo.
 */
class IndicadorQualidadeGnssTest {

    // ─── RTK FIX → verde ────────────────────────────────────────────────────
    @Test
    fun `rtkFix_retornaVerde`() {
        val mapa = IndicadorQualidadeGnss.mapear(EstadoSolucaoGnss.RTK_FIX)
        assertEquals(IndicadorQualidadeGnss.rgb(4, 120, 87), mapa.corFundo)
        assertTrue("Texto deve conter RTK FIX", mapa.texto.contains("RTK FIX"))
    }

    // ─── RTK FLOAT → âmbar ──────────────────────────────────────────────────
    @Test
    fun `rtkFloat_retornaAmbar`() {
        val mapa = IndicadorQualidadeGnss.mapear(EstadoSolucaoGnss.RTK_FLOAT)
        assertEquals(IndicadorQualidadeGnss.rgb(146, 64, 14), mapa.corFundo)
        assertTrue("Texto deve conter RTK FLOAT", mapa.texto.contains("RTK FLOAT"))
    }

    // ─── DGPS → laranja ─────────────────────────────────────────────────────
    @Test
    fun `dgps_retornaLaranja`() {
        val mapa = IndicadorQualidadeGnss.mapear(EstadoSolucaoGnss.DGPS)
        assertEquals(IndicadorQualidadeGnss.rgb(194, 65, 12), mapa.corFundo)
        assertTrue("Texto deve conter DGPS", mapa.texto.contains("DGPS"))
    }

    // ─── AUTONOMA → vermelho ─────────────────────────────────────────────────
    @Test
    fun `autonoma_retornaVermelho`() {
        val mapa = IndicadorQualidadeGnss.mapear(EstadoSolucaoGnss.AUTONOMA)
        assertEquals(IndicadorQualidadeGnss.rgb(153, 27, 27), mapa.corFundo)
        assertTrue("Texto deve conter Autônoma", mapa.texto.contains("Autônoma"))
    }

    // ─── null / SEM_SOLUCAO / NAO_INFORMADO → cinza ──────────────────────────
    @Test
    fun `semSinal_retornaCinza`() {
        listOf(null, EstadoSolucaoGnss.SEM_SOLUCAO, EstadoSolucaoGnss.NAO_INFORMADO).forEach { solucao ->
            val mapa = IndicadorQualidadeGnss.mapear(solucao)
            assertEquals(
                "Solucao=$solucao deve retornar cinza",
                IndicadorQualidadeGnss.rgb(55, 65, 81),
                mapa.corFundo
            )
        }
    }

    // ─── fonte MANUAL → cinza com texto "manual" ─────────────────────────────
    @Test
    fun `fonteManual_retornaCinzaComTextoManual`() {
        val mapa = IndicadorQualidadeGnss.mapear(solucao = null, fonteManual = true)
        assertEquals(IndicadorQualidadeGnss.rgb(55, 65, 81), mapa.corFundo)
        assertTrue(
            "Texto deve conter 'manual' (case-insensitive)",
            mapa.texto.contains("manual", ignoreCase = true)
        )
    }

    // ─── fonte MANUAL com RTK FIX não muda a cor (manual sobrepõe) ──────────
    @Test
    fun `fonteManualComRtkFix_retornaCinza`() {
        // Mesmo com sinal FIX, se a fonte é MANUAL a barra deve informar "manual"
        val mapa = IndicadorQualidadeGnss.mapear(solucao = EstadoSolucaoGnss.RTK_FIX, fonteManual = true)
        assertEquals(IndicadorQualidadeGnss.rgb(55, 65, 81), mapa.corFundo)
    }

    // ─── estados distintos produzem cores distintas ──────────────────────────
    @Test
    fun `estadosDistintos_produzemCoresDistintas`() {
        val cores = listOf(
            IndicadorQualidadeGnss.mapear(EstadoSolucaoGnss.RTK_FIX).corFundo,
            IndicadorQualidadeGnss.mapear(EstadoSolucaoGnss.RTK_FLOAT).corFundo,
            IndicadorQualidadeGnss.mapear(EstadoSolucaoGnss.DGPS).corFundo,
            IndicadorQualidadeGnss.mapear(EstadoSolucaoGnss.AUTONOMA).corFundo,
            IndicadorQualidadeGnss.mapear(null).corFundo
        )
        assertEquals(
            "Cada estado deve ter cor única",
            cores.size,
            cores.toSet().size
        )
    }
}

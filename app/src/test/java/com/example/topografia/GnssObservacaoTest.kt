package com.example.topografia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class GnssObservacaoTest {
    @Test fun `preserva campos observados de GSA GST e GGA`() {
        val parser = NmeaObservacaoAcumulador()
        val gsa = (listOf("\$GNGSA", "A", "3") + listOf("12", "24") + List(10) { "" } + listOf("1.20", "0.80", "0.90*00")).joinToString(",")
        parser.processar(gsa)
        parser.processar("\$GNGST,123519,0.01,0.02,0.03,0.0,0.020,0.030,0.040*00")
        val observacao = parser.processar("\$GNGGA,123519,2350.1234,S,05220.5678,W,4,18,0.7,591.570,M,0.0,M,,*00", 1_000L)!!

        assertEquals(EstadoSolucaoGnss.RTK_FIX, observacao.solucao)
        assertEquals(18, observacao.satelites)
        assertEquals(1.20, observacao.pdop!!, 0.0001)
        assertEquals(0.80, observacao.hdop!!, 0.0001)
        assertEquals(0.90, observacao.vdop!!, 0.0001)
        assertEquals(sqrt(0.02 * 0.02 + 0.03 * 0.03), observacao.precisaoHorizontalMetros!!, 0.0001)
        assertEquals(0.04, observacao.precisaoVerticalMetros!!, 0.0001)
        assertTrue(observacao.possuiPosicaoGeografica())
    }

    @Test fun `nao inventa dop ou precisao quando sentencas nao chegaram`() {
        val observacao = NmeaObservacaoAcumulador().processar(
            "\$GPGGA,123519,2350.1234,S,05220.5678,W,1,07,,591.570,M,0.0,M,,*00",
            2_000L
        )!!
        assertEquals(EstadoSolucaoGnss.AUTONOMA, observacao.solucao)
        assertNull(observacao.pdop)
        assertNull(observacao.hdop)
        assertNull(observacao.vdop)
        assertNull(observacao.precisaoHorizontalMetros)
        assertNull(observacao.precisaoVerticalMetros)
        assertFalse(observacao.sentencaPosicao.isBlank())
    }
}


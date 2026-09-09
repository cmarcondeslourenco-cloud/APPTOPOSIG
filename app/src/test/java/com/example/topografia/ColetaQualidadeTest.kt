package com.example.topografia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColetaQualidadeTest {
    private val criterio = CriterioQualidadeColeta(true, true, 0.03, 0.05, true, 3.0)
    private val coordenada = CoordenadaColetaDados(7_338_260.0, 358_482.0, 591.5)

    private fun observacao(
        solucao: EstadoSolucaoGnss = EstadoSolucaoGnss.RTK_FIX,
        h: Double? = 0.02,
        v: Double? = 0.04,
        pdop: Double? = 1.2,
        tempo: Long = 1_000L
    ) = ObservacaoGnss(-24.0, -52.0, 591.5, 4, solucao, 18, pdop, 0.8, 0.9, h, v, null, null, tempo, "GGA")

    @Test fun `libera observacao fix recente que atende criterio`() {
        val resultado = AvaliadorQualidadeColeta.avaliar(FontePosicaoColeta.ROVER_PASSIVO, coordenada, observacao(), criterio, 2_000L)
        assertEquals(IndicadorQualidade.ADEQUADA, resultado.indicador)
        assertTrue(resultado.podeSalvarDireto)
    }

    @Test fun `qualidade ausente exige excecao sem inventar precisao`() {
        val resultado = AvaliadorQualidadeColeta.avaliar(
            FontePosicaoColeta.ROVER_PASSIVO,
            coordenada,
            observacao(h = null, v = null, pdop = null),
            criterio,
            2_000L
        )
        assertEquals(IndicadorQualidade.BLOQUEADA, resultado.indicador)
        assertFalse(resultado.podeSalvarDireto)
        assertTrue(resultado.permiteExcecaoJustificada)
    }

    @Test fun `leitura vencida bloqueia sem permitir excecao`() {
        val resultado = AvaliadorQualidadeColeta.avaliar(FontePosicaoColeta.ROVER_PASSIVO, coordenada, observacao(), criterio, 7_000L)
        assertFalse(resultado.permiteExcecaoJustificada)
        assertTrue(resultado.resumo.contains("vencida"))
    }

    @Test fun `manual valido permanece explicito e pode ser salvo offline`() {
        val resultado = AvaliadorQualidadeColeta.avaliar(FontePosicaoColeta.MANUAL, coordenada, null, criterio, 2_000L)
        assertEquals(IndicadorQualidade.ATENCAO, resultado.indicador)
        assertTrue(resultado.podeSalvarDireto)
        assertTrue(resultado.resumo.contains("MANUAL"))
    }
}

package com.example.topografia.assistente

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanejadorFechamentoTurnoTest {
    @Test
    fun `kml fica pendente sem feicao geografica verificavel`() {
        val contexto = ContextoOperacional(
            identificadorContexto = "obra",
            geradoEmEpochMillis = 1L,
            modoOffline = true,
            permissoesOperador = emptySet(),
            projetoAtivo = true,
            nomeProjeto = "Obra",
            totalPontos = 2,
            pontosManuais = 0,
            pontosRtkFix = 0,
            pontosSemStatusRtk = 0,
            totalFeicoes = 3,
            feicoesSigGeograficas = 0
        )

        val kml = PlanejadorFechamentoTurno.planejar(contexto).itens.first { it.artefato == ArtefatoTurno.KML_SIG }

        assertFalse(kml.elegivel)
        assertTrue(kml.motivo.contains("CRS"))
    }

    @Test
    fun `kml so fica pronto para feicao geografica registrada`() {
        val contexto = ContextoOperacional(
            identificadorContexto = "obra",
            geradoEmEpochMillis = 1L,
            modoOffline = true,
            permissoesOperador = emptySet(),
            projetoAtivo = true,
            nomeProjeto = "Obra",
            totalPontos = 2,
            pontosManuais = 0,
            pontosRtkFix = 0,
            pontosSemStatusRtk = 0,
            totalFeicoes = 1,
            feicoesSigGeograficas = 1
        )

        val kml = PlanejadorFechamentoTurno.planejar(contexto).itens.first { it.artefato == ArtefatoTurno.KML_SIG }

        assertTrue(kml.elegivel)
    }
}

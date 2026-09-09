package com.example.topografia.assistente

import com.example.topografia.ModuloOperacional
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CopilotoOperacionalTest {
    private fun contexto(ultimaEstaca: Double?) = ContextoOperacional(
        identificadorContexto = "teste",
        geradoEmEpochMillis = 1L,
        modoOffline = true,
        permissoesOperador = emptySet(),
        projetoAtivo = true,
        nomeProjeto = "Obra",
        totalPontos = 0,
        pontosManuais = 0,
        pontosRtkFix = 0,
        pontosSemStatusRtk = 0,
        totalFeicoes = 0,
        ultimaEstacaBatida = ultimaEstaca,
        moduloAtual = ModuloOperacional.LEVANTAMENTO_TOPOGRAFICO
    )

    @Test
    fun `sugere proxima estaca somente com estaca registrada`() {
        assertTrue(CopilotoOperacional.recomendar(contexto(100.0)).any { it.mensagem.contains("120.0") })
        assertFalse(CopilotoOperacional.recomendar(contexto(null)).any { it.mensagem.contains("Próxima estaca sugerida") })
    }

    @Test
    fun `auditoria oferece fechamento confirmavel`() {
        val resposta = AssistenteOperacionalEspecializado.analisar(IntencaoOperacional.AUDITORIA_SESSAO, contexto(100.0))
        assertTrue(AcaoAssistente.FECHAR_TURNO in resposta.acoesDisponiveis)
        assertTrue(resposta.workflow.any { it.exigeConfirmacao && it.descricao.contains("exportações") })
    }
}

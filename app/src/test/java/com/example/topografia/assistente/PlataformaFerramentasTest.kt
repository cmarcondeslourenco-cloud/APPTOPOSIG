package com.example.topografia.assistente

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlataformaFerramentasTest {

    private val contextoComProjeto = ContextoOperacional(
        identificadorContexto = "obra-teste-1",
        geradoEmEpochMillis = 1L,
        modoOffline = true,
        permissoesOperador = emptySet(),
        projetoAtivo = true,
        nomeProjeto = "Obra teste",
        totalPontos = 0,
        pontosManuais = 0,
        pontosRtkFix = 0,
        pontosSemStatusRtk = 0,
        totalFeicoes = 0
    )

    @Test
    fun `catalogo registra apenas ferramentas locais implementadas`() {
        assertEquals(6, ToolRegistry.listar().size)
        assertTrue(ToolRegistry.listar().all { it.suporteOffline })
    }

    @Test
    fun `perfil consulta nao prepara coleta`() {
        val resultado = ToolExecutor.executar(
            ToolRequest(AcaoAssistente.PREPARAR_COLETA, contextoComProjeto, PerfilOperacional.CONSULTA, true)
        )

        assertEquals(ResultadoFerramenta.PERMISSAO_NEGADA, resultado.retorno.resultado)
    }

    @Test
    fun `operador autorizado ainda exige confirmacao para preparar coleta`() {
        val resultado = ToolExecutor.executar(
            ToolRequest(AcaoAssistente.PREPARAR_COLETA, contextoComProjeto, PerfilOperacional.OPERADOR, false)
        )

        assertEquals(ResultadoFerramenta.CONFIRMACAO_PENDENTE, resultado.retorno.resultado)
    }
}

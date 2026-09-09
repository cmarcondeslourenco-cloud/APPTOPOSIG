package com.example.topografia.assistente

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistenciaChatGptRemotaTest {
    private val contexto = ContextoOperacional(
        identificadorContexto = "sessao-20260901-1",
        geradoEmEpochMillis = 1L,
        modoOffline = true,
        permissoesOperador = emptySet(),
        projetoAtivo = true,
        nomeProjeto = "Obra confidencial",
        totalPontos = 12,
        pontosManuais = 2,
        pontosRtkFix = 3,
        pontosSemStatusRtk = 7,
        totalFeicoes = 4,
        precisaoVerticalAtual = 0.034,
        statusRtkAtual = "FLOAT"
    )

    @Test
    fun `contexto remoto reduzido nao expoe nome do projeto`() {
        val reduzido = ContextoChatGptRedutor.reduzir(IntencaoOperacional.COLETA_DADOS, contexto)

        assertEquals("sessao-20260901-1", reduzido.contextoId)
        assertEquals(12, reduzido.totalPontos)
        assertFalse(reduzido.toString().contains("Obra confidencial"))
    }

    @Test
    fun `cliente recusa endpoint sem https antes de chamar transporte`() {
        val resultado = ClienteAssistenciaChatGpt.consultar(
            endpoint = "http://gateway.exemplo/assistencia",
            tokenDeSessao = "sessao",
            solicitacao = SolicitacaoChatGptRemota("Revise a sessão", ContextoChatGptRedutor.reduzir(IntencaoOperacional.AUDITORIA_SESSAO, contexto)),
            transporte = TransporteGatewayChatGpt { _, _, _ -> error("não deve chamar") }
        )

        assertEquals(EstadoConsultaChatGpt.GATEWAY_NAO_CONFIGURADO, resultado.estado)
    }

    @Test
    fun `cliente filtra proposta desconhecida sem executar ferramenta`() {
        val resultado = ClienteAssistenciaChatGpt.consultar(
            endpoint = "https://gateway.exemplo/assistencia",
            tokenDeSessao = "sessao",
            solicitacao = SolicitacaoChatGptRemota("Qual a próxima ação?", ContextoChatGptRedutor.reduzir(IntencaoOperacional.COLETA_DADOS, contexto)),
            transporte = TransporteGatewayChatGpt { _, _, _ ->
                RespostaGatewayChatGpt(
                    mensagem = "Revise os pontos manuais antes da coleta.",
                    propostas = listOf(
                        PropostaAcaoRemota("PREPARAR_COLETA", "Abrir a preparação assistida."),
                        PropostaAcaoRemota("CONFIGURAR_RECEPTOR", "Não permitido.")
                    )
                )
            }
        )

        assertEquals(EstadoConsultaChatGpt.SUCESSO, resultado.estado)
        assertEquals(listOf(AcaoAssistente.PREPARAR_COLETA), resultado.acoesPropostas)
        assertTrue(resultado.mensagem.contains("pontos manuais"))
    }
}

package com.example.topografia.assistente

import com.example.topografia.Obra
import com.example.topografia.ModuloOperacional
import com.example.topografia.Point
import com.example.topografia.PontoColetado
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AssistenteOperacionalTest {
    @Test
    fun `auditoria destaca ponto manual e status rtk ausente`() {
        val obra = Obra(
            nome = "Obra A",
            dataCriacao = "29/08/2026",
            pontos = mutableListOf(Point(name = "1", latitude = 1.0, longitude = 2.0)),
            pontosColetados = mutableListOf(PontoColetado(numeroPonto = 2, norte = 1.0, leste = 2.0, altitude = 3.0, codigo = "PT", dataHora = "agora", origensManual = true))
        )

        val resposta = AssistenteOperacionalEspecializado.analisar(
            IntencaoOperacional.AUDITORIA_SESSAO,
            ContextoOperacional.de(obra)
        )

        assertTrue(resposta.alertas.any { it.contains("pontos manuais", ignoreCase = true) })
        assertTrue(resposta.alertas.any { it.contains("sem status RTK", ignoreCase = true) })
    }

    @Test
    fun `terraplenagem exige aprovacao humana`() {
        val resposta = AssistenteOperacionalEspecializado.analisar(
            IntencaoOperacional.TERRAPLENAGEM,
            ContextoOperacional.de(null)
        )

        assertTrue(resposta.workflow.any { it.exigeConfirmacao })
        assertTrue(resposta.alertas.any { it.contains("Volumes", ignoreCase = true) })
    }

    @Test
    fun `preparar coleta bloqueia sem projeto ativo`() {
        val retorno = ExecutorFerramentasOperacionais.executar(
            AcaoAssistente.PREPARAR_COLETA,
            ContextoOperacional.de(null, agoraEpochMillis = 10L),
            confirmada = true
        )

        assertTrue(retorno.resultado == ResultadoFerramenta.VALIDACAO_REPROVADA)
    }

    @Test
    fun `preparar coleta exige confirmacao mesmo com projeto`() {
        val contexto = ContextoOperacional.de(Obra(nome = "Obra", dataCriacao = "hoje"), agoraEpochMillis = 10L)
        val retorno = ExecutorFerramentasOperacionais.executar(AcaoAssistente.PREPARAR_COLETA, contexto, confirmada = false)

        assertTrue(retorno.resultado == ResultadoFerramenta.CONFIRMACAO_PENDENTE)
        assertTrue(contexto.identificadorContexto.endsWith("-10"))
    }

    @Test
    fun `executor recusa ferramenta sem permissao do operador`() {
        val contexto = ContextoOperacional.de(Obra(nome = "Obra", dataCriacao = "hoje"), agoraEpochMillis = 10L)
            .copy(permissoesOperador = emptySet())

        val retorno = ExecutorFerramentasOperacionais.executar(AcaoAssistente.ABRIR_MAPA_SIG, contexto, confirmada = true)

        assertTrue(retorno.resultado == ResultadoFerramenta.PERMISSAO_NEGADA)
    }

    @Test
    fun `topografia nunca oferece mapa sig`() {
        val resposta = AssistenteOperacionalEspecializado.analisar(
            IntencaoOperacional.COLETA_DADOS,
            ContextoOperacional.de(
                Obra(nome = "Obra", dataCriacao = "hoje"),
                ModuloOperacional.LEVANTAMENTO_TOPOGRAFICO,
                agoraEpochMillis = 10L
            )
        )

        assertTrue(AcaoAssistente.ABRIR_MAPA_TOPOGRAFICO in resposta.acoesDisponiveis)
        assertTrue(AcaoAssistente.ABRIR_MAPA_SIG !in resposta.acoesDisponiveis)
        assertFalse(resposta.workflow.any { it.descricao.contains("SIG", ignoreCase = true) })
    }
}

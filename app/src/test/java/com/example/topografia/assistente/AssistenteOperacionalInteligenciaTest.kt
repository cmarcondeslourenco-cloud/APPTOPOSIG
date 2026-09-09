package com.example.topografia.assistente

import org.junit.Assert.assertTrue
import org.junit.Test

class AssistenteOperacionalInteligenciaTest {

    @Test
    fun testAlertaPrecisaoRuim() {
        val contexto = ContextoOperacional(
            identificadorContexto = "test",
            geradoEmEpochMillis = 0,
            modoOffline = true,
            permissoesOperador = emptySet(),
            projetoAtivo = true,
            nomeProjeto = "Obra Teste",
            totalPontos = 0,
            pontosManuais = 0,
            pontosRtkFix = 0,
            pontosSemStatusRtk = 0,
            totalFeicoes = 0,
            precisaoVerticalAtual = 0.15, // Ruim (limite 0.05)
            statusRtkAtual = "RTK FLOAT"
        )
        
        val resposta = AssistenteOperacionalEspecializado.analisar(IntencaoOperacional.COLETA_DADOS, contexto)
        
        assertTrue(resposta.alertas.any { it.contains("excede a tolerância de 5cm") })
    }

    @Test
    fun testAlertaDeficitMassa() {
        val contexto = ContextoOperacional(
            identificadorContexto = "test",
            geradoEmEpochMillis = 0,
            modoOffline = true,
            permissoesOperador = emptySet(),
            projetoAtivo = true,
            nomeProjeto = "Obra Teste",
            totalPontos = 0,
            pontosManuais = 0,
            pontosRtkFix = 0,
            pontosSemStatusRtk = 0,
            totalFeicoes = 0,
            saldoMassaTrecho = -100.0, // Déficit crítico
            situacaoLogistica = "DÉFICIT: Necessário Empréstimo"
        )
        
        val resposta = AssistenteOperacionalEspecializado.analisar(IntencaoOperacional.TERRAPLENAGEM, contexto)
        
        assertTrue(resposta.alertas.any { it.contains("Déficit crítico de material") })
        assertTrue(resposta.workflow.any { it.descricao.contains("Validar balanço de massas atual") })
    }

    @Test
    fun testSugestaoProximaEstaca() {
        val contexto = ContextoOperacional(
            identificadorContexto = "test",
            geradoEmEpochMillis = 0,
            modoOffline = true,
            permissoesOperador = emptySet(),
            projetoAtivo = true,
            nomeProjeto = "Obra Teste",
            totalPontos = 0,
            pontosManuais = 0,
            pontosRtkFix = 0,
            pontosSemStatusRtk = 0,
            totalFeicoes = 0,
            ultimaEstacaBatida = 100.0
        )
        
        val resposta = AssistenteOperacionalEspecializado.analisar(IntencaoOperacional.COLETA_DADOS, contexto)
        
        // Deve sugerir a estaca 120.0 (100.0 + 20.0 padrão)
        assertTrue(resposta.workflow.any { it.descricao.contains("120.0") })
    }

    @Test
    fun testSemProjetoNaoExibeLiteralNullAoOperador() {
        val contexto = ContextoOperacional(
            identificadorContexto = "sem-projeto",
            geradoEmEpochMillis = 0,
            modoOffline = true,
            permissoesOperador = emptySet(),
            projetoAtivo = false,
            nomeProjeto = null,
            totalPontos = 0,
            pontosManuais = 0,
            pontosRtkFix = 0,
            pontosSemStatusRtk = 0,
            totalFeicoes = 0
        )

        val resposta = AssistenteOperacionalEspecializado.analisar(IntencaoOperacional.COLETA_DADOS, contexto)

        assertTrue(resposta.resumo.contains("nenhum projeto ativo"))
        assertTrue(!resposta.resumo.contains("'null'"))
    }
}

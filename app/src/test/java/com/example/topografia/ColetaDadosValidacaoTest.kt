package com.example.topografia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ColetaDadosValidacaoTest {
    private fun obra() = Obra(nome = "Teste", dataCriacao = "30/08/2026")

    @Test fun `aceita coordenada manual UTM valida`() {
        assertNull(ColetaDadosValidacao.validarManual(CoordenadaColetaDados(7_280_000.0, 350_000.0, 620.5)))
    }

    @Test fun `recusa este manual fora da faixa UTM`() {
        assertEquals("Este deve estar entre 100.000 e 900.000 m.", ColetaDadosValidacao.validarManual(CoordenadaColetaDados(7_280_000.0, 99_999.0, 620.5)))
    }

    @Test fun `cria ponto sequencial preservando origem e observacao`() {
        val obra = obra()
        obra.pontosColetados += PontoColetado(numeroPonto = 4, norte = 1.0, este = 2.0, altitude = 3.0, codigo = "EXISTENTE", dataHora = "agora")
        val ponto = ColetaDadosValidacao.criarPonto(obra, CoordenadaColetaDados(7_280_000.0, 350_000.0, 620.5), "EST", "GERAL", "Conferido", false, "30/08/2026 12:00:00")
        assertEquals(5, ponto.numeroPonto)
        assertEquals(false, ponto.origensManual)
        assertEquals("Conferido", ponto.observacao)
    }

    @Test fun `exige codigo altura positiva e operador`() {
        assertEquals("Informe o código do ponto.", ColetaDadosValidacao.validarFormulario("", 2.0, "Cleber"))
        assertEquals("Informe uma altura de bastão/antena maior que zero.", ColetaDadosValidacao.validarFormulario("EST", 0.0, "Cleber"))
        assertEquals("Informe o operador responsável.", ColetaDadosValidacao.validarFormulario("EST", 2.0, ""))
        assertNull(ColetaDadosValidacao.validarFormulario("EST", 2.0, "Cleber"))
    }

    @Test fun `persiste rastreabilidade e excecao de qualidade`() {
        val obs = ObservacaoGnss(-24.0, -52.0, 600.0, 5, EstadoSolucaoGnss.RTK_FLOAT, 12, null, 1.1, null, null, null, null, null, 100L, "GGA")
        val ponto = ColetaDadosValidacao.criarPonto(
            obra(), CoordenadaColetaDados(7_280_000.0, 350_000.0, 600.0), "EIXO", "GERAL", "Teste", false,
            alturaAntenaMetros = 2.0, operador = "Cleber", equipamento = "Zenith", observacaoGnss = obs,
            salvoForaCriterio = true, motivoExcecaoQualidade = "Conferência auxiliar"
        )
        assertEquals(OrigemDadoCampo.GNSS_AO_VIVO, ponto.origemDado)
        assertEquals(EstadoSolucaoGnss.RTK_FLOAT, ponto.estadoSolucao)
        assertTrue(ponto.salvoForaCriterio)
        assertEquals("Conferência auxiliar", ponto.motivoExcecaoQualidade)
    }
}

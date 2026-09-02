package com.example.topografia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AreasTrabalhoOperacionaisTest {
    @Test
    fun `levantamento prioriza coleta e nao expoe ferramentas de outras disciplinas`() {
        val levantamento = ModuloOperacional.LEVANTAMENTO_TOPOGRAFICO

        assertTrue(levantamento.possuiFerramenta("coleta"))
        assertTrue(levantamento.possuiFerramenta("caderneta"))
        assertTrue(levantamento.possuiFerramenta("ponto_manual"))
        assertTrue(levantamento.possuiFerramenta("coleta_por_voz"))
        assertTrue(levantamento.possuiFerramenta("visor_offline"))
        assertFalse(levantamento.possuiFerramenta("camadas"))
        assertFalse(levantamento.possuiFerramenta("analise_assistida"))
        assertFalse(levantamento.possuiFerramenta("calculo_geometrico"))
    }

    @Test
    fun `cada disciplina tem catalogo proprio sem atalhos cruzados`() {
        assertEquals(setOf("mapa_sig", "camadas", "feicoes", "projetos", "importar_exportar"), ModuloOperacional.SIG.ferramentas)
        assertEquals(setOf("analise_assistida", "dados_da_obra"), ModuloOperacional.TERRAPLENAGEM.ferramentas)
        assertEquals(setOf("vertices", "calculo_geometrico"), ModuloOperacional.DIVISAO_DE_AREAS.ferramentas)
    }

    @Test
    fun `entrada de divisao aceita coordenadas e percentual brasileiros`() {
        val vertices = EntradaDivisaoArea.lerVertices("500000,0 7200000,0\n500100,0 7200000,0\n500100,0 7200100,0\n500000,0 7200100,0")
        val resultado = DivisorAreaPlano.dividirVertical(vertices, EntradaDivisaoArea.lerPercentual("50,0"))

        assertEquals(4, vertices.size)
        assertEquals(10_000.0, resultado.areaTotal, 0.0001)
        assertEquals(5_000.0, resultado.areaParteA, 0.0001)
        assertEquals(5_000.0, resultado.areaParteB, 0.0001)
    }
}

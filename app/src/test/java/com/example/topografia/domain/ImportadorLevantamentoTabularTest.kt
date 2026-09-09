package com.example.topografia.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ImportadorLevantamentoTabularTest {
    @Test fun `reconhece o formato real P N E Z D separado por tabulacao`() {
        val previa = ImportadorLevantamentoTabular.analisar("100\t7338260.060\t358482.506\t591.570\tMFIO\n0001\t7338261.493\t358487.923\t591.537\tBASE")
        assertEquals(FonteDadosOperacional.LEVANTAMENTO_IMPORTADO, previa.fonte)
        assertEquals("TAB", previa.separadorDetectado)
        assertEquals(2, previa.pontos.size)
        assertEquals("100", previa.pontos.first().name)
        assertEquals(7338260.060, previa.pontos.first().latitude)
        assertEquals(358482.506, previa.pontos.first().longitude)
        assertEquals("MFIO", previa.pontos.first().code)
    }

    @Test fun `mantem linhas invalidas na previa sem importar pontos falsos`() {
        val previa = ImportadorLevantamentoTabular.analisar("1\t10\t20\t30\tPT\nruim\tN\tE\tZ\tX\nsem colunas")
        assertEquals(1, previa.pontos.size)
        assertEquals(2, previa.rejeitadas.size)
    }
}

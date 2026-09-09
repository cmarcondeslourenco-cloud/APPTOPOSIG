package com.example.topografia.domain

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Teste de aceitação com a base PEQUITO fornecida pelo usuário.
 *
 * O arquivo permanece externo ao APK e ao repositório por ser dado de obra.
 * Em outra estação, informe -Dpequito.fixture=C:\\caminho\\PEQUITO.txt.
 */
class PequitoLevantamentoAcceptanceTest {
    @Test
    fun `importa integralmente a base PEQUITO P N E Z D`() {
        val arquivo = File(System.getProperty("pequito.fixture") ?: "E:\\TRABALHO\\PEQUITO DUBAI\\PEQUITO.txt")
        assumeTrue("Base PEQUITO não disponível nesta estação: ${arquivo.absolutePath}", arquivo.isFile)

        val previa = ImportadorLevantamentoTabular.analisar(arquivo.readText())

        assertEquals("TAB", previa.separadorDetectado)
        assertEquals(224, previa.pontos.size)
        assertTrue(previewSemRejeicoes(previa))
        assertEquals("100", previa.pontos.first().name)
        assertEquals("322", previa.pontos.last().name)
        assertEquals(83, previa.pontos.count { it.code == "PTCOTA" })
        assertEquals(41, previa.pontos.count { it.code == "MFIO" })
        assertEquals(1, previa.pontos.count { it.code == "BASE" })
    }

    private fun previewSemRejeicoes(previa: PreviaImportacaoLevantamento): Boolean = previa.rejeitadas.isEmpty()
}

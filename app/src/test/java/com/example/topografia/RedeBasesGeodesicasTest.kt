package com.example.topografia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RedeBasesGeodesicasTest {
    @Test fun `rede preserva bases distintas ao trocar a base ativa`() {
        val base01 = BaseObraRtk(nomePonto = "BASE_01", utm = CoordenadaUtm(7_342_000.0, 359_000.0, 560.0), coordenadaFixada = true)
        val base02 = BaseObraRtk(nomePonto = "BASE_02", utm = CoordenadaUtm(7_343_000.0, 360_000.0, 561.0), coordenadaFixada = true)
        val rede = RedeBasesGeodesicas.incluirOuAtualizar(listOf(base01), base02)

        assertEquals(listOf("BASE_01", "BASE_02"), rede.map { it.nomePonto })
        assertEquals(base02.utm, RedeBasesGeodesicas.incluirOuAtualizar(rede, base02).last().utm)
    }

    @Test fun `importador le txt pnezd como bases conhecidas`() {
        val resultado = ImportadorBasesGeodesicasTxt.importar("BASE_02,7342918.350,359378.300,562.393,GEODESICA\n")

        assertEquals(1, resultado.bases.size)
        assertTrue(resultado.recusadas.isEmpty())
        assertEquals("BASE_02", resultado.bases.single().nomePonto)
        assertEquals(OrigemCoordenadaBase.TXT_PNEZD_IMPORTADO, resultado.bases.single().origemCoordenada)
        assertEquals(359378.300, resultado.bases.single().utm?.este ?: 0.0, 0.0)
    }

    @Test fun `importador usa codigo BASE quando ponto pnezd e numerico`() {
        val resultado = ImportadorBasesGeodesicasTxt.importar("12,7342918.350,359378.300,562.393,BASE_03\n")

        assertEquals("BASE_03", resultado.bases.single().nomePonto)
    }

    @Test fun `importador aceita arquivo de campo com ponto numerico e codigo BASE generico`() {
        val resultado = ImportadorBasesGeodesicasTxt.importar("0001,7338261.493,358487.923,591.537,BASE\n")

        assertTrue(resultado.recusadas.isEmpty())
        assertEquals("BASE_0001", resultado.bases.single().nomePonto)
        assertEquals("BASE", resultado.bases.single().codigo)
    }

    @Test fun `importacao nao sobrescreve marco ja cadastrado`() {
        val existente = BaseObraRtk(nomePonto = "BASE_01", utm = CoordenadaUtm(7_342_000.0, 359_000.0, 560.0), coordenadaFixada = true)
        val candidato = existente.copy(utm = CoordenadaUtm(7_343_000.0, 360_000.0, 561.0))

        val (rede, recusadas) = RedeBasesGeodesicas.importarSemSobrescrever(listOf(existente), listOf(candidato))

        assertEquals(existente.utm, rede.single().utm)
        assertEquals(1, recusadas.size)
    }
}

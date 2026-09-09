package com.example.topografia.terraplenagem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TerraplenagemDomainTest {

    @Test
    fun testCalcularOffsetTaludeAterro() {
        val talude = ParametrosTalude(inclinacaoH = 1.5, offsetAdicional = 0.5)
        val cotaBordo = 100.0
        val cotaTerreno = 98.0 // Aterro de 2m
        
        val resultado = MotorTerraplenagem.calcularOffsetTalude(cotaBordo, cotaTerreno, talude)
        
        // Distancia = 2.0 * 1.5 + 0.5 = 3.5
        assertEquals(3.5, resultado.distanciaHorizontalOffset, 0.001)
        assertEquals(false, resultado.ehCorte)
    }

    @Test
    fun testCalcularOffsetTaludeCorte() {
        val talude = ParametrosTalude(inclinacaoH = 1.0, offsetAdicional = 0.0)
        val cotaBordo = 90.0
        val cotaTerreno = 95.0 // Corte de 5m
        
        val resultado = MotorTerraplenagem.calcularOffsetTalude(cotaBordo, cotaTerreno, talude)
        
        // Distancia = 5.0 * 1.0 = 5.0
        assertEquals(5.0, resultado.distanciaHorizontalOffset, 0.001)
        assertEquals(true, resultado.ehCorte)
    }

    @Test
    fun testConferenciaCorteAterro() {
        val cotaPrj = CotaProjeto("T1", 0.0, 0.0, 10.0)
        val medicao = MedicaoExecutada(0.0, 0.0, 9.5, QualidadeSolucao.RTK_FIX, 0.02)
        val criterio = CriterioTecnicoTerraplenagem(toleranciaVerticalMetros = 0.05)
        
        val conf = MotorTerraplenagem.conferir(cotaPrj, medicao, criterio)
        
        assertEquals(0.5, conf.diferencaProjetoMenosExecutado, 0.001)
        assertEquals(SituacaoConferencia.ATERRO, conf.situacao)
    }

    @Test
    fun testCubacaoMediaAreas() {
        val s1 = SecaoTransversal(estaca = 0.0, areaCorte = 10.0, areaAterro = 0.0)
        val s2 = SecaoTransversal(estaca = 20.0, areaCorte = 20.0, areaAterro = 0.0)
        
        val (volCorte, volAterro) = MotorTerraplenagem.calcularVolumeMediaAreas(s1, s2)
        
        // Vol = ((10 + 20) / 2) * 20 = 15 * 20 = 300
        assertEquals(300.0, volCorte, 0.001)
        assertEquals(0.0, volAterro, 0.001)
    }

    @Test
    fun testBalancoMassasComEmpolamento() {
        val secoes = listOf(
            SecaoTransversal(estaca = 0.0, areaCorte = 10.0, areaAterro = 0.0),
            SecaoTransversal(estaca = 10.0, areaCorte = 10.0, areaAterro = 5.0)
        )
        
        // Cubação: Corte = 10*10 = 100. Aterro = ((0+5)/2)*10 = 25.
        // Balanço Solto (1.25): (100 * 1.25) - 25 = 125 - 25 = 100.
        
        val balanco = MotorTerraplenagem.calcularBalancoLocal(secoes, empolamento = 1.25)
        
        assertEquals(100.0, balanco.volumeCorteTotal, 0.001)
        assertEquals(25.0, balanco.volumeAterroTotal, 0.001)
        assertEquals(100.0, balanco.saldoMaterialSolto, 0.001)
        assertTrue(balanco.situacaoLogistica.contains("EXCESSO"))
    }
}

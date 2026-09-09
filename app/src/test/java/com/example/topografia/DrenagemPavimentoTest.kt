package com.example.topografia

import com.example.topografia.drenagem.MotorDrenagem
import com.example.topografia.pavimentacao.MotorPavimentacao
import org.junit.Assert.assertEquals
import org.junit.Test

class DrenagemPavimentoTest {

    @Test
    fun testCotaFundoDrenagem() {
        val cotaRef = 100.0
        val dist = 20.0
        val decliv = 1.0 // 1% de queda
        val terreno = 102.0
        
        val res = MotorDrenagem.calcularCotaFundo(cotaRef, dist, decliv, terreno)
        
        // Cota = 100 - (20 * 0.01) = 99.8
        assertEquals(99.8, res.cotaNecessaria, 0.001)
        assertEquals(2.2, res.profundidadeEscavacao, 0.001)
    }

    @Test
    fun testEspessuraPavimento() {
        val cotaBase = 50.0
        val cotaTopo = 50.25
        val espessuraProj = 0.20
        
        val res = MotorPavimentacao.calcularControleEspessura(cotaBase, cotaTopo, espessuraProj)
        
        assertEquals(0.25, res.espessuraReal, 0.001)
        assertEquals(0.05, res.desvioMetros, 0.001)
        assertEquals("EXCESSO MATERIAL (+5,0 cm)", res.status)
    }
}

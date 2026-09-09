package com.example.topografia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterpretadorNmeaPassivoTest {
    @Test fun `interpreta gga dgps com coordenadas`() {
        val linha = "\$GNGGA,235001.00,2401.1709378,S,05222.9613914,W,2,08,1.7,563.262,M,,,0.55,0001*3D"
        val resultado = InterpretadorNmeaPassivo.interpretar(linha)
        assertEquals(QualidadeGnss.DGPS, resultado.qualidade)
        assertEquals(8, resultado.satelites)
        assertTrue(resultado.latitude != null && resultado.longitude != null)
    }

    @Test fun `linha gga sem coordenadas nao e aceita como completa`() {
        val resultado = InterpretadorNmeaPassivo.interpretar("\$GNGGA,,,,,,0,,,,,,,,*78")
        assertFalse(resultado.completa)
    }

    @Test fun `checksum invalido e marcado`() {
        val resultado = InterpretadorNmeaPassivo.interpretar("\$GNGGA,235001.00,2401.1709378,S,05222.9613914,W,2,08,1.7,563.262,M,,,0.55,0001*00")
        assertEquals(false, resultado.checksumValido)
    }
}

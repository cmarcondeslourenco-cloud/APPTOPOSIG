package com.example.topografia

import org.junit.Assert.*
import org.junit.Test

class AuditoriaCamposTest {
    @Test fun rejeitaIdentificadorVazioNegativoZeroEDuplicado() {
        listOf(null, -1, 0, 7).forEach { assertNotNull(ColetaDadosValidacao.validarNumeroPonto(it, listOf(7))) }
        assertNull(ColetaDadosValidacao.validarNumeroPonto(8, listOf(7)))
    }
    @Test fun rejeitaCoordenadasNaoFinitasEForaDoDominio() {
        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach {
            assertNotNull(ColetaDadosValidacao.validarManual(CoordenadaColetaDados(it, 350000.0, 600.0)))
            assertNotNull(ColetaDadosValidacao.validarManual(CoordenadaColetaDados(7400000.0, it, 600.0)))
            assertNotNull(ColetaDadosValidacao.validarManual(CoordenadaColetaDados(7400000.0, 350000.0, it)))
        }
        assertNotNull(ColetaDadosValidacao.validarManual(CoordenadaColetaDados(7400000.0, 0.0, 600.0)))
        assertNull(ColetaDadosValidacao.validarManual(CoordenadaColetaDados(7400000.25, 350000.75, -2.5)))
    }
}

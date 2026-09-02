package com.example.topografia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class FormatoPnezdTest {
    @Test
    fun `exportacao padrao segue linha P N E Z codigo da amostra`() {
        val conteudo = TxtExporter.gerarConteudoPNEZD(
            listOf(Point(name = "100", latitude = 7338260.060, longitude = 358482.506, elevation = 591.570, code = "MFIO"))
        )

        assertEquals("100,7338260.060,358482.506,591.570,MFIO,\n", conteudo)
    }

    @Test
    fun `coordenada UTM usa SRC da obra para virar geografica no mapa`() {
        val obra = Obra(nome = "Teste", dataCriacao = "31/08/2026")
        val resultado = CoordenadasMapaObra.paraGeografica(obra, 7338260.060, 358482.506)

        assertNotNull(resultado)
        assertEquals(-24.062, resultado!!.latitude, 0.01)
        assertEquals(-52.391, resultado.longitude, 0.01)
    }
}

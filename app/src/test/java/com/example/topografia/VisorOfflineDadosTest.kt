package com.example.topografia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisorOfflineDadosTest {

    @Test
    fun `mantem ponto legado sem inferir origem`() {
        val obra = Obra(
            nome = "Legado",
            dataCriacao = "29/08/2026",
            pontos = mutableListOf(Point(name = "100", latitude = 7350000.0, longitude = 350000.0))
        )

        val pontos = VisorOfflineDados.pontosImportadosDaObra(obra)

        assertTrue(pontos.isEmpty())
        assertEquals("SEM PONTOS", VisorOfflineDados.resumoOrigens(pontos))
    }

    @Test
    fun `preserva coordenadas e origem declarada de levantamento importado`() {
        val ponto = Point(
            name = "101",
            latitude = 7350001.25,
            longitude = 350002.5,
            elevation = 612.3,
            origemDado = OrigemDadoCampo.LEVANTAMENTO_IMPORTADO
        )

        val resultado = VisorOfflineDados.pontosImportadosDaObra(
            Obra(nome = "Importacao", dataCriacao = "29/08/2026", pontos = mutableListOf(ponto))
        )

        assertEquals(7350001.25, resultado.single().ponto.latitude, 0.0)
        assertEquals(350002.5, resultado.single().ponto.longitude, 0.0)
        assertEquals("LEVANTAMENTO IMPORTADO", resultado.single().origem)
    }

    @Test
    fun `detalhe mostra atributos registrados sem omitir origem`() {
        val ponto = Point(
            name = "102",
            latitude = 7350010.0,
            longitude = 350010.0,
            elevation = 613.0,
            code = "ESTACA",
            rtkStatus = "RTK FIX",
            precisaoH = 0.012,
            precisaoV = 0.021,
            satelites = 16,
            ehRTKFix = true,
            timestamp = 0L
        )

        val detalhe = VisorOfflineDados.detalheDoPonto(ponto, OrigemDadoCampo.ROTULO_LEGADO_SEM_ORIGEM)

        assertTrue(detalhe.contains("Código: ESTACA"))
        assertTrue(detalhe.contains("Status RTK: RTK FIX | FIX: sim"))
        assertTrue(detalhe.contains("Satélites: 16"))
        assertTrue(detalhe.contains(OrigemDadoCampo.ROTULO_LEGADO_SEM_ORIGEM))
    }

    @Test
    fun `escala unica preserva proporcao entre norte e este`() {
        val escala = VisorOfflineDados.escalaProporcional(
            intervaloNorte = 100.0,
            intervaloEste = 200.0,
            larguraUtil = 400f,
            alturaUtil = 300f
        )

        assertEquals(2f, escala, 0f)
        assertEquals(200f, 100.0f * escala, 0f)
        assertEquals(400f, 200.0f * escala, 0f)
    }
}

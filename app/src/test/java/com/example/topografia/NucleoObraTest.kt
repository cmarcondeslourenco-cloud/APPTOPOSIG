package com.example.topografia

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class NucleoObraTest {
    @Test fun `base e rover ficam associados a obra sem duplicar referencia`() {
        val obra = Obra(nome = "Obra teste", dataCriacao = "2026-08-29")
        val base = InicioBaseObra("M0", 7338260.0, 358482.0, 591.0, 1.8, MetodoInicioBase.MANUAL, "Base", "AA:BB")

        NucleoObra.registrarBase(obra, base)
        NucleoObra.registrarBase(obra, base.copy(alturaAntena = 2.0))
        NucleoObra.registrarRover(obra, "Rover", "CC:DD")

        assertEquals(1, obra.pontos.count { it.name == "BASE" && it.code == "M0" })
        assertEquals(1, obra.pontosReferencia.count { it.name == "BASE" && it.code == "M0" })
        assertEquals(2.0, assertNotNull(obra.configuracao.inicioBase).alturaAntena)
        assertEquals("CC:DD", assertNotNull(obra.configuracao.inicioRover).equipamentoMac)
    }

    @Test fun `codigos e sistema de coordenadas pertencem a obra`() {
        val obra = Obra(nome = "Obra teste", dataCriacao = "2026-08-29")
        NucleoObra.definirCodigosDaObra(obra, listOf(" eixo ", "EIXO", "MFIO"))
        NucleoObra.atualizarSistemaCoordenadas(obra, SistemaCoordenadasObra(datumIndex = 3, zonaUtmIndex = 5))

        assertEquals(listOf("EIXO", "MFIO"), obra.codigosMedicao)
        assertEquals(3, obra.configuracao.sistemaCoordenadas.datumIndex)
    }

    @Test fun `medicao e validações ficam no contexto da obra`() {
        val obra = Obra(nome = "Obra teste", dataCriacao = "2026-08-29")
        obra.configuracao.medicao = ConfiguracaoMedicaoObra(3, true, 0.02, 0.04)

        assertEquals(3, obra.configuracao.medicao.epocasMinimas)
        assertEquals(0.02, obra.configuracao.medicao.limitePrecisaoHorizontal)
        assertEquals(true, obra.configuracao.medicao.exigirRtkFix)
    }
}

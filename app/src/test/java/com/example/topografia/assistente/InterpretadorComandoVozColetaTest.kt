package com.example.topografia.assistente

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class InterpretadorComandoVozColetaTest {
    @Test
    fun `interpreta altura falada em metros e centimetros`() {
        val comando = InterpretadorComandoVozColeta.interpretar("mudar a altura do bastão para 2 metros e trinta")
        assertIs<ComandoVozColeta.DefinirAltura>(comando)
        assertEquals("2.30", comando.metrosFormatados)
    }

    @Test
    fun `interpreta altura decimal e codigo`() {
        val altura = InterpretadorComandoVozColeta.interpretar("alterar altura do bastao para 1,75")
        val codigo = InterpretadorComandoVozColeta.interpretar("mudar o código para mfio")
        assertEquals("1.75", (altura as ComandoVozColeta.DefinirAltura).metrosFormatados)
        assertEquals("MFIO", (codigo as ComandoVozColeta.DefinirCodigo).codigo)
    }

    @Test
    fun `coletar ponto e fala desconhecida nao se confundem`() {
        assertEquals(ComandoVozColeta.ColetarPonto, InterpretadorComandoVozColeta.interpretar("coletar o ponto"))
        assertNull(InterpretadorComandoVozColeta.interpretar("mudar a cor do mapa"))
    }
}

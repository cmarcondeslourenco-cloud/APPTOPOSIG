package com.example.topografia.assistente

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InterpretadorComandoVozTest {
    @Test
    fun `interpreta comandos de campo suportados`() {
        assertEquals(IntencaoOperacional.COLETA_DADOS, InterpretadorComandoVoz.interpretar("iniciar coleta do levantamento"))
        assertEquals(IntencaoOperacional.LOCACAO_PONTOS, InterpretadorComandoVoz.interpretar("preciso fazer a locação"))
        assertEquals(IntencaoOperacional.TERRAPLENAGEM, InterpretadorComandoVoz.interpretar("revisar o corte e aterro"))
        assertEquals(IntencaoOperacional.DRENAGEM, InterpretadorComandoVoz.interpretar("conferir a vala de drenagem"))
        assertEquals(IntencaoOperacional.PAVIMENTACAO, InterpretadorComandoVoz.interpretar("controle do asfalto"))
        assertEquals(IntencaoOperacional.AUDITORIA_SESSAO, InterpretadorComandoVoz.interpretar("fazer o fechamento do turno"))
    }

    @Test
    fun `nao infere intencao fora do vocabulario de campo`() {
        assertNull(InterpretadorComandoVoz.interpretar("qual a previsão do tempo"))
    }
}

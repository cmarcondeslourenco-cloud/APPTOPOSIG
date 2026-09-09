package com.example.topografia.transport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransporteGnssTest {

    @Test
    fun `mensagem bruta exige conteudo timestamp e origem`() {
        val mensagem = MensagemGnssBruta(
            conteudo = "\$GNGGA,123519,4807.038,N,01131.000,E,4,08,0.9,545.4,M,46.9,M,,*47",
            recebidaEmMillis = 1L,
            origem = "simulador"
        )

        assertEquals("simulador", mensagem.origem)
    }

    @Test
    fun `solicitacao exige endereco do equipamento`() {
        val resultado = runCatching { SolicitacaoConexaoGnss(endereco = "") }

        assertTrue(resultado.isFailure)
    }

    @Test
    fun `habilitacao de saida nmea e desativada por padrao`() {
        val solicitacao = SolicitacaoConexaoGnss(endereco = "00:13:43:06:CF:60")

        assertEquals(false, solicitacao.habilitarSaidaNmea)
    }

    @Test
    fun `habilitacao de saida nmea exige solicitacao explicita`() {
        val solicitacao = SolicitacaoConexaoGnss(
            endereco = "00:13:43:06:CF:60",
            habilitarSaidaNmea = true
        )

        assertTrue(solicitacao.habilitarSaidaNmea)
    }

    @Test
    fun `erro estruturado preserva codigo e causa`() {
        val erro = ErroTransporteGnss(
            codigo = CodigoErroTransporte.CONEXAO_RECUSADA,
            mensagem = "Pareamento recusado",
            causaTecnica = "SecurityException"
        )

        assertEquals(CodigoErroTransporte.CONEXAO_RECUSADA, erro.codigo)
        assertEquals("SecurityException", erro.causaTecnica)
    }
}

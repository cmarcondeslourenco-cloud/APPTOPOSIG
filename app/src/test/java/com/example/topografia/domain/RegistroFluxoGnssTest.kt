package com.example.topografia.domain

import com.example.topografia.transport.EstadoConexaoGnss
import com.example.topografia.transport.MensagemGnssBruta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistroFluxoGnssTest {

    @Test
    fun `registro mantem linha parcial e caracteres corrompidos para auditoria`() {
        val linha = MensagemGnssBruta("\$GNGGA,1235�", 10L, "simulador")
        val registro = novoRegistro().adicionar(EventoRegistroGnss.LinhaBruta(1, 10L, linha))

        assertEquals("\$GNGGA,1235�", (registro.eventos.single() as EventoRegistroGnss.LinhaBruta).mensagem.conteudo)
    }

    @Test
    fun `reproducao entrega eventos na ordem original`() {
        val registro = novoRegistro()
            .adicionar(EventoRegistroGnss.Conexao(1, 10L, EstadoConexaoGnss.CONECTANDO, EstadoConexaoGnss.CONECTADO))
            .adicionar(EventoRegistroGnss.LinhaBruta(2, 11L, MensagemGnssBruta("\$GNGGA,parcial", 11L, "simulador")))
        val recebidos = mutableListOf<String>()

        ReprodutorFluxoGnss.reproduzir(registro, object : DestinoReproducaoGnss {
            override fun aoReceberLinhaBruta(mensagem: MensagemGnssBruta) { recebidos += mensagem.conteudo }
            override fun aoReceberEventoConexao(evento: EventoRegistroGnss.Conexao) { recebidos += evento.estadoAtual.name }
        })

        assertEquals(listOf("CONECTADO", "\$GNGGA,parcial"), recebidos)
    }

    @Test
    fun `registro rejeita sequencia repetida`() {
        val registro = novoRegistro().adicionar(
            EventoRegistroGnss.LinhaBruta(1, 10L, MensagemGnssBruta("linha", 10L, "teste"))
        )

        val resultado = runCatching {
            registro.adicionar(EventoRegistroGnss.LinhaBruta(1, 11L, MensagemGnssBruta("linha2", 11L, "teste")))
        }

        assertTrue(resultado.isFailure)
    }

    private fun novoRegistro() = RegistroFluxoGnss(sessaoId = "sessao-1", criadoEmMillis = 1L)
}

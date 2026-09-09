package com.example.topografia.domain

import com.example.topografia.transport.EstadoConexaoGnss
import com.example.topografia.transport.MensagemGnssBruta
import java.util.UUID

const val VERSAO_FORMATO_REGISTRO_GNSS = 1

sealed class EventoRegistroGnss {
    abstract val sequencia: Long
    abstract val ocorridoEmMillis: Long

    data class LinhaBruta(
        override val sequencia: Long,
        override val ocorridoEmMillis: Long,
        val mensagem: MensagemGnssBruta
    ) : EventoRegistroGnss()

    data class Conexao(
        override val sequencia: Long,
        override val ocorridoEmMillis: Long,
        val estadoAnterior: EstadoConexaoGnss,
        val estadoAtual: EstadoConexaoGnss,
        val detalhe: String? = null
    ) : EventoRegistroGnss()
}

data class RegistroFluxoGnss(
    val id: String = UUID.randomUUID().toString(),
    val sessaoId: String,
    val versaoFormato: Int = VERSAO_FORMATO_REGISTRO_GNSS,
    val criadoEmMillis: Long,
    val eventos: List<EventoRegistroGnss> = emptyList()
) {
    init {
        require(sessaoId.isNotBlank()) { "O registro deve pertencer a uma sessão." }
        require(versaoFormato == VERSAO_FORMATO_REGISTRO_GNSS) { "Versão de formato não suportada." }
        require(criadoEmMillis > 0) { "A data de criação é obrigatória." }
        require(eventos.zipWithNext().all { (anterior, atual) -> anterior.sequencia < atual.sequencia }) {
            "As sequências dos eventos devem ser estritamente crescentes."
        }
    }

    fun adicionar(evento: EventoRegistroGnss): RegistroFluxoGnss {
        val ultimo = eventos.lastOrNull()
        require(ultimo == null || evento.sequencia > ultimo.sequencia) { "A sequência do novo evento deve ser maior que a anterior." }
        return copy(eventos = eventos + evento)
    }
}

interface DestinoReproducaoGnss {
    fun aoReceberLinhaBruta(mensagem: MensagemGnssBruta)
    fun aoReceberEventoConexao(evento: EventoRegistroGnss.Conexao)
}

object ReprodutorFluxoGnss {
    /** Reproduz na ordem original; não afirma validade NMEA, RTK ou RINEX. */
    fun reproduzir(registro: RegistroFluxoGnss, destino: DestinoReproducaoGnss) {
        registro.eventos.forEach { evento ->
            when (evento) {
                is EventoRegistroGnss.LinhaBruta -> destino.aoReceberLinhaBruta(evento.mensagem)
                is EventoRegistroGnss.Conexao -> destino.aoReceberEventoConexao(evento)
            }
        }
    }
}

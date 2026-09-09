package com.example.topografia

import android.util.Log
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Sessão GNSS única do levantamento. A conexão pertence ao processo do app e
 * continua ativa durante trocas de Activity; telas apenas observam snapshots.
 */
object SessaoLevantamentoGnss {
    data class Estado(
        val macRover: String? = null,
        val conexaoRover: EstadoConexaoBluetooth = EstadoConexaoBluetooth.DESCONECTADO,
        val mensagemRover: String = "Rover desconectado",
        val observacao: ObservacaoGnss? = null
    )

    fun interface Observador { fun aoAtualizar(estado: Estado) }

    private val probeRover = GnssBluetoothProbe()
    private val observadores = CopyOnWriteArraySet<Observador>()
    private val lock = Any()
    @Volatile private var estadoAtual = Estado()

    fun estado(): Estado = estadoAtual

    fun observar(observador: Observador) {
        observadores += observador
        observador.aoAtualizar(estadoAtual)
    }

    fun removerObservador(observador: Observador) {
        observadores -= observador
    }

    fun conectarRover(mac: String) {
        val normalizado = mac.trim().uppercase()
        synchronized(lock) {
            if (estadoAtual.macRover == normalizado &&
                estadoAtual.conexaoRover in setOf(EstadoConexaoBluetooth.CONECTANDO, EstadoConexaoBluetooth.CONECTADO)
            ) return
            probeRover.desconectar()
            publicar(Estado(normalizado, EstadoConexaoBluetooth.CONECTANDO, "Conectando Rover…", estadoAtual.observacao))
            probeRover.conectarObservacoes(
                mac = normalizado,
                onObservacao = { observacao ->
                    publicar(estadoAtual.copy(
                        macRover = normalizado,
                        conexaoRover = EstadoConexaoBluetooth.CONECTADO,
                        mensagemRover = "Rover ${observacao.solucao.rotulo}",
                        observacao = observacao
                    ))
                },
                onEstado = { conexao, mensagem ->
                    publicar(estadoAtual.copy(macRover = normalizado, conexaoRover = conexao, mensagemRover = mensagem))
                },
                dono = "SessaoLevantamentoRover"
            )
        }
    }

    /** Desconexão somente por ação explícita de encerramento/troca de Rover. */
    fun desconectarRover() {
        probeRover.desconectar()
        publicar(Estado())
    }

    private fun publicar(novo: Estado) {
        estadoAtual = novo
        Log.d("GNSS_SESSAO", "rover=${novo.macRover} conexao=${novo.conexaoRover} solucao=${novo.observacao?.solucao}")
        observadores.forEach { runCatching { it.aoAtualizar(novo) } }
    }
}

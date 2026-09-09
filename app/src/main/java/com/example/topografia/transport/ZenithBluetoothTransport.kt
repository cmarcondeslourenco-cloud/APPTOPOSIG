package com.example.topografia.transport

import com.example.topografia.ZenithBluetoothManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Adaptador do receptor Zenith para o contrato genérico.
 *
 * A configuração operacional da Base/Rover permanece no fluxo específico da
 * tela de preparação; este adaptador mantém a conexão genérica compatível.
 */
class ZenithBluetoothTransport(
    private val gerenciador: ZenithBluetoothManager = ZenithBluetoothManager(),
    private val escopo: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : TransporteGnss {

    override var estadoAtual: EstadoConexaoGnss = EstadoConexaoGnss.DESCONECTADO
        private set

    override var identificacaoAtual: IdentificacaoEquipamento? = null
        private set

    private var observadorAtual: ObservadorTransporteGnss? = null

    override fun iniciar(
        solicitacao: SolicitacaoConexaoGnss,
        observador: ObservadorTransporteGnss
    ): ResultadoInicioConexao {
        if (estadoAtual !in setOf(EstadoConexaoGnss.DESCONECTADO, EstadoConexaoGnss.FALHA)) {
            return ResultadoInicioConexao.Recusado(
                ErroTransporteGnss(
                    CodigoErroTransporte.CONEXAO_RECUSADA,
                    "Já existe uma tentativa ou conexão GNSS em andamento."
                )
            )
        }

        val identificacao = solicitacao.identificacaoEsperada ?: IdentificacaoEquipamento(
            fabricante = "GeoMax",
            modelo = "Zenith",
            endereco = solicitacao.endereco,
            fonte = "Perfil selecionado; identificação física pendente"
        )
        identificacaoAtual = identificacao
        observadorAtual = observador
        alterarEstado(EstadoConexaoGnss.CONECTANDO, observador)

        escopo.launch {
            try {
                gerenciador.conectarEquipamento(
                    macAddress = solicitacao.endereco,
                    eBase = solicitacao.modoBase,
                    onDadosRover = { _, _, _, _, _, _, _, _, _, _, _ ->
                        // O parsing e a criação de solução serão conectados em etapa própria.
                    }
                )
                alterarEstado(EstadoConexaoGnss.CONECTADO, observador, "Conectado por SPP")
            } catch (e: Exception) {
                alterarEstado(EstadoConexaoGnss.FALHA, observador, e.message ?: "Erro de conexão")
            }
        }
        return ResultadoInicioConexao.Aceito(identificacao)
    }

    override fun desconectar(motivo: String) {
        val observador = observadorAtual
        gerenciador.desconectar()
        if (observador != null && estadoAtual != EstadoConexaoGnss.DESCONECTADO) {
            alterarEstado(EstadoConexaoGnss.DESCONECTADO, observador, motivo)
        } else {
            estadoAtual = EstadoConexaoGnss.DESCONECTADO
        }
        observadorAtual = null
    }

    private fun alterarEstado(
        novo: EstadoConexaoGnss,
        observador: ObservadorTransporteGnss,
        detalhe: String? = null
    ) {
        val anterior = estadoAtual
        estadoAtual = novo
        observador.aoReceberEvento(EventoTransporteGnss.EstadoAlterado(anterior, novo, detalhe))
    }
}

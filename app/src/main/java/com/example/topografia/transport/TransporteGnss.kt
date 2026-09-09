package com.example.topografia.transport

/** Contrato de entrada de dados GNSS, independente de fabricante e de UI. */
enum class EstadoConexaoGnss {
    DESCONECTADO,
    DESCOBRINDO,
    ASSOCIANDO,
    CONECTANDO,
    CONECTADO,
    RECONECTANDO,
    FALHA
}

enum class CodigoErroTransporte {
    PERMISSAO_AUSENTE,
    BLUETOOTH_DESATIVADO,
    EQUIPAMENTO_NAO_ENCONTRADO,
    CONEXAO_RECUSADA,
    CONEXAO_PERDIDA,
    DADOS_CORROMPIDOS,
    DESCONHECIDO
}

data class IdentificacaoEquipamento(
    val fabricante: String? = null,
    val modelo: String? = null,
    val numeroSerie: String? = null,
    val firmware: String? = null,
    val endereco: String? = null,
    val fonte: String
)

data class SolicitacaoConexaoGnss(
    val endereco: String,
    val modoBase: Boolean = false,
    val identificacaoEsperada: IdentificacaoEquipamento? = null,
    val habilitarSaidaNmea: Boolean = false
) {
    init {
        require(endereco.isNotBlank()) { "O endereço do equipamento é obrigatório." }
    }
}

data class MensagemGnssBruta(
    val conteudo: String,
    val recebidaEmMillis: Long,
    val origem: String
) {
    init {
        require(conteudo.isNotBlank()) { "A mensagem GNSS bruta não pode ser vazia." }
        require(recebidaEmMillis > 0) { "O timestamp de recepção é obrigatório." }
        require(origem.isNotBlank()) { "A origem da mensagem é obrigatória." }
    }
}

data class ErroTransporteGnss(
    val codigo: CodigoErroTransporte,
    val mensagem: String,
    val causaTecnica: String? = null,
    val ocorridoEmMillis: Long = System.currentTimeMillis()
)

sealed class EventoTransporteGnss {
    data class EstadoAlterado(
        val anterior: EstadoConexaoGnss,
        val atual: EstadoConexaoGnss,
        val detalhe: String? = null
    ) : EventoTransporteGnss()

    data class Erro(val erro: ErroTransporteGnss) : EventoTransporteGnss()
}

interface ObservadorTransporteGnss {
    fun aoReceberMensagemBruta(mensagem: MensagemGnssBruta)
    fun aoReceberEvento(evento: EventoTransporteGnss)
}

sealed class ResultadoInicioConexao {
    data class Aceito(val identificacao: IdentificacaoEquipamento) : ResultadoInicioConexao()
    data class Recusado(val erro: ErroTransporteGnss) : ResultadoInicioConexao()
}

interface TransporteGnss {
    val estadoAtual: EstadoConexaoGnss
    val identificacaoAtual: IdentificacaoEquipamento?

    fun iniciar(solicitacao: SolicitacaoConexaoGnss, observador: ObservadorTransporteGnss): ResultadoInicioConexao
    fun desconectar(motivo: String = "Desconexão solicitada pelo operador")
}

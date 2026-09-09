package com.example.topografia.domain

import java.util.UUID

enum class ModoOperacao { BASE, ROVER, ESTATICO }

enum class MetodoCorrecao { BASE_LOCAL, NTRIP, SEM_CORRECAO, POS_PROCESSAMENTO }

enum class QualidadeGnss {
    SEM_POSICAO,
    AUTONOMA,
    SBAS,
    DGPS,
    RTK_FLOAT,
    RTK_FIX,
    ESTIMADA,
    INVALIDA,
    DESCONHECIDA
}

enum class EstadoSessao {
    CRIADA,
    CONFIGURANDO,
    AGUARDANDO_CONEXAO,
    CONECTANDO,
    CONECTADA,
    RECEBENDO_DADOS,
    SEM_SOLUCAO,
    AUTONOMA,
    SBAS,
    DGPS,
    RTK_FLOAT,
    RTK_FIX,
    PAUSADA,
    INTERROMPIDA,
    FINALIZANDO,
    CONCLUIDA,
    CONCLUIDA_COM_ALERTA,
    FALHA
}

data class PerfilAntena(
    val id: String = UUID.randomUUID().toString(),
    val versao: Int = 1,
    val nome: String,
    val tipo: String,
    val metodoMedicao: String,
    val alturaMetros: Double,
    val offsetCentroFaseMetros: Double? = null,
    val origem: String
) {
    init {
        require(versao > 0) { "A versão da antena deve ser positiva." }
        require(nome.isNotBlank() && tipo.isNotBlank() && metodoMedicao.isNotBlank()) {
            "Nome, tipo e método de medição da antena são obrigatórios."
        }
        require(alturaMetros >= 0.0) { "A altura da antena não pode ser negativa." }
        require(offsetCentroFaseMetros == null || offsetCentroFaseMetros >= 0.0) {
            "O offset do centro de fase não pode ser negativo."
        }
        require(origem.isNotBlank()) { "A origem da configuração da antena é obrigatória." }
    }
}

data class PerfilReceptor(
    val id: String = UUID.randomUUID().toString(),
    val versao: Int = 1,
    val fabricante: String,
    val modelo: String,
    val numeroSerie: String? = null,
    val firmware: String? = null,
    val tipoConexao: String,
    val enderecoBluetooth: String? = null,
    val protocolo: String,
    val baudRate: Int? = null,
    val sentencasNmea: Set<String> = emptySet(),
    val modosSuportados: Set<ModoOperacao>,
    val ativo: Boolean = true,
    val origemConfiguracao: String
) {
    init {
        require(versao > 0) { "A versão do perfil deve ser positiva." }
        require(fabricante.isNotBlank() && modelo.isNotBlank()) { "Fabricante e modelo são obrigatórios." }
        require(tipoConexao.isNotBlank() && protocolo.isNotBlank()) { "Conexão e protocolo são obrigatórios." }
        require(modosSuportados.isNotEmpty()) { "Informe ao menos um modo de operação suportado." }
        require(baudRate == null || baudRate > 0) { "O baud rate deve ser positivo." }
        require(origemConfiguracao.isNotBlank()) { "A origem da configuração é obrigatória." }
    }

    fun novaVersao(alterado: PerfilReceptor): PerfilReceptor {
        require(alterado.id == id) { "Uma revisão deve preservar o identificador do perfil." }
        require(alterado.versao > versao) { "A revisão deve possuir versão superior." }
        return alterado
    }
}

data class ToleranciasSessao(
    val qualidadeMinima: QualidadeGnss = QualidadeGnss.RTK_FIX,
    val precisaoHorizontalMaximaMetros: Double? = 0.03,
    val precisaoVerticalMaximaMetros: Double? = 0.05,
    val pdopMaximo: Double? = 3.0,
    val satelitesMinimos: Int? = null,
    val idadeCorrecaoMaximaSegundos: Double? = null,
    val epocasMinimas: Int = 1
) {
    init {
        require(precisaoHorizontalMaximaMetros == null || precisaoHorizontalMaximaMetros > 0.0)
        require(precisaoVerticalMaximaMetros == null || precisaoVerticalMaximaMetros > 0.0)
        require(pdopMaximo == null || pdopMaximo > 0.0)
        require(satelitesMinimos == null || satelitesMinimos > 0)
        require(idadeCorrecaoMaximaSegundos == null || idadeCorrecaoMaximaSegundos >= 0.0)
        require(epocasMinimas > 0)
    }
}

data class SessaoColeta(
    val id: String = UUID.randomUUID().toString(),
    val obraId: Long,
    val operadorId: String,
    val perfilReceptorId: String,
    val perfilReceptorVersao: Int,
    val perfilAntenaId: String,
    val perfilAntenaVersao: Int,
    val modo: ModoOperacao,
    val metodoCorrecao: MetodoCorrecao,
    val src: String,
    val datum: String,
    val projecao: String,
    val fuso: String? = null,
    val hemisferio: String? = null,
    val unidade: String = "m",
    val tolerancias: ToleranciasSessao,
    val estado: EstadoSessao = EstadoSessao.CRIADA,
    val motivoUltimaTransicao: String? = null
) {
    init {
        require(obraId > 0) { "A sessão deve estar associada a uma obra válida." }
        require(operadorId.isNotBlank()) { "O operador é obrigatório." }
        require(perfilReceptorId.isNotBlank() && perfilReceptorVersao > 0)
        require(perfilAntenaId.isNotBlank() && perfilAntenaVersao > 0)
        require(src.isNotBlank() && datum.isNotBlank() && projecao.isNotBlank()) {
            "SRC, datum e projeção são obrigatórios."
        }
        require(unidade.isNotBlank()) { "A unidade é obrigatória." }
    }

    fun podeTransicionarPara(destino: EstadoSessao): Boolean = destino in transicoesValidas[estado].orEmpty()

    fun transicionarPara(destino: EstadoSessao, motivo: String? = null): SessaoColeta {
        require(podeTransicionarPara(destino)) { "Transição inválida: $estado -> $destino." }
        if (destino in setOf(EstadoSessao.INTERROMPIDA, EstadoSessao.FALHA, EstadoSessao.CONCLUIDA_COM_ALERTA)) {
            require(!motivo.isNullOrBlank()) { "Informe o motivo para o encerramento excepcional." }
        }
        return copy(estado = destino, motivoUltimaTransicao = motivo)
    }

    private companion object {
        val estadosQualidade = setOf(
            EstadoSessao.SEM_SOLUCAO,
            EstadoSessao.AUTONOMA,
            EstadoSessao.SBAS,
            EstadoSessao.DGPS,
            EstadoSessao.RTK_FLOAT,
            EstadoSessao.RTK_FIX
        )

        val transicoesValidas = mapOf(
            EstadoSessao.CRIADA to setOf(EstadoSessao.CONFIGURANDO, EstadoSessao.INTERROMPIDA),
            EstadoSessao.CONFIGURANDO to setOf(EstadoSessao.AGUARDANDO_CONEXAO, EstadoSessao.FALHA, EstadoSessao.INTERROMPIDA),
            EstadoSessao.AGUARDANDO_CONEXAO to setOf(EstadoSessao.CONECTANDO, EstadoSessao.PAUSADA, EstadoSessao.FALHA, EstadoSessao.INTERROMPIDA),
            EstadoSessao.CONECTANDO to setOf(EstadoSessao.CONECTADA, EstadoSessao.AGUARDANDO_CONEXAO, EstadoSessao.FALHA, EstadoSessao.INTERROMPIDA),
            EstadoSessao.CONECTADA to setOf(EstadoSessao.RECEBENDO_DADOS, EstadoSessao.PAUSADA, EstadoSessao.FALHA, EstadoSessao.INTERROMPIDA),
            EstadoSessao.RECEBENDO_DADOS to estadosQualidade + setOf(EstadoSessao.PAUSADA, EstadoSessao.FINALIZANDO, EstadoSessao.FALHA, EstadoSessao.INTERROMPIDA),
            EstadoSessao.SEM_SOLUCAO to estadosQualidade + setOf(EstadoSessao.PAUSADA, EstadoSessao.FINALIZANDO, EstadoSessao.FALHA, EstadoSessao.INTERROMPIDA),
            EstadoSessao.AUTONOMA to estadosQualidade + setOf(EstadoSessao.PAUSADA, EstadoSessao.FINALIZANDO, EstadoSessao.FALHA, EstadoSessao.INTERROMPIDA),
            EstadoSessao.SBAS to estadosQualidade + setOf(EstadoSessao.PAUSADA, EstadoSessao.FINALIZANDO, EstadoSessao.FALHA, EstadoSessao.INTERROMPIDA),
            EstadoSessao.DGPS to estadosQualidade + setOf(EstadoSessao.PAUSADA, EstadoSessao.FINALIZANDO, EstadoSessao.FALHA, EstadoSessao.INTERROMPIDA),
            EstadoSessao.RTK_FLOAT to estadosQualidade + setOf(EstadoSessao.PAUSADA, EstadoSessao.FINALIZANDO, EstadoSessao.FALHA, EstadoSessao.INTERROMPIDA),
            EstadoSessao.RTK_FIX to estadosQualidade + setOf(EstadoSessao.PAUSADA, EstadoSessao.FINALIZANDO, EstadoSessao.FALHA, EstadoSessao.INTERROMPIDA),
            EstadoSessao.PAUSADA to setOf(EstadoSessao.AGUARDANDO_CONEXAO, EstadoSessao.FINALIZANDO, EstadoSessao.INTERROMPIDA),
            EstadoSessao.FINALIZANDO to setOf(EstadoSessao.CONCLUIDA, EstadoSessao.CONCLUIDA_COM_ALERTA, EstadoSessao.FALHA)
        )

    }
}

data class ObservacaoGnssBruta(
    val id: String = UUID.randomUUID().toString(),
    val sessaoId: String,
    val recebidaEmMillis: Long,
    val sequencia: Long,
    val sentencaOriginal: String,
    val checksumValido: Boolean?,
    val tipoSentenca: String,
    val origem: String
) {
    init {
        require(sessaoId.isNotBlank() && tipoSentenca.isNotBlank() && origem.isNotBlank())
        require(recebidaEmMillis > 0 && sequencia >= 0)
        require(sentencaOriginal.isNotBlank())
    }
}

data class SolucaoGnssInterpretada(
    val id: String = UUID.randomUUID().toString(),
    val observacaoOrigemId: String,
    val qualidade: QualidadeGnss,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMetros: Double? = null,
    val satelites: Int? = null,
    val pdop: Double? = null,
    val precisaoHorizontalMetros: Double? = null,
    val precisaoVerticalMetros: Double? = null,
    val idadeCorrecaoSegundos: Double? = null,
    val alertas: List<String> = emptyList()
) {
    init {
        require(observacaoOrigemId.isNotBlank())
        require(satelites == null || satelites >= 0)
        require(pdop == null || pdop > 0.0)
        require(precisaoHorizontalMetros == null || precisaoHorizontalMetros >= 0.0)
        require(precisaoVerticalMetros == null || precisaoVerticalMetros >= 0.0)
        require(idadeCorrecaoSegundos == null || idadeCorrecaoSegundos >= 0.0)
    }
}

data class DecisaoQualidade(
    val aceita: Boolean,
    val motivos: List<String>
)

object PoliticaQualidadeGnss {
    fun avaliar(solucao: SolucaoGnssInterpretada, tolerancias: ToleranciasSessao): DecisaoQualidade {
        val motivos = mutableListOf<String>()

        if (solucao.latitude == null || solucao.longitude == null) {
            motivos += "A solução não possui coordenadas válidas."
        }
        if (ordem(solucao.qualidade) < ordem(tolerancias.qualidadeMinima)) {
            motivos += "A qualidade ${solucao.qualidade} não atende ao mínimo ${tolerancias.qualidadeMinima}."
        }
        validarLimite(solucao.precisaoHorizontalMetros, tolerancias.precisaoHorizontalMaximaMetros, "precisão horizontal", motivos)
        validarLimite(solucao.precisaoVerticalMetros, tolerancias.precisaoVerticalMaximaMetros, "precisão vertical", motivos)
        validarLimite(solucao.pdop, tolerancias.pdopMaximo, "PDOP", motivos)
        validarMinimo(solucao.satelites, tolerancias.satelitesMinimos, "satélites", motivos)
        validarLimite(solucao.idadeCorrecaoSegundos, tolerancias.idadeCorrecaoMaximaSegundos, "idade da correção", motivos)

        return DecisaoQualidade(aceita = motivos.isEmpty(), motivos = motivos)
    }

    private fun validarLimite(valor: Double?, limite: Double?, nome: String, motivos: MutableList<String>) {
        if (limite == null) return
        if (valor == null) {
            motivos += "${nome.replaceFirstChar { it.uppercase() }} não foi informado."
        } else if (valor > limite) {
            motivos += "${nome.replaceFirstChar { it.uppercase() }} acima do limite configurado."
        }
    }

    private fun validarMinimo(valor: Int?, minimo: Int?, nome: String, motivos: MutableList<String>) {
        if (minimo == null) return
        if (valor == null) {
            motivos += "Quantidade de $nome não foi informada."
        } else if (valor < minimo) {
            motivos += "Quantidade de $nome abaixo do mínimo configurado."
        }
    }

    private fun ordem(qualidade: QualidadeGnss): Int = when (qualidade) {
        QualidadeGnss.RTK_FIX -> 5
        QualidadeGnss.RTK_FLOAT -> 4
        QualidadeGnss.DGPS -> 3
        QualidadeGnss.SBAS -> 2
        QualidadeGnss.AUTONOMA, QualidadeGnss.ESTIMADA -> 1
        QualidadeGnss.SEM_POSICAO, QualidadeGnss.INVALIDA, QualidadeGnss.DESCONHECIDA -> 0
    }
}

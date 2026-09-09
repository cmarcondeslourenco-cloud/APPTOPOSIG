package com.example.topografia.terraplenagem

import java.io.Serializable
import kotlin.math.abs

/**
 * Domínio determinístico da Terraplenagem Assistida.
 */
enum class QualidadeSolucao { RTK_FIX, RTK_FLOAT, DGPS, AUTONOMA, DESCONHECIDA }

enum class SituacaoConferencia { CONFORME, CORTE, ATERRO, BLOQUEADA_QUALIDADE }

enum class TipoRevisaoTerraplenagem { COTA_PONTUAL, PLATAFORMA, RAMPA, GREIDE }

enum class EstadoRevisao { EM_ANALISE, APROVADA, REJEITADA }

enum class TipoAtividadeTerraplenagem { CORTE, ATERRO, GREIDE_FINO, LIMPEZA, ESCAVACAO_VALA, COMPACTACAO }

enum class StatusOrdemServico { PENDENTE, EM_EXECUCAO, CONCLUIDA, IMPEDIDA, CANCELADA }

enum class TipoBaseTerraplenagem { TERRENO_NATURAL, PROJETO_EXECUTIVO, EXECUTADO }

data class CotaProjeto(
    val id: String,
    val norte: Double,
    val este: Double,
    val cota: Double,
    val descricao: String = "",
) : Serializable

data class MedicaoExecutada(
    val norte: Double,
    val este: Double,
    val cota: Double,
    val qualidade: QualidadeSolucao,
    val precisaoVerticalMetros: Double?,
    val coletadaEmMillis: Long = System.currentTimeMillis(),
) : Serializable

data class CriterioTecnicoTerraplenagem(
    val toleranciaVerticalMetros: Double = 0.05,
    val exigirRtkFix: Boolean = true,
    val precisaoVerticalMaximaMetros: Double = 0.05,
) : Serializable

data class ConferenciaCorteAterro(
    val cotaProjetada: Double,
    val cotaExecutada: Double,
    val diferencaProjetoMenosExecutado: Double,
    val situacao: SituacaoConferencia,
    val motivoBloqueio: String? = null,
) : Serializable {
    val moduloDiferenca: Double get() = abs(diferencaProjetoMenosExecutado)
}

data class ProjetoTerraplenagemOriginal(
    val id: String,
    val nome: String,
    val criadoEmMillis: Long = System.currentTimeMillis(),
    val cotas: List<CotaProjeto>,
    val fonte: String,
) : Serializable

data class BaseTerraplenagem(
    val id: String,
    val nome: String,
    val tipo: TipoBaseTerraplenagem,
    val pontos: List<CotaProjeto>,
    val importadaEmMillis: Long = System.currentTimeMillis(),
    val origemArquivo: String,
) : Serializable

data class RevisaoTerraplenagem(
    val id: String,
    val numero: Int,
    val tipo: TipoRevisaoTerraplenagem,
    val cotaOriginalId: String,
    val novaCota: Double,
    val parametros: Map<String, Double>,
    val autor: String,
    val motivo: String,
    val criterios: CriterioTecnicoTerraplenagem,
    val criadaEmMillis: Long = System.currentTimeMillis(),
    val estado: EstadoRevisao = EstadoRevisao.EM_ANALISE,
    val aprovadoPor: String? = null,
    val aprovadoEmMillis: Long? = null,
) : Serializable

data class ParametrosTalude(
    val inclinacaoH: Double,
    val larguraBanqueta: Double = 0.0,
    val alturaBanqueta: Double = 0.0,
    val offsetAdicional: Double = 0.0
) : Serializable

data class ResultadoTalude(
    val distanciaHorizontalOffset: Double,
    val cotaPassagem: Double,
    val ehCorte: Boolean
) : Serializable

data class DecisaoTerraplenagem(
    val revisaoId: String?,
    val decisor: String,
    val descricao: String,
    val registradaEmMillis: Long = System.currentTimeMillis(),
) : Serializable

data class RegistroTerraplenagem(
    val projetoOriginal: ProjetoTerraplenagemOriginal,
    val revisoes: List<RevisaoTerraplenagem> = emptyList(),
    val decisoes: List<DecisaoTerraplenagem> = emptyList(),
) : Serializable

data class InstrucaoMaquina(
    val revisaoId: String,
    val texto: String,
    val geradaEmMillis: Long = System.currentTimeMillis(),
) : Serializable

data class SecaoTransversal(
    val estaca: Double,
    val areaCorte: Double,
    val areaAterro: Double,
    val larguraPlataforma: Double = 0.0,
    val observacao: String = ""
) : Serializable

data class OrdemServicoTerraplenagem(
    val id: String,
    val maquina: String,
    val operador: String,
    val atividade: TipoAtividadeTerraplenagem,
    val estacaInicial: Double,
    val estacaFinal: Double,
    val prioridade: Int = 1,
    val status: StatusOrdemServico = StatusOrdemServico.PENDENTE,
    val criadaEmMillis: Long = System.currentTimeMillis(),
    val revisaoVinculadaId: String? = null,
    val notasOperador: String = ""
) : Serializable

data class BalancoMassasTrecho(
    val volumeCorteTotal: Double,
    val volumeAterroTotal: Double,
    val fatorEmpolamento: Double = 1.25,
    val saldoMaterialSolto: Double,
    val situacaoLogistica: String
) : Serializable

object MotorTerraplenagem {

    fun calcularOffsetTalude(
        cotaBordo: Double,
        cotaTerreno: Double,
        parametros: ParametrosTalude
    ): ResultadoTalude {
        require(parametros.inclinacaoH >= 0.0) { "Inclinacao horizontal do talude invalida." }
        val altura = abs(cotaBordo - cotaTerreno)
        val distancia = altura * parametros.inclinacaoH + parametros.offsetAdicional
        return ResultadoTalude(
            distanciaHorizontalOffset = distancia,
            cotaPassagem = cotaBordo,
            ehCorte = cotaTerreno > cotaBordo
        )
    }

    fun conferir(cota: CotaProjeto, medicao: MedicaoExecutada, criterio: CriterioTecnicoTerraplenagem): ConferenciaCorteAterro {
        val bloqueio = motivoQualidade(medicao, criterio)
        val diferenca = cota.cota - medicao.cota
        if (bloqueio != null) {
            return ConferenciaCorteAterro(cota.cota, medicao.cota, diferenca, SituacaoConferencia.BLOQUEADA_QUALIDADE, bloqueio)
        }
        val situacao = when {
            abs(diferenca) <= criterio.toleranciaVerticalMetros -> SituacaoConferencia.CONFORME
            diferenca > 0.0 -> SituacaoConferencia.ATERRO
            else -> SituacaoConferencia.CORTE
        }
        return ConferenciaCorteAterro(cota.cota, medicao.cota, diferenca, situacao)
    }

    fun calcularVolumeMediaAreas(s1: SecaoTransversal, s2: SecaoTransversal): Pair<Double, Double> {
        val distancia = abs(s1.estaca - s2.estaca)
        val volCorte = ((s1.areaCorte + s2.areaCorte) / 2.0) * distancia
        val volAterro = ((s1.areaAterro + s2.areaAterro) / 2.0) * distancia
        return Pair(volCorte, volAterro)
    }

    fun calcularBalancoLocal(secoes: List<SecaoTransversal>, empolamento: Double = 1.25): BalancoMassasTrecho {
        if (secoes.size < 2) return BalancoMassasTrecho(0.0, 0.0, empolamento, 0.0, "Dados insuficientes")
        var corteTotal = 0.0
        var aterroTotal = 0.0
        for (i in 0 until secoes.size - 1) {
            val (c, a) = calcularVolumeMediaAreas(secoes[i], secoes[i+1])
            corteTotal += c
            aterroTotal += a
        }
        val saldoSolto = (corteTotal * empolamento) - aterroTotal
        val situacao = when {
            saldoSolto > 10.0 -> "EXCESSO: Enviar para Bota-fora"
            saldoSolto < -10.0 -> "DÉFICIT: Necessário Empréstimo"
            else -> "EQUILIBRADO: Compensação Local"
        }
        return BalancoMassasTrecho(corteTotal, aterroTotal, empolamento, saldoSolto, situacao)
    }

    private fun motivoQualidade(medicao: MedicaoExecutada, criterio: CriterioTecnicoTerraplenagem): String? = when {
        criterio.exigirRtkFix && medicao.qualidade != QualidadeSolucao.RTK_FIX -> "Exigido RTK FIX."
        medicao.precisaoVerticalMetros == null -> "Precisão vertical não informada."
        medicao.precisaoVerticalMetros > criterio.precisaoVerticalMaximaMetros -> "Precisão vertical acima do limite."
        else -> null
    }
}

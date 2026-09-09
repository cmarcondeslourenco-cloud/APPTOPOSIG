package com.example.topografia

enum class FontePosicaoColeta(val rotulo: String) {
    ROVER_PASSIVO("Rover passivo"),
    GPS_INTERNO("GPS interno"),
    MANUAL("MANUAL"),
    NAO_INFORMADA("Não informada")
}

enum class IndicadorQualidade { ADEQUADA, ATENCAO, BLOQUEADA }

data class CriterioQualidadeColeta(
    val exigirRtkFix: Boolean,
    val verificarPrecisao: Boolean,
    val limiteHorizontalMetros: Double,
    val limiteVerticalMetros: Double,
    val verificarDop: Boolean,
    val limiteDop: Double,
    val idadeMaximaMillis: Long = 5_000L
)

data class AvaliacaoQualidadeColeta(
    val indicador: IndicadorQualidade,
    val motivos: List<String>,
    val podeSalvarDireto: Boolean,
    val permiteExcecaoJustificada: Boolean
) {
    val resumo: String get() = motivos.joinToString(" ").ifBlank { "Critério atendido." }
}

/** Regras puras: nenhuma qualidade ausente é preenchida por estimativa. */
object AvaliadorQualidadeColeta {
    fun avaliar(
        fonte: FontePosicaoColeta,
        coordenada: CoordenadaColetaDados?,
        observacao: ObservacaoGnss?,
        criterio: CriterioQualidadeColeta,
        agoraMillis: Long = System.currentTimeMillis()
    ): AvaliacaoQualidadeColeta {
        if (coordenada == null) {
            return AvaliacaoQualidadeColeta(
                IndicadorQualidade.BLOQUEADA,
                listOf("Posição válida não informada."),
                podeSalvarDireto = false,
                permiteExcecaoJustificada = false
            )
        }
        if (fonte == FontePosicaoColeta.MANUAL) {
            return AvaliacaoQualidadeColeta(
                IndicadorQualidade.ATENCAO,
                listOf("Ponto MANUAL: não possui qualidade GNSS."),
                podeSalvarDireto = true,
                permiteExcecaoJustificada = false
            )
        }
        if (observacao == null) {
            return AvaliacaoQualidadeColeta(
                IndicadorQualidade.BLOQUEADA,
                listOf("Aguardando leitura observada do receptor."),
                podeSalvarDireto = false,
                permiteExcecaoJustificada = false
            )
        }
        val idade = agoraMillis - observacao.recebidaEmMillis
        if (idade < 0L || idade > criterio.idadeMaximaMillis) {
            return AvaliacaoQualidadeColeta(
                IndicadorQualidade.BLOQUEADA,
                listOf("Leitura interrompida ou vencida (${idade.coerceAtLeast(0L) / 1000}s)."),
                podeSalvarDireto = false,
                permiteExcecaoJustificada = false
            )
        }

        val bloqueios = mutableListOf<String>()
        val avisos = mutableListOf<String>()
        if (criterio.exigirRtkFix && observacao.solucao != EstadoSolucaoGnss.RTK_FIX) {
            bloqueios += "Critério exige RTK FIX; observado ${observacao.solucao.rotulo}."
        }
        if (criterio.verificarPrecisao) {
            val h = observacao.precisaoHorizontalMetros
            val v = observacao.precisaoVerticalMetros
            when {
                h == null || v == null -> bloqueios += "Precisão H/V não informada pelo receptor."
                h > criterio.limiteHorizontalMetros -> bloqueios += "Precisão H ${formato(h)} m acima de ${formato(criterio.limiteHorizontalMetros)} m."
                v > criterio.limiteVerticalMetros -> bloqueios += "Precisão V ${formato(v)} m acima de ${formato(criterio.limiteVerticalMetros)} m."
            }
        } else if (observacao.precisaoHorizontalMetros == null || observacao.precisaoVerticalMetros == null) {
            avisos += "Precisão H/V não informada."
        }
        if (criterio.verificarDop) {
            val dop = observacao.pdop ?: observacao.hdop
            when {
                dop == null -> bloqueios += "DOP não informado pelo receptor."
                dop > criterio.limiteDop -> bloqueios += "DOP ${formato(dop)} acima de ${formato(criterio.limiteDop)}."
            }
        } else if (observacao.pdop == null && observacao.hdop == null) {
            avisos += "DOP não informado."
        }

        return when {
            bloqueios.isNotEmpty() -> AvaliacaoQualidadeColeta(
                IndicadorQualidade.BLOQUEADA,
                bloqueios + avisos,
                podeSalvarDireto = false,
                permiteExcecaoJustificada = true
            )
            avisos.isNotEmpty() -> AvaliacaoQualidadeColeta(
                IndicadorQualidade.ATENCAO,
                avisos,
                podeSalvarDireto = true,
                permiteExcecaoJustificada = false
            )
            else -> AvaliacaoQualidadeColeta(
                IndicadorQualidade.ADEQUADA,
                listOf("Critério configurado atendido."),
                podeSalvarDireto = true,
                permiteExcecaoJustificada = false
            )
        }
    }

    private fun formato(valor: Double): String = String.format(java.util.Locale.US, "%.3f", valor)
}


package com.example.topografia

import java.util.Locale

/** Contrato TXT adotado para intercâmbio de levantamentos: P,N,E,Z,CÓDIGO,. */
object FormatoPnezd {
    const val SEPARADOR_PADRAO = ","
    const val CASAS_DECIMAIS = 3

    fun linha(
        ponto: String,
        norte: Double,
        este: Double,
        altitude: Double,
        codigo: String,
        separador: String = SEPARADOR_PADRAO
    ): String = String.format(
        Locale.US,
        "%s%s%.3f%s%.3f%s%.3f%s%s%s\n",
        ponto,
        separador,
        norte,
        separador,
        este,
        separador,
        altitude,
        separador,
        codigo,
        separador
    )
}

object TxtExporter {

    /**
     * Gera o conteúdo em P,N,E,Z,CÓDIGO, com três casas decimais.
     * O último separador preserva o campo final vazio do formato de campo.
     */
    fun gerarConteudoPNEZD(
        pontos: List<Point>,
        separador: String = FormatoPnezd.SEPARADOR_PADRAO
    ): String = pontos.joinToString(separator = "") { p ->
        FormatoPnezd.linha(p.name, p.latitude, p.longitude, p.elevation, p.code, separador)
    }

    fun gerarConteudoPNEZDColetados(
        pontos: List<PontoColetado>,
        separador: String = FormatoPnezd.SEPARADOR_PADRAO
    ): String =
        pontos.joinToString(separator = "", transform = { p ->
            FormatoPnezd.linha(
                ponto = p.numeroPonto.toString(),
                norte = p.norte,
                este = p.leste,
                altitude = p.altitude,
                codigo = p.codigo,
                separador = separador
            )
        })
}

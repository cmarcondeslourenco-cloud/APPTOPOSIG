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
        FormatoPnezd.linha(p.name, p.norte, p.este, p.elevation, p.code, separador)
    }

    fun gerarConteudoPNEZDColetados(
        pontos: List<PontoColetado>,
        separador: String = FormatoPnezd.SEPARADOR_PADRAO
    ): String =
        pontos.joinToString(separator = "", transform = { p ->
            FormatoPnezd.linha(
                ponto = p.numeroPonto.toString(),
                norte = p.norte,
                este = p.este,
                altitude = p.altitude,
                codigo = p.codigo,
                separador = separador
            )
        })
}

object TxtImporter {
    fun importarPnezd(conteudo: String): List<PontoColetado> {
        return conteudo.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapNotNull { linha ->
                val partes = if (linha.contains(';')) linha.split(';') else linha.split(',')
                if (partes.size >= 4) { // P, N, E, Z (Mínimo)
                    try {
                        PontoColetado(
                            numeroPonto = partes[0].toIntOrNull() ?: 0,
                            norte = partes[1].replace(',', '.').toDouble(),
                            este = partes[2].replace(',', '.').toDouble(),
                            altitude = partes[3].replace(',', '.').toDouble(),
                            codigo = if (partes.size >= 5) partes[4].trim() else "IMPORT",
                            dataHora = "Importado",
                            origensManual = true,
                            origemDado = OrigemDadoCampo.LEVANTAMENTO_IMPORTADO
                        )
                    } catch (_: Exception) { null }
                } else null
            }.toList()
    }
}

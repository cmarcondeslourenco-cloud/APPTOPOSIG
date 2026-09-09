package com.example.topografia.domain

import com.example.topografia.Point

data class LinhaImportacaoRejeitada(val numeroLinha: Int, val conteudo: String, val motivo: String)

data class PreviaImportacaoLevantamento(
    val fonte: FonteDadosOperacional = FonteDadosOperacional.LEVANTAMENTO_IMPORTADO,
    val pontos: List<Point>,
    val rejeitadas: List<LinhaImportacaoRejeitada>,
    val separadorDetectado: String
)

/**
 * Lê P-N-E-Z-D tabular. Não persiste e não altera obra: a tela deve apresentar a prévia e pedir confirmação.
 */
object ImportadorLevantamentoTabular {
    fun analisar(conteudo: String): PreviaImportacaoLevantamento {
        val linhas = conteudo.lineSequence().toList()
        val separador = when {
            linhas.any { it.contains('\t') } -> "TAB"
            linhas.any { it.contains(';') } -> ";"
            else -> "ESPACO"
        }
        val pontos = mutableListOf<Point>()
        val rejeitadas = mutableListOf<LinhaImportacaoRejeitada>()
        
        linhas.forEachIndexed { indice, original ->
            val linha = original.trim()
            if (linha.isBlank()) return@forEachIndexed
            
            // Ignora cabeçalhos comuns (linhas que começam com texto não numérico em partes críticas)
            val partes = linha.split("[,;\\t\\s]+".toRegex()).filter { it.isNotBlank() }
            
            if (partes.size < 4) {
                rejeitadas += LinhaImportacaoRejeitada(indice + 1, original, "São esperados P, N, E e Z.")
                return@forEachIndexed
            }

            // Tenta detectar se é cabeçalho (ex: P N E Z D)
            val norteRaw = partes[1].replace(',', '.')
            if (norteRaw.toDoubleOrNull() == null) {
                rejeitadas += LinhaImportacaoRejeitada(indice + 1, original, "Possível cabeçalho ignorado.")
                return@forEachIndexed
            }

            val norte = norteRaw.toDoubleOrNull()
            val este = partes[2].replace(',', '.').toDoubleOrNull()
            val cota = partes[3].replace(',', '.').toDoubleOrNull()
            
            if (norte == null || este == null || cota == null) {
                rejeitadas += LinhaImportacaoRejeitada(indice + 1, original, "N, E e Z devem ser numéricos.")
            } else {
                pontos += Point(name = partes[0], norte = norte, este = este, elevation = cota, code = partes.getOrElse(4) { "PT" })
            }
        }
        return PreviaImportacaoLevantamento(pontos = pontos, rejeitadas = rejeitadas, separadorDetectado = separador)
    }
}

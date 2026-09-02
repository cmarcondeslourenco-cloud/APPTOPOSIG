package com.example.topografia

data class LinhaLevantamentoRecusada(val numeroLinha: Int, val conteudo: String, val motivo: String)

data class ResultadoImportacaoLevantamento(
    val pontos: List<Point>,
    val recusadas: List<LinhaLevantamentoRecusada>
)

/** Importador P-N-E-Z-D com prévia; não persiste nem classifica terraplenagem. */
object ImportadorLevantamentoTabular {
    fun importar(texto: String, instanteBase: Long = System.currentTimeMillis()): ResultadoImportacaoLevantamento {
        val pontos = mutableListOf<Point>()
        val recusadas = mutableListOf<LinhaLevantamentoRecusada>()
        texto.lineSequence().forEachIndexed { indice, original ->
            val linha = original.trim()
            if (linha.isBlank()) return@forEachIndexed
            val campos = separar(linha)
            val numeroLinha = indice + 1
            if (campos.size < 5) {
                recusadas += LinhaLevantamentoRecusada(numeroLinha, original, "Esperados ao menos 5 campos P-N-E-Z-D.")
                return@forEachIndexed
            }
            val nome = campos[0].trim()
            val norte = decimal(campos[1])
            val este = decimal(campos[2])
            val cota = decimal(campos[3])
            val codigo = campos[4].trim()
            val motivo = when {
                nome.isBlank() -> "Número/nome do ponto ausente."
                norte == null || norte !in 0.0..10_000_000.0 -> "Norte UTM inválido."
                este == null || este !in 100_000.0..900_000.0 -> "Este UTM inválido."
                cota == null -> "Cota inválida."
                codigo.isBlank() -> "Código/descrição ausente."
                else -> null
            }
            if (motivo != null) {
                recusadas += LinhaLevantamentoRecusada(numeroLinha, original, motivo)
            } else {
                pontos += Point(
                    id = instanteBase + indice,
                    name = nome,
                    latitude = norte!!,
                    longitude = este!!,
                    elevation = cota!!,
                    code = codigo,
                    timestamp = instanteBase,
                    origemDado = OrigemDadoCampo.LEVANTAMENTO_IMPORTADO
                )
            }
        }
        return ResultadoImportacaoLevantamento(pontos, recusadas)
    }

    private fun separar(linha: String): List<String> = when {
        ';' in linha -> linha.split(';')
        ',' in linha -> linha.split(',')
        '\t' in linha -> linha.split('\t')
        else -> linha.split(Regex("\\s+"))
    }

    private fun decimal(valor: String): Double? = valor.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}


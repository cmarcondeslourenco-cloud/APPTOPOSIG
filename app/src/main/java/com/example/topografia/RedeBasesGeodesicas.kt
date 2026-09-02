package com.example.topografia

/** Resultado de leitura do TXT P/N/E/Z/CÓDIGO para cadastro de referências. */
data class ResultadoImportacaoBasesGeodesicas(
    val bases: List<BaseObraRtk>,
    val recusadas: List<LinhaLevantamentoRecusada>
)

/**
 * Importador restrito ao cadastro de Bases conhecidas. O primeiro campo P é o
 * identificador único do marco; os campos N/E/Z são UTM em metros da obra.
 */
object ImportadorBasesGeodesicasTxt {
    fun importar(texto: String, instanteBase: Long = System.currentTimeMillis()): ResultadoImportacaoBasesGeodesicas {
        val bases = mutableListOf<BaseObraRtk>()
        val recusadas = mutableListOf<LinhaLevantamentoRecusada>()
        texto.lineSequence().forEachIndexed { indice, original ->
            val linha = original.trim()
            if (linha.isBlank()) return@forEachIndexed
            val campos = separar(linha)
            val numeroLinha = indice + 1
            if (campos.size < 5) {
                recusadas += LinhaLevantamentoRecusada(numeroLinha, original, "Esperados P,N,E,Z,CÓDIGO para Base conhecida.")
                return@forEachIndexed
            }
            val ponto = ReferenciaBaseObra.normalizarNome(campos[0])
            val norte = decimal(campos[1])
            val este = decimal(campos[2])
            val altitude = decimal(campos[3])
            val codigo = campos[4].trim()
            // No P/N/E/Z/CÓDIGO de campo, P pode ser numérico; nesse caso
            // BASE_01 informado como CÓDIGO é a identidade mais útil do marco.
            val nome = identificarMarco(ponto, codigo)
            val motivo = when {
                nome.isBlank() -> "Identificador P/CÓDIGO da Base ausente."
                norte == null || este == null || altitude == null -> "N, E ou Z inválidos."
                ValidacaoSessaoRtk.validarUtm(CoordenadaUtm(norte ?: 0.0, este ?: 0.0, altitude ?: 0.0)) != null ->
                    ValidacaoSessaoRtk.validarUtm(CoordenadaUtm(norte ?: 0.0, este ?: 0.0, altitude ?: 0.0))
                codigo.isBlank() -> "CÓDIGO da Base ausente."
                else -> null
            }
            if (motivo != null) {
                recusadas += LinhaLevantamentoRecusada(numeroLinha, original, motivo)
            } else {
                bases += BaseObraRtk(
                    nomePonto = nome,
                    metodo = MetodoBase.COORDENADA_CONHECIDA,
                    utm = CoordenadaUtm(norte!!, este!!, altitude!!),
                    codigo = codigo,
                    coordenadaFixada = true,
                    origemCoordenada = OrigemCoordenadaBase.TXT_PNEZD_IMPORTADO,
                    registradaEm = instanteBase + indice
                )
            }
        }
        return ResultadoImportacaoBasesGeodesicas(bases, recusadas)
    }

    private fun separar(linha: String): List<String> = when {
        ';' in linha -> linha.split(';')
        '\t' in linha -> linha.split('\t')
        ',' in linha -> linha.split(',')
        else -> linha.split(Regex("\\s+"))
    }

    private fun identificarMarco(ponto: String, codigo: String): String {
        val codigoNormalizado = ReferenciaBaseObra.normalizarNome(codigo)
        return when {
            ponto.all { it.isDigit() } && codigoNormalizado.matches(Regex("BASE[_-].+")) -> codigoNormalizado
            ponto.all { it.isDigit() } && codigoNormalizado == "BASE" -> "BASE_$ponto"
            else -> ponto
        }
    }

    private fun decimal(valor: String): Double? = valor.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

/** Regras de cadastro: uma obra pode ter muitas bases, com um código único por marco. */
object RedeBasesGeodesicas {
    fun listar(configuracao: ConfiguracaoObraRtk): List<BaseObraRtk> =
        configuracao.bases.ifEmpty { configuracao.base?.let(::listOf).orEmpty() }

    fun incluirOuAtualizar(bases: List<BaseObraRtk>, base: BaseObraRtk): MutableList<BaseObraRtk> {
        val nome = ReferenciaBaseObra.normalizarNome(base.nomePonto)
        return (bases.filterNot { ReferenciaBaseObra.normalizarNome(it.nomePonto) == nome } + base).toMutableList()
    }

    fun importarSemSobrescrever(existentes: List<BaseObraRtk>, candidatas: List<BaseObraRtk>): Pair<MutableList<BaseObraRtk>, List<String>> {
        val resultado = existentes.toMutableList()
        val codigos = resultado.map { ReferenciaBaseObra.normalizarNome(it.nomePonto) }.toMutableSet()
        val recusadas = mutableListOf<String>()
        candidatas.forEach { base ->
            val codigo = ReferenciaBaseObra.normalizarNome(base.nomePonto)
            if (!codigos.add(codigo)) recusadas += "$codigo já está cadastrado; importação não sobrescreveu a referência."
            else resultado += base
        }
        return resultado to recusadas
    }
}

package com.example.topografia.domain

data class LinhaNmeaInterpretada(
    val tipo: String,
    val completa: Boolean,
    val checksumValido: Boolean?,
    val qualidade: QualidadeGnss? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMetros: Double? = null,
    val satelites: Int? = null,
    val pdopOuHdop: Double? = null
)

object InterpretadorNmeaPassivo {
    fun interpretar(linha: String): LinhaNmeaInterpretada {
        val limpa = linha.trim()
        if (!limpa.startsWith("$")) return LinhaNmeaInterpretada("DESCONHECIDA", false, null)
        val tipo = limpa.drop(1).takeWhile { it != ',' && it != '*' }.takeLast(3).uppercase()
        val checksum = validarChecksum(limpa)
        if (tipo != "GGA") return LinhaNmeaInterpretada(tipo, checksum != false, checksum)

        val partes = limpa.substringBefore('*').split(',')
        if (partes.size < 10 || partes[2].isBlank() || partes[4].isBlank()) {
            return LinhaNmeaInterpretada(tipo, false, checksum)
        }
        val qualidade = when (partes[6].toIntOrNull()) {
            0 -> QualidadeGnss.SEM_POSICAO
            1 -> QualidadeGnss.AUTONOMA
            2 -> QualidadeGnss.DGPS
            4 -> QualidadeGnss.RTK_FIX
            5 -> QualidadeGnss.RTK_FLOAT
            else -> QualidadeGnss.DESCONHECIDA
        }
        return LinhaNmeaInterpretada(
            tipo = tipo,
            completa = checksum != false,
            checksumValido = checksum,
            qualidade = qualidade,
            latitude = converterCoordenada(partes[2], partes[3]),
            longitude = converterCoordenada(partes[4], partes[5]),
            altitudeMetros = partes[9].toDoubleOrNull(),
            satelites = partes[7].toIntOrNull(),
            pdopOuHdop = partes[8].toDoubleOrNull()
        )
    }

    private fun validarChecksum(linha: String): Boolean? {
        val separador = linha.indexOf('*')
        if (separador < 0 || separador + 2 >= linha.length) return null
        val esperado = linha.substring(separador + 1).take(2).toIntOrNull(16) ?: return false
        val calculado = linha.substring(1, separador).fold(0) { acc, c -> acc xor c.code }
        return calculado == esperado
    }

    private fun converterCoordenada(valor: String, hemisferio: String): Double? = try {
        val ponto = valor.indexOf('.')
        if (ponto < 2) null else {
            val limiteGraus = ponto - 2
            val decimal = valor.substring(0, limiteGraus).toDouble() + valor.substring(limiteGraus).toDouble() / 60.0
            if (hemisferio == "S" || hemisferio == "W") -decimal else decimal
        }
    } catch (_: Exception) { null }
}

package com.example.topografia

import kotlin.math.sqrt

enum class EstadoConexaoBluetooth(val rotulo: String) {
    DESCONECTADO("Desconectado"),
    CONECTANDO("Conectando"),
    CONECTADO("Conectado"),
    PAUSADO("Pausado"),
    ERRO("Erro")
}

enum class EstadoSolucaoGnss(val rotulo: String) {
    SEM_SOLUCAO("Sem solução"),
    AUTONOMA("Autônoma"),
    DGPS("DGPS"),
    RTK_FLOAT("RTK FLOAT"),
    RTK_FIX("RTK FIX"),
    NAO_INFORMADO("Não informado");

    companion object {
        fun deQualidadeGga(qualidade: Int?): EstadoSolucaoGnss = when (qualidade) {
            0 -> SEM_SOLUCAO
            1 -> AUTONOMA
            2 -> DGPS
            4 -> RTK_FIX
            5 -> RTK_FLOAT
            else -> NAO_INFORMADO
        }
    }
}

/** Snapshot formado apenas por campos efetivamente recebidos em NMEA. */
data class ObservacaoGnss(
    val latitude: Double?,
    val longitude: Double?,
    val altitude: Double?,
    val qualidadeGga: Int?,
    val solucao: EstadoSolucaoGnss,
    val satelites: Int?,
    val pdop: Double?,
    val hdop: Double?,
    val vdop: Double?,
    val precisaoHorizontalMetros: Double?,
    val precisaoVerticalMetros: Double?,
    val idadeCorrecaoSegundos: Double?,
    val horarioGga: String?,
    val recebidaEmMillis: Long,
    val sentencaPosicao: String
) {
    fun possuiPosicaoGeografica(): Boolean =
        latitude?.isFinite() == true && longitude?.isFinite() == true && altitude?.isFinite() == true
}

/** Acumula GSA/GST e publica uma observação somente quando chega uma GGA. */
class NmeaObservacaoAcumulador {
    private var pdop: Double? = null
    private var hdopGsa: Double? = null
    private var vdop: Double? = null
    private var precisaoHorizontal: Double? = null
    private var precisaoVertical: Double? = null

    fun processar(linhaBruta: String, agoraMillis: Long = System.currentTimeMillis()): ObservacaoGnss? {
        val linha = linhaBruta.trim()
        val campos = linha.split(',')
        if (campos.isEmpty()) return null
        when {
            campos[0].endsWith("GSA") -> processarGsa(campos)
            campos[0].endsWith("GST") -> processarGst(campos)
            campos[0].endsWith("GGA") -> return processarGga(linha, campos, agoraMillis)
        }
        return null
    }

    private fun processarGsa(campos: List<String>) {
        pdop = numero(campos.getOrNull(15))
        hdopGsa = numero(campos.getOrNull(16))
        vdop = numero(campos.getOrNull(17))
    }

    private fun processarGst(campos: List<String>) {
        val sigmaLatitude = numero(campos.getOrNull(6))
        val sigmaLongitude = numero(campos.getOrNull(7))
        precisaoHorizontal = if (sigmaLatitude != null && sigmaLongitude != null) {
            sqrt(sigmaLatitude * sigmaLatitude + sigmaLongitude * sigmaLongitude)
        } else null
        precisaoVertical = numero(campos.getOrNull(8))
    }

    private fun processarGga(linha: String, campos: List<String>, agoraMillis: Long): ObservacaoGnss {
        val qualidade = inteiro(campos.getOrNull(6))
        val latitude = decimalGeografico(campos.getOrNull(2), campos.getOrNull(3))
        val longitude = decimalGeografico(campos.getOrNull(4), campos.getOrNull(5))
        return ObservacaoGnss(
            latitude = latitude,
            longitude = longitude,
            altitude = numero(campos.getOrNull(9)),
            qualidadeGga = qualidade,
            solucao = EstadoSolucaoGnss.deQualidadeGga(qualidade),
            satelites = inteiro(campos.getOrNull(7)),
            pdop = pdop,
            hdop = hdopGsa ?: numero(campos.getOrNull(8)),
            vdop = vdop,
            precisaoHorizontalMetros = precisaoHorizontal,
            precisaoVerticalMetros = precisaoVertical,
            idadeCorrecaoSegundos = numero(campos.getOrNull(13)),
            horarioGga = campos.getOrNull(1),
            recebidaEmMillis = agoraMillis,
            sentencaPosicao = linha
        )
    }

    private fun decimalGeografico(valor: String?, hemisferio: String?): Double? {
        if (valor.isNullOrBlank() || hemisferio.isNullOrBlank()) return null
        return try {
            val indice = valor.indexOf('.')
            if (indice < 2) return null
            val limite = indice - 2
            val graus = valor.substring(0, limite).toDouble()
            val minutos = valor.substring(limite).toDouble()
            val decimal = graus + minutos / 60.0
            if (hemisferio == "S" || hemisferio == "W") -decimal else decimal
        } catch (_: Exception) {
            null
        }
    }

    private fun numero(valor: String?): Double? = valor
        ?.substringBefore('*')
        ?.takeIf { it.isNotBlank() }
        ?.toDoubleOrNull()
        ?.takeIf { it.isFinite() }

    private fun inteiro(valor: String?): Int? = valor
        ?.substringBefore('*')
        ?.takeIf { it.isNotBlank() }
        ?.toIntOrNull()
}


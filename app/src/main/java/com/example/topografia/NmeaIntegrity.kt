package com.example.topografia

class NmeaStreamFramer(private val tamanhoMaximoSentenca: Int = 1024) {
    private val pendente = StringBuilder()

    fun receber(fragmento: String): List<String> {
        val completas = mutableListOf<String>()
        fragmento.forEach { caractere ->
            when (caractere) {
                // Alguns receptores encerram NMEA somente com CR; outros usam
                // LF ou CRLF. Aceitamos os três sem duplicar a sentença no CRLF.
                '\n', '\r' -> concluirLinha(completas)
                else -> {
                    // Em um fluxo corrompido, um novo '$' é um ponto seguro de
                    // resincronização. Não deixamos lixo anterior esconder a GGA.
                    if (caractere == '$' && pendente.isNotEmpty()) pendente.clear()
                    pendente.append(caractere)
                    if (pendente.length > tamanhoMaximoSentenca) pendente.clear()
                }
            }
        }
        return completas
    }

    private fun concluirLinha(destino: MutableList<String>) {
        val linha = pendente.toString().trim()
        pendente.clear()
        val inicio = linha.indexOf('$')
        if (inicio >= 0) destino += linha.substring(inicio)
    }
}

sealed interface ValidacaoNmea {
    val sentenca: String
    data class Valida(override val sentenca: String) : ValidacaoNmea
    data class SemChecksum(override val sentenca: String) : ValidacaoNmea
    data class Invalida(override val sentenca: String, val informado: String?, val calculado: String?) : ValidacaoNmea
}

object NmeaChecksumValidator {
    fun validar(linhaBruta: String): ValidacaoNmea {
        val sentenca = linhaBruta.trim()
        if (!sentenca.startsWith('$')) return ValidacaoNmea.Invalida(sentenca, null, null)
        val separador = sentenca.lastIndexOf('*')
        if (separador < 0) return ValidacaoNmea.SemChecksum(sentenca)
        val informado = sentenca.substring(separador + 1).take(2)
        val corpo = sentenca.substring(1, separador)
        if (informado.length != 2 || corpo.isEmpty()) return ValidacaoNmea.Invalida(sentenca, informado, null)
        val calculadoHex = "%02X".format(corpo.fold(0) { acumulado, caractere -> acumulado xor caractere.code })
        return if (informado.equals(calculadoHex, ignoreCase = true)) ValidacaoNmea.Valida(sentenca)
        else ValidacaoNmea.Invalida(sentenca, informado, calculadoHex)
    }
}

package com.example.topografia.pavimentacao

import java.io.Serializable
import kotlin.math.abs

/**
 * Domínio de Pavimentação: Controle de espessuras e camadas.
 */
enum class TipoCamadaPavimento { SUB_LEITO, SUB_BASE, BASE, REVESTIMENTO_CBUQ }

data class CamadaExecutada(
    val tipo: TipoCamadaPavimento,
    val cotaMedia: Double,
    val espessuraProjetoMetros: Double,
    val timestamp: Long = System.currentTimeMillis()
) : Serializable

data class ResultadoEspessura(
    val espessuraReal: Double,
    val desvioMetros: Double,
    val status: String // CONFORME, BAIXA_ESPESSURA, EXCESSO_MATERIAL
) : Serializable

object MotorPavimentacao {

    fun calcularControleEspessura(
        cotaBase: Double, 
        cotaTopo: Double, 
        espessuraProjeto: Double,
        toleranciaMetros: Double = 0.01
    ): ResultadoEspessura {
        val espessuraReal = abs(cotaTopo - cotaBase)
        val desvio = espessuraReal - espessuraProjeto
        
        val status = when {
            abs(desvio) <= toleranciaMetros -> "CONFORME"
            desvio < 0 -> "BAIXA ESPESSURA (-${"%.1f".format(abs(desvio)*100)} cm)"
            else -> "EXCESSO MATERIAL (+${"%.1f".format(desvio*100)} cm)"
        }
        
        return ResultadoEspessura(espessuraReal, desvio, status)
    }
}

package com.example.topografia.drenagem

import java.io.Serializable
import kotlin.math.abs

/**
 * Domínio de Drenagem: Cálculos de tubulações e escoamento.
 */
data class TubulacaoDrenagem(
    val id: String,
    val diametroMilimetros: Int,
    val material: String, // ex: Concreto, PEAD
    val cotaInversaoInicial: Double, // Fundo do tubo no início
    val declividadePercentual: Double,
    val comprimentoMetros: Double
) : Serializable

data class ResultadoCotaFundo(
    val cotaNecessaria: Double,
    val profundidadeEscavacao: Double,
    val alertaEmpoçamento: Boolean
) : Serializable

object MotorDrenagem {

    /** Calcula a cota de fundo necessária em uma estaca intermediária. */
    fun calcularCotaFundo(
        cotaReferencia: Double, 
        distanciaEixoMetros: Double, 
        declividadePercentual: Double,
        cotaTerrenoAtual: Double
    ): ResultadoCotaFundo {
        val cotaNecessaria = cotaReferencia - (distanciaEixoMetros * declividadePercentual / 100.0)
        val profundidade = cotaTerrenoAtual - cotaNecessaria
        
        return ResultadoCotaFundo(
            cotaNecessaria = cotaNecessaria,
            profundidadeEscavacao = profundidade,
            alertaEmpoçamento = declividadePercentual < 0.5 // Alerta se < 0.5%
        )
    }
}

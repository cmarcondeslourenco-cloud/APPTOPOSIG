package com.example.topografia

import java.text.DateFormat
import java.util.Date
import java.util.Locale

data class PontoVisorOffline(
    val ponto: Point,
    val origem: String
)

/** Converte a caderneta já persistida em dados exclusivamente para o visor N/E. */
object VisorOfflineDados {
    /** O RF-003 proíbe exibir como importado um ponto cuja origem não foi confirmada. */
    fun pontosImportadosDaObra(obra: Obra): List<PontoVisorOffline> = obra.pontos
        .filter { it.origemDado == OrigemDadoCampo.LEVANTAMENTO_IMPORTADO }
        .map { ponto ->
        PontoVisorOffline(
            ponto = ponto,
            origem = OrigemDadoCampo.LEVANTAMENTO_IMPORTADO.rotulo
        )
    }

    fun resumoOrigens(pontos: List<PontoVisorOffline>): String = when {
        pontos.isEmpty() -> "SEM PONTOS"
        pontos.map { it.origem }.distinct().size == 1 -> pontos.first().origem
        else -> "ORIGENS MISTAS"
    }

    fun detalheDoPonto(ponto: Point, origem: String): String {
        fun decimal(valor: Double?): String = valor?.let { String.format(Locale.US, "%.3f", it) } ?: "não informado"
        fun texto(valor: String?): String = valor?.takeIf { it.isNotBlank() } ?: "não informado"

        return buildString {
            appendLine("Ponto: ${ponto.name} | Código: ${ponto.code}")
            appendLine("N: ${decimal(ponto.latitude)} | E: ${decimal(ponto.longitude)} | Z: ${decimal(ponto.elevation)}")
            appendLine("Origem: $origem")
            appendLine("Status RTK: ${texto(ponto.rtkStatus)} | FIX: ${if (ponto.ehRTKFix) "sim" else "não"}")
            appendLine("Precisão H: ${decimal(ponto.precisaoH)} m | Precisão V: ${decimal(ponto.precisaoV)} m")
            appendLine("Satélites: ${ponto.satelites?.toString() ?: "não informado"}")
            append("Registro: ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM, Locale("pt", "BR")).format(Date(ponto.timestamp))}")
        }
    }

    fun escalaProporcional(
        intervaloNorte: Double,
        intervaloEste: Double,
        larguraUtil: Float,
        alturaUtil: Float,
        zoom: Float = 1f
    ): Float {
        val norteSeguro = intervaloNorte.coerceAtLeast(0.000001)
        val esteSeguro = intervaloEste.coerceAtLeast(0.000001)
        return (minOf(larguraUtil / esteSeguro, alturaUtil / norteSeguro) * zoom).toFloat()
    }
}

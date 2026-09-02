package com.example.topografia

import java.util.Locale

object AnalisadorAmbiental {
    fun verificarConflitoApp(
        posicaoRover: Pair<Double, Double>,
        linhaRio: List<Pair<Double, Double>>,
        faixaAppObrigatoriaMeters: Double
    ): String {
        var menorDistancia = Double.MAX_VALUE

        for (vertice in linhaRio) {
            val d = GeoUtils.haversineDistanceMeters(posicaoRover, vertice)
            if (d < menorDistancia) menorDistancia = d
        }

        return if (menorDistancia < faixaAppObrigatoriaMeters) {
            String.format(Locale.US, "ALERTA: Posição DENTRO de faixa restrita de APP (Distância ao rio: %.2fm)", menorDistancia)
        } else {
            String.format(Locale.US, "SITUAÇÃO REGULAR: Fora da APP (Distância: %.2fm)", menorDistancia)
        }
    }
}

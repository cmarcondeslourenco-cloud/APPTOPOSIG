package com.example.topografia

object AnalisadorKernel {
    fun calcularDensidadeKernel(
        pontoAvaliado: Pair<Double, Double>,
        listaPontos: List<Pair<Double, Double>>,
        raioBuscaMeters: Double
    ): Double {
        var densidadeAcumulada = 0.0
        val n = listaPontos.size
        if (n == 0) return 0.0

        for (ponto in listaPontos) {
            val dist = GeoUtils.haversineDistanceMeters(pontoAvaliado, ponto)
            if (dist <= raioBuscaMeters) {
                val u = dist / raioBuscaMeters
                val kValue = (3.0 / Math.PI) * Math.pow(1.0 - u * u, 2.0)
                densidadeAcumulada += kValue
            }
        }
        return densidadeAcumulada / (n * raioBuscaMeters * raioBuscaMeters)
    }
}

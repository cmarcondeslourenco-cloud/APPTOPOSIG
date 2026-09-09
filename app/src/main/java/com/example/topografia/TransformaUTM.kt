package com.example.topografia

import kotlin.math.*

/**
 * Utilitário para projeção Transversa de Mercator (UTM) com suporte a diferentes elipsoides.
 */
object TransformaUTM {

    data class ResultadoUtm(val norte: Double, val este: Double)

    fun converterParaUtm(lat: Double, lon: Double, fuso: Int, elipsoide: String): ResultadoUtm {
        val latRad = Math.toRadians(lat)
        val lonRad = Math.toRadians(lon)

        // Meridiano Central do Fuso
        val lonCentral = (fuso * 6 - 183).toDouble()
        val lonCentralRad = Math.toRadians(lonCentral)

        // Parâmetros do Elipsoide
        val a: Double
        val f: Double
        
        when (elipsoide) {
            "SAD69" -> {
                a = 6378160.0
                f = 1.0 / 298.25
            }
            "SIRGAS2000", "WGS84" -> {
                a = 6378137.0
                f = 1.0 / 298.257222101
            }
            else -> { // Default SIRGAS2000
                a = 6378137.0
                f = 1.0 / 298.257222101
            }
        }

        val b = a * (1.0 - f)
        val eSq = (a * a - b * b) / (a * a)
        val ePrimeSq = eSq / (1.0 - eSq)
        
        val k0 = 0.9996 // Fator de escala

        val n = a / sqrt(1.0 - eSq * sin(latRad).pow(2))
        val t = tan(latRad).pow(2)
        val c = ePrimeSq * cos(latRad).pow(2)
        val am = cos(latRad) * (lonRad - lonCentralRad)

        val m = a * ((1.0 - eSq / 4.0 - 3.0 * eSq.pow(2) / 64.0 - 5.0 * eSq.pow(3) / 256.0) * latRad
                - (3.0 * eSq / 8.0 + 3.0 * eSq.pow(2) / 32.0 + 45.0 * eSq.pow(3) / 1024.0) * sin(2.0 * latRad)
                + (15.0 * eSq.pow(2) / 256.0 + 45.0 * eSq.pow(3) / 1024.0) * sin(4.0 * latRad)
                - (35.0 * eSq.pow(3) / 3072.0) * sin(6.0 * latRad))

        var este = k0 * n * (am + (1.0 - t + c) * am.pow(3) / 6.0
                + (5.0 - 18.0 * t + t.pow(2) + 72.0 * c - 58.0 * ePrimeSq) * am.pow(5) / 120.0) + 500000.0

        var norte = k0 * (m + n * tan(latRad) * (am.pow(2) / 2.0
                + (5.0 - t + 9.0 * c + 4.0 * c.pow(2)) * am.pow(4) / 24.0
                + (61.0 - 58.0 * t + t.pow(2) + 600.0 * c - 330.0 * ePrimeSq) * am.pow(6) / 720.0))

        if (lat < 0) {
            norte += 10000000.0
        }

        return ResultadoUtm(norte, este)
    }

    /** Resultado da conversão UTM -> Geográfica: latitude/longitude em graus decimais. */
    data class ResultadoGeografico(val latitude: Double, val longitude: Double)

    /**
     * Converte coordenadas UTM (Norte, Este) de volta para Geográficas (Latitude, Longitude
     * em graus decimais). É a função inversa de [converterParaUtm].
     *
     * @param norte Coordenada Norte (Y) em metros, como salva na caderneta.
     * @param este Coordenada Este (X) em metros, como salva na caderneta.
     * @param fuso Fuso UTM (ex: 22 para o fuso 22S usado no PEQUITO).
     * @param hemisferio 'N' ou 'S' — necessário pra desfazer o Falso Norte de 10.000.000m.
     * @param elipsoide "SAD69", "SIRGAS2000" ou "WGS84" (mesmo elipsoide usado na conversão original).
     */
    fun converterParaGeografica(
        norte: Double,
        este: Double,
        fuso: Int,
        hemisferio: Char,
        elipsoide: String
    ): ResultadoGeografico {
        // Meridiano Central do Fuso (mesmo cálculo do converterParaUtm)
        val lonCentral = (fuso * 6 - 183).toDouble()
        val lonCentralRad = Math.toRadians(lonCentral)

        // Parâmetros do Elipsoide (idênticos ao converterParaUtm, pra manter consistência)
        val a: Double
        val f: Double

        when (elipsoide) {
            "SAD69" -> {
                a = 6378160.0
                f = 1.0 / 298.25
            }
            "SIRGAS2000", "WGS84" -> {
                a = 6378137.0
                f = 1.0 / 298.257222101
            }
            else -> { // Default SIRGAS2000
                a = 6378137.0
                f = 1.0 / 298.257222101
            }
        }

        val b = a * (1.0 - f)
        val eSq = (a * a - b * b) / (a * a)
        val ePrimeSq = eSq / (1.0 - eSq)
        val k0 = 0.9996

        // Desfaz o deslocamento de origem (Falso Este 500.000m / Falso Norte 10.000.000m no Sul)
        val x = este - 500000.0
        val y = if (hemisferio == 'S' || hemisferio == 's') norte - 10000000.0 else norte

        val m = y / k0
        val mu = m / (a * (1.0 - eSq / 4.0 - 3.0 * eSq.pow(2) / 64.0 - 5.0 * eSq.pow(3) / 256.0))

        val e1 = (1.0 - sqrt(1.0 - eSq)) / (1.0 + sqrt(1.0 - eSq))

        // Latitude "footprint" (aproximação inicial antes das correções)
        val phi1 = mu +
                (3.0 * e1 / 2.0 - 27.0 * e1.pow(3) / 32.0) * sin(2.0 * mu) +
                (21.0 * e1.pow(2) / 16.0 - 55.0 * e1.pow(4) / 32.0) * sin(4.0 * mu) +
                (151.0 * e1.pow(3) / 96.0) * sin(6.0 * mu) +
                (1097.0 * e1.pow(4) / 512.0) * sin(8.0 * mu)

        val c1 = ePrimeSq * cos(phi1).pow(2)
        val t1 = tan(phi1).pow(2)
        val n1 = a / sqrt(1.0 - eSq * sin(phi1).pow(2))
        val r1 = a * (1.0 - eSq) / (1.0 - eSq * sin(phi1).pow(2)).pow(1.5)
        val d = x / (n1 * k0)

        val latRad = phi1 - (n1 * tan(phi1) / r1) * (
                d.pow(2) / 2.0
                        - (5.0 + 3.0 * t1 + 10.0 * c1 - 4.0 * c1.pow(2) - 9.0 * ePrimeSq) * d.pow(4) / 24.0
                        + (61.0 + 90.0 * t1 + 298.0 * c1 + 45.0 * t1.pow(2) - 252.0 * ePrimeSq - 3.0 * c1.pow(2)) * d.pow(6) / 720.0
                )

        val lonRad = lonCentralRad + (
                d - (1.0 + 2.0 * t1 + c1) * d.pow(3) / 6.0
                        + (5.0 - 2.0 * c1 + 28.0 * t1 - 3.0 * c1.pow(2) + 8.0 * ePrimeSq + 24.0 * t1.pow(2)) * d.pow(5) / 120.0
                ) / cos(phi1)

        return ResultadoGeografico(
            latitude = Math.toDegrees(latRad),
            longitude = Math.toDegrees(lonRad)
        )
    }
}

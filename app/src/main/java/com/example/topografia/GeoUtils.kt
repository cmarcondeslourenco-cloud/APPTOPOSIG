package com.example.topografia

import kotlin.math.*

/**
 * Funções de cálculo topográfico adaptadas para coordenadas planas métricas (Norte/Este).
 * Trabalhando diretamente em metros, eliminamos distorções esféricas em áreas de campo.
 */
object GeoUtils {

    /**
     * Calcula a distância euclidiana simples entre dois pontos planos (Pitágoras).
     * Retorna o valor em metros.
     */
    fun distanceMeters(p1: Point, p2: Point): Double {
        // latitude = Norte (Y), longitude = Este (X)
        val dNorte = p2.latitude - p1.latitude
        val dEste = p2.longitude - p1.longitude
        return sqrt(dNorte * dNorte + dEste * dEste)
    }

    /**
     * Calcula o perímetro total do polígono formado pelos pontos em metros.
     * Fecha automaticamente a figura ligando o último ponto de volta ao primeiro.
     */
    fun perimeterMeters(points: List<Point>): Double {
        if (points.size < 2) return 0.0
        var total = 0.0
        for (i in points.indices) {
            val next = points[(i + 1) % points.size]
            total += distanceMeters(points[i], next)
        }
        return total
    }

    /**
     * Calcula a área do polígono usando a fórmula de Shoelace (Gauss) direta em metros.
     * Requer no mínimo 3 pontos para formar uma área válida.
     */
    fun areaSquareMeters(points: List<Point>): Double {
        if (points.size < 3) return 0.0
        var sum = 0.0
        val n = points.size

        for (i in 0 until n) {
            val current = points[i]
            val next = points[(i + 1) % n]
            
            // Fórmula clássica do determinante de Gauss: (X_i * Y_next) - (X_next * Y_i)
            // longitude = Este (X), latitude = Norte (Y)
            sum += (current.longitude * next.latitude) - (next.longitude * current.latitude)
        }

        // A área é a metade do valor absoluto da soma dos determinantes
        return abs(sum) / 2.0
    }

    /**
     * Converte metros quadrados para Hectares (ha).
     * 1 Hectare = 10.000 m²
     */
    fun squareMetersToHectares(sqMeters: Double): Double {
        return sqMeters / 10000.0
    }

    /**
     * Calcula a distância geodésica entre dois pontos geográficos (Lat/Lon) usando a fórmula de Haversine.
     * Retorna o valor em metros.
     */
    fun haversineDistanceMeters(p1: Pair<Double, Double>, p2: Pair<Double, Double>): Double {
        val r = 6371000.0 // Raio da Terra em metros
        val dLat = Math.toRadians(p2.first - p1.first)
        val dLon = Math.toRadians(p2.second - p1.second)
        val a = sin(dLat / 2).pow(2.0) +
                cos(Math.toRadians(p1.first)) * cos(Math.toRadians(p2.first)) *
                sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    /**
     * Converte Latitude e Longitude (Graus Decimais WGS84) para Coordenadas UTM (Norte, Este)
     * Retorna um Pair(Norte, Este) em metros.
     */
    fun latLonToUTM(latitude: Double, longitude: Double): Pair<Double, Double> {
        val result = toUTM(latitude, longitude)
        return Pair(result.northing, result.easting)
    }

    /**
     * Converte Latitude e Longitude (Graus Decimais WGS84) para Coordenadas UTM (Norte, Este)
     * Retorna um UTMResult com Norte, Este, Zona e Hemisfério.
     */
    fun toUTM(latitude: Double, longitude: Double): UTMResult {
        val latRad = Math.toRadians(latitude)
        val lonRad = Math.toRadians(longitude)

        // Constantes do elipsoide WGS84
        val a = 6378137.0         // Semieixo maior
        val f = 1.0 / 298.257223563 // Achatamento
        val b = a * (1.0 - f)     // Semieixo menor
        val eSq = (a * a - b * b) / (a * a) // Primeira excentricidade ao quadrado

        val k0 = 0.9996 // Fator de escala do meridiano central

        // Determina o fuso UTM (Zone)
        val zoneNumber = ((longitude + 180) / 6).toInt() + 1
        
        // Longitude do meridiano central do fuso
        val lonOrigin = ((zoneNumber - 1) * 6 - 180 + 3).toDouble()
        val lonOriginRad = Math.toRadians(lonOrigin)

        val ePrimeSq = eSq / (1.0 - eSq)

        val n = a / sqrt(1.0 - eSq * sin(latRad).pow(2))
        val t = tan(latRad).pow(2)
        val c = ePrimeSq * cos(latRad).pow(2)
        val am = cos(latRad) * (lonRad - lonOriginRad)

        // Cálculo do arco de meridiano (M)
        val m = a * ((1.0 - eSq / 4.0 - 3.0 * eSq.pow(2) / 64.0 - 5.0 * eSq.pow(3) / 256.0) * latRad
                - (3.0 * eSq / 8.0 + 3.0 * eSq.pow(2) / 32.0 + 45.0 * eSq.pow(3) / 1024.0) * sin(2.0 * latRad)
                + (15.0 * eSq.pow(2) / 256.0 + 45.0 * eSq.pow(3) / 1024.0) * sin(4.0 * latRad)
                - (35.0 * eSq.pow(3) / 3072.0) * sin(6.0 * latRad))

        // Cálculo da coordenada Este (X)
        var easting = k0 * n * (am + (1.0 - t + c) * am.pow(3) / 6.0
                + (5.0 - 18.0 * t + t.pow(2) + 72.0 * c - 58.0 * ePrimeSq) * am.pow(5) / 120.0) + 500000.0

        // Cálculo da coordenada Norte (Y)
        var northing = k0 * (m + n * tan(latRad) * (am.pow(2) / 2.0
                + (5.0 - t + 9.0 * c + 4.0 * c.pow(2)) * am.pow(4) / 24.0
                + (61.0 - 58.0 * t + t.pow(2) + 600.0 * c - 330.0 * ePrimeSq) * am.pow(6) / 720.0))

        // Ajuste para o Hemisfério Sul
        val hemisphere = if (latitude < 0) {
            northing += 10000000.0 // Falso Norte
            'S'
        } else {
            'N'
        }

        return UTMResult(easting, northing, zoneNumber, hemisphere)
    }

    data class UTMResult(
        val easting: Double,
        val northing: Double,
        val zone: Int,
        val hemisphere: Char
    )

    /**
     * Verifica se um ponto (LatLng) está dentro de um polígono.
     * Algoritmo de Ray-Casting.
     */
    fun pontoEstaNoPoligono(ponto: com.google.android.gms.maps.model.LatLng, poligono: List<com.google.android.gms.maps.model.LatLng>): Boolean {
        var intersectCount = 0
        val x = ponto.longitude
        val y = ponto.latitude

        for (i in poligono.indices) {
            val p1 = poligono[i]
            val p2 = poligono[(i + 1) % poligono.size]

            if (((p1.latitude > y) != (p2.latitude > y)) &&
                (x < (p2.longitude - p1.longitude) * (y - p1.latitude) / (p2.latitude - p1.latitude) + p1.longitude)
            ) {
                intersectCount++
            }
        }
        return intersectCount % 2 != 0
    }
}

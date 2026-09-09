package com.example.topografia.domain

import com.example.topografia.Point
import kotlin.math.*

/**
 * Motor de cálculos COGO (Coordinate Geometry) especializado em topografia de campo.
 */
object CogoGeometria {

    /** Calcula o Azimute (em graus) entre dois pontos. */
    fun calcularAzimute(p1: Point, p2: Point): Double {
        val dE = p2.este - p1.este
        val dN = p2.norte - p1.norte
        var az = Math.toDegrees(atan2(dE, dN))
        if (az < 0) az += 360.0
        return az
    }

    /** Gera um novo ponto a partir de uma origem, azimute e distância (Irradiação). */
    fun irradiar(origem: Point, azimuteGraus: Double, distancia: Double, nome: String, codigo: String): Point {
        val azRad = Math.toRadians(azimuteGraus)
        val novoN = origem.norte + distancia * cos(azRad)
        val novoE = origem.este + distancia * sin(azRad)
        return Point(name = nome, norte = novoN, este = novoE, elevation = origem.elevation, code = codigo)
    }

    /** Calcula a interseção entre duas retas (P1-P2 e P3-P4). */
    fun intersecaoRetaReta(p1: Point, p2: Point, p3: Point, p4: Point): Point? {
        val x1 = p1.este; val y1 = p1.norte
        val x2 = p2.este; val y2 = p2.norte
        val x3 = p3.este; val y3 = p3.norte
        val x4 = p4.este; val y4 = p4.norte

        val den = (x1 - x2) * (y3 - y4) - (y1 - y2) * (x3 - x4)
        if (abs(den) < 1e-9) return null // Paralelas

        val px = ((x1 * y2 - y1 * x2) * (x3 - x4) - (x1 - x2) * (x3 * y4 - y3 * x4)) / den
        val py = ((x1 * y2 - y1 * x2) * (y3 - y4) - (y1 - y2) * (x3 * y4 - y3 * x4)) / den

        return Point(name = "INT", norte = py, este = px, elevation = (p1.elevation + p3.elevation) / 2.0, code = "COGO")
    }

    /** 
     * Subdivisão de Área por Linha Paralela.
     * Divide um polígono a partir de uma face de referência para atingir uma área alvo.
     * Simplificado para polígonos convexos (retângulos/trapézios comuns em lotes).
     */
    fun dividirAreaParalela(poligono: List<Point>, faceInicioIdx: Int, areaAlvo: Double): List<Point> {
        if (poligono.size < 3) return emptyList()
        
        val p1 = poligono[faceInicioIdx]
        val p2 = poligono[(faceInicioIdx + 1) % poligono.size]
        
        val azimuteFace = calcularAzimute(p1, p2)
        val azimuteDeslocamento = (azimuteFace + 270.0) % 360.0 // Lado esquerdo da face, para dentro do lote
        val comprimentoFace = hypot(p2.norte - p1.norte, p2.este - p1.este)
        if (comprimentoFace < 1e-9 || areaAlvo <= 0.0) return emptyList()

        // A faixa paralela tem área igual ao comprimento da face vezes o offset.
        val distancia = areaAlvo / comprimentoFace
        val pA = irradiar(p1, azimuteDeslocamento, distancia, "DV1", "DIV")
        val pB = irradiar(p2, azimuteDeslocamento, distancia, "DV2", "DIV")
        return listOf(pA, pB)
    }
}

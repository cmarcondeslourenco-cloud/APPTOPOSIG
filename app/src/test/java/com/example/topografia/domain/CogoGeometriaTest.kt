package com.example.topografia.domain

import com.example.topografia.Point
import org.junit.Assert.assertEquals
import org.junit.Test

class CogoGeometriaTest {

    @Test
    fun testCalcularAzimute() {
        val p1 = Point(name = "1", latitude = 0.0, longitude = 0.0)
        val p2 = Point(name = "2", latitude = 100.0, longitude = 100.0)
        
        // 45 graus
        assertEquals(45.0, CogoGeometria.calcularAzimute(p1, p2), 0.001)
    }

    @Test
    fun testIrradiar() {
        val p1 = Point(name = "1", latitude = 1000.0, longitude = 1000.0)
        val p2 = CogoGeometria.irradiar(p1, 90.0, 50.0, "2", "COGO")
        
        // Deve mover apenas no E (longitude)
        assertEquals(1000.0, p2.latitude, 0.001)
        assertEquals(1050.0, p2.longitude, 0.001)
    }

    @Test
    fun testIntersecao() {
        val p1 = Point(name = "1", latitude = 0.0, longitude = 0.0)
        val p2 = Point(name = "2", latitude = 10.0, longitude = 10.0)
        val p3 = Point(name = "3", latitude = 0.0, longitude = 10.0)
        val p4 = Point(name = "4", latitude = 10.0, longitude = 0.0)
        
        val inter = CogoGeometria.intersecaoRetaReta(p1, p2, p3, p4)
        
        assertEquals(5.0, inter?.latitude ?: 0.0, 0.001)
        assertEquals(5.0, inter?.longitude ?: 0.0, 0.001)
    }

    @Test
    fun testDivisaoAreaParalela() {
        // Retângulo 10x20 = 200m2
        val p1 = Point(name = "V1", latitude = 0.0, longitude = 0.0)
        val p2 = Point(name = "V2", latitude = 0.0, longitude = 10.0)
        val p3 = Point(name = "V3", latitude = 20.0, longitude = 10.0)
        val p4 = Point(name = "V4", latitude = 20.0, longitude = 0.0)
        
        val poligono = listOf(p1, p2, p3, p4)
        
        // Divide 100m2 (metade) a partir da face p1-p2
        val novosPts = CogoGeometria.dividirAreaParalela(poligono, 0, 100.0)
        
        assertEquals(2, novosPts.size)
        // Deve estar a 10m de distância (10x10=100)
        assertEquals(10.0, novosPts[0].latitude, 0.1)
        assertEquals(10.0, novosPts[1].latitude, 0.1)
    }
}

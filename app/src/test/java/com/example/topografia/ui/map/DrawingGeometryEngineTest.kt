package com.example.topografia.ui.map

import org.junit.Assert.assertEquals
import org.junit.Test

class DrawingGeometryEngineTest {
    @Test fun distance_and_azimuth_use_project_axes() {
        val a = DrawingCoordinate(0.0, 0.0); val b = DrawingCoordinate(3.0, 4.0)
        assertEquals(5.0, DrawingGeometryEngine.distance(a, b), 1e-9)
        assertEquals(53.130102, DrawingGeometryEngine.azimuth(a, b), 1e-5)
    }
    @Test fun area_and_perimeter_close_polygon_without_rounding() {
        val p = listOf(DrawingCoordinate(0.0,0.0), DrawingCoordinate(0.0,10.0), DrawingCoordinate(10.0,10.0), DrawingCoordinate(10.0,0.0))
        assertEquals(100.0, DrawingGeometryEngine.area(p), 1e-9)
        assertEquals(40.0, DrawingGeometryEngine.perimeter(p), 1e-9)
    }
}

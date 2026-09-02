package com.example.topografia.ui.map
import org.junit.Assert.assertEquals
import org.junit.Test
class EditingGeometryEngineTest {
 @Test fun move_rotate_and_scale_preserve_world_coordinates() { val p=DrawingCoordinate(1.0,0.0); val o=DrawingCoordinate(0.0,0.0); assertEquals(3.0, EditingGeometryEngine.move(p,2.0,0.0).north,1e-9); val r=EditingGeometryEngine.rotate(p,o,90.0); assertEquals(0.0,r.north,1e-9); assertEquals(1.0,r.east,1e-9); assertEquals(2.0,EditingGeometryEngine.scale(p,o,2.0).north,1e-9) }
 @Test fun vertex_edits_do_not_mutate_original() { val v=listOf(DrawingCoordinate(0.0,0.0),DrawingCoordinate(1.0,1.0)); assertEquals(2,v.size); assertEquals(3,EditingGeometryEngine.insertVertex(v,1,DrawingCoordinate(2.0,2.0)).size); assertEquals(1,EditingGeometryEngine.removeVertex(v,0).size) }
}

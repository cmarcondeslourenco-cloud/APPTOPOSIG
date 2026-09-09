package com.example.topografia.ui.map

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.abs

/** World/project coordinates, never display pixels. */
data class DrawingCoordinate(
    val north: Double, 
    val east: Double, 
    val elevation: Double? = null,
    val lat: Double? = null,
    val lon: Double? = null
)
enum class DrawingTool(val label: String) { LINE("Linha"), POLYLINE("Polilinha"), ARC("Arco"), CIRCLE("Círculo"), TEXT("Texto"), OFFSET("Offset"), MEASURE("Medir"), AREA("Área"), DIVIDE("Dividir"), EXTEND("Estender"), EXPLODE("Explodir"), GRAPHIC_POINT("Ponto gráfico") }
enum class SnapKind { POINT, ENDPOINT, MIDPOINT, INTERSECTION, CENTER }
data class DrawingToolState(val active: DrawingTool? = null, val vertices: List<DrawingCoordinate> = emptyList())

/** Pure geometry engine reused by draw, measure and future automated commands. */
object DrawingGeometryEngine {
    fun distance(a: DrawingCoordinate, b: DrawingCoordinate) = hypot(b.north - a.north, b.east - a.east)
    /** Degrees clockwise from North, in [0, 360). */
    fun azimuth(a: DrawingCoordinate, b: DrawingCoordinate) = (Math.toDegrees(atan2(b.east - a.east, b.north - a.north)) + 360.0) % 360.0
    fun polylineLength(points: List<DrawingCoordinate>) = points.zipWithNext().sumOf { (a, b) -> distance(a, b) }
    fun perimeter(points: List<DrawingCoordinate>) = if (points.size < 2) 0.0 else polylineLength(points) + distance(points.last(), points.first())
    fun area(points: List<DrawingCoordinate>): Double = if (points.size < 3) 0.0 else abs(points.indices.sumOf { i -> val j = (i + 1) % points.size; points[i].east * points[j].north - points[j].east * points[i].north }) / 2.0
}

/** Command seam for a single undo/redo history when geometry persistence is connected. */
interface DrawingCommand { val description: String; fun apply(); fun revert() }
class DrawingHistory {
    private val undo = ArrayDeque<DrawingCommand>(); private val redo = ArrayDeque<DrawingCommand>()
    fun execute(command: DrawingCommand) { command.apply(); undo.addLast(command); redo.clear() }
    fun undo(): String? = undo.removeLastOrNull()?.also { it.revert(); redo.addLast(it) }?.description
    fun redo(): String? = redo.removeLastOrNull()?.also { it.apply(); undo.addLast(it) }?.description
}

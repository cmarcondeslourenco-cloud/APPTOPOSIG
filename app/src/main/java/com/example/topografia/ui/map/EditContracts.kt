package com.example.topografia.ui.map

import kotlin.math.cos
import kotlin.math.sin

enum class EditTool(val label: String, val destructive: Boolean = false) {
    SELECT("Selecionar"), MOVE("Mover"), COPY("Copiar"), DELETE("Apagar", true), ROTATE("Rotacionar"),
    SCALE("Escalar"), TRIM("Aparar"), EXTEND("Estender"), EDIT_VERTEX("Editar vértice"),
    PROPERTIES("Propriedades"), JOIN("Juntar"), UNDO("Desfazer")
}
data class EntitySelection(val ids: Set<String> = emptySet(), val filter: Set<SnapKind> = SnapKind.entries.toSet()) {
    val isEmpty get() = ids.isEmpty()
}
data class EditToolState(val active: EditTool? = null, val selection: EntitySelection = EntitySelection())

/** Reusable project-coordinate transforms; rendering decides how previews are shown. */
object EditingGeometryEngine {
    fun move(point: DrawingCoordinate, deltaNorth: Double, deltaEast: Double, deltaElevation: Double = 0.0) =
        point.copy(north = point.north + deltaNorth, east = point.east + deltaEast, elevation = point.elevation?.plus(deltaElevation))
    fun rotate(point: DrawingCoordinate, base: DrawingCoordinate, degrees: Double): DrawingCoordinate {
        val radians = Math.toRadians(degrees); val n = point.north - base.north; val e = point.east - base.east
        return point.copy(north = base.north + n * cos(radians) - e * sin(radians), east = base.east + n * sin(radians) + e * cos(radians))
    }
    fun scale(point: DrawingCoordinate, base: DrawingCoordinate, factor: Double) =
        point.copy(north = base.north + (point.north - base.north) * factor, east = base.east + (point.east - base.east) * factor)
    fun insertVertex(vertices: List<DrawingCoordinate>, at: Int, vertex: DrawingCoordinate) = vertices.toMutableList().apply { add(at.coerceIn(0, size), vertex) }
    fun removeVertex(vertices: List<DrawingCoordinate>, at: Int) = vertices.filterIndexed { index, _ -> index != at }
}

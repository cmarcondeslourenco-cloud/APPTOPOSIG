package com.example.topografia.ui.map

enum class InfoTool(val label: String) { IDENTIFY("Identificar"), POINT("Ponto"), COORDINATES("Coordenadas"), DISTANCE("Distância"), AZIMUTH("Azimute"), AREA("Área"), PERIMETER("Perímetro"), PROPERTIES("Propriedades"), GNSS("GNSS"), LIST("Listar"), PROJECT_DETAILS("Detalhes do projeto"), COPY("Copiar informação") }
data class InfoToolState(val active: InfoTool? = null)
data class InfoMeasure(val horizontal: Double, val deltaNorth: Double, val deltaEast: Double, val deltaElevation: Double?, val slopePercent: Double?, val azimuth: Double)
object InfoGeometryEngine {
    fun measure(a: DrawingCoordinate, b: DrawingCoordinate): InfoMeasure {
        val h = DrawingGeometryEngine.distance(a,b); val dz = if(a.elevation != null && b.elevation != null) b.elevation-a.elevation else null
        return InfoMeasure(h, b.north-a.north, b.east-a.east, dz, dz?.let { it / h * 100.0 }, DrawingGeometryEngine.azimuth(a,b))
    }
}

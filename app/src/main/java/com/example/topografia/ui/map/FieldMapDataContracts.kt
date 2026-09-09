package com.example.topografia.ui.map

/** Commands exposed by the Campo/Mapa UI; platform and data services handle the effects. */
sealed interface FieldMapDataAction {
    data object OpenSettings : FieldMapDataAction
    data object ImportDxf : FieldMapDataAction
    data object ExportDxf : FieldMapDataAction
    data object OpenDocuments : FieldMapDataAction
    data object OpenOfflineMaps : FieldMapDataAction
    data object CreateLocalBackup : FieldMapDataAction
}

data class FieldMapProjectSummary(
    val name: String,
    val coordinateSystem: String,
    val datum: String,
    val zone: String,
    val unit: String = "metros",
    val pointCount: Int,
    val associatedFiles: Int,
    val lastUpdated: String
)

enum class FieldLayer(val label: String) {
    POINT("Ponto / marcador"), POINT_NUMBER("Número do ponto"), CODE("Código"), ELEVATION("Cota Z"),
    NORTH("Norte N"), EAST("Este E"), DESCRIPTION("Descrição"), LINES("Linhas / polilinhas"),
    DXF("DXF"), IMAGES("Imagens / referências"), BASEMAP("Base cartográfica")
}

data class FieldLayerVisibility(val values: Map<FieldLayer, Boolean> = defaultValues()) {
    fun isVisible(layer: FieldLayer) = values[layer] == true
    companion object {
        fun defaultValues() = FieldLayer.entries.associateWith { it in setOf(FieldLayer.POINT, FieldLayer.POINT_NUMBER, FieldLayer.CODE, FieldLayer.LINES, FieldLayer.BASEMAP) }
        fun fieldPreset() = FieldLayer.entries.associateWith { it in setOf(FieldLayer.POINT, FieldLayer.POINT_NUMBER, FieldLayer.CODE) }
    }
}

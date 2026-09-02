package com.example.topografia.ui.map

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Preparado para navegação/estado sem acoplamento com Bluetooth ou provedor de mapa. */
class FieldMapViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(CampoMapUiState())
    val state = mutableState.asStateFlow()

    fun openMenu(menu: CampoMenu?) = update { it.copy(menu = menu, panel = FieldMapPanel.ROOT) }
    fun openPanel(panel: FieldMapPanel) = update { it.copy(panel = panel) }
    fun backToDataMenu() = update { it.copy(panel = FieldMapPanel.ROOT) }
    fun closeDataMenu() = update { it.copy(menu = null, panel = FieldMapPanel.ROOT) }
    fun hideControls() = update { it.copy(controlsVisible = false) }
    fun showControls() = update { it.copy(controlsVisible = true, fullscreen = false) }
    fun toggleNorth() = update { it.copy(northUp = !it.northUp) }
    fun toggleFullscreen() = update { it.copy(fullscreen = !it.fullscreen) }
    fun setLayer(layer: FieldLayer, visible: Boolean) = update { state -> state.copy(layers = state.layers.copy(values = state.layers.values + (layer to visible))) }
    fun showAllLayers() = update { it.copy(layers = FieldLayerVisibility(FieldLayer.entries.associateWith { true })) }
    fun hideAllLayers() = update { it.copy(layers = FieldLayerVisibility(FieldLayer.entries.associateWith { false })) }
    fun applyFieldPreset() = update { it.copy(layers = FieldLayerVisibility(FieldLayerVisibility.fieldPreset())) }
    fun startDrawing(tool: DrawingTool) = update { it.copy(menu = null, drawing = DrawingToolState(active = tool)) }
    fun cancelDrawing() = update { it.copy(drawing = DrawingToolState()) }
    fun startEditing(tool: EditTool) = update { it.copy(menu = null, editing = EditToolState(active = tool)) }
    fun cancelEditing() = update { it.copy(editing = EditToolState()) }
    fun startInfo(tool: InfoTool) = update { it.copy(menu = null, info = InfoToolState(active = tool)) }
    fun cancelInfo() = update { it.copy(info = InfoToolState()) }

    private fun update(reducer: (CampoMapUiState) -> CampoMapUiState) { mutableState.value = reducer(mutableState.value) }
}

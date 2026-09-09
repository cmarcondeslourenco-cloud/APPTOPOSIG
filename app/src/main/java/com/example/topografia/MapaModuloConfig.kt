package com.example.topografia

/** Configuração visual e operacional da tela de mapa por disciplina. */
data class MapaModuloConfig(
    val titulo: String,
    val subtitulo: String,
    val campoPontoVisivel: Boolean,
    val campoCodigoVisivel: Boolean,
    val campoAlturaVisivel: Boolean,
    val textoMedicao: String
)

object MapaModuloConfigs {
    fun para(modulo: ModuloOperacional): MapaModuloConfig = when (modulo) {
        ModuloOperacional.LEVANTAMENTO_TOPOGRAFICO -> MapaModuloConfig(
            "LEVANTAMENTO TOPOGRÁFICO", "Pontos GNSS e caderneta", true, true, true, "MEDIR E SALVAR"
        )
        ModuloOperacional.TOPOGRAFIA -> MapaModuloConfig(
            "TOPOGRAFIA", "Pontos, linhas e polígonos", true, true, true, "MEDIR E SALVAR"
        )
        ModuloOperacional.AGRIMENSURA -> MapaModuloConfig(
            "AGRIMENSURA", "Divisas, áreas e distâncias", true, true, false, "MEDIR VÉRTICE"
        )
        ModuloOperacional.TERRAPLENAGEM -> MapaModuloConfig(
            "TERRAPLENAGEM", "Cotas, seções e volumes", true, false, true, "MEDIR COTA"
        )
        ModuloOperacional.SIG -> MapaModuloConfig(
            "SIG", "Camadas e feições espaciais", false, true, false, "REGISTRAR FEIÇÃO"
        )
        ModuloOperacional.DIVISAO_DE_AREAS -> MapaModuloConfig(
            "DIVISÃO DE ÁREAS", "Geometria e limites", true, true, false, "MEDIR VÉRTICE"
        )
    }
}

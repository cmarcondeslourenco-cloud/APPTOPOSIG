package com.example.topografia

import android.graphics.Color

/**
 * Metadados das 9 novas camadas GeoJSON com suporte a idquadra (Drive H).
 */
data class MetaCamadaFixa(
    val idEstavel: String,
    val nomeExibicao: String,
    val arquivoAsset: String,
    val tipoGeometria: TipoGeometriaSig,
    val corPadrao: Int,
    val visivelPorPadrao: Boolean,
    val filtroRaioPadrao: Boolean = true, // Novo: Se deve filtrar por raio ao iniciar
    val descricao: String = ""
)

object CamadaFixaConfig {

    val camadas: List<MetaCamadaFixa> = listOf(
        // REFERÊNCIA (Sempre visíveis ou ligadas por padrão)
        MetaCamadaFixa(
            idEstavel = "FIXA_PERIMETRO_MUNICIPAL",
            nomeExibicao = "Perímetro Municipal",
            arquivoAsset = "perimetro_municipal_poligono.geojson",
            tipoGeometria = TipoGeometriaSig.POLIGONO,
            corPadrao = Color.RED,
            visivelPorPadrao = true,
            filtroRaioPadrao = false // Fora do raio (sempre visível)
        ),
        MetaCamadaFixa(
            idEstavel = "FIXA_PERIMETRO_URBANO",
            nomeExibicao = "Perímetro Urbano",
            arquivoAsset = "perimetro_urbano_poligonos.geojson",
            tipoGeometria = TipoGeometriaSig.POLIGONO,
            corPadrao = Color.parseColor("#F59E0B"),
            visivelPorPadrao = true,
            filtroRaioPadrao = false
        ),
        MetaCamadaFixa(
            idEstavel = "FIXA_LOTEAMENTOS",
            nomeExibicao = "Loteamentos",
            arquivoAsset = "loteamentos_poligonos.geojson",
            tipoGeometria = TipoGeometriaSig.POLIGONO,
            corPadrao = Color.BLUE,
            visivelPorPadrao = true,
            filtroRaioPadrao = false
        ),
        MetaCamadaFixa(
            idEstavel = "FIXA_REDE_GEODESICA",
            nomeExibicao = "Rede Geodésica",
            arquivoAsset = "rede_geodesica_pontos_com_idquadra.geojson",
            tipoGeometria = TipoGeometriaSig.PONTO,
            corPadrao = Color.parseColor("#0EA5E9"),
            visivelPorPadrao = true, // Leve, ativado por padrão
            filtroRaioPadrao = false
        ),

        // GESTÃO (Com filtro de ID Quadra opcional)
        MetaCamadaFixa(
            idEstavel = "FIXA_QUADRAS",
            nomeExibicao = "Quadras",
            arquivoAsset = "quadras_poligonos.geojson",
            tipoGeometria = TipoGeometriaSig.POLIGONO,
            corPadrao = Color.parseColor("#065F46"),
            visivelPorPadrao = true
        ),
        MetaCamadaFixa(
            idEstavel = "FIXA_LOTES",
            nomeExibicao = "Lotes",
            arquivoAsset = "lotes_poligonos_com_idquadra.geojson",
            tipoGeometria = TipoGeometriaSig.POLIGONO,
            corPadrao = Color.parseColor("#10B981"),
            visivelPorPadrao = false
        ),
        MetaCamadaFixa(
            idEstavel = "FIXA_LOGRADOUROS",
            nomeExibicao = "Logradouros",
            arquivoAsset = "logradouros_linhas_com_idquadra.geojson",
            tipoGeometria = TipoGeometriaSig.LINHA,
            corPadrao = Color.parseColor("#FBBF24"),
            visivelPorPadrao = false
        ),
        MetaCamadaFixa(
            idEstavel = "FIXA_POSTES",
            nomeExibicao = "Postes",
            arquivoAsset = "postes_pontos_com_idquadra.geojson",
            tipoGeometria = TipoGeometriaSig.PONTO,
            corPadrao = Color.parseColor("#6366F1"),
            visivelPorPadrao = false
        ),
        MetaCamadaFixa(
            idEstavel = "FIXA_ZONEAMENTO",
            nomeExibicao = "Zoneamentos",
            arquivoAsset = "zoneamentos_poligonos_com_idquadra.geojson",
            tipoGeometria = TipoGeometriaSig.POLIGONO,
            corPadrao = Color.MAGENTA,
            visivelPorPadrao = false
        )
    )
}

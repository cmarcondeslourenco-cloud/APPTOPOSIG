package com.example.topografia

/**
 * Converte coordenadas persistidas da obra para o mapa sem confundir UTM com
 * latitude/longitude. Obras legadas que já guardam graus decimais continuam
 * sendo exibidas como tal; registros UTM usam o SRC próprio da obra.
 */
object CoordenadasMapaObra {
    fun paraGeografica(obra: Obra, norte: Double, este: Double): TransformaUTM.ResultadoGeografico? {
        if (!norte.isFinite() || !este.isFinite()) return null
        if (norte in -90.0..90.0 && este in -180.0..180.0) {
            return TransformaUTM.ResultadoGeografico(norte, este)
        }
        if (ValidacaoSessaoRtk.validarUtm(CoordenadaUtm(norte, este, 0.0)) != null) return null
        val sistema = obra.configuracaoRtk.sistema
        val resultado = TransformaUTM.converterParaGeografica(
            norte = norte,
            este = este,
            fuso = sistema.fusoUtm,
            hemisferio = sistema.hemisferio,
            elipsoide = sistema.datum.name
        )
        return resultado.takeIf {
            it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
        }
    }
}

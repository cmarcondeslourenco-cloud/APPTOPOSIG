package com.example.topografia.terraplenagem

import com.example.topografia.Point
import com.example.topografia.TransformaUTM
import com.example.topografia.ContextoObraAtiva
import java.util.Locale

/**
 * Exportador de arquivos KML para visualização no Google Earth.
 * Converte coordenadas UTM da obra de volta para Geográficas (WGS84).
 */
object KmlExporter {

    fun gerarKmlObra(nomeObra: String, pontos: List<Point>): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<kml xmlns=\"http://www.opengis.net/kml/2.2\">\n")
        sb.append("<Document>\n")
        sb.append("  <name>$nomeObra</name>\n")
        
        // Estilos para Corte (Vermelho) e Aterro (Azul)
        sb.append("  <Style id=\"estiloCorte\"><IconStyle><color>ff0000ff</color></IconStyle></Style>\n")
        sb.append("  <Style id=\"estiloAterro\"><IconStyle><color>ffff0000</color></IconStyle></Style>\n")

        val sistema = ContextoObraAtiva.sistemaCoordenadas()
        val elipsoide = when (sistema.datumIndex) {
            0 -> "SIRGAS2000"
            1 -> "SAD69"
            else -> "WGS84"
        }
        val fuso = 18 + sistema.zonaUtmIndex

        pontos.forEach { p ->
            val geo = TransformaUTM.converterParaGeografica(p.norte, p.este, fuso, 'S', elipsoide)
            val estilo = if (p.code.contains("CORTE", true)) "#estiloCorte" else "#estiloAterro"

            sb.append("  <Placemark>\n")
            sb.append("    <name>${p.name}</name>\n")
            sb.append("    <description>Cod: ${p.code} | Z: ${p.elevation}</description>\n")
            sb.append("    <styleUrl>$estilo</styleUrl>\n")
            sb.append("    <Point>\n")
            sb.append("      <coordinates>${String.format(Locale.US, "%.8f", geo.longitude)},${String.format(Locale.US, "%.8f", geo.latitude)},${p.elevation}</coordinates>\n")
            sb.append("    </Point>\n")
            sb.append("  </Placemark>\n")
        }

        sb.append("</Document>\n")
        sb.append("</kml>\n")
        return sb.toString()
    }
}

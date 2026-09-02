package com.example.topografia

import android.content.Context
import android.net.Uri
import android.widget.Toast
import com.google.android.gms.maps.GoogleMap
import com.google.maps.android.data.geojson.GeoJsonLayer
import com.google.maps.android.data.kml.KmlLayer
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

object SpatialImportHelper {

    /**
     * IMPORTAÇÃO DE SHAPEFILE NATIVO (.shp): recurso NÃO implementado.
     *
     * Ler a geometria binária de um .shp exigiria uma biblioteca de parsing
     * dedicada (ex: GeoTools ou similar), que ainda não foi integrada ao
     * projeto. Por ora, orientamos o usuário a converter o arquivo para
     * GeoJSON ou KML (formatos que o app já importa de verdade) usando o
     * QGIS antes de trazer pro app.
     */
    fun carregarShapefileNativo(context: Context, map: GoogleMap, caminhoArquivoShp: String) {
        Toast.makeText(
            context,
            "Importação de Shapefile (.shp) ainda não está disponível nesta versão. " +
                "Converta o arquivo para GeoJSON ou KML no QGIS e importe novamente.",
            Toast.LENGTH_LONG
        ).show()
    }

    /**
     * Carrega um arquivo GeoJSON a partir de uma URI e o renderiza no mapa.
     */
    fun importarGeoJson(context: Context, map: GoogleMap, uri: Uri): GeoJsonLayer? {
        return try {
            val content = readTextFromUri(context, uri)
            val jsonObject = JSONObject(content)
            GeoJsonLayer(map, jsonObject)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Carrega um arquivo KML a partir de uma URI e o renderiza no mapa.
     */
    fun importarKml(context: Context, map: GoogleMap, uri: Uri): KmlLayer? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            KmlLayer(map, inputStream, context)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * IMPORTAÇÃO DE SHAPEFILE VIA ZIP: recurso NÃO implementado.
     *
     * Mesmo quando um .shp é encontrado dentro do ZIP, este método nunca
     * chegou a renderizar a geometria no mapa. Mantido apenas como aviso
     * claro pro usuário, direcionando pra GeoJSON/KML (formatos suportados
     * de verdade pelo app).
     */
    fun importarShapefileZip(context: Context, map: GoogleMap, uri: Uri) {
        Toast.makeText(
            context,
            "Importação de Shapefile (.zip) ainda não está disponível nesta versão. " +
                "Converta o arquivo para GeoJSON ou KML no QGIS e importe novamente.",
            Toast.LENGTH_LONG
        ).show()
    }

    /**
     * Extrai uma lista de EntidadeSig de um arquivo GeoJSON.
     */
    fun extrairEntidadesGeoJson(context: Context, uri: Uri): List<EntidadeSig> {
        return try {
            val content = readTextFromUri(context, uri)
            GeoJsonParserUtils.parseGeoJson(content)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun readTextFromUri(context: Context, uri: Uri): String {
        val stringBuilder = StringBuilder()
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                var line: String? = reader.readLine()
                while (line != null) {
                    stringBuilder.append(line)
                    line = reader.readLine()
                }
            }
        }
        return stringBuilder.toString()
    }
}

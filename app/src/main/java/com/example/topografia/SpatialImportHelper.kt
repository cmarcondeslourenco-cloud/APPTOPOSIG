package com.example.topografia

import android.content.Context
import android.net.Uri
import android.widget.Toast
import com.google.android.gms.maps.GoogleMap
import com.google.maps.android.data.geojson.GeoJsonLayer
import com.google.maps.android.data.kml.KmlLayer
import org.json.JSONObject
import java.io.*
import java.util.zip.ZipInputStream

object SpatialImportHelper {

    fun carregarShapefileNativo(context: Context, uri: Uri, fuso: Int, datum: String): List<EntidadeSig> {
        return try {
            val file = File(context.cacheDir, "temp_import.shp")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            ShapefileReader.lerShapefile(file, fuso, datum)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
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

    fun importarShapefileZip(context: Context, uri: Uri, fuso: Int, datum: String): List<EntidadeSig> {
        val tempDir = File(context.cacheDir, "shp_zip_temp_${System.currentTimeMillis()}")
        tempDir.mkdirs()
        try {
            val zipInput = context.contentResolver.openInputStream(uri) ?: return emptyList()
            val arquivos = ZipFileManager.extrairZipParaTemp(zipInput, tempDir)
            
            val shpFile = arquivos.find { it.extension.lowercase() == "shp" }
            if (shpFile != null) {
                // Tenta ler o .prj para avisar sobre o CRS se necessário
                val prjFile = arquivos.find { it.extension.lowercase() == "prj" }
                if (prjFile == null) {
                    // Aviso de CRS desconhecido será tratado na UI
                }
                return ShapefileReader.lerShapefile(shpFile, fuso, datum)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            // Não deletamos imediatamente se precisarmos de persistência, 
            // mas aqui os dados já foram convertidos para EntidadeSig em memória.
            ZipFileManager.limparPastaTemp(tempDir)
        }
        return emptyList()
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

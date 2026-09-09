package com.example.topografia

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileWriter
import java.io.OutputStream

class GerenciadorExportacaoSig(private val context: Context) {

    /**
     * Salva um conteúdo de texto na pasta Downloads de forma definitiva e segura.
     * Utiliza MediaStore para Android 10+ e File + MediaScanner para Android 9 ou inferior.
     */
    private fun salvarArquivoNoDownloads(nomeArquivo: String, mimeType: String, conteudo: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                
                // 1. RESERVA: Criamos o registro do arquivo como "Pendente"
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, nomeArquivo)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    // Salva na raiz da pasta Download para visibilidade imediata
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                // Usamos a coleção de Files, que é a mais aceita para tipos customizados como GeoJSON/KML
                val collection = MediaStore.Files.getContentUri("external")
                val uri = resolver.insert(collection, contentValues) ?: return false

                // 2. GRAVAÇÃO: Escrevemos os dados
                resolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(conteudo.toByteArray())
                    outputStream.flush()
                }

                // 3. LIBERAÇÃO: Finalizamos o arquivo para o sistema
                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
                true
            } else {
                // LÓGICA PARA ANDROID 9 OU INFERIOR (CASO DO MOTO G 5S)
                val pasta = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!pasta.exists() && !pasta.mkdirs()) return false
                
                val arquivo = File(pasta, nomeArquivo)
                FileWriter(arquivo).use { writer ->
                    writer.write(conteudo)
                    writer.flush()
                }

                // FORÇA O ANDROID A "ENXERGAR" O ARQUIVO (ESSENCIAL PARA APARECER NO PC VIA USB)
                MediaScannerConnection.scanFile(context, arrayOf(arquivo.absolutePath), arrayOf(mimeType), null)
                true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // 1. EXPORTAÇÃO PARA GEOJSON
    fun exportarGeoJSON(listaFeicoes: List<FeicaoSig>, filtroCamada: String? = null): Boolean {
        val listaFiltrada = if (filtroCamada != null) listaFeicoes.filter { it.camada == filtroCamada } else listaFeicoes
        if (listaFiltrada.isEmpty()) return false

        val sb = StringBuilder()
        sb.append("{\n  \"type\": \"FeatureCollection\",\n  \"features\": [\n")

        for (i in listaFiltrada.indices) {
            val f = listaFiltrada[i]
            sb.append("    {\n")
            sb.append("      \"type\": \"Feature\",\n")
            
            if (f.tipoGeometria == TipoGeometria.POLIGONO && f.coordenadas.isNotEmpty()) {
                sb.append("      \"geometry\": {\n")
                sb.append("        \"type\": \"Polygon\",\n")
                sb.append("        \"coordinates\": [[\n")
                val coords = f.coordenadas.toMutableList()
                if (coords.first() != coords.last()) coords.add(coords.first()) // Fecha o anel
                for (j in coords.indices) {
                    val c = coords[j]
                    // Exportação SIG: Mantemos o padrão de saída em metros UTM
                    sb.append(String.format(java.util.Locale.US, "          [%.3f, %.3f, %.3f]%s\n", c.este, c.norte, c.alt, if (j < coords.size - 1) "," else ""))
                }
                sb.append("        ]]\n")
                sb.append("      },\n")
            } else if (f.tipoGeometria == TipoGeometria.LINHA && f.coordenadas.isNotEmpty()) {
                sb.append("      \"geometry\": {\n")
                sb.append("        \"type\": \"LineString\",\n")
                sb.append("        \"coordinates\": [\n")
                for (j in f.coordenadas.indices) {
                    val c = f.coordenadas[j]
                    sb.append(String.format(java.util.Locale.US, "          [%.3f, %.3f, %.3f]%s\n", c.este, c.norte, c.alt, if (j < f.coordenadas.size - 1) "," else ""))
                }
                sb.append("        ]\n")
                sb.append("      },\n")
            } else {
                sb.append("      \"geometry\": {\n")
                sb.append("        \"type\": \"Point\",\n")
                sb.append(String.format(java.util.Locale.US, "        \"coordinates\": [%.3f, %.3f, %.3f]\n", f.este, f.norte, f.altitude))
                sb.append("      },\n")
            }

            sb.append("      \"properties\": {\n")
                .append("        \"id\": \"${f.id}\",\n")
                .append("        \"camada\": \"${f.camada}\",\n")
                .append("        \"fonte\": \"${f.fontePosicao}\",\n")
                .append("        \"rms_m\": ${f.precisaoMeters},\n")
                .append("        \"data_hora\": \"${f.timestamp}\"")
            
            for ((chave, valor) in f.atributos) {
                sb.append(",\n        \"$chave\": \"$valor\"")
            }
            
            sb.append("\n      }\n    }${if (i < listaFiltrada.size - 1) "," else ""}\n")
        }
        sb.append("  ]\n}")

        val sufixo = filtroCamada?.replace(" ", "_") ?: "Completo"
        val nome = "TOPOGRAFIA_SIG_${sufixo}_${System.currentTimeMillis()}.geojson"
        return salvarArquivoNoDownloads(nome, "application/json", sb.toString())
    }

    // 2. EXPORTAÇÃO PARA CSV (STRICTLY UTM)
    fun exportarCsvSig(listaFeicoes: List<FeicaoSig>, filtroCamada: String? = null): Boolean {
        val listaFiltrada = if (filtroCamada != null) listaFeicoes.filter { it.camada == filtroCamada } else listaFeicoes
        if (listaFiltrada.isEmpty()) return false

        val sb = StringBuilder()
        sb.append("ID;Camada;Norte;Este;Altitude;Precisao_m;Fonte_Posicao;Data_Hora;Atributos\n")

        for (f in listaFiltrada) {
            val attrStr = f.atributos.entries.joinToString("|") { "${it.key}=${it.value}" }
            sb.append(String.format(java.util.Locale.US, "%s;%s;%.3f;%.3f;%.3f;%.3f;%s;%s;%s\n", 
                f.id, f.camada, f.norte, f.este, f.altitude, f.precisaoMeters, f.fontePosicao, f.timestamp, attrStr))
        }

        val sufixo = filtroCamada?.replace(" ", "_") ?: "Completo"
        val nome = "TOPOGRAFIA_Tabela_${sufixo}_${System.currentTimeMillis()}.csv"
        return salvarArquivoNoDownloads(nome, "text/csv", sb.toString())
    }

    // 3. EXPORTAÇÃO PARA KML
    fun exportarKmlGoogleEarth(listaFeicoes: List<FeicaoSig>, filtroCamada: String? = null): Boolean {
        val listaFiltrada = if (filtroCamada != null) listaFeicoes.filter { it.camada == filtroCamada } else listaFeicoes
        if (listaFiltrada.isEmpty()) return false

        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<kml xmlns=\"http://www.opengis.net/kml/2.2\">\n")
        sb.append("  <Document>\n")
        sb.append("    <name>Levantamento SIG ${filtroCamada ?: "Topografia"}</name>\n")

        for (f in listaFiltrada) {
            val label = f.atributos["Ponto"] ?: f.atributos["Codigo"] ?: f.id
            sb.append("    <Placemark>\n")
            sb.append("      <name>${label}</name>\n")
            sb.append("      <description>Camada: ${f.camada} | Fonte: ${f.fontePosicao} | RMS: ${f.precisaoMeters}m</description>\n")
            
            if (f.tipoGeometria == TipoGeometria.POLIGONO && f.coordenadas.isNotEmpty()) {
                sb.append("      <Polygon>\n")
                sb.append("        <outerBoundaryIs>\n")
                sb.append("          <LinearRing>\n")
                sb.append("            <coordinates>\n")
                val coords = f.coordenadas.toMutableList()
                if (coords.first() != coords.last()) coords.add(coords.first())
                for (c in coords) {
                    sb.append(String.format(java.util.Locale.US, "              %.3f,%.3f,%.3f\n", c.este, c.norte, c.alt))
                }
                sb.append("            </coordinates>\n")
                sb.append("          </LinearRing>\n")
                sb.append("        </outerBoundaryIs>\n")
                sb.append("      </Polygon>\n")
            } else if (f.tipoGeometria == TipoGeometria.LINHA && f.coordenadas.isNotEmpty()) {
                sb.append("      <LineString>\n")
                sb.append("        <coordinates>\n")
                for (c in f.coordenadas) {
                    sb.append(String.format(java.util.Locale.US, "              %.3f,%.3f,%.3f\n", c.este, c.norte, c.alt))
                }
                sb.append("        </coordinates>\n")
                sb.append("      </LineString>\n")
            } else {
                sb.append("      <Point>\n")
                sb.append(String.format(java.util.Locale.US, "        <coordinates>%.3f,%.3f,%.3f</coordinates>\n", f.este, f.norte, f.altitude))
                sb.append("      </Point>\n")
            }
            sb.append("    </Placemark>\n")
        }

        sb.append("  </Document>\n</kml>")

        val sufixo = filtroCamada?.replace(" ", "_") ?: "Visualizacao"
        val nome = "TOPOGRAFIA_EARTH_${sufixo}_${System.currentTimeMillis()}.kml"
        return salvarArquivoNoDownloads(nome, "application/vnd.google-earth.kml+xml", sb.toString())
    }
}

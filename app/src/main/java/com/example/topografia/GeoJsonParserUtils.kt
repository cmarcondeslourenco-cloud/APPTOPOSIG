package com.example.topografia

import android.util.JsonReader
import android.location.Location
import com.google.android.gms.maps.model.LatLng
import java.io.InputStream
import java.io.InputStreamReader

object GeoJsonParserUtils {

    /**
     * Versão clássica: Lê String inteira. Mantida para compatibilidade com feições pequenas
     * da obra, mas evitada para camadas fixas pesadas.
     */
    fun parseGeoJson(jsonString: String): List<EntidadeSig> {
        val inputStream = jsonString.byteInputStream()
        return parseGeoJsonStreamingFiltered(inputStream)
    }

    /**
     * Versão de ALTA PERFORMANCE (Streaming) com Filtro de Propriedades e Distância:
     * Lê propriedades primeiro e decide se deve processar a geometria (pesada).
     * Se centro e raio forem fornecidos, realiza filtragem rigorosa por distância.
     */
    fun parseGeoJsonStreamingFiltered(
        inputStream: InputStream,
        idsPermitidos: Set<String>? = null,
        limiteGeral: Int = 1000,
        centroFiltro: LatLng? = null,
        raioFiltroMeters: Double? = null
    ): List<EntidadeSig> {
        val listaEntidades = mutableListOf<EntidadeSig>()
        val reader = JsonReader(InputStreamReader(inputStream, "UTF-8"))

        try {
            reader.beginObject()
            while (reader.hasNext()) {
                val name = reader.nextName()
                if (name == "features") {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        if (listaEntidades.size < limiteGeral) {
                            val entidade = readFeatureFiltered(reader, idsPermitidos, centroFiltro, raioFiltroMeters)
                            if (entidade != null) {
                                listaEntidades.add(entidade)
                            }
                        } else {
                            // LIMITE ATINGIDO: Consome o resto do array sem processar para não quebrar o reader
                            reader.skipValue()
                        }
                    }
                    reader.endArray()
                } else {
                    reader.skipValue()
                }
            }
            reader.endObject()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            reader.close()
        }

        return listaEntidades
    }

    private fun readFeatureFiltered(
        reader: JsonReader, 
        idsPermitidos: Set<String>?,
        centroFiltro: LatLng?,
        raioFiltroMeters: Double?
    ): EntidadeSig? {
        var id: String? = null
        var tempProperties: Map<String, String>? = null
        var tempGeometry: Pair<String, List<LatLng>>? = null
        
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.nextString()
                "properties" -> {
                    tempProperties = readProperties(reader)
                    if (idsPermitidos != null) {
                        // BUSCA AMPLIADA E VALIDAÇÃO DE ID (Blindagem contra itens órfãos)
                        val qid = getValidQuadraId(tempProperties)
                        
                        if (qid == null || !idsPermitidos.contains(qid)) {
                            // Descarte imediato: Sem ID válido ou fora das quadras permitidas
                            consumeRemainingFeature(reader)
                            return null
                        }
                    }
                }
                "geometry" -> {
                    tempGeometry = readGeometry(reader)
                    
                    // FILTRO DE DISTÂNCIA RIGOROSO
                    if (centroFiltro != null && raioFiltroMeters != null && tempGeometry != null) {
                        val coords = tempGeometry.second
                        if (coords.isNotEmpty()) {
                            val coordParaCheck = coords[0]
                            val distArr = FloatArray(1)
                            Location.distanceBetween(
                                centroFiltro.latitude, centroFiltro.longitude,
                                coordParaCheck.latitude, coordParaCheck.longitude,
                                distArr
                            )
                            if (distArr[0] > raioFiltroMeters) {
                                consumeRemainingFeature(reader)
                                return null
                            }
                        }
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        if (tempGeometry == null) return null
        
        // VERIFICAÇÃO DE SEGURANÇA FINAL (Properties após Geometry)
        if (idsPermitidos != null) {
            val qid = getValidQuadraId(tempProperties)
            if (qid == null || !idsPermitidos.contains(qid)) return null
        }

        return EntidadeSig(
            id = id ?: java.util.UUID.randomUUID().toString(),
            tipoGeometria = tempGeometry.first,
            coordenadas = tempGeometry.second,
            atributos = tempProperties ?: emptyMap()
        )
    }

    private fun getValidQuadraId(props: Map<String, String>?): String? {
        if (props == null) return null
        val rawId = props["idquadra"] 
                 ?: props["cdquadra"] 
                 ?: props["mslinkquad"] 
                 ?: props["id_quadra"]
                 ?: props["mslink"]
        
        // Valida se o ID não é vazio ou apenas "0" (comum em dados mal exportados)
        if (rawId == null || rawId.isBlank() || rawId == "0" || rawId == "null") return null
        return rawId
    }

    private fun consumeRemainingFeature(reader: JsonReader) {
        while (reader.hasNext()) {
            reader.nextName()
            reader.skipValue()
        }
        reader.endObject()
    }

    private fun readProperties(reader: JsonReader): Map<String, String> {
        val props = mutableMapOf<String, String>()
        reader.beginObject()
        while (reader.hasNext()) {
            val key = reader.nextName()
            // GeoJSON properties podem ser null, boolean, number ou string.
            // Para a tabela SIG, convertemos tudo para String legível.
            val value = try {
                when (reader.peek()) {
                    android.util.JsonToken.NULL -> { reader.nextNull(); "null" }
                    android.util.JsonToken.BOOLEAN -> reader.nextBoolean().toString()
                    android.util.JsonToken.NUMBER -> {
                        val d = reader.nextDouble()
                        if (d == d.toLong().toDouble()) d.toLong().toString() else d.toString()
                    }
                    else -> reader.nextString()
                }
            } catch (e: Exception) { "" }
            props[key] = value
        }
        reader.endObject()
        return props
    }

    private fun readGeometry(reader: JsonReader): Pair<String, List<LatLng>>? {
        var type: String? = null
        var coordinates: List<LatLng>? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "type" -> type = reader.nextString()
                "coordinates" -> coordinates = readCoordinates(reader, type)
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return if (type != null && coordinates != null) type to coordinates else null
    }

    private fun readCoordinates(reader: JsonReader, type: String?): List<LatLng>? {
        return when (type) {
            "Point" -> {
                val p = readPoint(reader)
                if (p != null) listOf(p) else null
            }
            "LineString" -> readLineString(reader)
            "Polygon" -> {
                // Polygons têm um array de anéis. Pegamos apenas o exterior (primeiro).
                reader.beginArray()
                val outerRing = if (reader.hasNext()) readLineString(reader) else null
                while (reader.hasNext()) reader.skipValue() // Pula anéis internos (furos) por performance
                reader.endArray()
                outerRing
            }
            else -> { reader.skipValue(); null }
        }
    }

    private fun readPoint(reader: JsonReader): LatLng? {
        reader.beginArray()
        val lng = reader.nextDouble()
        val lat = reader.nextDouble()
        if (reader.hasNext()) reader.skipValue() // Z
        reader.endArray()
        return LatLng(lat, lng)
    }

    private fun readLineString(reader: JsonReader): List<LatLng> {
        val list = mutableListOf<LatLng>()
        reader.beginArray()
        while (reader.hasNext()) {
            val p = readPoint(reader)
            if (p != null) list.add(p)
        }
        reader.endArray()
        return list
    }
}

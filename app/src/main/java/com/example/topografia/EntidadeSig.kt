package com.example.topografia

import com.google.android.gms.maps.model.LatLng
import java.io.Serializable

data class EntidadeSig(
    val id: String,
    val tipoGeometria: String, // "Point", "LineString", "Polygon"
    val coordenadas: List<LatLng>,
    val atributos: Map<String, String> = emptyMap(), // Guarda TODAS as properties do GeoJSON
    var camadaId: String? = null // Vincula a entidade a uma camada permanente
) : Serializable

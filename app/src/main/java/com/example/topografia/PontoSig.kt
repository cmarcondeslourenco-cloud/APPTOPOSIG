package com.example.topografia

import java.io.Serializable

data class PontoSig(
    val id: Long = System.currentTimeMillis(),
    var numeroPonto: Int,               // Numérico e auto-incrementado
    var norte: Double,                  // N / Latitude
    var leste: Double,                  // E / Longitude
    var altitude: Double,               // Z
    var codigo: String,                 // Código/Atributo principal
    val atributosAdicionais: Map<String, Any> = emptyMap() // Guarda as 'properties' do GeoJSON
) : Serializable

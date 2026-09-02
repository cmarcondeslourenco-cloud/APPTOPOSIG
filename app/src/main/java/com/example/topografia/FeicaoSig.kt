package com.example.topografia

import java.io.Serializable

data class Coordenada(
    val lat: Double,
    val lon: Double,
    val alt: Double
) : Serializable

enum class TipoGeometria {
    PONTO, LINHA, POLIGONO
}

data class FeicaoSig(
    val id: String,
    val camada: String,
    val tipoGeometria: TipoGeometria = TipoGeometria.PONTO,
    val coordenadas: List<Coordenada> = emptyList(), // Para Polígonos
    val latitude: Double, // Para Ponto (ou Centroide do Polígono)
    val longitude: Double,
    val altitude: Double,
    val precisaoMeters: Double,
    val fontePosicao: String, // "Zenith25 RTK" ou "GPS Celular"
    val atributos: Map<String, String>,
    val timestamp: String
) : Serializable

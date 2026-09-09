package com.example.topografia

import java.io.Serializable

data class Coordenada(
    val norte: Double,        // N (Y) UTM
    val este: Double,         // E (X) UTM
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
    val norte: Double,     // N (Y) UTM Para Ponto (ou Centroide do Polígono)
    val este: Double,      // E (X) UTM
    val altitude: Double,
    val precisaoMeters: Double,
    val fontePosicao: String, // "Zenith25 RTK" ou "GPS Celular"
    val atributos: Map<String, String>,
    val timestamp: String
) : Serializable

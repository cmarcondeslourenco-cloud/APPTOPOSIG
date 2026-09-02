package com.example.topografia

import java.io.Serializable

data class Point(
    val id: Long = System.currentTimeMillis(),
    val name: String,         // Número ou Nome do Ponto (ex: "100", "0001")
    val latitude: Double,     // Coordenada Norte (Y) em metros
    val longitude: Double,    // Coordenada Este (X) em metros
    val elevation: Double = 0.0, // Altitude (Z)
    val code: String = "PT",  // Código da Feição (ex: "MFIO", "POSTE")
    val accuracy: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    // RTK Fields
    val rtkStatus: String? = null,        // "RTK FIX", "RTK FLOAT", "GPS", "DGPS", "Sem Solução"
    val precisaoH: Double? = null,        // Precisão horizontal (m)
    val precisaoV: Double? = null,        // Precisão vertical (m)
    val satelites: Int? = null,           // Total de satélites
    val ehRTKFix: Boolean = false,        // Flag se foi coletado com RTK FIX
    // Nulo preserva obras legadas: não inferir a origem de coordenadas antigas.
    val origemDado: OrigemDadoCampo? = null
) : Serializable

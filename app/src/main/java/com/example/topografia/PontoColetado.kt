package com.example.topografia

import java.io.Serializable

data class PontoColetado(
    val id: Long = System.currentTimeMillis(),
    val numeroPonto: Int,               // Numérico e auto-incrementado
    val norte: Double,                  // N (Latitude / Y) UTM
    val este: Double,                   // E (Longitude / X) UTM
    val altitude: Double,               // Z (Elevação)
    var codigo: String,                 // Código/Atributo principal
    var camada: String = "GERAL",      // Camada de destino
    val dataHora: String,
    val origensManual: Boolean = false, // Campo legado; origemDado é a fonte atual.
    var observacao: String = "",        // Opcional; mantém leitura de obras legadas.
    val origemDado: OrigemDadoCampo? = null,
    val latitudeGeografica: Double? = null,
    val longitudeGeografica: Double? = null,
    val estadoSolucao: EstadoSolucaoGnss? = null,
    val qualidadeGga: Int? = null,
    val satelites: Int? = null,
    val pdop: Double? = null,
    val hdop: Double? = null,
    val vdop: Double? = null,
    val precisaoHorizontalMetros: Double? = null,
    val precisaoVerticalMetros: Double? = null,
    val idadeCorrecaoSegundos: Double? = null,
    val equipamento: String? = null,
    val alturaAntenaMetros: Double? = null,
    val operador: String? = null,
    val instanteMillis: Long? = null,
    val salvoForaCriterio: Boolean = false,
    val motivoExcecaoQualidade: String? = null
) : Serializable

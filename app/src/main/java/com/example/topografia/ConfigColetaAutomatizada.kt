package com.example.topografia

import android.content.Context

object ConfigColetaAutomatizada {
    private const val PREFS_NAME = "CONFIG_AUTO_COLETA"
    
    var mapaSateliteAtivo: Boolean = false
    
    // Configurações de Automação (Tempo)
    var autoTempoAtivo: Boolean = false
    var intervaloTempo: Int = 5
    var unidadeTempo: Int = 0 // 0: Seg, 1: Min

    // Configurações de Automação (Distância)
    var autoDistanciaAtiva: Boolean = false
    var intervaloDistancia: Double = 5.0

    fun carregar(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        mapaSateliteAtivo = prefs.getBoolean("mapa_satelite", false)
        autoTempoAtivo = prefs.getBoolean("auto_tempo", false)
        intervaloTempo = prefs.getInt("intervalo_tempo", 5)
        unidadeTempo = prefs.getInt("unidade_tempo", 0)
        autoDistanciaAtiva = prefs.getBoolean("auto_distancia", false)
        intervaloDistancia = prefs.getFloat("intervalo_distancia", 5.0f).toDouble()
    }

    fun salvar(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putBoolean("mapa_satelite", mapaSateliteAtivo)
            putBoolean("auto_tempo", autoTempoAtivo)
            putInt("intervalo_tempo", intervaloTempo)
            putInt("unidade_tempo", unidadeTempo)
            putBoolean("auto_distancia", autoDistanciaAtiva)
            putFloat("intervalo_distancia", intervaloDistancia.toFloat())
        }.apply()
    }
}

package com.example.topografia

import java.util.concurrent.ConcurrentHashMap

/**
 * Registro global de conexões Bluetooth SPP para evitar concorrência no hardware.
 */
object BluetoothRegistry {
    private val conexoesAtivas = ConcurrentHashMap<String, String>() // MAC -> Nome do componente

    /**
     * Tenta registrar uma intenção de conexão.
     * @return true se o MAC está livre ou já pertence ao dono.
     */
    fun tentarAdquirir(mac: String, dono: String): Boolean {
        val ocupante = conexoesAtivas[mac]
        if (ocupante == null || ocupante == dono) {
            conexoesAtivas[mac] = dono
            return true
        }
        return false
    }

    fun liberar(mac: String) {
        conexoesAtivas.remove(mac)
    }

    fun quemUsa(mac: String): String? = conexoesAtivas[mac]
}

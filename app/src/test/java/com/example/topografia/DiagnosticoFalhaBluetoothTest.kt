package com.example.topografia

import java.io.IOException
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticoFalhaBluetoothTest {
    @Test
    fun `falha SPP instrui a verificar receptor e outro aplicativo`() {
        val mensagem = DiagnosticoFalhaBluetooth.descrever(IOException("read failed"))

        assertTrue(mensagem.contains("SPP"))
        assertTrue(mensagem.contains("outro aplicativo"))
    }

    @Test
    fun `falha de permissao orienta autorizacao Bluetooth`() {
        val mensagem = DiagnosticoFalhaBluetooth.descrever(SecurityException("denied"))

        assertTrue(mensagem.contains("permissão Bluetooth"))
    }
}

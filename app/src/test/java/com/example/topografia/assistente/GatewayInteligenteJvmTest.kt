package com.example.topografia.assistente

import android.util.Log
import org.junit.Assert.assertEquals
import org.junit.Test

class GatewayInteligenteJvmTest {

    @Test
    fun `Log i retorna valor padrao no ambiente JVM`() {
        assertEquals(0, Log.i("GatewayInteligenteJvmTest", "teste de simulação JVM"))
    }
}

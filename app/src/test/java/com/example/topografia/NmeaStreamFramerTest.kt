package com.example.topografia

import org.junit.Assert.assertEquals
import org.junit.Test

class NmeaStreamFramerTest {
    @Test
    fun `aceita CR isolado como terminador NMEA`() {
        val framer = NmeaStreamFramer()

        assertEquals(
            listOf("${'$'}GNGGA,123519,0000.000,S,00000.000,W,4,12,0.8,10.0,M,0.0,M,,*00"),
            framer.receber("${'$'}GNGGA,123519,0000.000,S,00000.000,W,4,12,0.8,10.0,M,0.0,M,,*00\r")
        )
    }

    @Test
    fun `resincroniza ao encontrar nova sentenca sem terminador anterior`() {
        val framer = NmeaStreamFramer()

        assertEquals(
            listOf("${'$'}GPGGA,2*00"),
            framer.receber("lixo${'$'}GPGGA,1*00${'$'}GPGGA,2*00\n")
        )
    }
}

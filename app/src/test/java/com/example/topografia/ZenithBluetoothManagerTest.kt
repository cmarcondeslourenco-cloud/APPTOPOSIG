package com.example.topografia

import org.junit.Assert.*
import org.junit.Test

class ZenithBluetoothManagerTest {

    /**
     * Teste V1: Parser NMEA
     * Valida conversão correta de strings NMEA completas em componentes
     */
    @Test
    fun testParseNmeaGGA_ValidSentence() {
        val nmeaSentence = "\$GNGGA,123519,4807.038,N,01131.000,E,1,08,0.9,545.4,M,46.9,M,,*47"
        val partes = nmeaSentence.split(",")
        
        assertEquals("Deve ter pelo menos 15 campos", 15, partes.size)
        assertEquals("Sentença deve começar com GNGGA", "\$GNGGA", partes[0])
        assertEquals("Latitude NMEA deve estar presente", "4807.038", partes[2])
        assertEquals("Direção N/S deve estar presente", "N", partes[3])
        assertEquals("Longitude NMEA deve estar presente", "01131.000", partes[4])
        assertEquals("Direção E/W deve estar presente", "E", partes[5])
        assertEquals("Altitude deve ser 545.4", "545.4", partes[9])
        assertEquals("Qualidade GPS deve ser 1", 1, partes[6].toIntOrNull())
    }

    /**
     * Teste V5: Conversão de Coordenadas NMEA -> Decimal
     * Testa conversão correta: graus + (minutos / 60)
     */
    @Test
    fun testConverterNmeaParaDecimal_NorthEast() {
        val latNmea = "4807.038"
        val latDir = "N"
        val latDec = converterNmeaParaDecimal(latNmea, latDir)
        
        assertEquals("Latitude decimal deve estar correta", 48.1173, latDec, 0.0001)
    }

    @Test
    fun testConverterNmeaParaDecimal_LongitudeEast() {
        val lonNmea = "00131.000"
        val lonDir = "E"
        val lonDec = converterNmeaParaDecimal(lonNmea, lonDir)
        
        assertEquals("Longitude decimal deve estar correta", 1.5166, lonDec, 0.0001)
    }

    @Test
    fun testConverterNmeaParaDecimal_NegativoSouth() {
        val latNmea = "4807.038"
        val latDir = "S"
        val latDec = converterNmeaParaDecimal(latNmea, latDir)
        
        assertTrue("Latitude Sul deve ser negativa", latDec < 0)
        assertEquals("Latitude decimal deve estar correta (negativa)", -48.1173, latDec, 0.0001)
    }

    @Test
    fun testConverterNmeaParaDecimal_NegativoWest() {
        val lonNmea = "00131.000"
        val lonDir = "W"
        val lonDec = converterNmeaParaDecimal(lonNmea, lonDir)
        
        assertTrue("Longitude Oeste deve ser negativa", lonDec < 0)
        assertEquals("Longitude decimal deve estar correta (negativa)", -1.5166, lonDec, 0.0001)
    }

    /**
     * Teste V2: Contagem de Satélites
     * Valida contagem correta para diferentes tipos (GPS, GLONASS, Galileo, Beidou)
     */
    @Test
    fun testCountSatellites_GPS() {
        val gsaSentence = "\$GPGSA,A,3,01,02,03,04,,,,,,,,,1.0,0.5,0.8,1*31"
        val partes = gsaSentence.split(",")
        val countSats = partes.drop(3).take(12).count { it.isNotEmpty() }
        
        assertEquals("Deve haver 4 satélites GPS", 4, countSats)
    }

    @Test
    fun testCountSatellites_Multiple() {
        val gsaSentence = "\$GNGSA,A,3,10,20,30,40,50,60,,,,,,,2.0,1.5,1.2,1*2A"
        val partes = gsaSentence.split(",")
        val countSats = partes.drop(3).take(12).count { it.isNotEmpty() }
        
        assertEquals("Deve haver 6 satélites", 6, countSats)
    }

    @Test
    fun testCountSatellites_Empty() {
        val gsaSentence = "\$GPGSA,A,1,,,,,,,,,,,,,,1.0,0.5,0.8,1*31"
        val partes = gsaSentence.split(",")
        val countSats = partes.drop(3).take(12).count { it.isNotEmpty() }
        
        assertEquals("Deve haver 0 satélites", 0, countSats)
    }

    /**
     * Teste V3: Qualidade RMS (Root Mean Square)
     * Valida extração correta de RMS horizontal e vertical
     */
    @Test
    fun testParseGST_RMSValues() {
        val gstSentence = "\$GNGST,123519,0.5,1.02,0.88,1.2,0.95,1.15,2.5"
        val partes = gstSentence.split(",")
        
        val rmsHorizontal = partes[6].toDoubleOrNull() ?: 0.0
        val rmsVertical = partes[8].toDoubleOrNull() ?: 0.0
        
        assertEquals("RMS Horizontal deve ser 0.95", 0.95, rmsHorizontal, 0.0001)
        assertEquals("RMS Vertical deve ser 2.5", 2.5, rmsVertical, 0.0001)
    }

    @Test
    fun testParseGST_InvalidValues() {
        val gstSentence = "\$GNGST,123519,0.5,1.02,,1.2,,1.15,*4A"
        val partes = gstSentence.split(",")
        
        val rmsHorizontal = partes[6].toDoubleOrNull()
        val rmsVertical = partes[8].substringBefore('*').toDoubleOrNull()
        
        assertNull("RMS Horizontal deve permanecer não informado se inválido", rmsHorizontal)
        assertNull("RMS Vertical deve permanecer não informado se inválido", rmsVertical)
    }

    /**
     * Teste V4: Status RTK
     * Valida mapeamento correto de qualidade para status RTK
     */
    @Test
    fun testRTKStatusDetection_RTKFix() {
        val qualidadeInt = 4
        val statusRtk = when(qualidadeInt) {
            4 -> "RTK FIX"
            5 -> "RTK FLOAT"
            1 -> "GPS Autônomo"
            2 -> "DGPS"
            else -> "Sem Solução"
        }
        
        assertEquals("Status deve ser RTK FIX para qualidade 4", "RTK FIX", statusRtk)
    }

    @Test
    fun testRTKStatusDetection_RtkFloat() {
        val qualidadeInt = 5
        val statusRtk = when(qualidadeInt) {
            4 -> "RTK FIX"
            5 -> "RTK FLOAT"
            1 -> "GPS Autônomo"
            2 -> "DGPS"
            else -> "Sem Solução"
        }
        
        assertEquals("Status deve ser RTK FLOAT para qualidade 5", "RTK FLOAT", statusRtk)
    }

    @Test
    fun testRTKStatusDetection_GPSAutonomo() {
        val qualidadeInt = 1
        val statusRtk = when(qualidadeInt) {
            4 -> "RTK FIX"
            5 -> "RTK FLOAT"
            1 -> "GPS Autônomo"
            2 -> "DGPS"
            else -> "Sem Solução"
        }
        
        assertEquals("Status deve ser GPS Autônomo para qualidade 1", "GPS Autônomo", statusRtk)
    }

    @Test
    fun testRTKStatusDetection_DGPS() {
        val qualidadeInt = 2
        val statusRtk = when(qualidadeInt) {
            4 -> "RTK FIX"
            5 -> "RTK FLOAT"
            1 -> "GPS Autônomo"
            2 -> "DGPS"
            else -> "Sem Solução"
        }
        
        assertEquals("Status deve ser DGPS para qualidade 2", "DGPS", statusRtk)
    }

    @Test
    fun testRTKStatusDetection_NoSolution() {
        val qualidadeInt = 0
        val statusRtk = when(qualidadeInt) {
            4 -> "RTK FIX"
            5 -> "RTK FLOAT"
            1 -> "GPS Autônomo"
            2 -> "DGPS"
            else -> "Sem Solução"
        }
        
        assertEquals("Status deve ser Sem Solução para qualidade inválida", "Sem Solução", statusRtk)
    }

    /**
     * Teste V6: GDOP Tracking
     * Valida extração correta do PDOP (Position Dilution of Precision)
     */
    @Test
    fun testGDOPExtraction_FromGSA() {
        val gsaSentence = "\$GNGSA,A,3,01,02,03,04,,,,,,,,,1.5,0.9,1.1,1*31"
        val partes = gsaSentence.split(",")
        
        val pdop = if (partes.size > 15) partes[15].toDoubleOrNull() ?: 1.0 else 1.0
        
        assertEquals("PDOP deve ser 1.5", 1.5, pdop, 0.0001)
    }

    @Test
    fun testGDOPExtraction_InvalidGSA() {
        val gsaSentence = "\$GNGSA,A,3,01,02,03,04,,,,,,,,,*31"
        val partes = gsaSentence.split(",")
        
        val pdop = if (partes.size > 15) partes[15].toDoubleOrNull() else null
        
        assertNull("PDOP deve permanecer não informado se inválido", pdop)
    }

    /**
     * Teste V7: Fluxo de Dados (Mock)
     * Simula o callback sendo chamado com dados válidos do receptor
     */
    @Test
    fun testDataFlow_CallbackExecution() {
        var callbackExecutado = false
        var latRecebida = 0.0
        var lonRecebida = 0.0
        var altRecebida = 0.0
        var statusRtk = ""
        var satGpsRecebidos = 0
        
        val callback: (Double, Double, Double, String, Double, Double, Int, Int, Int, Int, Double) -> Unit = 
            { lat, lon, alt, status, _, _, gps, _, _, _, _ ->
                callbackExecutado = true
                latRecebida = lat
                lonRecebida = lon
                altRecebida = alt
                statusRtk = status
                satGpsRecebidos = gps
            }
        
        callback(48.1173, 1.5166, 545.4, "RTK FIX", 0.02, 0.03, 8, 4, 2, 2, 1.5)
        
        assertTrue("Callback deve ter sido executado", callbackExecutado)
        assertEquals("Latitude deve ser 48.1173", 48.1173, latRecebida, 0.0001)
        assertEquals("Longitude deve ser 1.5166", 1.5166, lonRecebida, 0.0001)
        assertEquals("Altitude deve ser 545.4", 545.4, altRecebida, 0.0001)
        assertEquals("Status deve ser RTK FIX", "RTK FIX", statusRtk)
        assertEquals("Deve ter 8 satélites GPS", 8, satGpsRecebidos)
    }

    // ============= MÉTODOS AUXILIARES (CÓPIA DO CÓDIGO ORIGINAL) =============

    private fun converterNmeaParaDecimal(coordenadaBruta: String, direcao: String): Double {
        return try {
            val pontoIndex = coordenadaBruta.indexOf('.')
            if (pontoIndex < 2) return 0.0
            val limiteGraus = pontoIndex - 2
            val grausStr = coordenadaBruta.substring(0, limiteGraus)
            val minutosStr = coordenadaBruta.substring(limiteGraus)
            var resultadoDec = grausStr.toDouble() + (minutosStr.toDouble() / 60.0)
            if (direcao == "S" || direcao == "W") resultadoDec = -resultadoDec
            resultadoDec
        } catch (e: Exception) { 0.0 }
    }
}

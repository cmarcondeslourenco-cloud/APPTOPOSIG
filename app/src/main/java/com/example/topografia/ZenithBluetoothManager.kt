package com.example.topografia

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.Socket
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

class ZenithBluetoothManager {

    data class RTKStatus(
        val statusRtk: String,           // "RTK FIX", "RTK FLOAT", etc
        val qualidade: Int,              // 0-5
        val ehRTKFix: Boolean,           // true se qualidade == 4
        val precisaoH: Double?,          // Nulo quando GST não foi recebida
        val precisaoV: Double?,          // Nulo quando GST não foi recebida
        val forcaSinal: Int = 0,         // dBm
        val tempoConvergencia: Long = 0, // ms
        val satCount: Int = 0,           // Total satélites
        val timestamp: Long = System.currentTimeMillis()
    )

    enum class TipoAlertaQualidade { PERDA_RTK_FIX, PRECISAO_DEGRADADA, SINAL_FRACO }

    data class AlertaQualidade(
        val tipo: TipoAlertaQualidade,
        val mensagem: String,
        val valorAtual: Double,
        val timestamp: Long = System.currentTimeMillis()
    )

    companion object {
        private var bluetoothSocket: BluetoothSocket? = null
        private var debugSocket: Socket? = null
        private var outputStream: OutputStream? = null
        private val SERIAL_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private var macConectado: String? = null
        
        private val rtkStatusCallbacks = java.util.Collections.synchronizedSet(java.util.HashSet<(RTKStatus) -> Unit>())
        private val alertaQualidadeCallbacks = java.util.Collections.synchronizedSet(java.util.HashSet<(AlertaQualidade) -> Unit>())
        private var lastRTKStatus: RTKStatus? = null

        fun isConectado(): Boolean {
            return (bluetoothSocket?.isConnected == true) || (debugSocket?.isConnected == true)
        }

        fun registerRTKStatusCallback(callback: (RTKStatus) -> Unit) {
            rtkStatusCallbacks.add(callback)
        }

        fun unregisterRTKStatusCallback(callback: (RTKStatus) -> Unit) {
            rtkStatusCallbacks.remove(callback)
        }

        fun registerAlertaQualidadeCallback(callback: (AlertaQualidade) -> Unit) {
            alertaQualidadeCallbacks.add(callback)
        }

        fun unregisterAlertaQualidadeCallback(callback: (AlertaQualidade) -> Unit) {
            alertaQualidadeCallbacks.remove(callback)
        }

        fun getLastRTKStatus(): RTKStatus? = lastRTKStatus

        fun iniciarBase(latitude: Double, longitude: Double, altitude: Double): Boolean {
            Log.w("GNSS_BASE", "Inicialização UHF bloqueada: comandos legados não foram homologados para este Zenith/perfil.")
            return false
        }

        internal fun notifyRTKStatus(status: RTKStatus) {
            val anterior = lastRTKStatus
            lastRTKStatus = status
            
            // Notifica todos os interessados com segurança
            synchronized(rtkStatusCallbacks) {
                rtkStatusCallbacks.forEach { it.invoke(status) }
            }

            // Lógica de Alerta de Qualidade
            if (anterior != null) {
                // 1. Perda de RTK FIX
                if (anterior.ehRTKFix && !status.ehRTKFix) {
                    VozAssistente.falar("Atenção, perda de RTK fix.")
                    val alerta = AlertaQualidade(
                        TipoAlertaQualidade.PERDA_RTK_FIX, 
                        "RTK FIX Perdido! Estado atual: ${status.statusRtk}", 
                        status.qualidade.toDouble()
                    )
                    synchronized(alertaQualidadeCallbacks) {
                        alertaQualidadeCallbacks.forEach { it.invoke(alerta) }
                    }
                }
                
                // Ganho de RTK FIX
                if (!anterior.ehRTKFix && status.ehRTKFix) {
                    VozAssistente.falar("RTK fix estabelecido.")
                }

                // 2. Degradação súbita de precisão vertical (ex: dobrou de erro e passou de 5cm)
                val precisaoAtual = status.precisaoV
                val precisaoAnterior = anterior.precisaoV
                if (precisaoAtual != null && precisaoAnterior != null && precisaoAtual > precisaoAnterior * 2 && precisaoAtual > 0.05) {
                    VozAssistente.falar("Aviso, precisão vertical degradada.")
                    val alerta = AlertaQualidade(
                        TipoAlertaQualidade.PRECISAO_DEGRADADA, 
                        "Precisão vertical degradada: ${"%.3f".format(precisaoAtual)}m",
                        precisaoAtual
                    )
                    synchronized(alertaQualidadeCallbacks) {
                        alertaQualidadeCallbacks.forEach { it.invoke(alerta) }
                    }
                }
            } else if (status.ehRTKFix) {
                VozAssistente.falar("RTK fix estabelecido.")
            }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun conectarEquipamento(
        macAddress: String, 
        eBase: Boolean,
        coordenadasBase: String? = null,
        onDadosRover: (Double, Double, Double, String, Double?, Double?, Int, Int, Int, Int, Double?) -> Unit
    ) {
        withContext(Dispatchers.IO) {
            try {
                val reader: BufferedReader
                val outputStream: OutputStream?

                if (macAddress == "SIMULADOR") {
                    debugSocket = Socket("10.0.2.2", 5000)
                    reader = BufferedReader(InputStreamReader(debugSocket!!.getInputStream()))
                    outputStream = debugSocket!!.getOutputStream()
                } else {
                    if (!BluetoothRegistry.tentarAdquirir(macAddress, "ZenithManager")) {
                        Log.e("GNSS_REGISTRY", "MAC $macAddress já está sendo usado por ${BluetoothRegistry.quemUsa(macAddress)}")
                        throw IllegalStateException("Porta Bluetooth ocupada.")
                    }

                    val adapter = BluetoothAdapter.getDefaultAdapter()
                    val device = adapter.getRemoteDevice(macAddress)
                    
                    // Se já estiver conectado a OUTRO dispositivo, desconecta antes
                    if (bluetoothSocket?.isConnected == true && macConectado != macAddress) {
                        desconectar()
                    }

                    if (bluetoothSocket?.isConnected != true) {
                        bluetoothSocket = device.createRfcommSocketToServiceRecord(SERIAL_UUID)
                        bluetoothSocket?.connect()
                        macConectado = macAddress
                    }
                    reader = BufferedReader(InputStreamReader(bluetoothSocket!!.inputStream))
                    outputStream = bluetoothSocket?.outputStream
                }

                // FORÇA O FLUXO DE DADOS: Independente de ser Base ou Rover, 
                // precisamos que o receptor envie a posição para o app.
                Companion.outputStream = outputStream
                
                if (eBase) {
                    VozAssistente.falar("Base conectada.")
                    Log.i("GNSS_BASE", "Base conectada em modo observação; nenhuma configuração foi transmitida.")
                } else {
                    VozAssistente.falar("Rover conectado.")
                    Log.i("GNSS_ROVER", "Rover conectado em modo observação; nenhuma configuração foi transmitida.")
                }

                // LOOP DE LEITURA (Para Base e Rover)
                var linha: String?
                var rmsHorizontal: Double? = null
                var rmsVertical: Double? = null
                var satGps = 0
                var satGlonass = 0
                var satGalileo = 0
                var satBeidou = 0
                var pdop: Double? = null

                while (isActive && isConectado()) {
                    linha = reader.readLine()
                    if (linha != null) {
                        if (linha.startsWith("\$GPGSA") || linha.startsWith("\$GLGSA") || linha.startsWith("\$GNGSA") || linha.startsWith("\$BDGSA") || linha.startsWith("\$GAGSA") || linha.startsWith("\$GBGSA")) {
                            val partesGsa = linha.split(",")
                            if (partesGsa.size > 15) {
                                pdop = partesGsa[15].toDoubleOrNull() ?: pdop
                                val countSats = partesGsa.drop(3).take(12).count { it.isNotEmpty() }

                                when {
                                    linha.startsWith("\$GPGSA") -> satGps = countSats
                                    linha.startsWith("\$GLGSA") -> satGlonass = countSats
                                    linha.startsWith("\$GAGSA") -> satGalileo = countSats
                                    linha.startsWith("\$BDGSA") || linha.startsWith("\$GBGSA") -> satBeidou = countSats
                                    linha.startsWith("\$GNGSA") -> {
                                        val idPrimeiroSat = partesGsa.drop(3).take(12).firstOrNull { it.isNotEmpty() }?.toIntOrNull()
                                        if (idPrimeiroSat != null) {
                                            when {
                                                idPrimeiroSat in 1..32 -> satGps = countSats
                                                idPrimeiroSat in 65..96 -> satGlonass = countSats
                                                idPrimeiroSat in 301..336 -> satGalileo = countSats
                                                idPrimeiroSat in 401..437 || idPrimeiroSat in 201..237 -> satBeidou = countSats
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (linha.startsWith("\$GPGST") || linha.startsWith("\$GNGST")) {
                            val partesGst = linha.split(",")
                            if (partesGst.size > 8) {
                                rmsHorizontal = partesGst[6].toDoubleOrNull() ?: rmsHorizontal
                                rmsVertical = partesGst[8].substringBefore('*').toDoubleOrNull() ?: rmsVertical
                            }
                        }
                        
                        if (linha.startsWith("\$GPGGA") || linha.startsWith("\$GNGGA")) {
                            processarMensagemNmea(linha, rmsHorizontal, rmsVertical, satGps, satGlonass, satGalileo, satBeidou, pdop, onDadosRover)
                        }
                    }
                }
            } catch (e: Exception) {
                VozAssistente.falar("Falha ao conectar receptor.")
                Log.e("GNSS_ERRO", "Falha crítica na conexão: ${e.message}")
                desconectar()
                withContext(Dispatchers.Main) {
                    // Aqui você poderia ter um callback de erro, 
                    // ou simplesmente logar. Como é um suspend fun, 
                    // quem chama pode tratar, mas vamos garantir um log visível.
                }
            }
        }
    }

    private fun processarMensagemNmea(
        nmea: String, 
        rmsH: Double?,
        rmsV: Double?,
        gpsCount: Int,
        gloCount: Int,
        galCount: Int,
        bdsCount: Int,
        gdop: Double?,
        callback: (Double, Double, Double, String, Double?, Double?, Int, Int, Int, Int, Double?) -> Unit
    ) {
        val partes = nmea.split(",")
        if (partes.size > 9) {
            try {
                val latNmea = partes[2]
                val latDir = partes[3]
                val lonNmea = partes[4]
                val lonDir = partes[5]
                val altZ = partes[9].toDoubleOrNull() ?: 0.0
                val qualidadeInt = partes[6].toIntOrNull() ?: 0
                
                val statusRtk = when(qualidadeInt) {
                    4 -> "RTK FIX"
                    5 -> "RTK FLOAT"
                    1 -> "Autônomo"
                    2 -> "DGPS"
                    else -> "Sem Solução"
                }

                // Notifica o status RTK para a UI
                val rtkStatus = RTKStatus(
                    statusRtk = statusRtk,
                    qualidade = qualidadeInt,
                    ehRTKFix = (qualidadeInt == 4),
                    precisaoH = rmsH,
                    precisaoV = rmsV,
                    satCount = gpsCount + gloCount + galCount + bdsCount,
                    timestamp = System.currentTimeMillis() // ou algum outro valor se necessário
                )
                notifyRTKStatus(rtkStatus)

                if (latNmea.isNotEmpty() && lonNmea.isNotEmpty()) {
                    val latDec = converterNmeaParaDecimal(latNmea, latDir)
                    val lonDec = converterNmeaParaDecimal(lonNmea, lonDir)
                    callback(latDec, lonDec, altZ, statusRtk, rmsH, rmsV, gpsCount, gloCount, galCount, bdsCount, gdop)
                }
            } catch (e: Exception) {
                Log.e("GNSS_NMEA", "Erro ao processar mensagem NMEA: ${e.message}")
            }
        }
    }

    private fun converterNmeaParaDecimal(coordenadaBruta: String, direcao: String): Double {
        return try {
            val pontoIndex = coordenadaBruta.indexOf('.')
            if (pontoIndex < 0) return 0.0
            val limiteGraus = (pontoIndex - 2).coerceAtLeast(0)
            val grausStr = coordenadaBruta.substring(0, limiteGraus)
            val minutosStr = coordenadaBruta.substring(limiteGraus)
            val graus = grausStr.toDoubleOrNull() ?: 0.0
            val minutos = minutosStr.toDoubleOrNull() ?: 0.0
            var resultadoDec = graus + (minutos / 60.0)
            if (direcao == "S" || direcao == "W") resultadoDec = -resultadoDec
            resultadoDec
        } catch (e: Exception) { 
            Log.e("GNSS_COORD", "Erro na conversão NMEA para Decimal ($coordenadaBruta): ${e.message}")
            0.0 
        }
    }

    fun desconectar() {
        macConectado?.let { BluetoothRegistry.liberar(it) }
        try {
            bluetoothSocket?.close()
            debugSocket?.close()
        } catch (e: Exception) {
            Log.e("GNSS_CONN", "Erro ao fechar sockets: ${e.message}")
        }
        bluetoothSocket = null
        debugSocket = null
        macConectado = null
        outputStream = null
    }
}

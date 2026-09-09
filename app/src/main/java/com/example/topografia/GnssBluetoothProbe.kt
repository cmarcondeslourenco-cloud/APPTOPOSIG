package com.example.topografia

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import java.io.IOException
import java.util.UUID

/** Leitor SPP passivo; a configuração física permanece nos receptores. */
class GnssBluetoothProbe {
    private val lock = Any()
    private var socket: BluetoothSocket? = null
    private var sessao = 0L

    @SuppressLint("MissingPermission")
    fun conectar(
        mac: String,
        onLinha: (String) -> Unit,
        onEstado: (String) -> Unit,
        dono: String = "Probe"
    ) {
        if (!BluetoothRegistry.tentarAdquirir(mac, dono)) {
            val ocupante = BluetoothRegistry.quemUsa(mac)
            onEstado("Erro: Porta ocupada por $ocupante")
            return
        }
        val sessaoAtual = iniciarNovaSessao()
        Thread {
            var socketAtual: BluetoothSocket? = null
            try {
                onEstado("Conectando Bluetooth…")
                val adapter = BluetoothAdapter.getDefaultAdapter() ?: error("Bluetooth indisponível")
                check(adapter.isEnabled) { 
                    VozAssistente.falar("Bluetooth desligado.")
                    "Bluetooth está desligado no celular." 
                }
                adapter.cancelDiscovery()
                val dispositivo = adapter.getRemoteDevice(mac)
                check(dispositivo.bondState == BluetoothDevice.BOND_BONDED) {
                    VozAssistente.falar("Receptor não pareado.")
                    "Receptor não está pareado. Faça o pareamento nas configurações do Android."
                }
                Log.i(TAG, "SPP_CONNECT_INICIO mac=$mac nome=${dispositivo.name ?: "sem_nome"}")
                socketAtual = dispositivo.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
                synchronized(lock) { socket = socketAtual }
                socketAtual.connect()
                check(socketAtual.isConnected) { "Canal SPP não foi confirmado pelo Android." }
                Log.i(TAG, "SPP_CONNECT_OK mac=$mac")
                onEstado("Conectado — aguardando NMEA emitida pelo receptor")
                // Leitura por bytes, e não por BufferedReader.readLine(): o
                // Zenith pode entregar NMEA fragmentada e há receptores que
                // usam CR como terminador. O framer preserva cada sentença.
                val framer = NmeaStreamFramer()
                val buffer = ByteArray(512)
                socketAtual.inputStream.use { entrada ->
                    Log.i(TAG, "SPP_LEITURA_INICIO mac=$mac")
                    while (sessaoAtiva(sessaoAtual, socketAtual)) {
                        Log.v(TAG, "SPP_AGUARDANDO_BYTES mac=$mac")
                        val quantidadeBytes = entrada.read(buffer)
                        if (quantidadeBytes < 0) {
                            Log.w(TAG, "SPP_NMEA_EOF mac=$mac sem novos bytes NMEA")
                            break
                        }
                        val fragmento = String(buffer, 0, quantidadeBytes, Charsets.US_ASCII)
                        Log.d(TAG, "SPP_RAW_DATA mac=$mac bytes=$quantidadeBytes data=[$fragmento]")
                        framer.receber(fragmento).forEach { linha ->
                            val tipo = linha.substringBefore(',').take(16)
                            Log.i(TAG, "SPP_NMEA_LINHA mac=$mac tipo=$tipo bytes=${linha.length}")
                            onLinha(linha)
                        }
                    }
                }
            } catch (e: Exception) {
                if (sessaoAtiva(sessaoAtual, socketAtual)) {
                    val diagnostico = DiagnosticoFalhaBluetooth.descrever(e)
                    VozAssistente.falar("Erro de conexão: $diagnostico")
                    Log.e(TAG, "SPP_CONNECT_FALHA mac=$mac tipo=${e.javaClass.simpleName} detalhe=${e.message}", e)
                    onEstado("Falha Bluetooth: $diagnostico")
                } else {
                    Log.i(TAG, "SPP_CONEXAO_CANCELADA mac=$mac")
                }
            } finally {
                BluetoothRegistry.liberar(mac)
                Log.i(TAG, "SPP_CONEXAO_ENCERRADA mac=$mac")
                try { socketAtual?.close() } catch (_: Exception) { }
                synchronized(lock) {
                    if (socket === socketAtual) socket = null
                }
            }
        }.apply { name = "gnss-spp-${mac.replace(":", "")}" }.start()
    }

    /**
     * Interface tipificada usada pela coleta moderna. GGA, GSA e GST são lidas
     * passivamente; campos não recebidos permanecem nulos.
     */
    fun conectarObservacoes(
        mac: String,
        onObservacao: (ObservacaoGnss) -> Unit,
        onEstado: (EstadoConexaoBluetooth, String) -> Unit,
        dono: String = "Probe"
    ) {
        val acumulador = NmeaObservacaoAcumulador()
        conectar(
            mac = mac,
            onLinha = { linha -> acumulador.processar(linha)?.let(onObservacao) },
            onEstado = { mensagem ->
                val estado = when {
                    mensagem.startsWith("Erro:", ignoreCase = true) -> EstadoConexaoBluetooth.ERRO
                    mensagem.startsWith("Conectando", ignoreCase = true) -> EstadoConexaoBluetooth.CONECTANDO
                    mensagem.startsWith("Conectado", ignoreCase = true) -> EstadoConexaoBluetooth.CONECTADO
                    mensagem.startsWith("Falha", ignoreCase = true) -> EstadoConexaoBluetooth.ERRO
                    else -> EstadoConexaoBluetooth.DESCONECTADO
                }
                onEstado(estado, mensagem)
            },
            dono = dono
        )
    }

    fun desconectar() {
        val socketAnterior = synchronized(lock) {
            sessao++
            val atual = socket
            socket = null
            atual
        }
        try { socketAnterior?.close() } catch (_: Exception) { }
    }

    private fun iniciarNovaSessao(): Long {
        val socketAnterior: BluetoothSocket?
        val novaSessao: Long
        synchronized(lock) {
            sessao++
            novaSessao = sessao
            socketAnterior = socket
            socket = null
        }
        try { socketAnterior?.close() } catch (_: Exception) { }
        return novaSessao
    }

    private fun sessaoAtiva(id: Long, socketEsperado: BluetoothSocket?): Boolean =
        synchronized(lock) { sessao == id && socket === socketEsperado }

    companion object {
        private const val TAG = "GNSS_SPP"
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}

internal object DiagnosticoFalhaBluetooth {
    fun descrever(erro: Exception): String = when (erro) {
        is SecurityException -> "permissão Bluetooth ausente. Autorize o acesso e tente novamente."
        is IllegalArgumentException -> "endereço Bluetooth inválido ou receptor indisponível."
        is IOException -> "canal SPP recusado ou encerrado. Confirme que o receptor está ligado, pareado e sem outro aplicativo conectado."
        else -> erro.message?.takeIf { it.isNotBlank() } ?: "erro sem detalhe; consulte o diagnóstico GNSS."
    }
}

object NmeaGga {
    data class Posicao(val latitude: Double, val longitude: Double, val altitude: Double, val qualidade: Int)

    /** Uma época para a média da Base precisa ter posição e qualidade GNSS observáveis. */
    fun ehEpocaValida(posicao: Posicao): Boolean =
        posicao.qualidade > 0 && posicao.latitude.isFinite() && posicao.longitude.isFinite() && posicao.altitude.isFinite()

    fun interpretar(linha: String): Posicao? {
        val normalizada = linha.trim()
        val identificador = normalizada.substringBefore(',')
        if (!identificador.startsWith("$") || !identificador.endsWith("GGA")) return null
        val p = normalizada.split(',')
        if (p.size < 10 || p[2].isBlank() || p[4].isBlank()) return null
        return try {
            Posicao(
                decimal(p[2], p[3]),
                decimal(p[4], p[5]),
                p[9].substringBefore('*').toDouble(),
                p[6].substringBefore('*').toIntOrNull() ?: 0
            )
        } catch (_: Exception) { null }
    }

    private fun decimal(valor: String, hemisferio: String): Double {
        val indice = valor.indexOf('.')
        if (indice < 0) return 0.0
        val limite = (indice - 2).coerceAtLeast(0)
        val graus = valor.substring(0, limite).toDoubleOrNull() ?: 0.0
        val minutos = valor.substring(limite).toDoubleOrNull() ?: 0.0
        val decimal = graus + minutos / 60.0
        return if (hemisferio == "S" || hemisferio == "W") -decimal else decimal
    }
}

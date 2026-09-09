package com.example.topografia.diagnostico

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.example.topografia.transport.EventoTransporteGnss
import com.example.topografia.transport.MensagemGnssBruta
import com.example.topografia.transport.ObservadorTransporteGnss
import com.example.topografia.transport.SolicitacaoConexaoGnss
import com.example.topografia.transport.ZenithBluetoothTransport
import java.io.File

/**
 * Ponto de diagnóstico invocado apenas por ADB durante teste controlado.
 * Não possui interface, não altera dados e o adaptador bloqueia comandos
 * proprietários de configuração do receptor.
 */
class DiagnosticoConexaoGnssActivity : AppCompatActivity() {
    private val transporte = ZenithBluetoothTransport()
    private lateinit var gravador: GravadorEnsaioPassivoGnss

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val reproduzirSessao = intent.getStringExtra(EXTRA_REPRODUZIR_SESSAO)
        if (!reproduzirSessao.isNullOrBlank()) {
            Log.i(TAG, ReprodutorEnsaioPassivoGnss.validar(File(filesDir, "aquisicao_gnss"), reproduzirSessao))
            finish()
            return
        }
        val mac = intent.getStringExtra(EXTRA_MAC)
        val habilitarSaidaNmea = intent.getBooleanExtra(EXTRA_HABILITAR_SAIDA_NMEA, false)
        if (mac.isNullOrBlank()) {
            Log.e(TAG, "Diagnóstico cancelado: MAC ausente.")
            finish()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e(TAG, "Diagnóstico cancelado: BLUETOOTH_CONNECT não concedida.")
            finish()
            return
        }

        val alvo = try {
            AlvoEnsaioPassivo.paraEndereco(mac)
        } catch (erro: IllegalArgumentException) {
            Log.e(TAG, "Diagnóstico cancelado: ${erro.message}")
            finish()
            return
        }
        gravador = GravadorEnsaioPassivoGnss(File(filesDir, "aquisicao_gnss"), alvo)
        Log.i(TAG, "SESSAO_PERSISTENTE ${gravador.idSessao}")
        Log.i(TAG, "Iniciando diagnóstico SPP para $mac; habilitarSaidaNmea=$habilitarSaidaNmea")
        transporte.iniciar(SolicitacaoConexaoGnss(endereco = mac, habilitarSaidaNmea = habilitarSaidaNmea), object : ObservadorTransporteGnss {
            override fun aoReceberMensagemBruta(mensagem: MensagemGnssBruta) {
                gravador.registrarMensagem(mensagem, SystemClock.elapsedRealtime())
                Log.i(TAG, "LINHA_BRUTA ${mensagem.recebidaEmMillis} ${mensagem.conteudo}")
            }

            override fun aoReceberEvento(evento: EventoTransporteGnss) {
                gravador.registrarEvento(evento, SystemClock.elapsedRealtime())
                Log.i(TAG, "EVENTO $evento")
            }
        })
    }

    override fun onDestroy() {
        if (::gravador.isInitialized) gravador.finalizar()
        transporte.desconectar("Encerramento do diagnóstico controlado")
        super.onDestroy()
    }

    companion object {
        const val EXTRA_MAC = "com.example.topografia.diagnostico.EXTRA_MAC"
        const val EXTRA_HABILITAR_SAIDA_NMEA = "com.example.topografia.diagnostico.EXTRA_HABILITAR_SAIDA_NMEA"
        const val EXTRA_REPRODUZIR_SESSAO = "com.example.topografia.diagnostico.EXTRA_REPRODUZIR_SESSAO"
        private const val TAG = "DIAG_GNSS_SPP"
    }
}

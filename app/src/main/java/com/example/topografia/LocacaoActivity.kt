package com.example.topografia

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.math.cos

class LocacaoActivity : AppCompatActivity() {

    private val zenithBluetoothManager = ZenithBluetoothManager()
    private var pontoAlvo: Point? = null
    private var listaPontos = mutableListOf<Point>()
    
    private var norteAtual: Double = 0.0
    private var esteAtual: Double = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_locacao)
        supportActionBar?.hide()

        // 1. Carrega pontos de todas as obras (ou da obra selecionada se houver contexto)
        listaPontos.addAll(CadernetasActivity.listaObras.flatMap { it.pontos })
        
        if (listaPontos.isEmpty()) {
            listaPontos.add(Point(name = "SEM PONTOS", norte = 0.0, este = 0.0, elevation = 0.0, code = "AVISO"))
        }

        val spinner = findViewById<Spinner>(R.id.spinnerPontosLocacao)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, listaPontos.map { "${it.name} - ${it.code}" })
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                pontoAlvo = if (listaPontos[position].name != "SEM PONTOS") listaPontos[position] else null
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        findViewById<Button>(R.id.btnVoltarTela).setOnClickListener { finish() }

        iniciarMonitoramentoStakeout()
    }

    private fun iniciarMonitoramentoStakeout() {
        val prefs = getSharedPreferences("GNSS_CONFIG", MODE_PRIVATE)
        val mac = prefs.getString("ROVER_MAC", null) ?: return

        lifecycleScope.launch {
            zenithBluetoothManager.conectarEquipamento(mac, eBase = false) { lat, lon, z, status, _, _, _, _, _, _, _ ->
                
                calcularCoordenadasPlanasObra(lat, lon)
                
                runOnUiThread {
                    atualizarUiStakeout(norteAtual, esteAtual, z, status)
                }
            }
        }
    }

    private fun calcularCoordenadasPlanasObra(lat: Double, lon: Double) {
        val sistema = ContextoObraAtiva.sistemaCoordenadas()
        when (sistema.datumIndex) {
            0, 1, 3 -> { // SIRGAS2000, SAD69 ou WGS84 (UTM)
                val elipsoide = when (sistema.datumIndex) {
                    0 -> "SIRGAS2000"
                    1 -> "SAD69"
                    else -> "WGS84"
                }
                val fuso = 18 + sistema.zonaUtmIndex
                val resultado = TransformaUTM.converterParaUtm(lat, lon, fuso, elipsoide)
                norteAtual = resultado.norte
                esteAtual = resultado.este
            }
            2 -> { // Topografia Local
                norteAtual = sistema.origemLocalNorte + (lat * 111132.95)
                esteAtual = sistema.origemLocalEste + (lon * 111132.95 * cos(Math.toRadians(lat)))
            }
        }
    }

    private fun atualizarUiStakeout(nRover: Double, eRover: Double, zRover: Double, status: String) {
        findViewById<TextView>(R.id.txtStatusRtkLocacao).apply {
            text = status
            setTextColor(if (status.contains("FIX")) Color.parseColor("#22C55E") else Color.YELLOW)
        }

        val alvo = pontoAlvo ?: return
        
        // 1. CÁLCULO DOS DELTAS GEODÉSICOS
        val deltaN = alvo.latitude - nRover
        val deltaE = alvo.longitude - eRover
        val deltaZ = alvo.elevation - zRover

        // Distância linear horizontal por Pitágoras
        val distHorizontal = sqrt((deltaN * deltaN) + (deltaE * deltaE))

        // CÁLCULO DO AZIMUTE PARA O ALVO (Vetor de Direção)
        val azimuteAlvo = Math.toDegrees(Math.atan2(deltaE, deltaN)).let { if (it < 0) it + 360 else it }

        // ATUALIZAÇÃO TEXTUAL
        val txtDist = findViewById<TextView>(R.id.txtDistanciaAlvo)
        txtDist.text = String.format(Locale.US, "%.3f m (AZ: %.0f°)", distHorizontal, azimuteAlvo)

        // Tratamento Direcional do Norte/Sul
        val txtDN = findViewById<TextView>(R.id.txtDeltaNorte)
        val lblDN = findViewById<TextView>(R.id.txtRotuloDeltaN)
        if (deltaN >= 0) {
            lblDN.text = "IR PARA NORTE (▲)"
            txtDN.text = String.format(Locale.US, "%.2fm", abs(deltaN))
        } else {
            lblDN.text = "IR PARA SUL (▼)"
            txtDN.text = String.format(Locale.US, "%.2fm", abs(deltaN))
        }

        // Tratamento Direcional do Este/Oeste
        val txtDE = findViewById<TextView>(R.id.txtDeltaEste)
        val lblDE = findViewById<TextView>(R.id.txtRotuloDeltaE)
        if (deltaE >= 0) {
            lblDE.text = "IR PARA ESTE (►)"
            txtDE.text = String.format(Locale.US, "%.2fm", abs(deltaE))
        } else {
            lblDE.text = "IR PARA OESTE (◄)"
            txtDE.text = String.format(Locale.US, "%.2fm", abs(deltaE))
        }

        // Tratamento do Z (Corte/Aterro)
        val txtDZ = findViewById<TextView>(R.id.txtDeltaAltitude)
        val lblDZ = findViewById<TextView>(R.id.txtRotuloDeltaZ)
        if (deltaZ >= 0) {
            lblDZ.text = "ATERRO (LEVANTAR BASTÃO)"
            txtDZ.text = String.format(Locale.US, "+%.2fm", abs(deltaZ))
        } else {
            lblDZ.text = "CORTE (BAIXAR BASTÃO)"
            txtDZ.text = String.format(Locale.US, "-%.2fm", abs(deltaZ))
        }

        // 2. CONTROLE DO ALVO GRÁFICO DINÂMICO
        val imgRover = findViewById<ImageView>(R.id.imgIndicadorRover)
        
        val escalaMarcador = 150.0 
        val maxOffset = 300.0 // Limite visual

        val offsetX = (-deltaE * escalaMarcador).coerceIn(-maxOffset, maxOffset).toFloat()
        val offsetY = (deltaN * escalaMarcador).coerceIn(-maxOffset, maxOffset).toFloat()

        imgRover.translationX = offsetX
        imgRover.translationY = offsetY
        
        // Chamada única para o feedback de áudio inteligente (sensor de ré)
        AudioFeedback.bipAlvoProximo(distHorizontal)

        if (distHorizontal <= 0.02) {
            findViewById<View>(R.id.viewCentroAlvo).backgroundTintList = ColorStateList.valueOf(Color.parseColor("#22C55E"))
            txtDist.setTextColor(Color.parseColor("#22C55E"))
        } else if (distHorizontal <= 0.10) {
            findViewById<View>(R.id.viewCentroAlvo).backgroundTintList = ColorStateList.valueOf(Color.parseColor("#1E293B"))
            txtDist.setTextColor(Color.WHITE)
        } else {
            findViewById<View>(R.id.viewCentroAlvo).backgroundTintList = ColorStateList.valueOf(Color.parseColor("#1E293B"))
            txtDist.setTextColor(Color.WHITE)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        zenithBluetoothManager.desconectar()
    }
}

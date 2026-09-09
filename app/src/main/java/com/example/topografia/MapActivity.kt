package com.example.topografia

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.cos

class MapActivity : AppCompatActivity(), OnMapReadyCallback {
    companion object {
        const val EXTRA_MODULO = "modulo_mapa"
    }

    private val moduloAtual: ModuloOperacional by lazy {
        intent.getStringExtra(EXTRA_MODULO)
            ?.let { nome -> ModuloOperacional.entries.firstOrNull { it.name == nome } }
            ?: ModuloOperacional.TOPOGRAFIA
    }
    private val configModulo: MapaModuloConfig by lazy { MapaModuloConfigs.para(moduloAtual) }

    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var currentObra: Obra? = null
    private val zenithBluetoothManager = ZenithBluetoothManager()
    
    private var norteAtual: Double = 0.0
    private var esteAtual: Double = 0.0
    private var altitudeAtual: Double = 0.0
    
    private var latRealGps: Double = 0.0
    private var lonRealGps: Double = 0.0
    
    private var statusRtkAtual: String = "Desconectado"
    private var rmsHAtual: Double = 0.0
    private var rmsVAtual: Double = 0.0
    private var gdopAtual: Double = 0.0

    private var isColetandoEpocas = false
    private var listaEpocasTemp = mutableListOf<Triple<Double, Double, Double>>()
    private var epocasPlanejadas = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)
        findViewById<TextView>(R.id.txtTituloMapa).text = configModulo.titulo
        findViewById<TextView>(R.id.txtSubtituloMapa).text = configModulo.subtitulo
        findViewById<EditText>(R.id.editNomePontoMapa).visibility =
            if (configModulo.campoPontoVisivel) View.VISIBLE else View.GONE
        findViewById<AutoCompleteTextView>(R.id.autoCompleteCodigoMapa).visibility =
            if (configModulo.campoCodigoVisivel) View.VISIBLE else View.GONE
        findViewById<EditText>(R.id.editAlturaBastaoMapa).visibility =
            if (configModulo.campoAlturaVisivel) View.VISIBLE else View.GONE
        findViewById<Button>(R.id.btnMedirSalvarMapa).text = configModulo.textoMedicao

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val obraId = intent.getLongExtra("OBRA_ID", -1)
        currentObra = CadernetasActivity.listaObras.find { it.id == obraId } 
            ?: GerenciadorArquivosObra.carregarObra(this, obraId)

        val plotView = findViewById<PlotView>(R.id.plotView)
        plotView.points = currentObra?.pontos ?: mutableListOf()
        plotView.showRoverCursor = true
        plotView.onSecaoClickListener = { secao -> exibirDialogSecao(secao) }

        val mapFragment = supportFragmentManager.findFragmentById(R.id.mapContainer) as? SupportMapFragment
            ?: SupportMapFragment.newInstance().also {
                supportFragmentManager.beginTransaction().replace(R.id.mapContainer, it).commit()
            }
        mapFragment.getMapAsync(this)

        findViewById<Button>(R.id.btnVoltarTela).setOnClickListener { finish() }
        setupCodigosAutoComplete()
        
        val editNomePonto = findViewById<EditText>(R.id.editNomePontoMapa)
        val proxNum = if ((currentObra?.pontos?.size ?: 0) > 0) {
             val ultimo = currentObra?.pontos?.last()?.name?.toIntOrNull()
             if (ultimo != null) (ultimo + 1).toString() else "100"
        } else "100"
        editNomePonto.setText(proxNum)

        findViewById<Button>(R.id.btnMedirSalvarMapa).setOnClickListener { gravarPontoNoMapa() }

        findViewById<View>(R.id.fabZoomInMap).setOnClickListener { plotView.zoomFactor *= 1.2f }
        findViewById<View>(R.id.fabZoomOutMap).setOnClickListener { plotView.zoomFactor /= 1.2f }

        findViewById<View>(R.id.fabLayer).setOnClickListener { alternarModoMapa() }

        findViewById<View>(R.id.fabCenter).setOnClickListener {
            centralizarNoUsuario()
        }

        findViewById<View>(R.id.fabModoTrabalho).setOnClickListener {
            alternarModoTrabalho()
        }

        iniciarEscutaRover()
    }

    private fun alternarModoTrabalho() {
        val plotView = findViewById<PlotView>(R.id.plotView)
        val novoModo = if (plotView.modo == PlotView.ModoDesenho.TOPOGRAFIA) 
            PlotView.ModoDesenho.TERRAPLENAGEM else PlotView.ModoDesenho.TOPOGRAFIA
        
        plotView.modo = novoModo
        
        if (novoModo == PlotView.ModoDesenho.TERRAPLENAGEM) {
            plotView.secoes = currentObra?.secoesTransversais ?: emptyList()
            plotView.ordensServico = currentObra?.ordensServico ?: emptyList()
            Toast.makeText(this, "Modo: Terraplenagem (OS e Volumes)", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Modo: Topografia (Pontos e Polígonos)", Toast.LENGTH_SHORT).show()
        }
    }

    private fun exibirDialogSecao(secao: com.example.topografia.terraplenagem.SecaoTransversal) {
        val view = com.example.topografia.terraplenagem.SecaoGraficaView(this)
        view.layoutParams = android.view.ViewGroup.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT, 600
        )
        // Valores fictícios para exemplo, o ideal é pegar do projeto carregado
        val params = com.example.topografia.terraplenagem.ParametrosTalude(inclinacaoH = 1.5)
        view.configurar(secao, params, cotaPrj = 100.0)

        AlertDialog.Builder(this)
            .setTitle("Seção Transversal - Estaca ${secao.estaca}")
            .setView(view)
            .setPositiveButton("Fechar", null)
            .show()
    }

    private fun centralizarNoUsuario() {
        if (!::mMap.isInitialized) return
        
        // Prioridade 1: Posição do Receptor GNSS (Zenith)
        if (latRealGps != 0.0 && lonRealGps != 0.0) {
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(latRealGps, lonRealGps), 19f))
            return
        }

        // Prioridade 2: GPS Interno do Celular
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                loc?.let {
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 18f))
                } ?: Toast.makeText(this, "Aguardando sinal GPS...", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        mMap.mapType = GoogleMap.MAP_TYPE_HYBRID
        mMap.uiSettings.isZoomControlsEnabled = false
        mMap.uiSettings.isCompassEnabled = true
        mMap.uiSettings.isMapToolbarEnabled = false
        
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            mMap.isMyLocationEnabled = true
            mMap.uiSettings.isMyLocationButtonEnabled = false // Usamos nosso FAB personalizado
            
            // Centralização inicial automática
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                loc?.let { mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 16f)) }
            }
        }
    }

    private fun alternarModoMapa() {
        if (!::mMap.isInitialized) return
        mMap.mapType = when (mMap.mapType) {
            GoogleMap.MAP_TYPE_NORMAL -> GoogleMap.MAP_TYPE_SATELLITE
            GoogleMap.MAP_TYPE_SATELLITE -> GoogleMap.MAP_TYPE_HYBRID
            GoogleMap.MAP_TYPE_HYBRID -> GoogleMap.MAP_TYPE_TERRAIN
            else -> GoogleMap.MAP_TYPE_NORMAL
        }
        val desc = when (mMap.mapType) {
            GoogleMap.MAP_TYPE_NORMAL -> "Vetor"
            GoogleMap.MAP_TYPE_SATELLITE -> "Satélite"
            GoogleMap.MAP_TYPE_HYBRID -> "Híbrido"
            GoogleMap.MAP_TYPE_TERRAIN -> "Terreno"
            else -> "Padrão"
        }
        Toast.makeText(this, "Mapa: $desc", Toast.LENGTH_SHORT).show()
    }

    private fun setupCodigosAutoComplete() {
        val codigos = GerenciadorDados.obterBibliotecaCodigos(this)
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, codigos)
        val autoComp = findViewById<AutoCompleteTextView>(R.id.autoCompleteCodigoMapa)
        autoComp.setAdapter(adapter)
        autoComp.setOnClickListener { autoComp.showDropDown() }
        autoComp.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) autoComp.showDropDown() }
    }

    private fun iniciarEscutaRover() {
        val prefs = getSharedPreferences("GNSS_CONFIG", MODE_PRIVATE)
        val mac = prefs.getString("ROVER_MAC", null) ?: return

        lifecycleScope.launch {
            zenithBluetoothManager.conectarEquipamento(mac, eBase = false) { lat, lon, z, status, rmsH, rmsV, gps, glo, gal, bds, gdop ->
                
                if (lat != 0.0 && lon != 0.0) {
                    latRealGps = lat
                    lonRealGps = lon
                    calcularCoordenadasPlanasObra(lat, lon)
                }
                
                rmsHAtual = rmsH ?: 0.0
                rmsVAtual = rmsV ?: 0.0
                gdopAtual = gdop ?: 0.0
                
                if (isColetandoEpocas) {
                    processarNovaEpocaMapa(norteAtual, esteAtual, z)
                }

                runOnUiThread {
                    statusRtkAtual = status
                    val plot = findViewById<PlotView>(R.id.plotView)
                    plot.roverNorte = norteAtual
                    plot.roverEste = esteAtual
                    if (plot.showRoverCursor) plot.invalidate()

                    findViewById<TextView>(R.id.txtStatusRtk).text = String.format(Locale.US, "%s (H:%.2fm)", status, rmsH)
                    val nGps = if (ConfigSatelites.gpsAtivo) gps else 0
                    val nGlo = if (ConfigSatelites.glonassAtivo) glo else 0
                    val nGal = if (ConfigSatelites.galileoAtivo) gal else 0
                    val nBds = if (ConfigSatelites.beidouAtivo) bds else 0
                    findViewById<TextView>(R.id.txtSatsResumo).text = 
                        String.format(Locale.US, "G:%d O:%d A:%d B:%d", nGps, nGlo, nGal, nBds)
                    
                    val hBastao = findViewById<EditText>(R.id.editAlturaBastaoMapa).text.toString().toDoubleOrNull() ?: 0.0
                    altitudeAtual = z - hBastao
                    
                    findViewById<TextView>(R.id.txtCoordsMapa).text = 
                        String.format(Locale.US, "N: %.2f | E: %.2f | Z (Solo): %.3f", norteAtual, esteAtual, altitudeAtual)

                    val color = when {
                        status.contains("FIX") -> android.graphics.Color.parseColor("#16A34A")
                        status.contains("FLOAT") -> android.graphics.Color.parseColor("#EAB308")
                        else -> android.graphics.Color.RED
                    }
                    findViewById<TextView>(R.id.txtStatusRtk).setTextColor(color)
                    if (!isColetandoEpocas) {
                        findViewById<Button>(R.id.btnMedirSalvarMapa).backgroundTintList = 
                            android.content.res.ColorStateList.valueOf(color)
                    }
                }
            }
        }
    }

    private fun calcularCoordenadasPlanasObra(lat: Double, lon: Double) {
        val sistema = ContextoObraAtiva.sistemaCoordenadas()
        when (sistema.datumIndex) {
            0, 1, 3 -> { 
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
            2 -> { 
                norteAtual = sistema.origemLocalNorte + (lat * 111132.95)
                esteAtual = sistema.origemLocalEste + (lon * 111132.95 * cos(Math.toRadians(lat)))
            }
        }
    }

    private fun gravarPontoNoMapa() {
        if (statusRtkAtual == "Desconectado") {
            Toast.makeText(this, "GNSS não conectado!", Toast.LENGTH_SHORT).show()
            return
        }
        val config = GerenciadorDados.obterTolerancias(this)
        if (config.verificarPrecisao && (rmsHAtual > config.limiteH || rmsVAtual > config.limiteV)) {
            AudioFeedback.bipErro()
            mostrarAlertaMapa("ULTRAPASSOU TOLERANCIA ESTABELECIDA")
            return
        }

        if (config.epochs > 1) {
            listaEpocasTemp.clear()
            epocasPlanejadas = config.epochs
            isColetandoEpocas = true
            Toast.makeText(this, "Coletando $epocasPlanejadas épocas...", Toast.LENGTH_SHORT).show()
        } else {
            salvarPontoFinalMapa()
        }
    }

    private fun processarNovaEpocaMapa(n: Double, e: Double, z: Double) {
        listaEpocasTemp.add(Triple(n, e, z))
        if (listaEpocasTemp.size >= epocasPlanejadas) {
            isColetandoEpocas = false
            norteAtual = listaEpocasTemp.map { it.first }.average()
            esteAtual = listaEpocasTemp.map { it.second }.average()
            val zMedio = listaEpocasTemp.map { it.third }.average()
            val hBastao = findViewById<EditText>(R.id.editAlturaBastaoMapa).text.toString().toDoubleOrNull() ?: 0.0
            altitudeAtual = zMedio - hBastao
            runOnUiThread {
                salvarPontoFinalMapa()
                findViewById<Button>(R.id.btnMedirSalvarMapa).text = "MEDIR E SALVAR"
            }
        } else {
            runOnUiThread { findViewById<Button>(R.id.btnMedirSalvarMapa).text = "(${listaEpocasTemp.size}/$epocasPlanejadas)" }
        }
    }

    private fun salvarPontoFinalMapa() {
        val editNome = findViewById<EditText>(R.id.editNomePontoMapa)
        val nome = editNome.text.toString().trim()
        val autoCodigo = findViewById<AutoCompleteTextView>(R.id.autoCompleteCodigoMapa)
        val codigo = autoCodigo.text.toString().trim().uppercase()
        val novoPonto = Point(name = nome, norte = norteAtual, este = esteAtual, elevation = altitudeAtual, code = if (codigo.isNotEmpty()) codigo else "MAPA")
        currentObra?.pontos?.add(novoPonto)
        findViewById<PlotView>(R.id.plotView).invalidate()
        AudioFeedback.bipSucesso()
        Toast.makeText(this, "Ponto $nome salvo!", Toast.LENGTH_SHORT).show()
        val num = nome.toIntOrNull()
        if (num != null) editNome.setText((num + 1).toString())
    }

    private fun mostrarAlertaMapa(msg: String) {
        runOnUiThread { AlertDialog.Builder(this).setTitle("⚠️ Tolerância").setMessage(msg).setPositiveButton("OK", null).show() }
    }
}

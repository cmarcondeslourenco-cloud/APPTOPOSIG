package com.example.topografia

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ColetaSigActivity : AppCompatActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var usarGpsInterno = false
    private var coordenadasPoligono: List<Coordenada>? = null

    // Dados GNSS/GPS
    private var latZenith = 0.0
    private var lonZenith = 0.0
    private var altZenith = 0.0
    private var rmsZenith = 0.0
    private var temPosicaoRover = false
    private var latCelular = 0.0
    private var lonCelular = 0.0
    private var altCelular = 0.0
    private var rmsCelular = 0.0
    private var temPosicaoCelular = false
    private var aguardandoPermissaoGps = false
    private var callbackGps: LocationCallback? = null

    private val camposDinamicosMap = mutableMapOf<String, View>()
    private val probeRover = GnssBluetoothProbe()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sig_coleta)

        val roverMac = intent.getStringExtra(EXTRA_ROVER_MAC)?.takeIf { it.isNotBlank() }
        roverMac?.let { mac ->
            iniciarLeituraRover(mac)
        }

        coordenadasPoligono = intent.getSerializableExtra("PONTOS_POLIGONO") as? List<Coordenada>
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val rgFonteGps = findViewById<RadioGroup>(R.id.rgFonteGps)
        val cardFonte = findViewById<View>(R.id.cardFontePosicao)
        val txtInfoPrecisao = findViewById<TextView>(R.id.txtInfoPrecisao)
        val spCamadas = findViewById<Spinner>(R.id.spCamadasSig)
        val spCondicao = findViewById<Spinner>(R.id.spCondicaoAtivo)

        if (coordenadasPoligono != null) cardFonte.visibility = View.GONE

        // --- 1. CONFIGURAÇÃO DAS CAMADAS DINÂMICAS ---
        val listaNomesCamadas = GerenciadorCamadasSig.listaCamadas.map { it.nome }
        val adapterCamadas = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listaNomesCamadas)
        spCamadas.adapter = adapterCamadas

        // Seleciona a camada ativa por padrão se houver
        val indexAtiva = GerenciadorCamadasSig.listaCamadas.indexOf(GerenciadorCamadasSig.camadaAtiva)
        if (indexAtiva >= 0) spCamadas.setSelection(indexAtiva)

        spCamadas.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) {
                val camada = GerenciadorCamadasSig.listaCamadas[pos]
                GerenciadorCamadasSig.camadaAtiva = camada
                gerarFormularioDinamico(camada)
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        // --- 2. CONFIGURAÇÃO DE CONDIÇÃO ---
        val listaCondicao = arrayOf("Ótimo", "Bom", "Regular", "Crítico", "Inexistente")
        spCondicao.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listaCondicao)

        // Alternância de Fonte GPS
        rgFonteGps.setOnCheckedChangeListener { _, checkedId ->
            usarGpsInterno = (checkedId == R.id.rbGpsInterno)
            if (usarGpsInterno) {
                obterPosicaoGpsCelular { lat, lon, alt, prec ->
                    latCelular = lat; lonCelular = lon; altCelular = alt; rmsCelular = prec.toDouble()
                    temPosicaoCelular = true
                    txtInfoPrecisao.text = String.format("Precisão Atual: GPS Celular (±%.1fm)", rmsCelular)
                    txtInfoPrecisao.setTextColor(android.graphics.Color.YELLOW)
                }
            } else {
                txtInfoPrecisao.text = if (temPosicaoRover) "Rover GNSS ao vivo. Verifique o estado RTK no receptor." else "Aguardando posição real do Rover."
                txtInfoPrecisao.setTextColor(if (temPosicaoRover) android.graphics.Color.GREEN else android.graphics.Color.YELLOW)
            }
        }

        if (coordenadasPoligono == null && roverMac == null) {
            usarGpsInterno = true
            rgFonteGps.clearCheck()
            rgFonteGps.check(R.id.rbGpsInterno)
        }

        findViewById<Button>(R.id.btnSalvarFeicao).setOnClickListener {
            salvarRegistroSig()
        }

        findViewById<View>(R.id.btnVoltarColetaSig)?.setOnClickListener {
            finish()
        }
    }

    private fun gerarFormularioDinamico(camada: CamadaSig) {
        val container = findViewById<LinearLayout>(R.id.layoutCamposDinamicos) ?: return
        container.removeAllViews()
        camposDinamicosMap.clear()

        findViewById<TextView>(R.id.txtTituloCamadaDinamica)?.text = "ATRIBUTOS: ${camada.nome}"

        for (campo in camada.atributos) {
            // Label
            val label = TextView(this).apply {
                text = campo.nome
                setTextColor(android.graphics.Color.parseColor("#94A3B8"))
                textSize = 12f
                setPadding(0, 8, 0, 4)
            }
            container.addView(label)
            
            if (campo.opcoes != null) {
                // Renderiza um Spinner para campos com opções
                val spinner = Spinner(this).apply {
                    adapter = ArrayAdapter(this@ColetaSigActivity, android.R.layout.simple_spinner_dropdown_item, campo.opcoes)
                    // Estilo visual otimizado
                    setBackgroundColor(android.graphics.Color.parseColor("#0F172A"))
                    // Ajuste de altura e padding
                    minimumHeight = 45.toPx()
                }
                val layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 12) }
                container.addView(spinner, layoutParams)
                camposDinamicosMap[campo.nome] = spinner
            } else {
                // Renderiza um EditText para campos livres
                val input = EditText(this).apply {
                    hint = campo.nome
                    setTextColor(android.graphics.Color.WHITE)
                    setHintTextColor(android.graphics.Color.parseColor("#475569"))
                    setBackgroundColor(android.graphics.Color.parseColor("#0F172A"))
                    setPadding(24, 24, 24, 24)
                    textSize = 14f
                    inputType = when (campo.tipoDado) {
                        "NUMERO" -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                        "DATA" -> InputType.TYPE_CLASS_DATETIME
                        else -> InputType.TYPE_CLASS_TEXT
                    }
                }
                val layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 12) }
                container.addView(input, layoutParams)
                camposDinamicosMap[campo.nome] = input
            }
        }
    }

    private fun Int.toPx(): Int = (this * resources.displayMetrics.density).toInt()

    private fun obterPosicaoGpsCelular(onLocationRetrieved: (Double, Double, Double, Float) -> Unit) {
        val fineGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) {
            aguardandoPermissaoGps = true
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                REQUEST_GPS_PERMISSION
            )
            return
        }

        callbackGps?.let { fusedLocationClient.removeLocationUpdates(it) }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
            .setMinUpdateIntervalMillis(500L)
            .setMaxUpdateDelayMillis(2000L)
            .setWaitForAccurateLocation(false)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                callbackGps?.let { fusedLocationClient.removeLocationUpdates(it) }
                callbackGps = null
                onLocationRetrieved(loc.latitude, loc.longitude, loc.altitude, loc.accuracy)
            }
        }
        callbackGps = callback
        fusedLocationClient.requestLocationUpdates(request, callback, mainLooper)
            .addOnFailureListener {
                callbackGps = null
                findViewById<TextView>(R.id.txtInfoPrecisao).text = "Não foi possível obter o GPS do celular."
            }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_GPS_PERMISSION) return
        val granted = grantResults.any { it == PackageManager.PERMISSION_GRANTED }
        if (granted && aguardandoPermissaoGps) {
            aguardandoPermissaoGps = false
            obterPosicaoGpsCelular { lat, lon, alt, prec ->
                latCelular = lat
                lonCelular = lon
                altCelular = alt
                rmsCelular = prec.toDouble()
                temPosicaoCelular = true
                findViewById<TextView>(R.id.txtInfoPrecisao).text =
                    String.format("Precisão atual: GPS celular (±%.1fm)", rmsCelular)
            }
        } else if (!granted) {
            aguardandoPermissaoGps = false
            Toast.makeText(this, "Permita a localização para coletar com o GPS do celular.", Toast.LENGTH_LONG).show()
        }
    }

    private fun salvarRegistroSig() {
        val obra = SessaoSIG.projetoAtivo ?: run {
            Toast.makeText(this, "Selecione uma obra antes de salvar.", Toast.LENGTH_LONG).show()
            return
        }
        val camada = GerenciadorCamadasSig.camadaAtiva ?: run {
            Toast.makeText(this, "Selecione uma camada de destino.", Toast.LENGTH_LONG).show()
            return
        }
        if (coordenadasPoligono != null && coordenadasPoligono!!.size < 3) {
            Toast.makeText(this, "O polígono precisa de pelo menos três vértices.", Toast.LENGTH_LONG).show()
            return
        }

        if (coordenadasPoligono == null && !usarGpsInterno && !temPosicaoRover) {
            Toast.makeText(this, "A coleta GNSS exige uma posição real recebida do Rover.", Toast.LENGTH_LONG).show()
            return
        }
        if (coordenadasPoligono == null && usarGpsInterno && !temPosicaoCelular) {
            Toast.makeText(this, "Aguardando a posição atual do GPS do celular.", Toast.LENGTH_LONG).show()
            obterPosicaoGpsCelular { lat, lon, alt, prec ->
                latCelular = lat
                lonCelular = lon
                altCelular = alt
                rmsCelular = prec.toDouble()
                temPosicaoCelular = true
                findViewById<TextView>(R.id.txtInfoPrecisao).text =
                    String.format("Precisão atual: GPS celular (±%.1fm)", rmsCelular)
            }
            return
        }
        val latFinalDegrees = if (usarGpsInterno) latCelular else latZenith
        val lonFinalDegrees = if (usarGpsInterno) lonCelular else lonZenith
        val altFinal = if (usarGpsInterno) altCelular else altZenith
        val rmsFinal = if (usarGpsInterno) rmsCelular else rmsZenith
        val fonte = if (usarGpsInterno) "GPS Celular" else "Rover GNSS Bluetooth"

        // CONVERSÃO MANDATÓRIA PARA UTM
        val sistema = obra.configuracaoRtk.sistema
        val utm = TransformaUTM.converterParaUtm(latFinalDegrees, lonFinalDegrees, sistema.fusoUtm, sistema.datum.name)
        val latFinal = utm.norte
        val lonFinal = utm.este

        // Identificador Principal (Pode ser o primeiro atributo se não houver código)
        val codigoAtivo = findViewById<EditText>(R.id.edtCodigoAtivo).text.toString().trim()
        val condicao = findViewById<Spinner>(R.id.spCondicaoAtivo).selectedItem.toString()
        val obs = findViewById<EditText>(R.id.edtObservacao).text.toString().trim()

        // 1. Coleta Atributos Dinâmicos
        val mapaAtributos = mutableMapOf<String, String>()
        mapaAtributos["Condicao"] = condicao
        mapaAtributos["Observacoes"] = obs

        // HERANÇA AUTOMÁTICA DE ID QUADRA
        val qid = GerenciadorCamadasFixas.detectarIdQuadraNaPosicao(latFinal, lonFinal)
        if (qid != null) {
            mapaAtributos["idquadra"] = qid
        }
        
        for ((nome, view) in camposDinamicosMap) {
            val valor = when (view) {
                is EditText -> view.text.toString()
                is Spinner -> view.selectedItem?.toString() ?: ""
                else -> ""
            }
            val atributo = camada.atributos.firstOrNull { it.nome == nome }
            if (atributo?.tipoDado == "NUMERO" && valor.isNotBlank() &&
                valor.trim().replace(',', '.').toDoubleOrNull()?.isFinite() != true) {
                (view as? EditText)?.error = "Informe um número válido."
                return
            }
            mapaAtributos[nome] = valor
        }

        val idFinal = codigoAtivo.ifBlank { System.currentTimeMillis().toString() }
        if (obra.feicoesSig.any { it.id == idFinal && it.camada == camada.nome }) {
            findViewById<EditText>(R.id.edtCodigoAtivo).error = "Identificador já utilizado nesta camada."
            return
        }

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        val novaFeicao = if (coordenadasPoligono != null) {
            FeicaoSig(
                id = idFinal,
                camada = camada.nome,
                tipoGeometria = TipoGeometria.POLIGONO,
                coordenadas = coordenadasPoligono!!,
                norte = coordenadasPoligono!![0].norte,
                este = coordenadasPoligono!![0].este,
                altitude = coordenadasPoligono!![0].alt,
                precisaoMeters = 0.0,
                fontePosicao = "Desenho Manual",
                atributos = mapaAtributos,
                timestamp = timestamp
            )
        } else {
            FeicaoSig(
                id = idFinal,
                camada = camada.nome,
                tipoGeometria = TipoGeometria.PONTO,
                norte = latFinal,
                este = lonFinal,
                altitude = altFinal,
                precisaoMeters = rmsFinal,
                fontePosicao = fonte,
                atributos = mapaAtributos,
                timestamp = timestamp
            )
        }

        obra.feicoesSig.add(novaFeicao)
        if (!GerenciadorArquivosObra.salvarObra(this, obra)) {
            obra.feicoesSig.remove(novaFeicao)
            Toast.makeText(this, "Falha ao salvar a obra. Tente novamente.", Toast.LENGTH_LONG).show()
            return
        }

        AudioFeedback.bipSucesso()
        Toast.makeText(this, "Salvo na camada ${camada.nome}!", Toast.LENGTH_SHORT).show()
        finish()
    }

    /** Atualiza a coleta com o fluxo NMEA do Rover, sem escrever no receptor. */
    private fun iniciarLeituraRover(mac: String) {
        probeRover.conectar(mac, { linha ->
            val gga = NmeaGga.interpretar(linha) ?: return@conectar
            runOnUiThread {
                latZenith = gga.latitude
                lonZenith = gga.longitude
                altZenith = gga.altitude
                temPosicaoRover = true
                usarGpsInterno = false
                findViewById<RadioGroup>(R.id.rgFonteGps).check(R.id.rbZenithRtk)
                findViewById<TextView>(R.id.txtInfoPrecisao).text = "Rover GNSS ao vivo · qualidade GGA ${gga.qualidade}"
            }
        }, { estado ->
            runOnUiThread { findViewById<TextView>(R.id.txtInfoPrecisao).text = estado }
        })
    }

    override fun onDestroy() {
        callbackGps?.let { fusedLocationClient.removeLocationUpdates(it) }
        probeRover.desconectar()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ROVER_MAC = "ROVER_MAC_COLETA"
        private const val REQUEST_GPS_PERMISSION = 101
    }
}

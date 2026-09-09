package com.example.topografia

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.Toast
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class ColetaActivity : AppCompatActivity() {

    private val points = mutableListOf<Point>()
    private lateinit var adapter: PointsAdapter
    private lateinit var locationManager: LocationManager
    private lateinit var textSummary: android.widget.TextView
    private lateinit var emptyView: android.widget.TextView

    private val locationPermissionCode = 100

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            // 1. Pegamos a Latitude e Longitude brutas em graus do sensor
            val rawLat = location.latitude
            val rawLon = location.longitude
            val altitudeZ = location.altitude // Altitude já vem em metros por padrão no Android

            // 2. Convertemos imediatamente para Coordenadas Planas UTM (Metros)
            val (norteY, esteX) = GeoUtils.latLonToUTM(rawLat, rawLon)

            // 3. Criamos o ponto com as coordenadas convertidas
            val proximoNumero = (points.size + 1).toString()
            val novoPonto = Point(
                name = proximoNumero,
                norte = norteY,     // Armazena o Norte (Y) em metros
                este = esteX,     // Armazena o Este (X) em metros
                elevation = altitudeZ,  // Altitude (Z)
                code = "GPS"           // Código identificando que veio do sensor
            )

            // Desliga o GPS para economizar bateria (recomenda-se fazer a captura sob demanda)
            locationManager.removeUpdates(this)

            // 4. Atualiza a lista e o gráfico na Interface
            points.add(novoPonto)
            adapter.notifyItemInserted(points.size - 1)
            updateSummary()
            
            Toast.makeText(
                applicationContext, 
                "Ponto $proximoNumero capturado via GPS e convertido para UTM!", 
                Toast.LENGTH_SHORT
            ).show()
        }

        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    // Launcher para selecionar um arquivo TXT existente e importar
    private val selecionarTxtLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { uri ->
                importarTxtViaUri(uri)
            }
        }
    }

    // Launcher para escolher onde guardar o arquivo TXT exportado
    private val criarTxtLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { uri ->
                exportarTxtViaUri(uri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_coleta)

        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        val recycler = findViewById<RecyclerView>(R.id.recyclerPoints)
        recycler.layoutManager = LinearLayoutManager(this)
        
        // Atualiza o Adapter para usar a exclusão que criamos
        adapter = PointsAdapter(points) { point -> confirmDeletePoint(point) }
        recycler.adapter = adapter

        textSummary = findViewById(R.id.textSummary)
        emptyView = findViewById(R.id.emptyView)
        
        val plotView = findViewById<PlotView>(R.id.plotView)
        plotView?.points = points

        val btnMap = findViewById<View>(R.id.btnMap)
        val btnExportar = findViewById<View>(R.id.btnExport)
        val btnImportar = findViewById<View>(R.id.btnImport)

        // ===== RTK SUPPORT =====
        initializeRTKUI()
        registerRTKStatusCallback()
        // =======================

        // Configura o botão de capturar (abre opções GPS/Manual)
        findViewById<View>(R.id.fabAdd).setOnClickListener { showAddOptionsDialog() }

        // Configura o botão de abrir o Mapa (PlotView)
        btnMap.setOnClickListener { openMap() }

        // Configura os disparadores do TXT
        btnExportar.setOnClickListener { dispararExportacaoTxt() }
        btnImportar.setOnClickListener { dispararImportacaoTxt() }

        // OPCIONAL: Clique longo no botão de exportar limpa a lista inteira
        btnExportar.setOnLongClickListener {
            clearAllPoints()
            true
        }

        updateSummary()
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_clear -> {
                clearAllPoints()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showAddOptionsDialog() {
        val options = arrayOf(getString(R.string.capture_gps), getString(R.string.manual_entry))
        AlertDialog.Builder(this)
            .setTitle(R.string.add_point)
            .setItems(options) { _, which ->
                if (which == 0) requestLocationAndCapture() else showAddPointDialog()
            }
            .show()
    }

    private fun requestLocationAndCapture() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                locationPermissionCode
            )
            return
        }
        captureGpsPoint()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == locationPermissionCode) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                captureGpsPoint()
            } else {
                Toast.makeText(this, R.string.permission_needed, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun captureGpsPoint() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val provider = if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            LocationManager.GPS_PROVIDER
        } else {
            LocationManager.NETWORK_PROVIDER
        }

        try {
            locationManager.requestSingleUpdate(provider, locationListener, null)
            Toast.makeText(this, "Obtendo localização...", Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(this, R.string.permission_needed, Toast.LENGTH_LONG).show()
        }
    }

    private fun showAddPointDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_point, null)
        val inputName = dialogView.findViewById<EditText>(R.id.inputPointName)
        val inputNorth = dialogView.findViewById<EditText>(R.id.inputPointNorth)
        val inputEast = dialogView.findViewById<EditText>(R.id.inputPointEast)
        val inputElevation = dialogView.findViewById<EditText>(R.id.inputPointElevation)
        val inputCode = dialogView.findViewById<EditText>(R.id.inputPointCode)

        AlertDialog.Builder(this)
            .setTitle("Adicionar Ponto Manual (PNEZD)")
            .setView(dialogView)
            .setPositiveButton("Salvar") { _, _ ->
                val name = inputName.text.toString().trim()
                val northStr = inputNorth.text.toString().trim()
                val eastStr = inputEast.text.toString().trim()
                val elevStr = inputElevation.text.toString().trim()
                val code = inputCode.text.toString().trim().uppercase(Locale.ROOT)

                val north = northStr.toDoubleOrNull()
                val east = eastStr.toDoubleOrNull()
                val elevation = elevStr.toDoubleOrNull() ?: 0.0

                if (name.isNotEmpty() && north != null && east != null) {
                    val newPoint = Point(
                        name = name,
                        norte = north,
                        este = east,
                        elevation = elevation,
                        code = if (code.isNotEmpty()) code else "PT"
                    )
                    addPoint(newPoint)
                    Toast.makeText(this, "Ponto $name adicionado!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Erro: Nome, Norte e Este são obrigatórios.", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun addPoint(point: Point) {
        points.add(point)
        adapter.notifyItemInserted(points.size - 1)
        updateSummary()
        findViewById<PlotView>(R.id.plotView)?.invalidate()
    }

    private fun confirmDeletePoint(point: Point) {
        AlertDialog.Builder(this)
            .setTitle("Excluir Ponto")
            .setMessage("Deseja realmente remover o ponto ${point.name} [${point.code}]?")
            .setPositiveButton("Sim") { _, _ ->
                // Encontra a posição do ponto na lista
                val position = points.indexOf(point)
                if (position != -1) {
                    points.removeAt(position)
                    adapter.notifyItemRemoved(position)
                    
                    // CRUCIAL: Recalcula área, perímetro e redesenha o PlotView instantaneamente
                    updateSummary()
                    findViewById<PlotView>(R.id.plotView)?.invalidate() 
                    
                    Toast.makeText(this, "Ponto removido", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Não", null)
            .show()
    }

    private fun clearAllPoints() {
        if (points.isEmpty()) return

        AlertDialog.Builder(this)
            .setTitle("Limpar Tudo")
            .setMessage("Aviso: Isso apagará todos os pontos da tela atual. Deseja continuar?")
            .setPositiveButton("Limpar") { _, _ ->
                points.clear()
                adapter.notifyDataSetChanged()
                updateSummary()
                findViewById<PlotView>(R.id.plotView)?.invalidate()
                
                Toast.makeText(this, "Levantamento reiniciado", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun updateSummary() {
        if (points.isEmpty()) {
            textSummary.text = "Nenhum ponto coletado"
            emptyView.visibility = View.VISIBLE
            return
        }

        emptyView.visibility = View.GONE

        // Executa os novos cálculos métricos do GeoUtils
        val area = GeoUtils.areaSquareMeters(points)
        val perimeter = GeoUtils.perimeterMeters(points)
        val hectares = GeoUtils.squareMetersToHectares(area)

        // Exibe o resumo formatado no padrão PNEZD
        textSummary.text = String.format(
            Locale.US,
            "%d pontos • Área: %.3f m² (%.4f ha) • Perímetro: %.3f m",
            points.size, area, hectares, perimeter
        )
    }

    private fun openMap() {
        if (points.isEmpty()) {
            Toast.makeText(this, "Adicione pontos primeiro", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = android.content.Intent(this, MapActivity::class.java)
        intent.putExtra("points", ArrayList(points))
        startActivity(intent)
    }

    /**
     * Gatilho para abrir o seletor do sistema e escolher onde guardar o TXT
     */
    private fun dispararExportacaoTxt() {
        if (points.isEmpty()) {
            Toast.makeText(this, "Nenhum ponto para exportar", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, "levantamento_${System.currentTimeMillis()}.txt")
        }
        criarTxtLauncher.launch(intent)
    }

    /**
     * EXPORTAR REAL: Escreve no ficheiro escolhido pelo usuário em segundo plano (PNEZD)
     */
    private fun exportarTxtViaUri(uri: android.net.Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val conteudo = TxtExporter.gerarConteudoPNEZD(points)
                contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(conteudo.toByteArray())
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(applicationContext, "Ficheiro guardado com sucesso!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(applicationContext, "Erro ao exportar: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /**
     * Gatilho para abrir o seletor do sistema e escolher o ficheiro TXT para ler
     */
    private fun dispararImportacaoTxt() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
        }
        selecionarTxtLauncher.launch(intent)
    }

    /**
     * IMPORTAR REAL: Processa o ficheiro selecionado em segundo plano de forma assíncrona
     */
    private fun importarTxtViaUri(uri: android.net.Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            val pontosImportados = mutableListOf<Point>()
            try {
                contentResolver.openInputStream(uri)?.use { inputStream ->
                    inputStream.bufferedReader().use { reader ->
                        var linha = reader.readLine()

                        while (linha != null) {
                            val linhaPulita = linha.trim()
                            if (linhaPulita.isEmpty()) {
                                linha = reader.readLine()
                                continue
                            }

                            // Deteta tabs ou qualquer quantidade de espaços
                            val partes = linhaPulita.split("\\s+".toRegex())

                            if (partes.size >= 4) {
                                val numPonto = partes[0]
                                val norteY = partes[1].toDoubleOrNull()
                                val esteX = partes[2].toDoubleOrNull()
                                val altitudeZ = partes[3].toDoubleOrNull()
                                val codigoFeicao = if (partes.size >= 5) partes[4] else "PT"

                                if (norteY != null && esteX != null && altitudeZ != null) {
                                    pontosImportados.add(
                                        Point(
                                            name = numPonto,
                                            norte = norteY,
                                            este = esteX,
                                            elevation = altitudeZ,
                                            code = codigoFeicao
                                        )
                                    )
                                }
                            }
                            linha = reader.readLine()
                        }
                    }
                }

                withContext(Dispatchers.Main) {
                    if (pontosImportados.isNotEmpty()) {
                        points.addAll(pontosImportados)
                        adapter.notifyDataSetChanged()
                        updateSummary()
                        findViewById<PlotView>(R.id.plotView)?.invalidate()
                        Toast.makeText(applicationContext, "${pontosImportados.size} pontos importados!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(applicationContext, "Nenhum dado topográfico válido no arquivo.", Toast.LENGTH_LONG).show()
                    }
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(applicationContext, "Erro na leitura: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // ===== RTK METHODS =====
    
    private var currentRTKStatus: ZenithBluetoothManager.RTKStatus? = null
    
    private fun initializeRTKUI() {
        // Views de status RTK
        findViewById<android.widget.ImageView>(R.id.rtkStatusIcon)
        findViewById<android.widget.TextView>(R.id.rtkStatusText)
        findViewById<android.widget.TextView>(R.id.rtkConvergencePercent)
        findViewById<android.widget.TextView>(R.id.rtkSatelliteCount)
        findViewById<android.widget.TextView>(R.id.rtkAccuracyH)
        findViewById<android.widget.TextView>(R.id.rtkAccuracyV)
        findViewById<android.widget.TextView>(R.id.rtkSignalStrength)
        findViewById<android.widget.ProgressBar>(R.id.rtkConvergenceProgress)
        
        // Update inicial
        updateRTKUI(null)
    }
    
    private fun registerRTKStatusCallback() {
        // Callback opcional de status RTK
    }
    
    private fun updateRTKUI(status: ZenithBluetoothManager.RTKStatus?) {
        if (status == null) {
            val statusText = findViewById<android.widget.TextView>(R.id.rtkStatusText)
            statusText.text = "Aguardando RTK FIX..."
            statusText.setTextColor(android.graphics.Color.GRAY)
            return
        }
        
        val statusText = findViewById<android.widget.TextView>(R.id.rtkStatusText)
        val statusIcon = findViewById<android.widget.ImageView>(R.id.rtkStatusIcon)
        val convergencePercent = findViewById<android.widget.TextView>(R.id.rtkConvergencePercent)
        val satCount = findViewById<android.widget.TextView>(R.id.rtkSatelliteCount)
        val accH = findViewById<android.widget.TextView>(R.id.rtkAccuracyH)
        val accV = findViewById<android.widget.TextView>(R.id.rtkAccuracyV)
        val signalStr = findViewById<android.widget.TextView>(R.id.rtkSignalStrength)
        val progress = findViewById<android.widget.ProgressBar>(R.id.rtkConvergenceProgress)
        
        // Atualizar status texto e cores
        statusText.text = status.statusRtk
        when {
            status.ehRTKFix -> {
                statusText.setTextColor(android.graphics.Color.GREEN)
                statusIcon.setImageResource(android.R.drawable.ic_dialog_info)
                statusIcon.setColorFilter(android.graphics.Color.GREEN)
            }
            status.qualidade == 5 -> {  // RTK FLOAT
                statusText.setTextColor(android.graphics.Color.YELLOW)
                statusIcon.setColorFilter(android.graphics.Color.YELLOW)
            }
            else -> {
                statusText.setTextColor(android.graphics.Color.GRAY)
                statusIcon.setColorFilter(android.graphics.Color.GRAY)
            }
        }
        
        // Atualizar dados
        convergencePercent.text = "${status.timestamp}%"
        satCount.text = "${status.satCount}"
        accH.text = status.precisaoH?.let { String.format("%.2f cm", it * 100) } ?: "--"
        accV.text = status.precisaoV?.let { String.format("%.2f cm", it * 100) } ?: "--"
        signalStr.text = if (status.forcaSinal > 0) "${status.forcaSinal} dBm" else "--"
        
        // Progresso de convergência
        progress.progress = status.precisaoH?.let { minOf((it * 1000).toInt(), 100) } ?: 0
    }
    
    private fun showRTKFixNotification() {
        Toast.makeText(
            this,
            "✅ RTK FIX OBTIDO! Pronto para coleta",
            Toast.LENGTH_LONG
        ).show()
        
        // Tocar som (opcional)
        // soundPool?.play(soundId, 1f, 1f, 1, 0, 1f)
    }
}

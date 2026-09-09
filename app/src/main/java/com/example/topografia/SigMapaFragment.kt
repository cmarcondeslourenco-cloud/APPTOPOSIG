package com.example.topografia

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.Circle
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.Polygon
import com.google.android.gms.maps.model.PolygonOptions
import com.google.android.gms.maps.model.Polyline
import com.google.android.gms.maps.model.PolylineOptions
import com.google.android.gms.maps.model.TileOverlay
import com.google.android.gms.maps.model.TileOverlayOptions
import com.google.maps.android.heatmaps.HeatmapTileProvider
import androidx.core.graphics.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.preference.PreferenceManager
import com.example.topografia.assistente.ComandoVozColeta
import com.example.topografia.assistente.InterpretadorComandoVozColeta
import java.util.Locale

class SigMapaFragment : Fragment(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var roverMarker: Marker? = null
    private val zenithBluetoothManager = ZenithBluetoothManager()
    
    private var latZenith: Double = 0.0
    private var lonZenith: Double = 0.0
    private var altZenith: Double = 0.0
    private var statusZenith: String = "Desconectado"
    private var usarGpsInterno: Boolean = true
    private var jobRover: Job? = null
    private var uriPendente: Uri? = null
    private var focoPendenteImportacao = false
    private var reconhecedorVozColeta: SpeechRecognizer? = null
    private var vozColeta: TextToSpeech? = null
    private var vozColetaPronta = false
    private var comandoVozColetaPendente = false

    // Posição GPS Interno
    private var latGpsInterno: Double = 0.0
    private var lonGpsInterno: Double = 0.0
    private var altGpsInterno: Double = 0.0

    // Lógica de Desenho de Polígono
    private var modoDesenhoAtivo = false
    private var pontosSelecionados = mutableListOf<Coordenada>()
    private var polylineDesenho: Polyline? = null

    // Unificado: Itens que dependem de filtros de posição/id
    private val overlaysCamadasDinamicas = mutableListOf<Any>()
    private val marcadoresPontosMapa = mutableListOf<Marker>()
    private var lastReloadCenter: LatLng? = null
    private var lastReloadZoom: Float = -1f
    private val RELOAD_MIN_DISTANCE_METERS = 40.0 // Aumentado para 40m
    private val RELOAD_MIN_ZOOM_DELTA = 0.5f // Aumentado para 0.5
    private var receiverCamadasIndexadas: android.content.BroadcastReceiver? = null

    // Otimização de Performance
    private var visualRadiusCircle: Circle? = null
    private var drawingJob: Job? = null
    
    // Modo Quadra Inteligente
    private var modoQuadraAtivo = false
    private var activeQuadraId: String? = null
    private var lastAlertedQuadraId: String? = null
    private val DETECTION_MARGIN_METERS = 10.0

    // Mapa de Calor
    private var heatmapOverlay: TileOverlay? = null
    private var modoHeatmapAtivo = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        parentFragmentManager.setFragmentResultListener(CHAVE_FOCAR_PONTOS_IMPORTADOS, this) { _, _ ->
            focoPendenteImportacao = true
            focarPontosImportados()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_sig_mapa, container, false)
        val safeContext = context ?: return view
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(safeContext)
        atualizarStatusReceptorNaTela()
        
        val mapFragment = childFragmentManager.findFragmentById(R.id.mapaSig) as SupportMapFragment
        mapFragment.getMapAsync(this)

        view.findViewById<View>(R.id.fabMapType)?.setOnClickListener { alternarModoMapa() }
        view.findViewById<View>(R.id.fabCenterRover)?.setOnClickListener {
            centralizarNoUsuario()
        }
        view.findViewById<View>(R.id.fabSettings)?.setOnClickListener {
            try {
                startActivity(android.content.Intent(requireContext(), SettingsActivity::class.java))
            } catch (e: Exception) {
                Toast.makeText(context, "Erro ao abrir configurações: ${e.message}", Toast.LENGTH_SHORT).show()
                e.printStackTrace()
            }
        }

        view.findViewById<RadioGroup>(R.id.rgFontePosicao)?.setOnCheckedChangeListener { _, checkedId ->
            usarGpsInterno = (checkedId == R.id.rbGpsInterno)
            if (usarGpsInterno) {
                pararEscutaRover()
                iniciarGpsInterno()
            } else {
                iniciarEscutaRover()
            }
        }

        view.findViewById<Button>(R.id.btnColetarAtributoSig)?.setOnClickListener {
            val obra = SessaoSIG.projetoAtivo
            val camadaAtiva = GerenciadorCamadasSig.camadaAtiva
            
            if (obra == null) {
                Toast.makeText(context, "Selecione um projeto primeiro!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (camadaAtiva == null) {
                Toast.makeText(context, "Selecione uma camada ativa no menu ⚙️ Camadas!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val posGps = LatLng(latGpsInterno, lonGpsInterno)
            if (latGpsInterno == 0.0) {
                Toast.makeText(context, "Aguardando sinal GPS do celular...", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            GerenciadorColetaSig.executarColetaDadoSig(
                context = requireContext(),
                camadaAtiva = camadaAtiva, 
                localizacaoGps = posGps,
                onDadoSigSalvo = { entidade ->
                    obra.entidadesSig.add(entidade)
                    GerenciadorDados.salvarObra(requireContext(), obra)
                    refreshMapa()
                }
            )
        }
        
        view.findViewById<Button>(R.id.btnVerTabelaAtributos)?.setOnClickListener {
            if (SessaoSIG.projetoAtivo == null) {
                Toast.makeText(context, "Selecione um projeto primeiro!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            startActivity(Intent(context, PlanilhaSigActivity::class.java))
        }

        // BOTÕES DE POLÍGONO E CAMADAS
        val btnAtivar = view.findViewById<Button>(R.id.btnAtivarDesenhoPoligono)
        val btnConfigCamadas = view.findViewById<Button>(R.id.btnConfigCamadas)
        val layoutControle = view.findViewById<View>(R.id.layoutControleDesenho)
        val layoutFerramentas = view.findViewById<View>(R.id.layoutFerramentasMapa)
        val btnMaisFerramentas = view.findViewById<View>(R.id.btnMaisFerramentasMapa)
        val btnCancelar = view.findViewById<Button>(R.id.btnCancelarDesenho)
        val btnProximo = view.findViewById<Button>(R.id.btnProximoPoligono)

        btnMaisFerramentas?.setOnClickListener {
            val abrir = layoutFerramentas?.visibility != View.VISIBLE
            layoutFerramentas?.visibility = if (abrir) View.VISIBLE else View.GONE
            btnMaisFerramentas.contentDescription = if (abrir) {
                "Ocultar ferramentas adicionais do mapa"
            } else {
                "Abrir mais ferramentas do mapa"
            }
        }

        btnAtivar?.setOnClickListener {
            if (SessaoSIG.projetoAtivo == null) {
                Toast.makeText(context, "Selecione um projeto primeiro!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            modoDesenhoAtivo = true
            pontosSelecionados.clear()
            btnAtivar?.visibility = View.GONE
            btnConfigCamadas?.visibility = View.GONE
            layoutControle?.visibility = View.VISIBLE
            Toast.makeText(context, "Clique nos pontos do mapa para formar o polígono.", Toast.LENGTH_LONG).show()
        }

        btnConfigCamadas?.setOnClickListener {
            abrirMenuConfigCamadas()
        }

        btnCancelar?.setOnClickListener {
            encerrarModoDesenho()
            btnAtivar?.visibility = View.VISIBLE
            btnConfigCamadas?.visibility = View.VISIBLE
            layoutControle?.visibility = View.GONE
        }

        btnProximo?.setOnClickListener {
            if (pontosSelecionados.size < 3) {
                Toast.makeText(context, "Selecione pelo menos 3 pontos!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val intent = Intent(context, ColetaSigActivity::class.java).apply {
                putExtra("PONTOS_POLIGONO", ArrayList(pontosSelecionados))
            }
            startActivity(intent)
            encerrarModoDesenho()
            btnAtivar?.visibility = View.VISIBLE
            btnConfigCamadas?.visibility = View.VISIBLE
            layoutControle?.visibility = View.GONE
        }

        view.findViewById<View>(R.id.btnVoltarSigFragment)?.setOnClickListener {
            activity?.finish()
        }

        view.findViewById<Button>(R.id.btnAlternarPainelColeta)?.setOnClickListener {
            val painel = view.findViewById<View>(R.id.panelAtributos)
            val visivel = painel?.visibility == View.VISIBLE
            painel?.visibility = if (visivel) View.GONE else View.VISIBLE
            if (!visivel) {
                configurarPainelColetaMapa(view)
                // Fecha o menu de ferramentas para não obstruir
                view.findViewById<View>(R.id.layoutFerramentasMapa)?.visibility = View.GONE
            }
        }

        setupRadiusControls(view)
        setupModoQuadra(view)
        setupHeatmap(view)

        return view
    }

    private fun configurarPainelColetaMapa(view: View) {
        val numero = view.findViewById<TextView>(R.id.txtNumeroPontoMapa)
        val altura = view.findViewById<EditText>(R.id.edtAlturaBastaoMapa)
        val codigo = view.findViewById<AutoCompleteTextView>(R.id.edtCodigoMapa)
        val obra = SessaoSIG.projetoAtivo
        numero.text = obra?.let { "P${it.proximoNumeroPontoColetado()}" } ?: "P—"
        val codigos = obra?.let {
            (it.pontosColetados.asReversed().map(PontoColetado::codigo) +
                it.pontos.asReversed().map(Point::code) +
                GerenciadorDados.obterBibliotecaCodigos(requireContext())).distinct().take(20)
        }.orEmpty()
        codigo.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, codigos))
        codigo.setOnClickListener { codigo.showDropDown() }
        val botaoColetar = view.findViewById<Button>(R.id.btnColetarFeicaoSig)
        botaoColetar.setOnClickListener {
            val ativa = SessaoSIG.projetoAtivo
            if (ativa == null) {
                Toast.makeText(context, "Selecione um projeto primeiro!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            startActivity(Intent(requireContext(), ColetaDadosActivity::class.java)
                .putExtra(ColetaDadosActivity.EXTRA_OBRA_ID, ativa.id)
                .putExtra(ColetaDadosActivity.EXTRA_ROVER_MAC, ativa.configuracaoRtk.receptorRover?.macBluetooth)
                .putExtra(ColetaDadosActivity.EXTRA_CODIGO_PRE_PREENCHIDO, codigo.text.toString().trim())
                .putExtra(ColetaDadosActivity.EXTRA_ALTURA_BASTAO_PRE_PREENCHIDA, altura.text.toString().trim()))
        }
        view.findViewById<Button>(R.id.btnComandoVozColeta).setOnClickListener {
            iniciarComandoVozColeta(altura, codigo, botaoColetar)
        }
        inicializarRespostaVozColeta()
    }

    private fun inicializarRespostaVozColeta() {
        if (vozColeta != null) return
        vozColeta = TextToSpeech(requireContext().applicationContext) { status ->
            vozColetaPronta = status == TextToSpeech.SUCCESS
            if (vozColetaPronta) vozColeta?.language = Locale("pt", "BR")
        }
    }

    private fun iniciarComandoVozColeta(altura: EditText, codigo: AutoCompleteTextView, botaoColetar: Button) {
        if (!SpeechRecognizer.isRecognitionAvailable(requireContext())) {
            responderVozColeta("Reconhecimento por voz indisponível neste aparelho.")
            return
        }
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            comandoVozColetaPendente = true
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUISICAO_MICROFONE_COLETA)
            return
        }
        comandoVozColetaPendente = false
        val escuta = reconhecedorVozColeta ?: SpeechRecognizer.createSpeechRecognizer(requireContext()).also { criado ->
            reconhecedorVozColeta = criado
            criado.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = responderVozColeta("Ouvindo comando de coleta.")
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onResults(results: Bundle?) {
                    val frase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
                    if (frase.isNullOrBlank()) responderVozColeta("Não entendi o comando de coleta.")
                    else aplicarComandoVozColeta(frase, altura, codigo, botaoColetar)
                }
                override fun onError(error: Int) {
                    val mensagem = when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permissão de microfone não concedida."
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Não entendi o comando de coleta."
                        else -> "Não foi possível ouvir o comando agora."
                    }
                    responderVozColeta(mensagem)
                }
            })
        }
        escuta.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Diga altura, código ou coletar o ponto.")
        })
    }

    private fun aplicarComandoVozColeta(frase: String, altura: EditText, codigo: AutoCompleteTextView, botaoColetar: Button) {
        when (val comando = InterpretadorComandoVozColeta.interpretar(frase)) {
            is ComandoVozColeta.DefinirAltura -> {
                altura.setText(comando.metrosFormatados)
                altura.setSelection(comando.metrosFormatados.length)
                responderVozColeta("Altura do bastão ajustada para ${comando.metrosFormatados.replace('.', ',')} metros.")
            }
            is ComandoVozColeta.DefinirCodigo -> {
                codigo.setText(comando.codigo, false)
                responderVozColeta("Código alterado para ${comando.codigo}.")
            }
            ComandoVozColeta.ColetarPonto -> {
                if (SessaoSIG.projetoAtivo == null) responderVozColeta("Selecione um projeto antes de coletar o ponto.")
                else {
                    responderVozColeta("Abrindo a coleta do ponto.")
                    botaoColetar.performClick()
                }
            }
            null -> responderVozColeta("Comando não reconhecido. Diga altura, código ou coletar o ponto.")
        }
    }

    private fun responderVozColeta(mensagem: String) {
        if (!isAdded) return
        Toast.makeText(requireContext(), mensagem, Toast.LENGTH_SHORT).show()
        if (vozColetaPronta) vozColeta?.speak(mensagem, TextToSpeech.QUEUE_FLUSH, null, "COMANDO_COLETA")
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUISICAO_MICROFONE_COLETA) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                if (comandoVozColetaPendente) view?.let { tela ->
                    iniciarComandoVozColeta(tela.findViewById(R.id.edtAlturaBastaoMapa), tela.findViewById(R.id.edtCodigoMapa), tela.findViewById(R.id.btnColetarFeicaoSig))
                }
            } else {
                responderVozColeta("Permissão de microfone não concedida.")
            }
            comandoVozColetaPendente = false
        }
    }

    private fun atualizarStatusReceptorNaTela() {
        val indicador = view?.findViewById<TextView>(R.id.txtStatusReceptorMapa) ?: return
        val status = statusZenith.trim().uppercase(Locale.ROOT)
        val (texto, cor) = when {
            status.contains("RTK FIX") || status == "FIX" -> "RECEPTOR · RTK FIXO" to R.color.status_success
            status.contains("FLOAT") -> "RECEPTOR · RTK FLUTUANTE" to R.color.status_attention
            status.contains("AUTONOM") || status.contains("GPS") -> "RECEPTOR · AUTÔNOMO" to R.color.status_info
            else -> "RECEPTOR · SEM LEITURA" to R.color.text_secondary
        }
        indicador.text = texto
        if (isAdded) indicador.setTextColor(ContextCompat.getColor(requireContext(), cor))
    }

    private fun setupHeatmap(view: View) {
        val btn = view.findViewById<Button>(R.id.btnToggleHeatmap)
        btn?.setOnClickListener {
            AudioFeedback.bipClick()
            modoHeatmapAtivo = !modoHeatmapAtivo
            btn.text = if (modoHeatmapAtivo) "🔥 Calor ON" else "🔥 Calor OFF"
            btn.setBackgroundColor(if (modoHeatmapAtivo) Color.parseColor("#EF4444") else Color.parseColor("#475569"))
            atualizarHeatmap()
        }
    }

    private fun atualizarHeatmap() {
        if (!::mMap.isInitialized) return
        
        heatmapOverlay?.remove()
        heatmapOverlay = null

        if (!modoHeatmapAtivo) return

        val obra = SessaoSIG.projetoAtivo ?: return
        val listaLatLng = mutableListOf<LatLng>()

        // Pontos podem ser UTM; nunca usar N/E diretamente como latitude/longitude.
        obra.pontos.forEach { ponto ->
            CoordenadasMapaObra.paraGeografica(obra, ponto.norte, ponto.este)?.let {
                listaLatLng.add(LatLng(it.latitude, it.longitude))
            }
        }
        obra.pontosColetados.forEach { ponto ->
            CoordenadasMapaObra.paraGeografica(obra, ponto.norte, ponto.este)?.let {
                listaLatLng.add(LatLng(it.latitude, it.longitude))
            }
        }
        
        if (listaLatLng.isEmpty()) {
            Toast.makeText(context, "Sem dados para gerar mapa de calor.", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val provider = HeatmapTileProvider.Builder()
                .data(listaLatLng)
                .radius(30) // Raio da mancha em pixels
                .opacity(0.7)
                .build()
            
            heatmapOverlay = mMap.addTileOverlay(TileOverlayOptions().tileProvider(provider))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setupModoQuadra(view: View) {
        val btn = view.findViewById<Button>(R.id.btnToggleModoQuadra)
        btn?.setOnClickListener {
            AudioFeedback.bipClick()
            modoQuadraAtivo = !modoQuadraAtivo
            btn.text = if (modoQuadraAtivo) "🏢 Quadra ON" else "🏢 Quadra OFF"
            btn.setBackgroundColor(if (modoQuadraAtivo) Color.parseColor("#10B981") else Color.parseColor("#475569"))
            desenharCamadasFixas()
        }
    }

    private fun setupRadiusControls(view: View) {
        val btnPlus = view.findViewById<Button>(R.id.btnRaioPlus)
        val btnMinus = view.findViewById<Button>(R.id.btnRaioMinus)
        val txtRaio = view.findViewById<TextView>(R.id.txtRaioAtual)
        val prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())

        val updateUi = {
            val r = try {
                prefs.getString("pref_filter_radius_meters", "100")?.replace(',', '.')?.toDoubleOrNull()?.toInt()?.coerceIn(1, 100000) ?: 100
            } catch (e: Exception) { 100 }
            txtRaio?.text = "${r}m"
            
            // Atualiza círculo visual imediatamente na Main
            updateVisualRadiusCircle(
                roverMarker?.position ?: LatLng(latZenith, lonZenith), 
                r.toDouble()
            )
            
            desenharCamadasFixas()
        }

        btnPlus?.setOnClickListener {
            AudioFeedback.bipClick()
            val current = try {
                prefs.getString("pref_filter_radius_meters", "100")?.replace(',', '.')?.toDoubleOrNull()?.toInt()?.coerceIn(1, 100000) ?: 100
            } catch (e: Exception) { 100 }
            val next = (current + 50).coerceAtMost(2000)
            prefs.edit().putString("pref_filter_radius_meters", next.toString()).apply()
            updateUi()
        }
        
        btnPlus?.setOnLongClickListener {
            AudioFeedback.bipClick()
            val current = try {
                prefs.getString("pref_filter_radius_meters", "100")?.replace(',', '.')?.toDoubleOrNull()?.toInt()?.coerceIn(1, 100000) ?: 100
            } catch (e: Exception) { 100 }
            val next = (current + 250).coerceAtMost(2000)
            prefs.edit().putString("pref_filter_radius_meters", next.toString()).apply()
            updateUi()
            true
        }

        btnMinus?.setOnClickListener {
            AudioFeedback.bipClick()
            val current = try {
                prefs.getString("pref_filter_radius_meters", "100")?.replace(',', '.')?.toDoubleOrNull()?.toInt()?.coerceIn(1, 100000) ?: 100
            } catch (e: Exception) { 100 }
            val next = (current - 50).coerceAtLeast(50)
            prefs.edit().putString("pref_filter_radius_meters", next.toString()).apply()
            updateUi()
        }
        
        btnMinus?.setOnLongClickListener {
            AudioFeedback.bipClick()
            val current = try {
                prefs.getString("pref_filter_radius_meters", "100")?.replace(',', '.')?.toDoubleOrNull()?.toInt()?.coerceIn(1, 100000) ?: 100
            } catch (e: Exception) { 100 }
            val next = (current - 250).coerceAtLeast(50)
            prefs.edit().putString("pref_filter_radius_meters", next.toString()).apply()
            updateUi()
            true
        }

        txtRaio?.setOnLongClickListener {
            AudioFeedback.bipClick()
            prefs.edit().putString("pref_filter_radius_meters", "100").apply()
            updateUi()
            true
        }

        updateUi()
    }

    private fun updateVisualRadiusCircle(centro: LatLng, raioMeters: Double) {
        if (!::mMap.isInitialized) return
        
        visualRadiusCircle?.remove()
        visualRadiusCircle = mMap.addCircle(
            CircleOptions()
                .center(centro)
                .radius(raioMeters)
                .strokeColor(Color.argb(100, 56, 189, 248)) // Blue light
                .fillColor(Color.argb(20, 56, 189, 248))
                .strokeWidth(2f)
        )
    }

    private fun abrirMenuConfigCamadas() {
        GerenciadorCamadasDialog.exibirDialogCamadas(
            context = requireContext(),
            activeQuadraId = if (modoQuadraAtivo) activeQuadraId else null,
            onCamadaAtivaAlterada = { camada ->
                // Opcional: atualizar UI se houver indicador de camada ativa na tela principal
            },
            onAtualizarMapa = {
                refreshMapa()
            },
            onImportarArquivo = {
                // Abre o seletor de arquivos (precisa comunicar com a Activity)
                (activity as? SigActivity)?.solicitarImportacao()
            }
        )
    }

    private fun encerrarModoDesenho() {
        modoDesenhoAtivo = false
        pontosSelecionados.clear()
        polylineDesenho?.remove()
        polylineDesenho = null
    }

    private fun centralizarNoUsuario() {
        if (!::mMap.isInitialized) return
        
        // Prioridade 1: Posição GNSS Ativa (Zenith)
        if (latZenith != 0.0 && lonZenith != 0.0) {
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(latZenith, lonZenith), 19f))
            return
        }

        // Prioridade 2: GPS Interno do Celular
        if (latGpsInterno != 0.0 && lonGpsInterno != 0.0) {
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(latGpsInterno, lonGpsInterno), 18f))
        } else {
            // Tenta obter a última localização conhecida se as variáveis ainda estiverem zeradas
            if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                    loc?.let { mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 17f)) }
                        ?: Toast.makeText(context, "Aguardando sinal GPS...", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        mMap.mapType = GoogleMap.MAP_TYPE_HYBRID
        try {
            mMap.setMapStyle(MapStyleOptions.loadRawResourceStyle(requireContext(), R.raw.map_dark_style))
            mMap.uiSettings.isZoomControlsEnabled = true
            mMap.uiSettings.isMyLocationButtonEnabled = true

            if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                mMap.isMyLocationEnabled = true
                mMap.uiSettings.isMyLocationButtonEnabled = false // Usamos nosso FAB personalizado

                // Centralização inicial automática na abertura do mapa
                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                    loc?.let {
                        if (SessaoSIG.projetoAtivo?.feicoesSig?.isEmpty() == true) {
                            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 16f))
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            mMap.setOnMarkerClickListener { marker ->
            if (modoDesenhoAtivo) {
                // Ao digitalizar, convertemos a posição do clique (LatLng) para UTM imediatamente
                val obraAtiva = SessaoSIG.projetoAtivo
                val coord = if (obraAtiva != null) {
                    val s = obraAtiva.configuracaoRtk.sistema
                    val utm = TransformaUTM.converterParaUtm(marker.position.latitude, marker.position.longitude, s.fusoUtm, s.datum.name)
                    Coordenada(utm.norte, utm.este, 0.0)
                } else {
                    Coordenada(marker.position.latitude, marker.position.longitude, 0.0)
                }
                
                if (!pontosSelecionados.contains(coord)) {
                    pontosSelecionados.add(coord)
                    atualizarLinhaDesenho()
                    Toast.makeText(context, "Ponto ${pontosSelecionados.size} selecionado", Toast.LENGTH_SHORT).show()
                }
                true 
            } else {
                when (val tag = marker.tag) {
                    is EntidadeSig -> {
                        // Verifica bloqueio da camada
                        val camada = GerenciadorCamadasSig.listaCamadas.find { it.id == tag.camadaId }
                        if (camada?.bloqueada == true) {
                            Toast.makeText(context, "Camada '${camada.nome}' bloqueada para edição.", Toast.LENGTH_SHORT).show()
                        } else {
                            AtributosDialog.exibirAtributos(requireContext(), tag)
                        }
                        true
                    }
                    is PontoColetado -> {
                        AtributosDialog.exibirAtributosPontoColetado(requireContext(), tag)
                        true
                    }
                    is Point -> {
                        AtributosDialog.exibirAtributosPoint(requireContext(), tag)
                        true
                    }
                    else -> false
                }
            }
        }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            mMap.setOnPolygonClickListener { polygon ->
                val entidade = polygon.tag as? EntidadeSig
                if (entidade != null) {
                    val camada = GerenciadorCamadasSig.listaCamadas.find { it.id == entidade.camadaId }
                    if (camada?.bloqueada == true) {
                        Toast.makeText(context, "Camada '${camada.nome}' bloqueada.", Toast.LENGTH_SHORT).show()
                    } else {
                        AtributosDialog.exibirAtributos(requireContext(), entidade)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            mMap.setOnPolylineClickListener { polyline ->
                val entidade = polyline.tag as? EntidadeSig
                if (entidade != null) {
                    val camada = GerenciadorCamadasSig.listaCamadas.find { it.id == entidade.camadaId }
                    if (camada?.bloqueada == true) {
                        Toast.makeText(context, "Camada '${camada.nome}' bloqueada.", Toast.LENGTH_SHORT).show()
                    } else {
                        AtributosDialog.exibirAtributos(requireContext(), entidade)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Redesenha só as camadas fixas a cada movimento de câmera (pan/zoom),
        // e ajusta a legenda dos pontos do mapa conforme o zoom para evitar poluição visual.
        try {
            mMap.setOnCameraIdleListener {
                atualizarLegendasPontosMapa()
                desenharCamadasFixas()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            // Se já tivermos uma posição central de projeto, move para lá
            val obra = SessaoSIG.projetoAtivo
            if (obra != null && obra.feicoesSig.isNotEmpty()) {
                val last = obra.feicoesSig.last()
                CoordenadasMapaObra.paraGeografica(obra, last.norte, last.este)?.let { g ->
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(g.latitude, g.longitude), 17f))
                }
            } else {
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(-25.4295, -49.2730), 16f))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            if (usarGpsInterno) {
                iniciarGpsInterno()
            } else {
                iniciarEscutaRover()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            carregarMarcadoresSessao()
            if (focoPendenteImportacao) focarPontosImportados()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Pre-indexar camadas fixas visíveis em background para evitar travamentos
        try {
            val camadasFixasVisiveis = GerenciadorCamadasSig.listaCamadas.filter { it.ehFixaDoApp && it.visivel }
            for (c in camadasFixasVisiveis) GerenciadorCamadasFixas.preIndexarCamada(requireContext(), c.id)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Registra receiver para atualizar mapa quando indexação terminar
        try {
            val filter = android.content.IntentFilter(GerenciadorCamadasFixas.ACTION_CAMADAS_INDEXADAS)
            receiverCamadasIndexadas = object : android.content.BroadcastReceiver() {
                override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
                    if (isAdded && ::mMap.isInitialized) desenharCamadasFixas()
                }
            }
            activity?.let { 
                ContextCompat.registerReceiver(it, receiverCamadasIndexadas, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Processa URI que chegou antes do mapa estar pronto (via Activity ou interna)
        val pendente = uriPendente ?: SigActivity.uriArquivoPendente
        pendente?.let {
            carregarCamada(it)
            uriPendente = null
            SigActivity.uriArquivoPendente = null
        }
    }

    private fun atualizarLinhaDesenho() {
        polylineDesenho?.remove()
        val obra = SessaoSIG.projetoAtivo
        val latLngs = pontosSelecionados.mapNotNull { 
            if (obra != null) {
                CoordenadasMapaObra.paraGeografica(obra, it.norte, it.este)?.let { g -> LatLng(g.latitude, g.longitude) }
            } else {
                LatLng(it.norte, it.este)
            }
        }.toMutableList()
        if (latLngs.size >= 3) {
            latLngs.add(latLngs[0]) // Fecha visualmente o polígono
        }
        polylineDesenho = mMap.addPolyline(PolylineOptions()
            .addAll(latLngs)
            .color(Color.YELLOW)
            .width(8f))
    }

    private fun atualizarLegendasPontosMapa() {
        if (!::mMap.isInitialized) return
        val zoom = mMap.cameraPosition.zoom
        val mostrarDetalhes = zoom >= 17f

        marcadoresPontosMapa.forEach { marker ->
            val tag = marker.tag
            val rotuloPonto = when (tag) {
                is Point -> "P${tag.name}"
                is PontoColetado -> "P${tag.numeroPonto}"
                is BaseObraRtk -> "P${tag.nomePonto}"
                else -> marker.title ?: ""
            }
            val codigo = when (tag) {
                is Point -> tag.code.ifBlank { "SEM CÓDIGO" }
                is PontoColetado -> tag.codigo.ifBlank { "SEM CÓDIGO" }
                is BaseObraRtk -> tag.codigo.ifBlank { "SEM CÓDIGO" }
                else -> ""
            }
            val z = when (tag) {
                is Point -> String.format(Locale.US, "%.3f", tag.elevation)
                is PontoColetado -> String.format(Locale.US, "%.3f", tag.altitude)
                is BaseObraRtk -> String.format(Locale.US, "%.3f", tag.utm?.altitude ?: 0.0)
                else -> ""
            }

            marker.title = if (mostrarDetalhes && rotuloPonto.isNotBlank()) "$rotuloPonto · $codigo" else rotuloPonto
            marker.snippet = if (mostrarDetalhes && z.isNotBlank()) "Z: $z" else ""
        }
    }

    private fun registrarMarcadorPonto(marker: Marker?) {
        marker ?: return
        if (!marcadoresPontosMapa.contains(marker)) {
            marcadoresPontosMapa.add(marker)
        }
        atualizarLegendasPontosMapa()
    }

    private fun carregarMarcadoresSessao() {
        if (!::mMap.isInitialized) return
        mMap.clear() // Limpa tudo para recarregar do projeto ativo
        roverMarker = null // Força recriação do marcador do rover
        marcadoresPontosMapa.clear()
        
        val obra = SessaoSIG.projetoAtivo ?: return

        // Pontos de levantamento podem estar em UTM ou em graus legados. A
        // conversão usa sempre o SRC registrado na própria obra.
        for (p in obra.pontos) {
            val geograficas = CoordenadasMapaObra.paraGeografica(obra, p.norte, p.este) ?: continue
            val marker = mMap.addMarker(MarkerOptions()
                .position(LatLng(geograficas.latitude, geograficas.longitude))
                .title("P${p.name}")
                .snippet("${p.code.ifBlank { "SEM CÓDIGO" }} · Z: ${String.format(Locale.US, "%.3f", p.elevation)}")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)))
            marker?.tag = p
            registrarMarcadorPonto(marker)
        }

        // 1.1 Carrega Pontos Coletados (Manuais/Novos)
        for (pc in obra.pontosColetados) {
            val geograficas = CoordenadasMapaObra.paraGeografica(obra, pc.norte, pc.este) ?: continue
            val marker = DesenhadorMapa.plotarPontoSimples(mMap, pc, LatLng(geograficas.latitude, geograficas.longitude))
            registrarMarcadorPonto(marker)
        }

        // Bases geodésicas da obra também são referências cartográficas.
        // Não usam N/E como latitude/longitude: a conversão respeita o SRC da obra.
        obra.configuracaoRtk.bases.forEach { base ->
            val coordenada = base.utm ?: return@forEach
            val geograficas = CoordenadasMapaObra.paraGeografica(obra, coordenada.norte, coordenada.este)
                ?: return@forEach
            val marker = mMap.addMarker(
                MarkerOptions()
                    .position(LatLng(geograficas.latitude, geograficas.longitude))
                    .title("P${base.nomePonto}")
                    .snippet("${base.codigo.ifBlank { "SEM CÓDIGO" }} · Z: ${String.format(Locale.US, "%.3f", coordenada.altitude)}")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE))
            )
            marker?.tag = base
            registrarMarcadorPonto(marker)
        }

        // 2. Carrega Feições SIG
        for (f in obra.feicoesSig) {
            val geograficas = CoordenadasMapaObra.paraGeografica(obra, f.norte, f.este) ?: continue
            
            if (f.tipoGeometria == TipoGeometria.PONTO) {
                mMap.addMarker(MarkerOptions()
                    .position(LatLng(geograficas.latitude, geograficas.longitude))
                    .title("${f.id} (${f.camada})")
                    .snippet("Fonte: ${f.fontePosicao}")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)))
            } else if (f.tipoGeometria == TipoGeometria.POLIGONO) {
                val poligonais = f.coordenadas.mapNotNull { 
                    CoordenadasMapaObra.paraGeografica(obra, it.norte, it.este)?.let { g -> LatLng(g.latitude, g.longitude) }
                }
                val polygon = PolygonOptions()
                    .addAll(poligonais)
                    .strokeColor(Color.CYAN)
                    .fillColor(Color.argb(70, 0, 255, 255))
                    .strokeWidth(5f)
                    .clickable(true)
                mMap.addPolygon(polygon)
            }
        }

        // 3. Carrega Entidades SIG (Vindas de Importação)
        for (e in obra.entidadesSig) {
            // VERIFICA SE A CAMADA ESTÁ VISÍVEL
            val camada = GerenciadorCamadasSig.listaCamadas.find { it.id == e.camadaId }
            if (camada != null && !camada.visivel) continue

            when (e.tipoGeometria) {
                "Point" -> {
                    if (e.coordenadas.isNotEmpty()) {
                        mMap.addMarker(MarkerOptions()
                            .position(e.coordenadas[0])
                            .title(e.atributos["nome"] ?: "SIG: ${e.id}")
                            .anchor(0.5f, 0.5f)
                            .icon(SimboloMapaUtils.criarPontoCircular(Color.RED, 8)))?.tag = e
                    }
                }
                "LineString" -> {
                    mMap.addPolyline(PolylineOptions()
                        .addAll(e.coordenadas)
                        .color(Color.WHITE)
                        .width(4f)
                        .clickable(true)).tag = e
                }
                "Polygon" -> {
                    val pg = mMap.addPolygon(PolygonOptions()
                        .addAll(e.coordenadas)
                        .strokeColor(Color.YELLOW)
                        .fillColor(Color.TRANSPARENT)
                        .strokeWidth(3f)
                        .clickable(true))
                    pg.tag = e
                }
            }
        }

        // Redesenha as camadas fixas (assets/camadas) por cima, filtradas pelo viewport atual
        desenharCamadasFixas()
    }

    /**
     * Desenha (ou redesenha) somente as camadas fixas do app (assets/camadas),
     * filtrando pelo viewport atual do mapa. Chamado no carregamento inicial e
     * a cada pan/zoom (via setOnCameraIdleListener), sem afetar os overlays da obra.
     */
    private fun desenharEntidadeDinamica(e: EntidadeSig, list: MutableList<Any>) {
        val safeContext = context ?: return
        val corBorda = try { 
            val camadaId = e.atributos["camada_id"] ?: ""
            val meta = GerenciadorCamadasSig.listaCamadas.find { it.id == camadaId }
            Color.parseColor(meta?.corHex ?: "#FFFF00")
        } catch (e: Exception) { Color.YELLOW }
        
        val alpha = if (e.atributos.containsKey("camada_id") && e.atributos["camada_id"]?.startsWith("FIXA_") == true) 40 else 60

        when (e.tipoGeometria) {
            "Point" -> {
                val m = mMap.addMarker(MarkerOptions()
                    .position(e.coordenadas[0])
                    .anchor(0.5f, 0.5f)
                    .icon(SimboloMapaUtils.criarPontoCircular(corBorda, 6)))
                m?.tag = e
                m?.let { list.add(it) }
            }
            "Polygon" -> {
                val pg = mMap.addPolygon(PolygonOptions()
                    .addAll(e.coordenadas)
                    .strokeColor(corBorda)
                    .strokeWidth(2f)
                    .fillColor(ColorUtils.setAlphaComponent(corBorda, alpha))
                    .clickable(true))
                pg.tag = e
                list.add(pg)
            }
            "LineString" -> {
                val pl = mMap.addPolyline(PolylineOptions()
                    .addAll(e.coordenadas)
                    .color(corBorda)
                    .width(3f))
                pl.tag = e
                list.add(pl)
            }
        }
    }

    /**
     * Desenha (ou redesenha) camadas fixas e do projeto aplicando filtros rigorosos.
     */
    private fun desenharCamadasFixas() {
        if (!::mMap.isInitialized) return
        val safeContext = context ?: return
        val obra = SessaoSIG.projetoAtivo ?: return

        // 1. LIMPEZA INSTANTÂNEA UNIFICADA
        for (overlay in overlaysCamadasDinamicas) {
            when (overlay) {
                is Marker -> overlay.remove()
                is Polygon -> overlay.remove()
                is Polyline -> overlay.remove()
            }
        }
        overlaysCamadasDinamicas.clear()

        drawingJob?.cancel()

        drawingJob = lifecycleScope.launch(Dispatchers.Default) {
            withContext(Dispatchers.Main) {
                view?.findViewById<TextView>(R.id.txtAtributosFeicao)?.text = "Processando os dados..."
            }
            
            delay(400)
            if (!isActive) return@launch

            try {
                val uiData = withContext(Dispatchers.Main) {
                    val limites = try { mMap.projection.visibleRegion.latLngBounds } catch (e: Exception) { null }
                    val centro = when {
                        roverMarker != null -> roverMarker!!.position
                        latGpsInterno != 0.0 -> LatLng(latGpsInterno, lonGpsInterno)
                        latZenith != 0.0 -> LatLng(latZenith, lonZenith)
                        else -> mMap.cameraPosition.target
                    }
                    val zoom = mMap.cameraPosition.zoom
                    Triple(limites, centro, zoom)
                }

                val limites = uiData.first ?: return@launch
                val centroGlobal = uiData.second
                val currentZoom = uiData.third

                lastReloadCenter = centroGlobal
                lastReloadZoom = currentZoom

                val prefs = PreferenceManager.getDefaultSharedPreferences(safeContext)
                val filterByRadiusGlobal = prefs.getBoolean("pref_filter_by_radius", true)
                val radiusMeters = (prefs.getString("pref_filter_radius_meters", "100")?.toDoubleOrNull() ?: 100.0)
                
                if (modoQuadraAtivo) {
                    activeQuadraId = GerenciadorCamadasFixas.detectarIdQuadraNoRaio(centroGlobal, radiusMeters, DETECTION_MARGIN_METERS)
                    if (activeQuadraId != null && activeQuadraId != lastAlertedQuadraId) {
                        lastAlertedQuadraId = activeQuadraId
                        AudioFeedback.bipConectado()
                    } else if (activeQuadraId == null) lastAlertedQuadraId = null
                } else activeQuadraId = null

                withContext(Dispatchers.Main) {
                    if (filterByRadiusGlobal) updateVisualRadiusCircle(centroGlobal, radiusMeters)
                    else { visualRadiusCircle?.remove(); visualRadiusCircle = null }
                }

                val idsPermitidos: Set<String> = when {
                    modoQuadraAtivo -> if (activeQuadraId != null) setOf(activeQuadraId!!) else emptySet()
                    filterByRadiusGlobal -> GerenciadorCamadasFixas.obterIdsQuadrasNoRaio(centroGlobal, radiusMeters)
                    else -> GerenciadorCamadasFixas.obterIdsQuadrasNoViewport(limites)
                }
                
                // --- FILTRAR DADOS DO PROJETO ---
                val projetoFiltrados = obra.entidadesSig.filter { e ->
                    val camadaId = e.atributos["camada_id"] ?: ""
                    val meta = GerenciadorCamadasSig.listaCamadas.find { it.id == camadaId }
                    val ehReferencia = meta?.id?.contains("PERIMETRO") == true || meta?.id?.contains("LOTEAMENTOS") == true
                    if (ehReferencia) return@filter true

                    val qid = e.atributos["idquadra"] ?: e.atributos["cdquadra"] ?: e.atributos["mslink"]
                    if (idsPermitidos.isNotEmpty() && !idsPermitidos.contains(qid)) return@filter false
                    
                    if (filterByRadiusGlobal) {
                        val results = FloatArray(1)
                        val firstCoord = e.coordenadas.firstOrNull() ?: return@filter false
                        Location.distanceBetween(centroGlobal.latitude, centroGlobal.longitude, firstCoord.latitude, firstCoord.longitude, results)
                        if (results[0] > radiusMeters) return@filter false
                    }
                    true
                }

                // --- FILTRAR CAMADAS FIXAS (ASSETS) ---
                val GLOBAL_BUDGET = 300
                var totalGeral = 0
                val resultadosFixas = mutableListOf<Pair<CamadaSig, List<EntidadeSig>>>()
                for (camada in GerenciadorCamadasSig.listaCamadas) {
                    if (!camada.visivel || !camada.ehFixaDoApp || totalGeral >= GLOBAL_BUDGET) continue
                    if (currentZoom < (if (camada.id == "FIXA_LOTES" || camada.id == "FIXA_POSTES") 17f else 15f)) continue

                    val ehReferencia = camada.id.contains("PERIMETRO") || camada.id.contains("LOTEAMENTOS") || camada.id == "FIXA_QUADRAS"
                    val filtroIds = if (!ehReferencia) idsPermitidos else null

                    val entidades = if (filterByRadiusGlobal && camada.filtroRaioAtivo) {
                        GerenciadorCamadasFixas.obterEntidadesNoRaio(safeContext, camada.id, centroGlobal, radiusMeters, limites, filtroIds)
                    } else {
                        GerenciadorCamadasFixas.obterEntidadesNoViewport(safeContext, camada.id, limites, filtroIds)
                    }
                    
                    val limited = entidades.take(GLOBAL_BUDGET - totalGeral)
                    resultadosFixas.add(camada to limited)
                    totalGeral += limited.size
                }

                withContext(Dispatchers.Main) {
                    if (!isActive) return@withContext
                    for (e in projetoFiltrados) desenharEntidadeDinamica(e, overlaysCamadasDinamicas)
                    for ((_, entidades) in resultadosFixas) {
                        for (e in entidades) desenharEntidadeDinamica(e, overlaysCamadasDinamicas)
                    }

                    var status = if (totalGeral > 0 || projetoFiltrados.isNotEmpty()) "Dados carregados." else "Nenhum dado no raio."
                    if (modoQuadraAtivo) status += if (activeQuadraId != null) "\n📍 QUADRA: $activeQuadraId" else "\n⚠️ Nenhuma quadra."
                    view?.findViewById<TextView>(R.id.txtAtributosFeicao)?.text = status
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    private fun iniciarEscutaRover() {
        pararEscutaRover()
        val mac = context?.getSharedPreferences("GNSS_CONFIG", Context.MODE_PRIVATE)?.getString("ROVER_MAC", null) ?: return
        jobRover = lifecycleScope.launch {
            zenithBluetoothManager.conectarEquipamento(mac, false) { lat, lon, z, status, _, _, _, _, _, _, _ ->
                if (!isAdded) return@conectarEquipamento
                activity?.runOnUiThread {
                    if (!isAdded || !::mMap.isInitialized) return@runOnUiThread
                    latZenith = lat; lonZenith = lon; altZenith = z; statusZenith = status
                    atualizarStatusReceptorNaTela()
                    val pos = LatLng(lat, lon)
                    atualizarMarcadorRover(pos, "Zenith25: $status", if (status.contains("FIX")) Color.CYAN else Color.RED)
                    view?.findViewById<TextView>(R.id.txtAtributosFeicao)?.text = String.format(Locale.US, "ZENITH25 ATIVO: %s\nLat: %.7f | Lon: %.7f", status, lat, lon)
                }
            }
        }
    }

    private fun iniciarGpsInterno() {
        val safeContext = context ?: return
        if (ActivityCompat.checkSelfPermission(safeContext, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            activity?.let { ActivityCompat.requestPermissions(it, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 101) }
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null && isAdded) {
                latGpsInterno = loc.latitude
                lonGpsInterno = loc.longitude
                altGpsInterno = loc.altitude
                
                val pos = LatLng(loc.latitude, loc.longitude)
                atualizarMarcadorRover(pos, "GPS Celular", Color.GREEN)
                view?.findViewById<TextView>(R.id.txtAtributosFeicao)?.text = String.format(Locale.US, "GPS CELULAR ATIVO\nLat: %.7f | Lon: %.7f", loc.latitude, loc.longitude)
            }
        }
    }

    private fun atualizarMarcadorRover(pos: LatLng, titulo: String, cor: Int) {
        if (!::mMap.isInitialized) return
        if (roverMarker == null) {
            roverMarker = mMap.addMarker(MarkerOptions().position(pos).title(titulo).anchor(0.5f, 0.5f))
        } else {
            roverMarker?.position = pos; roverMarker?.title = titulo
        }
    }

    private fun alternarModoMapa() {
        if (!::mMap.isInitialized) return
        try {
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
            Toast.makeText(context, "Mapa: $desc", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Erro ao mudar modo de mapa: ${e.message}", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }

    fun carregarCamada(uri: Uri) {
        if (!::mMap.isInitialized) {
            Toast.makeText(context, "Aguarde o mapa carregar...", Toast.LENGTH_SHORT).show()
            return
        }
        
        val fileName = getFileNameFromUri(requireContext(), uri) ?: "Camada_Importada"
        val obra = SessaoSIG.projetoAtivo ?: return
        
        if (fileName.lowercase().contains("geojson") || fileName.lowercase().contains("json")) {
            val entidades = SpatialImportHelper.extrairEntidadesGeoJson(requireContext(), uri)
            if (entidades.isNotEmpty()) {
                val novaCamada = CamadaSig(
                    nome = fileName.replace(".geojson", "").replace(".json", "").uppercase(),
                    tipoGeometria = if (entidades.any { it.tipoGeometria == "Polygon" }) TipoGeometriaSig.POLIGONO else TipoGeometriaSig.PONTO,
                    ehImportada = true
                )
                entidades.forEach { it.camadaId = novaCamada.id }
                obra.camadasCustomizadas.add(novaCamada)
                obra.entidadesSig.addAll(entidades)
                GerenciadorCamadasSig.listaCamadas.add(novaCamada)
                GerenciadorDados.salvarObra(requireContext(), obra)
                refreshMapa()
                Toast.makeText(context, "${entidades.size} elementos importados na camada ${novaCamada.nome}!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Nenhuma entidade válida encontrada no arquivo", Toast.LENGTH_SHORT).show()
            }
        } else if (fileName.lowercase().endsWith(".kml")) {
            val layer = SpatialImportHelper.importarKml(requireContext(), mMap, uri)
            layer?.let {
                it.addLayerToMap()
                Toast.makeText(context, "Camada KML importada visualmente!", Toast.LENGTH_SHORT).show()
            } ?: Toast.makeText(context, "Erro ao carregar KML", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Formato não suportado: $fileName. Use .geojson ou .kml", Toast.LENGTH_LONG).show()
        }
    }

    private fun getFileNameFromUri(context: Context, uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    result = cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        return result
    }

    private fun pararEscutaRover() { 
        jobRover?.cancel()
        jobRover = null 
        zenithBluetoothManager.desconectar()
    }

    override fun onDestroyView() {
        reconhecedorVozColeta?.destroy()
        reconhecedorVozColeta = null
        vozColeta?.stop()
        vozColeta?.shutdown()
        vozColeta = null
        vozColetaPronta = false
        comandoVozColetaPendente = false
        receiverCamadasIndexadas?.let {
            try {
                activity?.unregisterReceiver(it)
            } catch (e: Exception) {}
        }
        receiverCamadasIndexadas = null
        super.onDestroyView()
    }

    override fun onDestroy() { super.onDestroy(); pararEscutaRover() }
    
    fun refreshMapa() {
        if (::mMap.isInitialized) {
            carregarMarcadoresSessao()
            if (modoHeatmapAtivo) atualizarHeatmap()
            
            SessaoSIG.projetoAtivo?.feicoesSig?.lastOrNull()?.let { f ->
                CoordenadasMapaObra.paraGeografica(SessaoSIG.projetoAtivo!!, f.norte, f.este)?.let { g ->
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(g.latitude, g.longitude), 17f))
                }
            }
        }
    }

    /** Enquadra a extensão dos pontos PNEZD confirmados, respeitando o SRC da obra. */
    fun focarPontosImportados() {
        if (!::mMap.isInitialized) {
            focoPendenteImportacao = true
            return
        }
        focoPendenteImportacao = false
        val obra = SessaoSIG.projetoAtivo ?: return
        val coordenadas = obra.pontos
            .filter { it.origemDado == OrigemDadoCampo.LEVANTAMENTO_IMPORTADO }
            .mapNotNull { ponto ->
                CoordenadasMapaObra.paraGeografica(obra, ponto.norte, ponto.este)?.let {
                    LatLng(it.latitude, it.longitude)
                }
            }
        if (coordenadas.isEmpty()) {
            Toast.makeText(context, "Não há pontos UTM válidos para enquadrar no mapa. Confira o SRC da obra.", Toast.LENGTH_LONG).show()
            return
        }
        carregarMarcadoresSessao()
        if (coordenadas.size == 1) {
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(coordenadas.first(), 18f))
        } else {
            val limites = LatLngBounds.Builder().apply { coordenadas.forEach(::include) }.build()
            mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(limites, 72))
        }
        val sistema = obra.configuracaoRtk.sistema
        Toast.makeText(context, "${coordenadas.size} pontos enquadrados · ${sistema.datum} / UTM ${sistema.fusoUtm}${sistema.hemisferio}", Toast.LENGTH_LONG).show()
    }

    override fun onResume() { 
        super.onResume()
        refreshMapa()
    }

    fun setUriPendente(uri: Uri) {
        if (::mMap.isInitialized) {
            carregarCamada(uri)
        } else {
            uriPendente = uri
        }
    }

    companion object {
        const val CHAVE_FOCAR_PONTOS_IMPORTADOS = "FOCAR_PONTOS_IMPORTADOS"
        private const val REQUISICAO_MICROFONE_COLETA = 402
    }
}

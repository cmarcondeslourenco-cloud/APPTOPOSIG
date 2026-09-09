package com.example.topografia

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.topografia.terraplenagem.BaseTerraplenagem
import com.example.topografia.terraplenagem.CotaProjeto
import com.example.topografia.terraplenagem.TipoBaseTerraplenagem

class SigProjetosFragment : Fragment() {

    private lateinit var adapter: ObrasAdapter
    private lateinit var textStatus: TextView
    private val exportador by lazy { GerenciadorExportacaoSig(requireContext()) }
    private var conteudoPnezdPendente: String? = null
    private val abrirPnezd = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(::prepararImportacaoPnezd)
    }
    private val criarPnezd = registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        uri?.let(::gravarPnezd)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        parentFragmentManager.setFragmentResultListener(CHAVE_SOLICITAR_IMPORTACAO_PNEZD, this) { _, _ ->
            abrirImportacaoPnezd()
        }
        parentFragmentManager.setFragmentResultListener(CHAVE_SOLICITAR_EXPORTACAO_PNEZD, this) { _, _ ->
            exportarPnezdDaObraAtiva()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_sig_projetos, container, false)
        
        // Garante que as obras estão carregadas
        if (SessaoSIG.listaProjetos.isEmpty()) {
            context?.let { SessaoSIG.listaProjetos.addAll(GerenciadorDados.carregarObrasSalvas(it)) }
        }

        textStatus = view.findViewById(R.id.textStatusListaSig)
        val recycler = view.findViewById<RecyclerView>(R.id.recyclerProjetosSig)
        recycler.layoutManager = LinearLayoutManager(context)
        
        adapter = ObrasAdapter(
            lista = SessaoSIG.listaProjetos,
            onClick = { obraSimplificada ->
                // CARREGAMENTO COMPLETO: Garante que pontos e polígonos sejam carregados para o SIG
                val obraCompleta = GerenciadorArquivosObra.carregarObra(requireContext(), obraSimplificada.id)
                
                if (obraCompleta != null) {
                    SessaoSIG.projetoAtivo = obraCompleta
                    GerenciadorCamadasSig.sincronizarComProjeto(requireContext(), obraCompleta)
                    
                    context?.let { GerenciadorDados.salvarUltimaObraAtiva(it, obraCompleta.id) }
                    Toast.makeText(context, "Projeto '${obraCompleta.nome}' ativado.", Toast.LENGTH_SHORT).show()
                    (activity as? SigActivity)?.navegarParaMapa()
                } else {
                    Toast.makeText(context, "Erro ao abrir projeto: arquivo corrompido.", Toast.LENGTH_LONG).show()
                }
            },
            onExportClick = { obraSimplificada ->
                // Também carrega a obra completa para exportação
                val obraCompleta = GerenciadorArquivosObra.carregarObra(requireContext(), obraSimplificada.id)
                if (obraCompleta != null) {
                    mostrarDialogoExportacao(obraCompleta)
                } else {
                    Toast.makeText(context, "Falha ao carregar dados para exportação.", Toast.LENGTH_LONG).show()
                }
            }
        )
        recycler.adapter = adapter

        view.findViewById<View>(R.id.btnNovoProjetoSig).setOnClickListener {
            showCriarObraDialog()
        }

        view.findViewById<View>(R.id.btnAbrirVisorOffline).setOnClickListener {
            val obraAtiva = SessaoSIG.projetoAtivo
            if (obraAtiva == null) {
                Toast.makeText(context, "Selecione uma obra antes de abrir o visor.", Toast.LENGTH_SHORT).show()
            } else {
                // Recarrega para garantir que os dados importados estejam presentes
                val obraCompleta = GerenciadorArquivosObra.carregarObra(requireContext(), obraAtiva.id) ?: obraAtiva
                if (VisorOfflineDados.pontosImportadosDaObra(obraCompleta).isEmpty()) {
                    Toast.makeText(context, "Não há pontos importados confirmados nesta obra.", Toast.LENGTH_LONG).show()
                } else {
                    startActivity(
                        android.content.Intent(requireContext(), VisorOfflineActivity::class.java)
                            .putExtra(VisorOfflineActivity.EXTRA_OBRA_ID, obraAtiva.id)
                    )
                }
            }
        }

        view.findViewById<View>(R.id.btnConfigurarBaseRover).setOnClickListener {
            val obraAtiva = SessaoSIG.projetoAtivo
            if (obraAtiva == null) {
                Toast.makeText(context, "Selecione ou crie uma obra antes de configurar Base/Rover.", Toast.LENGTH_SHORT).show()
            } else {
                startActivity(
                    android.content.Intent(requireContext(), ConfiguracaoBaseRoverActivity::class.java)
                        .putExtra(ConfiguracaoBaseRoverActivity.EXTRA_OBRA_ID, obraAtiva.id)
                )
            }
        }

        view.findViewById<View>(R.id.btnImportarPnezd).setOnClickListener {
            if (SessaoSIG.projetoAtivo == null) {
                Toast.makeText(context, "Selecione uma obra antes de importar.", Toast.LENGTH_LONG).show()
            } else abrirImportacaoPnezd()
        }

        view.findViewById<View>(R.id.btnExportarPnezdAtivo).setOnClickListener { exportarPnezdDaObraAtiva() }

        view.findViewById<View>(R.id.btnVoltarProjetos)?.setOnClickListener {
            activity?.finish()
        }

        atualizarContador()
        return view
    }

    private fun mostrarDialogoExportacao(obra: Obra) {
        // Combina todas as feições (coletadas e importadas) para exportação unificada
        val todasFeicoes = mutableListOf<FeicaoSig>()
        
        // 1. Usa o novo método consolidado da Obra (inclui feicoesSig e pontosColetados)
        todasFeicoes.addAll(obra.obterTodasFeicoesParaExportacao())
        
        // 2. Adiciona Entidades importadas (que não estão em feicoesSig)
        for (entidade in obra.entidadesSig) {
            val tipo = when (entidade.tipoGeometria) {
                "LineString" -> TipoGeometria.LINHA
                "Polygon" -> TipoGeometria.POLIGONO
                else -> TipoGeometria.PONTO
            }
            
            // Tenta obter a camada dos atributos ou usa "IMPORTADO"
            val camadaNome = entidade.atributos["CAMADA"] ?: entidade.atributos["layer"] ?: "IMPORTADO"
            
            // Conversão mandatória para UTM para manter o padrão estrito do projeto
            val obraAtiva = SessaoSIG.projetoAtivo
            val sistema = obraAtiva?.configuracaoRtk?.sistema ?: SistemaCoordenadasObra()

            val coordenadasUtm = entidade.coordenadas.map { latLng ->
                val utm = TransformaUTM.converterParaUtm(latLng.latitude, latLng.longitude, sistema.fusoUtm, sistema.datum.name)
                Coordenada(utm.norte, utm.este, 0.0)
            }
            
            val p1 = coordenadasUtm.firstOrNull()

            todasFeicoes.add(FeicaoSig(
                id = entidade.id,
                camada = camadaNome,
                tipoGeometria = tipo,
                coordenadas = coordenadasUtm,
                norte = p1?.norte ?: 0.0,
                este = p1?.este ?: 0.0,
                altitude = 0.0,
                precisaoMeters = 0.0,
                fontePosicao = "Importação GeoJSON",
                atributos = entidade.atributos,
                timestamp = "---"
            ))
        }

        if (todasFeicoes.isEmpty()) {
            Toast.makeText(context, "Não há dados SIG coletados neste projeto.", Toast.LENGTH_SHORT).show()
            return
        }

        val camadas = todasFeicoes.map { it.camada }.distinct()
        val context = requireContext()
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_exportar_camadas, null)
        val recycler = dialogView.findViewById<RecyclerView>(R.id.recyclerCamadasExport)
        recycler.layoutManager = LinearLayoutManager(context)

        val dialog = AlertDialog.Builder(context)
            .setView(dialogView)
            .setNegativeButton("Fechar", null)
            .create()

        recycler.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val v = LayoutInflater.from(parent.context).inflate(R.layout.item_camada_export, parent, false)
                return object : RecyclerView.ViewHolder(v) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val camada = camadas[position]
                holder.itemView.findViewById<TextView>(R.id.txtNomeCamadaExport).text = camada
                
                holder.itemView.findViewById<Button>(R.id.btnExportGeoJson).setOnClickListener {
                    try {
                        Toast.makeText(context, "Processando GeoJSON...", Toast.LENGTH_SHORT).show()
                        val sucesso = exportador.exportarGeoJSON(todasFeicoes, camada)
                        if (sucesso) {
                            Toast.makeText(context, "✅ GeoJSON exportado para Downloads/SIG_Export", Toast.LENGTH_LONG).show()
                            dialog.dismiss()
                        } else {
                            Toast.makeText(context, "❌ Erro ao gravar arquivo. Verifique permissões.", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, "Erro Crítico: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }

                holder.itemView.findViewById<Button>(R.id.btnExportKml).setOnClickListener {
                    try {
                        Toast.makeText(context, "Processando KML...", Toast.LENGTH_SHORT).show()
                        val sucesso = exportador.exportarKmlGoogleEarth(todasFeicoes, camada)
                        if (sucesso) {
                            Toast.makeText(context, "✅ KML exportado para Downloads/SIG_Export", Toast.LENGTH_LONG).show()
                            dialog.dismiss()
                        } else {
                            Toast.makeText(context, "❌ Erro ao gravar arquivo. Verifique permissões.", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, "Erro Crítico: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            }

            override fun getItemCount() = camadas.size
        }

        dialog.show()
    }

    override fun onResume() {
        super.onResume()
        // Garante que a lista está sempre fresca ao voltar para esta aba
        if (SessaoSIG.listaProjetos.isEmpty()) {
            context?.let { SessaoSIG.listaProjetos.addAll(GerenciadorDados.carregarObrasSalvas(it)) }
        }
        adapter.notifyDataSetChanged()
        atualizarContador()
    }

    private fun showCriarObraDialog() {
        val context = context ?: return
        val input = EditText(context).apply {
            hint = "Nome do novo projeto SIG"
            setPadding(40, 40, 40, 40)
        }

        val dialog = AlertDialog.Builder(context)
            .setTitle("Novo Projeto")
            .setMessage("Crie um novo projeto para iniciar a coleta:")
            .setView(input)
            .setPositiveButton("Criar", null)
            .setNegativeButton("Cancelar", null)
            .create()
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nome = input.text.toString().trim()
                if (nome.isBlank()) {
                    input.error = "Informe o nome do projeto."
                    return@setOnClickListener
                }
                if (nome.isNotEmpty()) {
                    val data = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                    val novaObra = Obra(nome = nome, dataCriacao = data)
                    SessaoSIG.listaProjetos.add(novaObra)
                    adapter.notifyItemInserted(SessaoSIG.listaProjetos.size - 1)
                    
                    // Seleciona automaticamente o novo projeto
                    SessaoSIG.projetoAtivo = novaObra
                    GerenciadorDados.salvarUltimaObraAtiva(context, novaObra.id)
                    GerenciadorDados.salvarObra(context, novaObra)
                    
                    Toast.makeText(context, "Projeto '$nome' criado e ativado!", Toast.LENGTH_SHORT).show()
                    (activity as? SigActivity)?.navegarParaMapa()
                    atualizarContador()
                    dialog.dismiss()
                }
            }
    }

    private fun atualizarContador() {
        textStatus.text = "Projetos Disponíveis: (${SessaoSIG.listaProjetos.size})"
    }

    private fun abrirImportacaoPnezd() {
        abrirPnezd.launch(TIPOS_MIME_PNEZD)
    }

    private fun prepararImportacaoPnezd(uri: Uri) {
        val contexto = context ?: return
        val texto = try {
            contexto.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        } catch (e: Exception) {
            null
        }
        if (texto.isNullOrBlank()) {
            Toast.makeText(contexto, "Arquivo vazio ou ilegível.", Toast.LENGTH_LONG).show()
            return
        }
        val resultado = ImportadorLevantamentoTabular.importar(texto)
        if (resultado.pontos.isEmpty()) {
            Toast.makeText(contexto, "Nenhum ponto P-N-E-Z-D válido. Recusadas: ${resultado.recusadas.size}.", Toast.LENGTH_LONG).show()
            return
        }
        val opcoes = arrayOf("Levantamento da obra", "Terreno natural", "Projeto executivo", "Executado")
        var escolha = 0
        val amostra = resultado.pontos.take(4).joinToString("\n") { "${it.name} · N ${it.norte} · E ${it.este} · Z ${it.elevation} · ${it.code}" }
        AlertDialog.Builder(contexto)
            .setTitle("Prévia P-N-E-Z-D")
            .setMessage("Válidos: ${resultado.pontos.size}\nRecusados: ${resultado.recusadas.size}\n\n$amostra\n\nClassifique explicitamente a base:")
            .setSingleChoiceItems(opcoes, escolha) { _, indice -> escolha = indice }
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Confirmar importação") { _, _ -> confirmarImportacao(resultado, escolha, uri) }
            .show()
    }

    private fun confirmarImportacao(resultado: ResultadoImportacaoLevantamento, escolha: Int, uri: Uri) {
        val contexto = context ?: return
        val ativa = SessaoSIG.projetoAtivo ?: return
        val obraCompleta = GerenciadorArquivosObra.carregarObra(contexto, ativa.id) ?: ativa
        val chavesExistentes = obraCompleta.pontos.map { "${it.name}|${it.norte}|${it.este}|${it.elevation}|${it.code}" }.toHashSet()
        val novos = resultado.pontos.filter { chavesExistentes.add("${it.name}|${it.norte}|${it.este}|${it.elevation}|${it.code}") }
        obraCompleta.pontos += novos
        val tipo = when (escolha) {
            1 -> TipoBaseTerraplenagem.TERRENO_NATURAL
            2 -> TipoBaseTerraplenagem.PROJETO_EXECUTIVO
            3 -> TipoBaseTerraplenagem.EXECUTADO
            else -> null
        }
        if (tipo != null) {
            obraCompleta.basesTerraplenagem += BaseTerraplenagem(
                id = "BASE-${obraCompleta.id}-${System.currentTimeMillis()}",
                nome = uri.lastPathSegment ?: "Base importada",
                tipo = tipo,
                pontos = novos.map { CotaProjeto(it.name, it.norte, it.este, it.elevation, it.code) },
                origemArquivo = uri.toString()
            )
        }
        if (!GerenciadorArquivosObra.salvarObra(contexto, obraCompleta)) {
            Toast.makeText(contexto, "Falha ao persistir; a importação não foi confirmada.", Toast.LENGTH_LONG).show()
            return
        }
        SessaoSIG.projetoAtivo = obraCompleta
        val indice = SessaoSIG.listaProjetos.indexOfFirst { it.id == obraCompleta.id }
        if (indice >= 0) SessaoSIG.listaProjetos[indice] = obraCompleta
        adapter.notifyDataSetChanged()
        Toast.makeText(contexto, "Importados ${novos.size} pontos; duplicados ignorados: ${resultado.pontos.size - novos.size}.", Toast.LENGTH_LONG).show()
        if (novos.isNotEmpty()) {
            parentFragmentManager.setFragmentResult(
                SigMapaFragment.CHAVE_FOCAR_PONTOS_IMPORTADOS,
                android.os.Bundle()
            )
            (activity as? SigActivity)?.navegarParaMapa()
        }
    }

    private fun gravarPnezd(uri: Uri) {
        val contexto = context ?: return
        val conteudo = conteudoPnezdPendente ?: return
        val sucesso = try {
            val destino = contexto.contentResolver.openOutputStream(uri)
            if (destino == null) {
                false
            } else {
                destino.bufferedWriter().use { it.write(conteudo) }
                true
            }
        } catch (e: Exception) {
            false
        }
        conteudoPnezdPendente = null
        Toast.makeText(contexto, if (sucesso) "PNEZD exportado sem alterar a obra." else "Falha ao exportar PNEZD.", Toast.LENGTH_LONG).show()
    }

    private fun exportarPnezdDaObraAtiva() {
        val obraAtiva = SessaoSIG.projetoAtivo
        if (obraAtiva == null) {
            Toast.makeText(context, "Selecione uma obra antes de exportar.", Toast.LENGTH_LONG).show()
            return
        }
        val obraCompleta = GerenciadorArquivosObra.carregarObra(requireContext(), obraAtiva.id)
        if (obraCompleta == null) {
            Toast.makeText(context, "Falha ao carregar dados completos para exportação.", Toast.LENGTH_LONG).show()
            return
        }
        conteudoPnezdPendente = TxtExporter.gerarConteudoPNEZD(obraCompleta.pontos) +
            TxtExporter.gerarConteudoPNEZDColetados(obraCompleta.pontosColetados)
        if (conteudoPnezdPendente.isNullOrBlank()) {
            Toast.makeText(context, "A obra não possui pontos para exportar.", Toast.LENGTH_LONG).show()
            return
        }
        criarPnezd.launch("${obraCompleta.nome.replace(Regex("[^A-Za-z0-9_-]"), "_")}_PNEZD.txt")
    }

    companion object {
        const val CHAVE_SOLICITAR_IMPORTACAO_PNEZD = "SOLICITAR_IMPORTACAO_PNEZD"
        const val CHAVE_SOLICITAR_EXPORTACAO_PNEZD = "SOLICITAR_EXPORTACAO_PNEZD"
        val TIPOS_MIME_PNEZD = arrayOf("text/plain", "text/csv", "text/comma-separated-values", "*/*")
    }
}

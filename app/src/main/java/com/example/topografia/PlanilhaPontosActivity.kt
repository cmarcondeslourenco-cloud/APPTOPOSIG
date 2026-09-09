package com.example.topografia

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.topografia.domain.ImportadorLevantamentoTabular
import com.example.topografia.domain.PreviaImportacaoLevantamento
import com.example.topografia.terraplenagem.KmlExporter
import android.widget.EditText
import android.widget.ImageButton
import androidx.core.widget.addTextChangedListener

class PlanilhaPontosActivity : AppCompatActivity() {

    private lateinit var obraAtiva: Obra
    private lateinit var adapter: PlanilhaPontosAdapter
    private val listaFiltrada = mutableListOf<Point>()

    private val selecionarTxtLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { uri ->
                importarTxtViaUri(uri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_planilha_pontos)

        // 1. Recupera a obra da lista global por ID ou carregar do arquivo (Robustez)
        val obraId = intent.getLongExtra("OBRA_ID", -1)
        
        val obraEncontrada = CadernetasActivity.listaObras.find { it.id == obraId } 
            ?: GerenciadorArquivosObra.carregarObra(this, obraId)
            ?: Obra(nome = "Caderneta Sem Nome", dataCriacao = "---")
            
        obraAtiva = obraEncontrada

        // 2. Configura a lista visual (RecyclerView) dos pontos PNEZD
        val recycler = findViewById<RecyclerView>(R.id.recyclerPlanilha)
        recycler.layoutManager = LinearLayoutManager(this)
        
        listaFiltrada.addAll(obraAtiva.pontos)
        adapter = PlanilhaPontosAdapter(listaFiltrada)
        recycler.adapter = adapter

        // BUSCA E FILTRO
        val editBusca = findViewById<EditText>(R.id.editBuscaPlanilha)
        editBusca.addTextChangedListener { text ->
            filtrarLista(text.toString())
        }

        findViewById<ImageButton>(R.id.btnFiltroPlanilha).setOnClickListener {
            mostrarDialogFiltroCodigo()
        }

        // 3. Botão Voltar Físico (Padrão)
        findViewById<Button>(R.id.btnVoltarTela).setOnClickListener { finish() }

        // 4. AÇÃO DE IMPORTAÇÃO ASCII (TXT)
        findViewById<Button>(R.id.btnImportarTxt).setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "text/plain"
            }
            selecionarTxtLauncher.launch(intent)
        }

        // 5. AÇÃO DE EXPORTAÇÃO ASCII (TXT)
        findViewById<Button>(R.id.btnExportarTxt).setOnClickListener {
            if (obraAtiva.pontos.isEmpty()) {
                Toast.makeText(this, "Não há pontos coletados nesta caderneta para exportar.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            dispararExportacaoTxt()
        }

        findViewById<Button>(R.id.btnExportarKml).setOnClickListener {
            if (obraAtiva.pontos.isEmpty()) {
                Toast.makeText(this, "Sem pontos para KML.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            dispararExportacaoKml()
        }

        findViewById<Button>(R.id.btnEdicaoMassa).setOnClickListener {
            if (listaFiltrada.isEmpty()) return@setOnClickListener
            mostrarDialogEdicaoMassa()
        }
    }

    private fun mostrarDialogEdicaoMassa() {
        val input = EditText(this).apply {
            hint = "Novo código para ${listaFiltrada.size} pontos"
            setPadding(40, 40, 40, 40)
        }
        
        AlertDialog.Builder(this)
            .setTitle("Edição em Massa")
            .setMessage("Mudar código dos pontos visíveis na lista filtrada?")
            .setView(input)
            .setPositiveButton("Mudar") { _, _ ->
                val novoCod = input.text.toString().trim().uppercase()
                if (novoCod.isNotEmpty()) {
                    listaFiltrada.forEach { it.code = novoCod }
                    GerenciadorArquivosObra.salvarObra(this, obraAtiva)
                    adapter.notifyDataSetChanged()
                    Toast.makeText(this, "Código alterado em ${listaFiltrada.size} pontos", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun filtrarLista(query: String) {
        listaFiltrada.clear()
        if (query.isBlank()) {
            listaFiltrada.addAll(obraAtiva.pontos)
        } else {
            val q = query.lowercase()
            listaFiltrada.addAll(obraAtiva.pontos.filter { 
                it.name.lowercase().contains(q) || it.code.lowercase().contains(q) 
            })
        }
        adapter.notifyDataSetChanged()
    }

    private fun mostrarDialogFiltroCodigo() {
        val codigos = obraAtiva.pontos.map { it.code }.distinct().toTypedArray()
        if (codigos.isEmpty()) return
        
        AlertDialog.Builder(this)
            .setTitle("Filtrar por Código")
            .setItems(codigos) { _, which ->
                findViewById<EditText>(R.id.editBuscaPlanilha).setText(codigos[which])
            }
            .setNeutralButton("Limpar") { _, _ ->
                findViewById<EditText>(R.id.editBuscaPlanilha).text.clear()
            }
            .show()
    }

    private fun dispararExportacaoKml() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/vnd.google-earth.kml+xml"
            putExtra(Intent.EXTRA_TITLE, "${obraAtiva.nome.replace(" ", "_")}.kml")
        }
        exportarKmlLauncher.launch(intent)
    }

    private val exportarKmlLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) result.data?.data?.let(::salvarConteudoKml)
    }

    private fun salvarConteudoKml(uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                val kml = KmlExporter.gerarKmlObra(obraAtiva.nome, obraAtiva.pontos)
                contentResolver.openOutputStream(uri)?.use { it.write(kml.toByteArray()) }
            }.onSuccess {
                withContext(Dispatchers.Main) { Toast.makeText(this@PlanilhaPontosActivity, "KML exportado!", Toast.LENGTH_SHORT).show() }
            }.onFailure { e ->
                withContext(Dispatchers.Main) { Toast.makeText(this@PlanilhaPontosActivity, "Erro: ${e.message}", Toast.LENGTH_LONG).show() }
            }
        }
    }

    private fun dispararExportacaoTxt() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, "${obraAtiva.nome.replace(" ", "_")}.txt")
        }
        exportarTxtLauncher.launch(intent)
    }

    private val exportarTxtLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { uri ->
                salvarConteudoExportado(uri)
            }
        }
    }

    private fun salvarConteudoExportado(uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val conteudo = TxtExporter.gerarConteudoPNEZD(obraAtiva.pontos)
                contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(conteudo.toByteArray())
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@PlanilhaPontosActivity, "Arquivo exportado com sucesso!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@PlanilhaPontosActivity, "Erro ao exportar: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun importarTxtViaUri(uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val conteudo = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val previa = ImportadorLevantamentoTabular.analisar(conteudo)
                withContext(Dispatchers.Main) {
                    mostrarPreviaImportacao(previa)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@PlanilhaPontosActivity, "Erro ao ler arquivo: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
        findViewById<Button>(R.id.btnVisorImportado).setOnClickListener {
            startActivity(Intent(this, VisorPontosImportadosActivity::class.java).putExtra("OBRA_ID", obraAtiva.id))
        }
    }

    private fun mostrarPreviaImportacao(previa: PreviaImportacaoLevantamento) {
        if (previa.pontos.isEmpty()) {
            Toast.makeText(this, "Nenhum ponto válido. Formato esperado: P N E Z D", Toast.LENGTH_LONG).show()
            return
        }
        val exemplo = previa.pontos.first()
        val mensagem = "FONTE: LEVANTAMENTO IMPORTADO\n" +
            "Separador detectado: ${previa.separadorDetectado}\n" +
            "Pontos válidos: ${previa.pontos.size}\n" +
            "Linhas rejeitadas: ${previa.rejeitadas.size}\n\n" +
            "Primeiro ponto: ${exemplo.name} | N ${exemplo.norte} | E ${exemplo.este} | Z ${exemplo.elevation} | ${exemplo.code}\n\n" +
            "Os pontos só serão adicionados à obra após confirmação."
        AlertDialog.Builder(this)
            .setTitle("Prévia de importação")
            .setMessage(mensagem)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Importar") { _, _ ->
                obraAtiva.pontos.addAll(previa.pontos)
                GerenciadorArquivosObra.salvarObra(this, obraAtiva)
                val indice = CadernetasActivity.listaObras.indexOfFirst { it.id == obraAtiva.id }
                if (indice >= 0) CadernetasActivity.listaObras[indice] = obraAtiva
                adapter.notifyDataSetChanged()
                Toast.makeText(this, "${previa.pontos.size} pontos importados e salvos na obra.", Toast.LENGTH_LONG).show()
            }
            .show()
    }
}

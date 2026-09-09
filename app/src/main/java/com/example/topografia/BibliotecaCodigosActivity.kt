package com.example.topografia

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BibliotecaCodigosActivity : AppCompatActivity() {

    private lateinit var adapter: CodigosAdapter
    private val listaCodigos = mutableListOf<String>()

    private val selecionarCodigosLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) result.data?.data?.let(::importarCodigos)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_codigos)

        supportActionBar?.hide()

        // Códigos da obra acompanham sua caderneta; sem obra, usa a biblioteca geral.
        val codigosDaObra = CadernetasActivity.obraAtiva?.codigosMedicao
        listaCodigos.addAll(
            codigosDaObra?.ifEmpty { GerenciadorDados.obterBibliotecaCodigos(this) }
                ?: GerenciadorDados.obterBibliotecaCodigos(this)
        )

        val recycler = findViewById<RecyclerView>(R.id.recyclerCodigos)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = CodigosAdapter(listaCodigos) { codigo ->
            removerCodigo(codigo)
        }
        recycler.adapter = adapter

        findViewById<Button>(R.id.btnAdicionarCodigoManual).setOnClickListener {
            val edit = findViewById<EditText>(R.id.editNovoCodigo)
            val novo = edit.text.toString().trim().uppercase()
            if (novo.isNotEmpty()) {
                if (!listaCodigos.contains(novo)) {
                    listaCodigos.add(0, novo)
                    salvarCodigos()
                    adapter.notifyItemInserted(0)
                    recycler.scrollToPosition(0)
                    edit.text.clear()
                } else {
                    Toast.makeText(this, "Código já existe", Toast.LENGTH_SHORT).show()
                }
            }
        }

        findViewById<Button>(R.id.btnImportarCodigosTxt).setOnClickListener {
            selecionarCodigosLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "text/plain"
            })
        }

        findViewById<Button>(R.id.btnVoltarTela).setOnClickListener {
            finish()
        }
    }

    private fun removerCodigo(codigo: String) {
        val pos = listaCodigos.indexOf(codigo)
        if (pos != -1) {
            listaCodigos.removeAt(pos)
            salvarCodigos()
            adapter.notifyItemRemoved(pos)
        }
    }

    private fun salvarCodigos() {
        val obra = CadernetasActivity.obraAtiva
        if (obra == null) {
            GerenciadorDados.salvarBibliotecaCodigos(this, listaCodigos)
        } else {
            NucleoObra.definirCodigosDaObra(obra, listaCodigos)
            GerenciadorDados.salvarObra(this, obra)
        }
    }

    private fun importarCodigos(uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val codigos = contentResolver.openInputStream(uri)?.bufferedReader()?.use { leitor ->
                    leitor.lineSequence()
                        .flatMap { it.split(';', ',', '\t').asSequence() }
                        .map { it.trim().uppercase() }
                        .filter { it.isNotBlank() && it != "CODIGO" && it != "CÓDIGO" }
                        .toList()
                }.orEmpty()
                withContext(Dispatchers.Main) {
                    val novos = codigos.filterNot { it in listaCodigos }.distinct()
                    if (novos.isEmpty()) {
                        Toast.makeText(this@BibliotecaCodigosActivity, "Nenhum código novo foi encontrado.", Toast.LENGTH_SHORT).show()
                    } else {
                        listaCodigos.addAll(novos)
                        salvarCodigos()
                        adapter.notifyDataSetChanged()
                        Toast.makeText(this@BibliotecaCodigosActivity, "${novos.size} códigos importados.", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@BibliotecaCodigosActivity, "Erro ao importar códigos: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    class CodigosAdapter(
        private val codigos: List<String>,
        private val onDelete: (String) -> Unit
    ) : RecyclerView.Adapter<CodigosAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val text: TextView = view.findViewById(android.R.id.text1)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_codigo, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = codigos[position]
            holder.text.text = item
            holder.itemView.findViewById<View>(R.id.btnDeleteCodigo).setOnClickListener {
                onDelete(item)
            }
        }

        override fun getItemCount() = codigos.size
    }
}

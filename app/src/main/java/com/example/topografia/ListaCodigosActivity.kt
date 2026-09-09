package com.example.topografia

import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class ListaCodigosActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_MODO_SELECAO = "modo_selecao_codigo"
        const val EXTRA_CODIGO_SELECIONADO = "codigo_selecionado"
    }

    private lateinit var adapter: ArrayAdapter<String>
    private val listaCodigos = mutableListOf<String>()

    private val importarTxt = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readLines() }?.let { linhas ->
                val novos = linhas.map { it.trim().uppercase() }.filter { it.isNotBlank() }
                if (novos.isNotEmpty()) {
                    listaCodigos.addAll(novos)
                    val distintos = listaCodigos.distinct()
                    listaCodigos.clear()
                    listaCodigos.addAll(distintos)
                    GerenciadorDados.salvarBibliotecaCodigos(this, listaCodigos)
                    adapter.notifyDataSetChanged()
                    Toast.makeText(this, "${novos.size} códigos importados.", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Falha ao importar: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lista_codigos)

        listaCodigos.addAll(GerenciadorDados.obterBibliotecaCodigos(this))
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, listaCodigos)
        
        val lv = findViewById<ListView>(R.id.lvCodigos)
        lv.adapter = adapter

        val modoSelecao = intent.getBooleanExtra(EXTRA_MODO_SELECAO, false)
        lv.setOnItemClickListener { _, _, position, _ ->
            if (modoSelecao) {
                setResult(RESULT_OK, android.content.Intent().putExtra(EXTRA_CODIGO_SELECIONADO, listaCodigos[position]))
                finish()
            }
        }

        findViewById<Button>(R.id.btnFecharListaCodigos).setOnClickListener { finish() }

        val edt = findViewById<EditText>(R.id.edtNovoCodigo)
        findViewById<Button>(R.id.btnAdicionarCodigo).setOnClickListener {
            val s = edt.text.toString().trim().uppercase()
            if (s.isBlank() || listaCodigos.contains(s)) {
                edt.error = if (s.isBlank()) "Informe um código." else "Código já cadastrado."
                return@setOnClickListener
            }
            if (s.isNotBlank() && !listaCodigos.contains(s)) {
                listaCodigos.add(0, s)
                GerenciadorDados.salvarBibliotecaCodigos(this, listaCodigos)
                adapter.notifyDataSetChanged()
                edt.text.clear()
            }
        }

        lv.setOnItemLongClickListener { _, _, position, _ ->
            AlertDialog.Builder(this)
                .setTitle("Remover código?")
                .setMessage("Deseja remover '${listaCodigos[position]}' da biblioteca?")
                .setNegativeButton("Não", null)
                .setPositiveButton("Sim") { _, _ ->
                    listaCodigos.removeAt(position)
                    GerenciadorDados.salvarBibliotecaCodigos(this, listaCodigos)
                    adapter.notifyDataSetChanged()
                }.show()
            true
        }

        findViewById<Button>(R.id.btnImportarCodigosTxt).setOnClickListener {
            importarTxt.launch("text/plain")
        }

        findViewById<Button>(R.id.btnLimparTodosCodigos).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Limpar biblioteca?")
                .setMessage("Isso apagará todos os códigos salvos. Continuar?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Limpar") { _, _ ->
                    listaCodigos.clear()
                    GerenciadorDados.salvarBibliotecaCodigos(this, listaCodigos)
                    adapter.notifyDataSetChanged()
                }.show()
        }
    }
}

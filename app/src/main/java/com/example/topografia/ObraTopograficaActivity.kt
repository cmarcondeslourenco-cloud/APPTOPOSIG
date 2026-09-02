package com.example.topografia

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Seleção de obra exclusiva do fluxo de levantamento; não abre ferramentas SIG. */
class ObraTopograficaActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var adapter: ObrasAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_obra_topografica)

        if (SessaoSIG.listaProjetos.isEmpty()) {
            SessaoSIG.listaProjetos.addAll(GerenciadorDados.carregarObrasSalvas(this))
        }
        status = findViewById(R.id.txtStatusObraTopografica)
        adapter = ObrasAdapter(
            lista = SessaoSIG.listaProjetos,
            exibirAcoesSecundarias = false
        ) { resumo ->
            val obra = GerenciadorArquivosObra.carregarObra(this, resumo.id) ?: resumo
            SessaoSIG.projetoAtivo = obra
            GerenciadorDados.salvarUltimaObraAtiva(this, obra.id)
            Toast.makeText(this, "Obra topográfica '${obra.nome}' selecionada.", Toast.LENGTH_SHORT).show()
            setResult(RESULT_OK)
            finish()
        }
        findViewById<RecyclerView>(R.id.recyclerObrasTopograficas).apply {
            layoutManager = LinearLayoutManager(this@ObraTopograficaActivity)
            adapter = this@ObraTopograficaActivity.adapter
        }
        findViewById<Button>(R.id.btnCriarObraTopografica).setOnClickListener { criarObra() }
        findViewById<Button>(R.id.btnVoltarObraTopografica).setOnClickListener { finish() }
        atualizarStatus()
    }

    private fun criarObra() {
        val campoNome = LayoutInflater.from(this)
            .inflate(R.layout.dialog_nome_obra_topografica, null)
            .findViewById<EditText>(R.id.edtNomeObraTopografica)
        AlertDialog.Builder(this)
            .setTitle("Nova obra topográfica")
            .setMessage("Crie a obra para configurar Base/Rover e iniciar a coleta.")
            .setView(campoNome)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Criar") { _, _ ->
                val nome = campoNome.text.toString().trim()
                if (nome.isBlank()) {
                    Toast.makeText(this, "Informe o nome da obra.", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val data = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                val obra = Obra(nome = nome, dataCriacao = data)
                SessaoSIG.listaProjetos.add(obra)
                SessaoSIG.projetoAtivo = obra
                GerenciadorDados.salvarObra(this, obra)
                GerenciadorDados.salvarUltimaObraAtiva(this, obra.id)
                adapter.notifyItemInserted(SessaoSIG.listaProjetos.lastIndex)
                Toast.makeText(this, "Obra topográfica '$nome' criada e selecionada.", Toast.LENGTH_SHORT).show()
                setResult(RESULT_OK)
                finish()
            }
            .show()
    }

    private fun atualizarStatus() {
        status.text = if (SessaoSIG.listaProjetos.isEmpty()) {
            "Nenhuma obra cadastrada. Crie a primeira obra de campo."
        } else {
            "${SessaoSIG.listaProjetos.size} obra(s) disponível(is) para levantamento."
        }
    }
}

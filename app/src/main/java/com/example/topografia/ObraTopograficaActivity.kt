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
    private var finalidadeSelecao: String = "iniciar o levantamento"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_obra_topografica)
        finalidadeSelecao = intent.getStringExtra(EXTRA_FINALIDADE_SELECAO)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: finalidadeSelecao
        findViewById<TextView>(R.id.txtInstrucaoObraTopografica).text =
            "Selecione a obra de campo para $finalidadeSelecao."

        if (SessaoSIG.listaProjetos.isEmpty()) {
            SessaoSIG.listaProjetos.addAll(GerenciadorDados.carregarObrasSalvas(this))
        }
        status = findViewById(R.id.txtStatusObraTopografica)
        adapter = ObrasAdapter(
            lista = SessaoSIG.listaProjetos,
            exibirAcoesSecundarias = false
        ) { resumo ->
            val obraCompleta = GerenciadorArquivosObra.carregarObra(this, resumo.id)
            if (obraCompleta != null) {
                SessaoSIG.projetoAtivo = obraCompleta
                GerenciadorDados.salvarUltimaObraAtiva(this, obraCompleta.id)
                Toast.makeText(this, "Obra topográfica '${obraCompleta.nome}' selecionada.", Toast.LENGTH_SHORT).show()
                setResult(RESULT_OK)
                finish()
            } else {
                Toast.makeText(this, "Erro ao carregar obra: arquivo corrompido ou inacessível.", Toast.LENGTH_LONG).show()
            }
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
        val dialog = AlertDialog.Builder(this)
            .setTitle("Nova obra topográfica")
            .setMessage("Crie a obra para $finalidadeSelecao.")
            .setView(campoNome)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Criar", null)
            .create()
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nome = campoNome.text.toString().trim()
                if (nome.isBlank()) {
                    campoNome.error = "Informe o nome da obra."
                    campoNome.requestFocus()
                    return@setOnClickListener
                }
                val data = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                val obra = Obra(nome = nome, dataCriacao = data)
                SessaoSIG.listaProjetos.add(obra)
                SessaoSIG.projetoAtivo = obra
                if (!GerenciadorArquivosObra.salvarObra(this, obra)) {
                    SessaoSIG.listaProjetos.remove(obra)
                    SessaoSIG.projetoAtivo = null
                    campoNome.error = "Não foi possível salvar a obra."
                    return@setOnClickListener
                }
                GerenciadorDados.salvarUltimaObraAtiva(this, obra.id)
                adapter.notifyItemInserted(SessaoSIG.listaProjetos.lastIndex)
                Toast.makeText(this, "Obra topográfica '$nome' criada e selecionada.", Toast.LENGTH_SHORT).show()
                setResult(RESULT_OK)
                finish()
                dialog.dismiss()
            }
    }

    private fun atualizarStatus() {
        status.text = if (SessaoSIG.listaProjetos.isEmpty()) {
            "Nenhuma obra cadastrada. Crie a primeira obra de campo."
        } else {
            "${SessaoSIG.listaProjetos.size} obra(s) disponível(is) para levantamento."
        }
    }

    companion object {
        const val EXTRA_FINALIDADE_SELECAO = "FINALIDADE_SELECAO_OBRA_TOPO"
    }
}

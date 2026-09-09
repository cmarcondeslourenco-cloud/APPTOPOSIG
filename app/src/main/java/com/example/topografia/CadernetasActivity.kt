package com.example.topografia

import android.content.Intent
import android.os.Bundle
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

class CadernetasActivity : AppCompatActivity() {

    companion object {
        val listaObras = mutableListOf<Obra>()
        var obraAtiva: Obra? = null
    }

    private lateinit var adapter: ObrasAdapter
    private lateinit var textStatusLista: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cadernetas)

        if (listaObras.isEmpty()) {
            listaObras.addAll(GerenciadorDados.carregarObrasSalvas(this))
        }

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Gerenciador de Obras"

        textStatusLista = findViewById(R.id.textStatusLista)
        val recycler = findViewById<RecyclerView>(R.id.recyclerObras)
        recycler.layoutManager = LinearLayoutManager(this)

        adapter = ObrasAdapter(listaObras) { obraSimplificada ->
            abrirObra(obraSimplificada.id)
        }
        recycler.adapter = adapter

        findViewById<Button>(R.id.btnMinhasCadernetas).setOnClickListener {
            listaObras.clear()
            listaObras.addAll(GerenciadorDados.carregarObrasSalvas(this))
            adapter.notifyDataSetChanged()
            atualizarContadorObras()
        }

        findViewById<Button>(R.id.btnNovaCaderneta).setOnClickListener {
            showCriarObraDialog()
        }

        findViewById<Button>(R.id.btnVoltarTela).setOnClickListener { finish() }

        atualizarContadorObras()
    }

    private fun abrirObra(id: Long) {
        val obraCompleta = GerenciadorArquivosObra.carregarObra(this, id)
        if (obraCompleta != null) {
            obraAtiva = obraCompleta
            GerenciadorDados.salvarUltimaObraAtiva(this, id)
            startActivity(Intent(this, MainActivity::class.java).apply { putExtra("OBRA_ID", id) })
        }
    }

    private fun showCriarObraDialog() {
        val input = EditText(this).apply { 
            hint = "Nome da Obra..." 
            setPadding(40, 40, 40, 40)
        }
        
        AlertDialog.Builder(this)
            .setTitle("Nova Obra")
            .setView(input)
            .setPositiveButton("Criar") { _, _ ->
                val nome = input.text.toString().trim()
                if (nome.isNotEmpty()) {
                    val novaObra = Obra(nome = nome, dataCriacao = SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault()).format(Date()))
                    listaObras.add(novaObra)
                    GerenciadorDados.salvarObra(this, novaObra)
                    adapter.notifyDataSetChanged()
                    atualizarContadorObras()
                    // Abre automaticamente após criar
                    abrirObra(novaObra.id)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun atualizarContadorObras() {
        textStatusLista.text = "PROJETOS SALVOS: ${listaObras.size}"
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}

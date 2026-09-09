package com.example.topografia

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Visor N/E offline; não acessa Bluetooth, GPS ou mapa geográfico. */
class VisorPontosImportadosActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_visor_pontos_importados)
        val id = intent.getLongExtra("OBRA_ID", -1)
        val obra = CadernetasActivity.listaObras.find { it.id == id } ?: GerenciadorArquivosObra.carregarObra(this, id)
        val pontos = obra?.pontos.orEmpty()
        findViewById<TextView>(R.id.txtResumoImportado).text = "FONTE: LEVANTAMENTO IMPORTADO\n${obra?.nome ?: "Obra"} — ${pontos.size} pontos\nCoordenadas N/E projetadas (visor offline)"
        findViewById<PlotView>(R.id.plotImportado).apply { points = pontos; showRoverCursor = false }
        findViewById<Button>(R.id.btnFecharVisor).setOnClickListener { finish() }
    }
}

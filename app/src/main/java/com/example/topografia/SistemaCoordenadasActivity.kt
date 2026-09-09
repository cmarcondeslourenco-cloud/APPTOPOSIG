package com.example.topografia

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class SistemaCoordenadasActivity : AppCompatActivity() {

    private var obraAtiva: Obra? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sistema_coordenadas)
        supportActionBar?.hide()
        obraAtiva = CadernetasActivity.obraAtiva

        val spinnerDatum = findViewById<Spinner>(R.id.spinnerDatum)
        val spinnerZona = findViewById<Spinner>(R.id.spinnerZonaUtm)
        val cardUtm = findViewById<CardView>(R.id.cardZonaUtm)
        val cardLocal = findViewById<CardView>(R.id.cardTopografiaLocal)

        // A obra é a fonte de verdade. O objeto global fica apenas como compatibilidade transitória.
        val sistema = obraAtiva?.configuracao?.sistemaCoordenadas ?: SistemaCoordenadasObra(
            ConfigCoordenadasObra.tipoProjecaoIndex,
            ConfigCoordenadasObra.zonaUtmIndex,
            ConfigCoordenadasObra.ptlOrigemNorte,
            ConfigCoordenadasObra.ptlOrigemEste
        )
        spinnerDatum.setSelection(sistema.datumIndex)
        spinnerZona.setSelection(sistema.zonaUtmIndex)
        findViewById<EditText>(R.id.editPtlNorte).setText(sistema.origemLocalNorte.toString())
        findViewById<EditText>(R.id.editPtlEste).setText(sistema.origemLocalEste.toString())

        // Alterna os campos visíveis conforme a escolha do Datum
        spinnerDatum.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                when (position) {
                    0, 1, 3 -> { // SIRGAS 2000, SAD 69 ou WGS 84 (UTM)
                        cardUtm.visibility = View.VISIBLE
                        cardLocal.visibility = View.GONE
                    }
                    2 -> { // Topografia Local
                        cardUtm.visibility = View.GONE
                        cardLocal.visibility = View.VISIBLE
                    }
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        findViewById<Button>(R.id.btnVoltarTela).setOnClickListener {
            finish()
        }
    }

    override fun onPause() {
        super.onPause()

        val norte = lerCoordenada(R.id.editPtlNorte)
        val este = lerCoordenada(R.id.editPtlEste)
        if (norte == null || este == null) return

        // Coleta e persiste os dados do sistema métrico selecionado para o projeto.
        // Nunca substitui uma origem válida por valores padrão quando há texto inválido.
        val sistema = SistemaCoordenadasObra(
            findViewById<Spinner>(R.id.spinnerDatum).selectedItemPosition,
            findViewById<Spinner>(R.id.spinnerZonaUtm).selectedItemPosition,
            norte,
            este
        )
        obraAtiva?.let { obra ->
            NucleoObra.atualizarSistemaCoordenadas(obra, sistema)
            GerenciadorDados.salvarObra(this, obra)
            Toast.makeText(this, "Sistema de coordenadas salvo na obra '${obra.nome}'.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun lerCoordenada(id: Int): Double? = findViewById<EditText>(id)
        .text
        .toString()
        .trim()
        .replace(',', '.')
        .toDoubleOrNull()
        ?.takeIf { it.isFinite() }
}

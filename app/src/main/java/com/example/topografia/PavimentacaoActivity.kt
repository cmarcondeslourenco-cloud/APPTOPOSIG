package com.example.topografia

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.topografia.pavimentacao.MotorPavimentacao
import com.example.topografia.pavimentacao.TipoCamadaPavimento
import java.util.Locale

class PavimentacaoActivity : AppCompatActivity() {

    private lateinit var spinnerCamada: Spinner
    private lateinit var editCotaInferior: EditText
    private lateinit var editEspessuraProj: EditText
    private lateinit var editCotaAtual: EditText
    private lateinit var txtStatus: TextView
    private lateinit var txtEspessuraReal: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pavimentacao)
        supportActionBar?.title = "Controle de Pavimento"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        spinnerCamada = findViewById(R.id.spinnerPavimentoCamada)
        editCotaInferior = findViewById(R.id.editPavimentoCotaInferior)
        editEspessuraProj = findViewById(R.id.editPavimentoEspessuraProj)
        editCotaAtual = findViewById(R.id.editPavimentoCotaAtual)
        txtStatus = findViewById(R.id.txtPavimentoStatus)
        txtEspessuraReal = findViewById(R.id.txtPavimentoEspessuraReal)

        spinnerCamada.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, TipoCamadaPavimento.entries.map { it.name })

        findViewById<Button>(R.id.btnPavimentoVerificar).setOnClickListener { verificar() }
        findViewById<Button>(R.id.btnPavimentoVoltar).setOnClickListener { finish() }
        
        editCotaAtual.setText("0.000")
    }

    private fun verificar() {
        val cBase = lerNumero(editCotaInferior, "a cota da base") ?: return
        val eProj = lerNumero(editEspessuraProj, "a espessura de projeto") ?: return
        val cTopo = lerNumero(editCotaAtual, "a cota do topo") ?: return
        if (eProj <= 0) {
            editEspessuraProj.error = "A espessura de projeto deve ser maior que zero."
            editEspessuraProj.requestFocus()
            return
        }

        runCatching {
            val res = MotorPavimentacao.calcularControleEspessura(cBase, cTopo, eProj)
            
            txtStatus.text = res.status
            txtStatus.setTextColor(if (res.status == "CONFORME") android.graphics.Color.parseColor("#2E7D32") else android.graphics.Color.RED)
            txtEspessuraReal.text = String.format(Locale.US, "Espessura Real: %.1f cm", res.espessuraReal * 100)
            
        }.onFailure { Toast.makeText(this, "Não foi possível verificar o pavimento: ${it.message}", Toast.LENGTH_LONG).show() }
    }

    private fun lerNumero(campo: EditText, nome: String): Double? {
        val valor = campo.text.toString().trim().replace(',', '.').toDoubleOrNull()
        if (valor == null || !valor.isFinite()) {
            campo.error = "Informe $nome com um número válido."
            campo.requestFocus()
            return null
        }
        return valor
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}

package com.example.topografia

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.topografia.drenagem.MotorDrenagem
import java.util.Locale

class DrenagemActivity : AppCompatActivity() {

    private lateinit var editCotaRef: EditText
    private lateinit var editDeclividade: EditText
    private lateinit var editDistancia: EditText
    private lateinit var txtCotaNecessaria: TextView
    private lateinit var txtProfundidade: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_drenagem)
        supportActionBar?.title = "Drenagem - Campo"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        editCotaRef = findViewById(R.id.editDrenagemCotaRef)
        editDeclividade = findViewById(R.id.editDrenagemDeclividade)
        editDistancia = findViewById(R.id.editDrenagemDistancia)
        txtCotaNecessaria = findViewById(R.id.txtDrenagemCotaNecessaria)
        txtProfundidade = findViewById(R.id.txtDrenagemProfundidade)

        findViewById<Button>(R.id.btnDrenagemCalcular).setOnClickListener { calcular() }
        findViewById<Button>(R.id.btnDrenagemVoltar).setOnClickListener { finish() }
    }

    private fun calcular() {
        val cotaRef = lerNumero(editCotaRef, "a cota de referência") ?: return
        val decliv = lerNumero(editDeclividade, "a declividade") ?: return
        val dist = lerNumero(editDistancia, "a distância") ?: return
        if (dist < 0) {
            editDistancia.error = "A distância não pode ser negativa."
            editDistancia.requestFocus()
            return
        }

        runCatching {
            val cotaTerreno = (cotaRef + 2.0)
            
            val res = MotorDrenagem.calcularCotaFundo(cotaRef, dist, decliv, cotaTerreno)
            
            txtCotaNecessaria.text = String.format(Locale.US, "%.3f m", res.cotaNecessaria)
            txtProfundidade.text = String.format(Locale.US, "Profundidade: %.2f m", res.profundidadeEscavacao)
            
            if (res.alertaEmpoçamento) {
                Toast.makeText(this, "Aviso: Declividade baixa!", Toast.LENGTH_LONG).show()
            }
        }.onFailure { Toast.makeText(this, "Não foi possível calcular a drenagem: ${it.message}", Toast.LENGTH_LONG).show() }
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

package com.example.topografia

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

/** Área independente para apoio geométrico; não cria divisa legal ou cadastral. */
class DivisaoAreasActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_divisao_areas)
        val vertices = findViewById<EditText>(R.id.edtVerticesDivisao)
        val fracao = findViewById<EditText>(R.id.edtFracaoDivisao)
        val resultado = findViewById<TextView>(R.id.txtResultadoDivisao)

        findViewById<Button>(R.id.btnCalcularDivisao).setOnClickListener {
            resultado.text = calcular(vertices.text.toString(), fracao.text.toString())
        }
        findViewById<Button>(R.id.btnLimparDivisao).setOnClickListener {
            vertices.text.clear()
            fracao.setText("50")
            resultado.text = getString(R.string.divisao_sem_resultado)
        }
        findViewById<Button>(R.id.btnMapaDivisao).setOnClickListener {
            startActivity(android.content.Intent(this, UnifiedMapActivity::class.java)
                .putExtra(UnifiedMapActivity.EXTRA_MODULO, ModuloOperacional.DIVISAO_DE_AREAS.name))
        }
        findViewById<Button>(R.id.btnVoltarDivisao).setOnClickListener { finish() }
    }

    private fun calcular(textoVertices: String, textoPercentual: String): String = try {
        val poligono = EntradaDivisaoArea.lerVertices(textoVertices)
        val fracao = EntradaDivisaoArea.lerPercentual(textoPercentual)
        val resultado = DivisorAreaPlano.dividirVertical(poligono, fracao)
        String.format(
            Locale("pt", "BR"),
            "Área total: %.3f m²\nParte A: %.3f m²\nParte B: %.3f m²\nLinha de apoio E: %.3f m",
            resultado.areaTotal,
            resultado.areaParteA,
            resultado.areaParteB,
            resultado.coordenadaEsteDaDivisa
        )
    } catch (erro: IllegalArgumentException) {
        erro.message ?: "Não foi possível calcular a divisão."
    }
}

package com.example.topografia

import android.content.Context
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.topografia.domain.CogoGeometria

/**
 * Interface de diálogo para configurar a divisão de áreas.
 */
object DivisaoAreaDialog {

    fun exibir(
        context: Context,
        poligono: List<Point>,
        onDivisaoConcluida: (List<Point>) -> Unit
    ) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_divisao_area, null)
        val editArea = view.findViewById<EditText>(R.id.editAreaAlvoCogo)
        val spinnerVertice = view.findViewById<Spinner>(R.id.spinnerVerticeCogo)
        
        // Carrega vértices no spinner
        val nomesVertices = poligono.map { "${it.name} (${it.code})" }
        spinnerVertice.adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, nomesVertices)

        val dialog = AlertDialog.Builder(context)
            .setTitle("COGO - Divisão de Lote")
            .setView(view)
            .setPositiveButton("Calcular", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val areaAlvo = editArea.text.toString().trim().replace(',', '.').toDoubleOrNull()
                if (areaAlvo == null || !areaAlvo.isFinite() || areaAlvo <= 0.0) {
                    editArea.error = "Informe uma área alvo maior que zero."
                    editArea.requestFocus()
                    return@setOnClickListener
                }

                runCatching {
                    CogoGeometria.dividirAreaParalela(poligono, spinnerVertice.selectedItemPosition, areaAlvo)
                }.onSuccess { novosPontos ->
                    if (novosPontos.isEmpty()) {
                        Toast.makeText(context, "Não foi possível dividir esta geometria com a área informada.", Toast.LENGTH_LONG).show()
                    } else {
                        onDivisaoConcluida(novosPontos)
                        dialog.dismiss()
                    }
                }.onFailure {
                    Toast.makeText(context, "Não foi possível calcular a divisão: ${it.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
        dialog.show()
    }
}

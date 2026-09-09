package com.example.topografia

import android.content.Context
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog

object CriarCamadaDialog {

    fun exibirDialogNovaCamada(context: Context, onCamadaCriada: (CamadaSig) -> Unit) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_criar_camada_sig, null)

        val editNomeCamada = view.findViewById<EditText>(R.id.editNomeCamada)
        val radioGroupGeometria = view.findViewById<RadioGroup>(R.id.radioGroupGeometria)
        val editAtributos = view.findViewById<EditText>(R.id.editAtributosSeparadosPorVirgula)

        AlertDialog.Builder(context)
            .setTitle("Criar Nova Camada SIG")
            .setView(view)
            .setPositiveButton("Criar") { _, _ ->
                val nome = editNomeCamada.text.toString().trim()
                val atributosStr = editAtributos.text.toString().trim()

                if (nome.isEmpty()) {
                    Toast.makeText(context, "Insira um nome para a camada!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                // Identifica a geometria selecionada
                val tipoGeometria = when (radioGroupGeometria.checkedRadioButtonId) {
                    R.id.radioLinha -> TipoGeometriaSig.LINHA
                    R.id.radioPoligono -> TipoGeometriaSig.POLIGONO
                    else -> TipoGeometriaSig.PONTO
                }

                // Converte a string de atributos dividida por vírgula em campos
                val listaCampos = atributosStr.split(",")
                    .filter { it.isNotBlank() }
                    .map { CampoAtributo(nome = it.trim(), tipoDado = "TEXTO") }

                val camadaCriada = GerenciadorCamadasSig.criarCamada(nome, tipoGeometria, listaCampos)
                onCamadaCriada(camadaCriada)
                Toast.makeText(context, "Camada '$nome' criada com sucesso!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}

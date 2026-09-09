package com.example.topografia

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial

class ConfiguracaoToleranciasActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tolerancias)

        supportActionBar?.hide()

        // 1. Carregar Tolerâncias (GerenciadorDados)
        val configTol = GerenciadorDados.obterTolerancias(this)
        val medicaoObra = ContextoObraAtiva.medicao()
        
        // 2. Carregar Automação (ConfigColetaAutomatizada)
        ConfigColetaAutomatizada.carregar(this)

        val editEpochs = findViewById<EditText>(R.id.editEpochs)
        val switchPrecision = findViewById<SwitchMaterial>(R.id.switchCheckPrecision)
        val editLimitH = findViewById<EditText>(R.id.editLimitH)
        val editLimitV = findViewById<EditText>(R.id.editLimitV)
        val switchGdop = findViewById<SwitchMaterial>(R.id.switchCheckGdop)
        val editLimitGdop = findViewById<EditText>(R.id.editLimitGdop)
        val switchMean = findViewById<SwitchMaterial>(R.id.switchCheckMean)
        val editMeanLimitH = findViewById<EditText>(R.id.editMeanLimitH)
        val editMeanLimitV = findViewById<EditText>(R.id.editMeanLimitV)
        
        // Automação
        val switchAutoTime = findViewById<SwitchMaterial>(R.id.switchColetaTempo)
        val editTime = findViewById<EditText>(R.id.editIntervaloTempo)
        val spinnerTimeUnit = findViewById<Spinner>(R.id.spinnerUnidadeTempo)
        val switchAutoDist = findViewById<SwitchMaterial>(R.id.switchColetaDist)
        val editDist = findViewById<EditText>(R.id.editIntervaloDist)

        // Preencher UI - Tolerâncias
        editEpochs.setText((medicaoObra?.epocasMinimas ?: configTol.epochs).toString())
        switchPrecision.isChecked = configTol.verificarPrecisao
        editLimitH.setText((medicaoObra?.limitePrecisaoHorizontal ?: configTol.limiteH).toString())
        editLimitV.setText((medicaoObra?.limitePrecisaoVertical ?: configTol.limiteV).toString())
        switchGdop.isChecked = configTol.verificarGdop
        editLimitGdop.setText(configTol.limiteGdop.toString())
        switchMean.isChecked = configTol.verificarMedia
        editMeanLimitH.setText(configTol.limiteMediaH.toString())
        editMeanLimitV.setText(configTol.limiteMediaV.toString())
        
        // Preencher UI - Automação
        switchAutoTime.isChecked = ConfigColetaAutomatizada.autoTempoAtivo
        editTime.setText(ConfigColetaAutomatizada.intervaloTempo.toString())
        spinnerTimeUnit.setSelection(ConfigColetaAutomatizada.unidadeTempo)
        switchAutoDist.isChecked = ConfigColetaAutomatizada.autoDistanciaAtiva
        editDist.setText(ConfigColetaAutomatizada.intervaloDistancia.toString())

        findViewById<Button>(R.id.btnSalvarTolerancias).setOnClickListener {
            val epochs = lerInteiroPositivo(editEpochs, "o número mínimo de épocas") ?: return@setOnClickListener
            val limiteH = lerDecimalPositivo(editLimitH, "o limite horizontal") ?: return@setOnClickListener
            val limiteV = lerDecimalPositivo(editLimitV, "o limite vertical") ?: return@setOnClickListener
            val limiteGdop = lerDecimalPositivo(editLimitGdop, "o limite de GDOP") ?: return@setOnClickListener
            val limiteMediaH = lerDecimalPositivo(editMeanLimitH, "o limite horizontal da média") ?: return@setOnClickListener
            val limiteMediaV = lerDecimalPositivo(editMeanLimitV, "o limite vertical da média") ?: return@setOnClickListener
            val intervaloTempo = lerInteiroPositivo(editTime, "o intervalo de tempo") ?: return@setOnClickListener
            val intervaloDistancia = lerDecimalPositivo(editDist, "o intervalo de distância") ?: return@setOnClickListener

            // Salvar Tolerâncias
            val novaConfigTol = GerenciadorDados.ConfiguracaoTolerancia(
                epochs = epochs,
                verificarPrecisao = switchPrecision.isChecked,
                limiteH = limiteH,
                limiteV = limiteV,
                verificarGdop = switchGdop.isChecked,
                limiteGdop = limiteGdop,
                verificarMedia = switchMean.isChecked,
                limiteMediaH = limiteMediaH,
                limiteMediaV = limiteMediaV
            )
            GerenciadorDados.salvarTolerancias(this, novaConfigTol)
            CadernetasActivity.obraAtiva?.let { obra ->
                obra.configuracao.medicao = ConfiguracaoMedicaoObra(
                    epocasMinimas = novaConfigTol.epochs.coerceAtLeast(1),
                    exigirRtkFix = obra.configuracao.medicao.exigirRtkFix,
                    limitePrecisaoHorizontal = novaConfigTol.limiteH,
                    limitePrecisaoVertical = novaConfigTol.limiteV
                )
                GerenciadorDados.salvarObra(this, obra)
            }
            
            // Salvar Automação
            ConfigColetaAutomatizada.autoTempoAtivo = switchAutoTime.isChecked
            ConfigColetaAutomatizada.intervaloTempo = intervaloTempo
            ConfigColetaAutomatizada.unidadeTempo = spinnerTimeUnit.selectedItemPosition
            ConfigColetaAutomatizada.autoDistanciaAtiva = switchAutoDist.isChecked
            ConfigColetaAutomatizada.intervaloDistancia = intervaloDistancia
            ConfigColetaAutomatizada.salvar(this)

            Toast.makeText(this, "Configurações salvas${if (CadernetasActivity.obraAtiva != null) " na obra ativa" else ""}!", Toast.LENGTH_SHORT).show()
            finish()
        }

        findViewById<Button>(R.id.btnVoltarTela).setOnClickListener {
            finish()
        }
    }

    private fun lerInteiroPositivo(campo: EditText, nome: String): Int? {
        val valor = campo.text.toString().trim().toIntOrNull()
        if (valor == null || valor <= 0) {
            campo.error = "Informe $nome como inteiro maior que zero."
            campo.requestFocus()
            return null
        }
        return valor
    }

    private fun lerDecimalPositivo(campo: EditText, nome: String): Double? {
        val valor = campo.text.toString().trim().replace(',', '.').toDoubleOrNull()
        if (valor == null || !valor.isFinite() || valor <= 0.0) {
            campo.error = "Informe $nome como número maior que zero."
            campo.requestFocus()
            return null
        }
        return valor
    }
}

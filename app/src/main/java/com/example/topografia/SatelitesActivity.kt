package com.example.topografia

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial

class SatelitesActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_satelites)

        supportActionBar?.hide()

        val switchGps = findViewById<SwitchMaterial>(R.id.switchGps)
        val switchGlonass = findViewById<SwitchMaterial>(R.id.switchGlonass)
        val switchGalileo = findViewById<SwitchMaterial>(R.id.switchGalileo)
        val switchBeidou = findViewById<SwitchMaterial>(R.id.switchBeidou)

        // 1. Carrega os estados do objeto global
        switchGps.isChecked = ConfigSatelites.gpsAtivo
        switchGlonass.isChecked = ConfigSatelites.glonassAtivo
        switchGalileo.isChecked = ConfigSatelites.galileoAtivo
        switchBeidou.isChecked = ConfigSatelites.beidouAtivo

        // 2. Define os escutadores para alteração em tempo de execução
        switchGps.setOnCheckedChangeListener { _, isChecked ->
            ConfigSatelites.gpsAtivo = isChecked
            exibirToastFeedback("GPS", isChecked)
        }

        switchGlonass.setOnCheckedChangeListener { _, isChecked ->
            ConfigSatelites.glonassAtivo = isChecked
            exibirToastFeedback("GLONASS", isChecked)
        }

        switchGalileo.setOnCheckedChangeListener { _, isChecked ->
            ConfigSatelites.galileoAtivo = isChecked
            exibirToastFeedback("Galileo", isChecked)
        }

        switchBeidou.setOnCheckedChangeListener { _, isChecked ->
            ConfigSatelites.beidouAtivo = isChecked
            exibirToastFeedback("BeiDou", isChecked)
        }

        // Botão Voltar Padrão do Projeto
        findViewById<Button>(R.id.btnVoltarTela).setOnClickListener {
            finish()
        }
    }

    private fun exibirToastFeedback(constelacao: String, ativo: Boolean) {
        val statusText = if (ativo) "ativada" else "desativada"
        Toast.makeText(this, "Constelação $constelacao $statusText para o cálculo.", Toast.LENGTH_SHORT).show()
    }
}

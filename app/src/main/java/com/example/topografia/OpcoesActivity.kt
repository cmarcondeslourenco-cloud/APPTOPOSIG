package com.example.topografia

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial

class OpcoesActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_opcoes)
        supportActionBar?.hide()

        val switchSatelite = findViewById<SwitchMaterial>(R.id.switchMapaSatelite)

        // Carrega o estado atual configurado
        ConfigColetaAutomatizada.carregar(this)
        switchSatelite.isChecked = ConfigColetaAutomatizada.mapaSateliteAtivo

        // Escuta a mudança do operador
        switchSatelite.setOnCheckedChangeListener { _, isChecked ->
            ConfigColetaAutomatizada.mapaSateliteAtivo = isChecked
            ConfigColetaAutomatizada.salvar(this)
            Toast.makeText(this, if (isChecked) "Imagens de satélite ativadas" else "Mapa vetorial ativado", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnVoltarTela).setOnClickListener {
            finish()
        }
    }
}
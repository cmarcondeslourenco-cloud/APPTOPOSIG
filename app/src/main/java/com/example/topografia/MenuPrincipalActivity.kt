package com.example.topografia

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.util.Locale

class MenuPrincipalActivity : AppCompatActivity() {

    override fun onResume() {
        super.onResume()
        
        if (CadernetasActivity.obraAtiva == null) {
            val ultimaId = GerenciadorDados.obterUltimaObraAtiva(this)
            if (ultimaId != -1L) {
                val obraCompleta = GerenciadorArquivosObra.carregarObra(this, ultimaId)
                if (obraCompleta != null) {
                    CadernetasActivity.obraAtiva = obraCompleta
                }
            }
        }

        val estado = findViewById<TextView>(R.id.textEstadoOperacional)
        val obra = CadernetasActivity.obraAtiva
        estado.text = if (obra == null) {
            "OFFLINE FIRST • selecione uma obra"
        } else {
            "OBRA ATIVA • ${obra.nome.uppercase()}"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu_principal)

        findViewById<View>(R.id.cardObra).setOnClickListener {
            AudioFeedback.bipClick()
            startActivity(Intent(this, CadernetasActivity::class.java))
        }

        findViewById<View>(R.id.cardCoordenadas).setOnClickListener {
            AudioFeedback.bipClick()
            startActivity(Intent(this, SistemaCoordenadasActivity::class.java))
        }

        findViewById<View>(R.id.cardTerraplenagem).setOnClickListener {
            AudioFeedback.bipClick()
            startActivity(Intent(this, TerraplenagemActivity::class.java))
        }

        findViewById<View>(R.id.cardConfigRover).setOnClickListener {
            AudioFeedback.bipClick()
            startActivity(Intent(this, BluetoothPairActivity::class.java))
        }

        findViewById<View>(R.id.cardSIG).setOnClickListener {
            AudioFeedback.bipClick()
            startActivity(Intent(this, SigActivity::class.java))
        }

        findViewById<View>(R.id.cardIA).setOnClickListener {
            AudioFeedback.bipClick()
            startActivity(Intent(this, AssistenteOperacionalActivity::class.java))
        }
    }
}

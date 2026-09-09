package com.example.topografia

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView

/**
 * Painel de entrada compatível com o controlador de campo. As telas Compose
 * permanecem disponíveis onde já foram adotadas; a inicial usa Views para não
 * acionar a falha de hover observada no Android do Moto G durante operação.
 */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<MaterialCardView?>(R.id.btnInicioAssistente)?.setOnClickListener {
            startActivity(Intent(this, AssistenteOperacionalActivity::class.java)
                .putExtra(AssistenteOperacionalActivity.EXTRA_MODULO, ModuloOperacional.LEVANTAMENTO_TOPOGRAFICO.name))
        }
        findViewById<MaterialCardView?>(R.id.btnInicioOperacoes)?.setOnClickListener {
            startActivity(Intent(this, LevantamentoTopograficoActivity::class.java))
        }
        findViewById<MaterialCardView?>(R.id.btnInicioSig)?.setOnClickListener {
            startActivity(Intent(this, UnifiedMapActivity::class.java)
                .putExtra(UnifiedMapActivity.EXTRA_MODULO, ModuloOperacional.SIG.name))
        }
        findViewById<MaterialCardView?>(R.id.btnInicioTerraplenagem)?.setOnClickListener {
            startActivity(Intent(this, TerraplenagemActivity::class.java))
        }
        findViewById<MaterialCardView?>(R.id.btnInicioAreas)?.setOnClickListener {
            startActivity(Intent(this, UnifiedMapActivity::class.java)
                .putExtra(UnifiedMapActivity.EXTRA_MODULO, ModuloOperacional.DIVISAO_DE_AREAS.name))
        }
        findViewById<Button?>(R.id.btnInicioConfiguracoes)?.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    private fun abrirSig(projetos: Boolean = false) {
        startActivity(Intent(this, SigActivity::class.java).apply {
            putExtra("abrir_projetos", projetos)
            putExtra("abrir_mapa", !projetos)
        })
    }
}

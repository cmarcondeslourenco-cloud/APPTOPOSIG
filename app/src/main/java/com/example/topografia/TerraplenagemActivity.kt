package com.example.topografia

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Área isolada para conferência de terraplenagem e revisão técnica. */
class TerraplenagemActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_terraplenagem)

        findViewById<Button>(R.id.btnTerrapSelecionarObra).setOnClickListener {
            startActivity(Intent(this, SigActivity::class.java).putExtra("abrir_projetos", true))
        }
        findViewById<Button>(R.id.btnTerrapAnalise).setOnClickListener {
            startActivity(Intent(this, AssistenteOperacionalActivity::class.java)
                .putExtra(AssistenteOperacionalActivity.EXTRA_INTENCAO, "TERRAPLENAGEM")
                .putExtra(AssistenteOperacionalActivity.EXTRA_MODULO, ModuloOperacional.TERRAPLENAGEM.name))
        }
        findViewById<Button>(R.id.btnTerrapMapa).setOnClickListener {
            startActivity(Intent(this, UnifiedMapActivity::class.java)
                .putExtra(UnifiedMapActivity.EXTRA_MODULO, ModuloOperacional.TERRAPLENAGEM.name))
        }
        findViewById<Button>(R.id.btnTerrapVoltar).setOnClickListener { finish() }
        
        atualizarHeader()
    }

    override fun onResume() {
        super.onResume()
        atualizarHeader()
    }

    private fun atualizarHeader() {
        val obra = SessaoSIG.projetoAtivo
        findViewById<TextView>(R.id.tvHeaderTitulo)?.text = "TERRAPLANAGEM"
        findViewById<TextView>(R.id.tvHeaderProjeto)?.text = obra?.nome ?: "Nenhuma obra carregada"

        val hasProject = obra != null
        findViewById<Button>(R.id.btnTerrapMapa).isEnabled = hasProject
        findViewById<Button>(R.id.btnTerrapAnalise).isEnabled = hasProject
        
        findViewById<View>(R.id.terrapHeader).alpha = if (hasProject) 1.0f else 0.6f
    }
}

package com.example.topografia

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/** Compatibilidade para rotas antigas: a jornada de campo agora é topográfica. */
class OperacoesCampoActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, LevantamentoTopograficoActivity::class.java))
        finish()
    }
}

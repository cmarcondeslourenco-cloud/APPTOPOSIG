package com.example.topografia

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class FerramentasActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ferramentas)

        // 0. OBRAS (Redireciona para o Gerenciador de Cadernetas existente)
        findViewById<android.view.View>(R.id.cardObras).setOnClickListener {
            startActivity(Intent(this, CadernetasActivity::class.java))
        }

        // 1. Botão/Cartão de Códigos (Adicionar / Importar TXT)
        findViewById<android.view.View>(R.id.cardCodigos).setOnClickListener {
            startActivity(Intent(this, BibliotecaCodigosActivity::class.java))
        }

        // 2. Botão/Cartão de Satélites (Ativar/Desativar Constelações)
        findViewById<android.view.View>(R.id.cardSatélites).setOnClickListener {
            startActivity(Intent(this, SatelitesActivity::class.java))
        }

        // 3. Botão/Cartão de Opções (Rastreio por Tempo / Distância)
        findViewById<android.view.View>(R.id.cardOpcoes).setOnClickListener {
            startActivity(Intent(this, OpcoesActivity::class.java))
        }

        // 4. Botão/Cartão de Tolerâncias (Limites RMS H e V)
        findViewById<android.view.View>(R.id.cardTolerancias).setOnClickListener {
            startActivity(Intent(this, ConfiguracaoToleranciasActivity::class.java))
        }

        // 5. Botão/Cartão da Nova Locação Avançada (Radar Tridimensional)
        findViewById<android.view.View>(R.id.cardLocacao).setOnClickListener {
            startActivity(Intent(this, LocacaoActivity::class.java))
        }

        // 6. Botão/Cartão Shift Base (Translação)
        findViewById<android.view.View>(R.id.cardShiftBase).setOnClickListener {
            startActivity(Intent(this, ShiftBaseActivity::class.java))
        }

        // 7. Botão/Cartão SIG (Gestão Espacial)
        findViewById<android.view.View>(R.id.cardSig).setOnClickListener {
            AudioFeedback.bipClick()
            startActivity(Intent(this, SigActivity::class.java))
        }

        findViewById<android.view.View>(R.id.cardTerraplenagem).setOnClickListener {
            startActivity(Intent(this, TerraplenagemActivity::class.java))
        }

        findViewById<android.view.View>(R.id.cardOrdensServico).setOnClickListener {
            startActivity(Intent(this, OrdemServicoActivity::class.java))
        }

        findViewById<android.view.View>(R.id.cardDrenagem).setOnClickListener {
            startActivity(Intent(this, DrenagemActivity::class.java))
        }

        findViewById<android.view.View>(R.id.cardPavimentacao).setOnClickListener {
            startActivity(Intent(this, PavimentacaoActivity::class.java))
        }

        // Botão Voltar Físico (Padrão do Projeto)
        findViewById<android.widget.Button>(R.id.btnVoltarTela).setOnClickListener {
            finish()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

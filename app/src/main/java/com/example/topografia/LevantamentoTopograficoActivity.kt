package com.example.topografia

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

/** Área exclusiva da jornada de levantamento; não contém atalhos SIG ou de terraplenagem. */
class LevantamentoTopograficoActivity : AppCompatActivity() {
    private val selecionarObraTopografica = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultado ->
        if (resultado.resultCode == RESULT_OK) {
            Toast.makeText(this, "Obra selecionada. Agora configure Base/Rover.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_levantamento_topografico)

        findViewById<Button>(R.id.btnTopoAssistente).setOnClickListener {
            startActivity(Intent(this, AssistenteOperacionalActivity::class.java)
                .putExtra(AssistenteOperacionalActivity.EXTRA_INTENCAO, "COLETA_DADOS")
                .putExtra(AssistenteOperacionalActivity.EXTRA_MODULO, ModuloOperacional.LEVANTAMENTO_TOPOGRAFICO.name))
        }
        findViewById<Button>(R.id.btnTopoColetar).setOnClickListener { abrirColeta() }
        findViewById<Button>(R.id.btnTopoPontoManual).setOnClickListener { abrirPontoManual() }
        findViewById<Button>(R.id.btnTopoColetaVoz).setOnClickListener { abrirColetaPorVoz() }
        findViewById<View>(R.id.btnTopoCaderneta).setOnClickListener { abrirCaderneta() }
        findViewById<View>(R.id.btnTopoVisorOffline).setOnClickListener { abrirVisorOffline() }
        findViewById<Button>(R.id.btnTopoMapa).setOnClickListener {
            startActivity(Intent(this, MapaOperacionalActivity::class.java))
        }
        findViewById<Button>(R.id.btnTopoBaseRover).setOnClickListener { abrirPerfilBaseRover() }
        findViewById<Button>(R.id.btnTopoVoltar).setOnClickListener { finish() }
        
        atualizarHeader()
    }

    override fun onResume() {
        super.onResume()
        atualizarHeader()
    }

    private fun atualizarHeader() {
        val obra = SessaoSIG.projetoAtivo
        findViewById<TextView>(R.id.tvHeaderProjeto)?.text = obra?.nome ?: "Projeto: Nenhum ativo"
    }

    private fun obraAtivaOuProjetos(): Obra? {
        val obra = SessaoSIG.projetoAtivo
        if (obra == null) {
            selecionarObraTopografica.launch(Intent(this, ObraTopograficaActivity::class.java))
        }
        return obra
    }

    private fun abrirColeta() {
        val obra = obraAtivaOuProjetos() ?: return
        startActivity(Intent(this, ColetaDadosActivity::class.java).putExtra(ColetaDadosActivity.EXTRA_OBRA_ID, obra.id))
    }

    private fun abrirCaderneta() {
        val obra = obraAtivaOuProjetos() ?: return
        startActivity(Intent(this, CadernetaObraActivity::class.java).putExtra(CadernetaObraActivity.EXTRA_OBRA_ID, obra.id))
    }

    private fun abrirPontoManual() {
        val obra = obraAtivaOuProjetos() ?: return
        ColetaPontoDialog.exibirDialogColeta(
            context = this,
            pontosExistentes = obra.pontosColetados,
            exibirCamadasSig = false
        ) { ponto ->
            obra.pontosColetados.add(ponto)
            GerenciadorDados.salvarObra(this, obra)
        }
    }

    private fun abrirVisorOffline() {
        val obra = obraAtivaOuProjetos() ?: return
        startActivity(Intent(this, VisorOfflineActivity::class.java)
            .putExtra(VisorOfflineActivity.EXTRA_OBRA_ID, obra.id))
    }

    private fun abrirColetaPorVoz() {
        val obra = obraAtivaOuProjetos() ?: return
        startActivity(Intent(this, ColetaPorVozActivity::class.java)
            .putExtra(ColetaPorVozActivity.EXTRA_OBRA_ID, obra.id))
    }

    private fun abrirPerfilBaseRover() {
        val obra = obraAtivaOuProjetos() ?: return
        startActivity(Intent(this, ConfiguracaoBaseRoverActivity::class.java)
            .putExtra(ConfiguracaoBaseRoverActivity.EXTRA_OBRA_ID, obra.id))
    }
}

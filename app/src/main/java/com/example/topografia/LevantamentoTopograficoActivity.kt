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
    private enum class AcaoDependenteDeObra {
        COLETA,
        PONTO_MANUAL,
        COLETA_POR_VOZ,
        CADERNETA,
        VISOR_OFFLINE,
        BASE_ROVER
    }

    private var acaoPendente: AcaoDependenteDeObra? = null

    private val selecionarObraTopografica = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultado ->
        if (resultado.resultCode == RESULT_OK) {
            val obra = SessaoSIG.projetoAtivo
            val acao = acaoPendente
            acaoPendente = null
            atualizarHeader()
            if (obra != null && acao != null) {
                executarAcao(acao, obra)
            } else if (obra == null) {
                Toast.makeText(this, "A obra não pôde ser selecionada.", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_levantamento_topografico)
        acaoPendente = savedInstanceState?.getString(STATE_ACAO_PENDENTE)
            ?.let { nome -> runCatching { AcaoDependenteDeObra.valueOf(nome) }.getOrNull() }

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
            startActivity(Intent(this, UnifiedMapActivity::class.java)
                .putExtra(UnifiedMapActivity.EXTRA_MODULO, ModuloOperacional.TOPOGRAFIA.name))
        }
        findViewById<Button>(R.id.btnTopoBaseRover).setOnClickListener { abrirPerfilBaseRover() }
        findViewById<Button>(R.id.btnTopoVoltar).setOnClickListener { finish() }
        
        atualizarHeader()
    }

    override fun onResume() {
        super.onResume()
        atualizarHeader()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        acaoPendente?.let { outState.putString(STATE_ACAO_PENDENTE, it.name) }
        super.onSaveInstanceState(outState)
    }

    private fun atualizarHeader() {
        val obra = SessaoSIG.projetoAtivo
        findViewById<TextView>(R.id.tvHeaderProjeto)?.text = obra?.nome ?: "Projeto: Nenhum ativo"
    }

    private fun obraAtivaOuSelecionar(acao: AcaoDependenteDeObra): Obra? {
        val obra = SessaoSIG.projetoAtivo
        if (obra == null) {
            acaoPendente = acao
            selecionarObraTopografica.launch(
                Intent(this, ObraTopograficaActivity::class.java)
                    .putExtra(ObraTopograficaActivity.EXTRA_FINALIDADE_SELECAO, finalidadeDaAcao(acao))
            )
        }
        return obra
    }

    private fun finalidadeDaAcao(acao: AcaoDependenteDeObra): String = when (acao) {
        AcaoDependenteDeObra.COLETA -> "iniciar a coleta rastreável"
        AcaoDependenteDeObra.PONTO_MANUAL -> "registrar um ponto manual"
        AcaoDependenteDeObra.COLETA_POR_VOZ -> "iniciar a coleta por voz"
        AcaoDependenteDeObra.CADERNETA -> "abrir a caderneta P-N-E-Z"
        AcaoDependenteDeObra.VISOR_OFFLINE -> "abrir o visor offline"
        AcaoDependenteDeObra.BASE_ROVER -> "configurar Base/Rover"
    }

    private fun abrirColeta() {
        obraAtivaOuSelecionar(AcaoDependenteDeObra.COLETA)?.let { obra ->
            executarAcao(AcaoDependenteDeObra.COLETA, obra)
        }
    }

    private fun abrirCaderneta() {
        obraAtivaOuSelecionar(AcaoDependenteDeObra.CADERNETA)?.let { obra ->
            executarAcao(AcaoDependenteDeObra.CADERNETA, obra)
        }
    }

    private fun abrirPontoManual() {
        obraAtivaOuSelecionar(AcaoDependenteDeObra.PONTO_MANUAL)?.let { obra ->
            executarAcao(AcaoDependenteDeObra.PONTO_MANUAL, obra)
        }
    }

    private fun abrirVisorOffline() {
        obraAtivaOuSelecionar(AcaoDependenteDeObra.VISOR_OFFLINE)?.let { obra ->
            executarAcao(AcaoDependenteDeObra.VISOR_OFFLINE, obra)
        }
    }

    private fun abrirColetaPorVoz() {
        obraAtivaOuSelecionar(AcaoDependenteDeObra.COLETA_POR_VOZ)?.let { obra ->
            executarAcao(AcaoDependenteDeObra.COLETA_POR_VOZ, obra)
        }
    }

    private fun abrirPerfilBaseRover() {
        obraAtivaOuSelecionar(AcaoDependenteDeObra.BASE_ROVER)?.let { obra ->
            executarAcao(AcaoDependenteDeObra.BASE_ROVER, obra)
        }
    }

    private fun executarAcao(acao: AcaoDependenteDeObra, obra: Obra) {
        when (acao) {
            AcaoDependenteDeObra.COLETA -> {
                SessaoSIG.projetoAtivo = obra
                startActivity(Intent(this, UnifiedMapActivity::class.java)
                    .putExtra(UnifiedMapActivity.EXTRA_MODULO, ModuloOperacional.TOPOGRAFIA.name))
            }
            AcaoDependenteDeObra.PONTO_MANUAL -> {
                ColetaPontoDialog.exibirDialogColeta(
                    context = this,
                    pontosExistentes = obra.pontosColetados,
                    exibirCamadasSig = false
                ) { ponto ->
                    obra.pontosColetados.add(ponto)
                    GerenciadorDados.salvarObra(this, obra)
                }
            }
            AcaoDependenteDeObra.COLETA_POR_VOZ -> {
                startActivity(Intent(this, ColetaPorVozActivity::class.java)
                    .putExtra(ColetaPorVozActivity.EXTRA_OBRA_ID, obra.id))
            }
            AcaoDependenteDeObra.CADERNETA -> {
                startActivity(Intent(this, CadernetaObraActivity::class.java)
                    .putExtra(CadernetaObraActivity.EXTRA_OBRA_ID, obra.id))
            }
            AcaoDependenteDeObra.VISOR_OFFLINE -> {
                startActivity(Intent(this, VisorOfflineActivity::class.java)
                    .putExtra(VisorOfflineActivity.EXTRA_OBRA_ID, obra.id))
            }
            AcaoDependenteDeObra.BASE_ROVER -> {
                startActivity(Intent(this, ConfiguracaoBaseRoverActivity::class.java)
                    .putExtra(ConfiguracaoBaseRoverActivity.EXTRA_OBRA_ID, obra.id))
            }
        }
    }

    companion object {
        private const val STATE_ACAO_PENDENTE = "ACAO_TOPO_PENDENTE"
    }
}

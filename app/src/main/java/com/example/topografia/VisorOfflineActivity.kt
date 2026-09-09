package com.example.topografia

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Visor local de caderneta no plano N/E; não inicia qualquer fluxo GNSS. */
class VisorOfflineActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_visor_offline)

        val obraId = intent.getLongExtra(EXTRA_OBRA_ID, -1L)
        val obra = obraId.takeIf { it >= 0L }?.let { GerenciadorArquivosObra.carregarObra(this, it) }
            ?: SessaoSIG.projetoAtivo

        val txtObra = findViewById<TextView>(R.id.txtVisorObra)
        val txtFonte = findViewById<TextView>(R.id.txtVisorFonte)
        val txtDetalhe = findViewById<TextView>(R.id.txtVisorDetalhe)
        val plot = findViewById<PlotView>(R.id.plotVisorOffline)

        if (obra == null) {
            txtObra.text = "Nenhuma obra selecionada"
            txtFonte.text = "ORIGEM: NÃO DISPONÍVEL"
            txtDetalhe.text = "Selecione uma obra antes de abrir o visor."
        } else {
            val pontos = VisorOfflineDados.pontosImportadosDaObra(obra)
            txtObra.text = "OBRA: ${obra.nome}"
            txtFonte.text = "ORIGEM: LEVANTAMENTO IMPORTADO"
            plot.points = pontos.map { it.ponto }
            txtDetalhe.text = if (pontos.isEmpty()) {
                "Não há pontos importados confirmados. Retorne à prévia/importação para confirmar o levantamento."
            } else {
                "${pontos.size} ponto(s) no plano Norte/Este. Toque em um ponto para conferir."
            }
            plot.onPointSelected = { point ->
                val origem = pontos.firstOrNull { it.ponto.id == point.id }?.origem
                    ?: OrigemDadoCampo.ROTULO_LEGADO_SEM_ORIGEM
                txtDetalhe.text = VisorOfflineDados.detalheDoPonto(point, origem)
            }
        }

        findViewById<Button>(R.id.btnVoltarVisorOffline).setOnClickListener { finish() }
    }

    companion object {
        const val EXTRA_OBRA_ID = "OBRA_ID"
    }
}

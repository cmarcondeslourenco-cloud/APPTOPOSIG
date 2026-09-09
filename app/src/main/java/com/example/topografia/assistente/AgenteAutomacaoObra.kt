package com.example.topografia.assistente

import android.content.Context
import android.widget.Toast
import com.example.topografia.Obra
import com.example.topografia.GerenciadorArquivosObra
import com.example.topografia.terraplenagem.KmlExporter
import com.example.topografia.terraplenagem.ProducaoDiariaExporter
import com.example.topografia.terraplenagem.MotorTerraplenagem
import java.io.File

object AgenteAutomacaoObra {
    fun realizarProcedimentoFimTurno(context: Context, obra: Obra) {
        runCatching {
            GerenciadorArquivosObra.salvarObra(context, obra)
            val baseDir = File(context.getExternalFilesDir(null), "Exportacoes")
            if (!baseDir.exists()) baseDir.mkdirs()
            val ts = System.currentTimeMillis()
            val balanco = MotorTerraplenagem.calcularBalancoLocal(obra.secoesTransversais)
            File(baseDir, "producao_$ts.csv").writeText(ProducaoDiariaExporter.gerarCsvProducao(obra, balanco))
            File(baseDir, "mapa_$ts.kml").writeText(KmlExporter.gerarKmlObra(obra.nome, obra.pontos))
            Toast.makeText(context, "Produção gerada em: ${baseDir.name}", Toast.LENGTH_LONG).show()
        }.onFailure { Toast.makeText(context, "Falha na automação.", Toast.LENGTH_SHORT).show() }
    }
}

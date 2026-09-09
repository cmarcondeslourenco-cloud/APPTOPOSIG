package com.example.topografia.assistente

/**
 * Define o que pode compor um fechamento sem gravar arquivos automaticamente.
 * A gravação e a exportação continuam exigindo confirmação explícita na interface.
 */
enum class ArtefatoTurno(val titulo: String) {
    CADERNETA_PNEZD("Caderneta PNEZD"),
    CSV_SIG("CSV SIG"),
    KML_SIG("KML SIG"),
    BACKUP_LOCAL("Backup local")
}

data class ItemFechamentoTurno(
    val artefato: ArtefatoTurno,
    val elegivel: Boolean,
    val motivo: String
)

data class PlanoFechamentoTurno(
    val requerConfirmacao: Boolean = true,
    val itens: List<ItemFechamentoTurno>
) {
    val resumo: String
        get() = itens.joinToString("\n") { item ->
            "${if (item.elegivel) "Pronto" else "Pendente"}: ${item.artefato.titulo} — ${item.motivo}"
        }
}

object PlanejadorFechamentoTurno {
    fun planejar(contexto: ContextoOperacional): PlanoFechamentoTurno {
        if (!contexto.projetoAtivo) {
            return PlanoFechamentoTurno(itens = ArtefatoTurno.entries.map { artefato ->
                ItemFechamentoTurno(artefato, false, "Ative um projeto antes de fechar o turno.")
            })
        }

        val haPontos = contexto.totalPontos > 0
        val haFeicoesGeograficas = contexto.feicoesSigGeograficas > 0
        return PlanoFechamentoTurno(itens = listOf(
            ItemFechamentoTurno(
                ArtefatoTurno.CADERNETA_PNEZD,
                haPontos,
                if (haPontos) "Pontos registrados podem ser revisados para exportação." else "Não há pontos registrados no projeto."
            ),
            ItemFechamentoTurno(
                ArtefatoTurno.CSV_SIG,
                haFeicoesGeograficas,
                if (haFeicoesGeograficas) "Feições SIG geográficas disponíveis para revisão." else "Não há feições SIG geográficas verificáveis."
            ),
            ItemFechamentoTurno(
                ArtefatoTurno.KML_SIG,
                haFeicoesGeograficas,
                if (haFeicoesGeograficas) "Feições geográficas podem ser revisadas antes do KML." else "UTM sem CRS confirmado não é convertido automaticamente para KML."
            ),
            ItemFechamentoTurno(
                ArtefatoTurno.BACKUP_LOCAL,
                true,
                "O projeto permanece no armazenamento local; uma cópia exportável requer confirmação."
            )
        ))
    }
}

package com.example.topografia.assistente

data class RecomendacaoProativa(val mensagem: String)

object CopilotoOperacional {
    fun recomendar(contexto: ContextoOperacional): List<RecomendacaoProativa> = buildList {
        if (contexto.moduloAtual == com.example.topografia.ModuloOperacional.LEVANTAMENTO_TOPOGRAFICO) {
            contexto.ultimaEstacaBatida?.let { estaca ->
            add(RecomendacaoProativa("Próxima estaca sugerida: km ${estaca + 20.0}. Confirme o eixo antes da coleta."))
            }
        }
        if (contexto.moduloAtual == com.example.topografia.ModuloOperacional.LEVANTAMENTO_TOPOGRAFICO && contexto.ultimaEstacaBatida == null) {
            add(RecomendacaoProativa("Estaca atual não informada; o copiloto não sugere posição sem registro de campo."))
        }
        if (contexto.precisaoVerticalAtual != null && contexto.precisaoVerticalAtual > 0.05) {
            add(RecomendacaoProativa("Qualidade acima da tolerância: revise a observação antes de decidir repetir o ponto."))
        }
    }

    fun passosIntegrados(
        intencao: IntencaoOperacional,
        ordemInicial: Int,
        contexto: ContextoOperacional
    ): List<PassoWorkflow> = when (intencao) {
        IntencaoOperacional.TERRAPLENAGEM -> listOf(
            PassoWorkflow(ordemInicial, "Drenagem do trecho: ${contexto.situacaoDrenagem ?: "não informada; registrar cota e declividade antes de avançar"}."),
            PassoWorkflow(ordemInicial + 1, "Pavimentação do trecho: ${contexto.situacaoPavimentacao ?: "não informada; conferir medição e projeto antes de avançar"}.")
        )
        IntencaoOperacional.AUDITORIA_SESSAO -> listOf(
            PassoWorkflow(ordemInicial, "Revisar dados e exportações antes de fechar o turno.", true)
        )
        else -> emptyList()
    }
}

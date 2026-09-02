package com.example.topografia.assistente.agentes

import com.example.topografia.assistente.*

class AgenteGNSS : AgenteEspecializado {
    override val nome = "Agente de Qualidade GNSS"
    override val responsabilidades = listOf("Analisar FIX", "Acompanhar RTK", "Auditoria de precisão")

    override fun processar(comando: ComandoIA, contexto: ContextoOperacional): ResultadoAgente {
        val alertas = mutableListOf<String>()
        val workflow = mutableListOf<PassoWorkflow>()

        // 1. Analisar FIX
        val statusRtk = contexto.statusRtkAtual ?: "SEM SINAL"
        val isFix = statusRtk == "FIX"
        
        if (!isFix) {
            alertas.add("ALERTA: Solução GNSS é '$statusRtk'. Risco de erro centimétrico elevado.")
        }

        // 2. Acompanhar RTK (Precisão e Qualidade)
        val precisaoV = contexto.precisaoVerticalAtual ?: 0.0
        if (precisaoV > 0.05) {
            alertas.add("Qualidade degradada: Precisão vertical de ${"%.3f".format(precisaoV)}m (Limite: 0.050m).")
        }

        workflow.addAll(listOf(
            PassoWorkflow(1, "Monitorar idade da correção (Age) e SNR."),
            PassoWorkflow(2, "Verificar multipercurso e obstruções físicas."),
            PassoWorkflow(3, "Validar link de rádio/NTRIP com a Base.")
        ))

        val status = if (isFix && precisaoV <= 0.05) ResultadoFerramenta.SUCESSO else ResultadoFerramenta.VALIDACAO_REPROVADA

        return ResultadoAgente(
            status = status,
            mensagem = "Monitoramento GNSS: ${if (isFix) "FIX OTIMIZADO" else "QUALIDADE INSUFICIENTE"}.",
            alertas = alertas,
            workflow = workflow,
            acoesSugeridas = if (!isFix) emptyList() else listOf(AcaoAssistente.REVISAR_DADOS)
        )
    }

    override fun podeLidarCom(intencao: IntencaoOperacional) = intencao == IntencaoOperacional.AUDITORIA_SESSAO
}

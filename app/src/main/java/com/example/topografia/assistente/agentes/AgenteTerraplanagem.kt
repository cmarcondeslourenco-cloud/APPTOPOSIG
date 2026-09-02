package com.example.topografia.assistente.agentes

import com.example.topografia.assistente.*

class AgenteTerraplanagem : AgenteEspecializado {
    override val nome = "Agente de Terraplanagem"
    override val responsabilidades = listOf("Recalcular projetos em campo", "Gerar novas cotas", "Balanço de massas")

    override fun processar(comando: ComandoIA, contexto: ContextoOperacional): ResultadoAgente {
        val alertas = mutableListOf<String>()
        val workflow = mutableListOf<PassoWorkflow>()

        alertas.add("Volumes, MDT/TIN, cotas e tolerâncias exigem motor determinístico validado e revisão técnica.")

        // 1. Recalcular projetos em campo / Gerar novas cotas
        if (comando.texto.contains("cota", true) || comando.texto.contains("ajuste", true)) {
            workflow.add(PassoWorkflow(1, "Comparar cota de projeto com cota TN (Terreno Natural)."))
            workflow.add(PassoWorkflow(2, "Sugerir ajuste de grade (Offset Z) para balancear corte/aterro."))
        }

        val saldo = contexto.saldoMassaTrecho ?: 0.0
        if (saldo < -50.0) {
            alertas.add("Déficit Crítico: Falta material no trecho ($saldo m³). Necessário empréstimo.")
            alertas.add("Déficit crítico de material no trecho ($saldo m³). Necessário empréstimo externo.")
        }

        workflow.addAll(listOf(
            PassoWorkflow(workflow.size + 1, "Validar balanço de massas atual em motor determinístico aprovado."),
            PassoWorkflow(workflow.size + 2, "Recalcular volumes com base na última estaca (${contexto.ultimaEstacaBatida ?: 0.0})."),
            PassoWorkflow(workflow.size + 3, "Emitir ordem de serviço para máquinas em campo.", true)
        ))

        return ResultadoAgente(
            status = ResultadoFerramenta.SUCESSO,
            mensagem = "Agente de Terraplanagem: Logística em '${contexto.situacaoLogistica ?: "Aguardando Medição"}'.",
            alertas = alertas,
            workflow = workflow,
            acoesSugeridas = listOf(AcaoAssistente.FECHAR_TURNO)
        )
    }

    override fun podeLidarCom(intencao: IntencaoOperacional) = intencao == IntencaoOperacional.TERRAPLENAGEM
}

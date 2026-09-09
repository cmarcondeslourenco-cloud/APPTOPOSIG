package com.example.topografia.assistente.agentes

import com.example.topografia.assistente.*
import com.example.topografia.ModuloOperacional

class AgenteEngenharia : AgenteEspecializado {
    override val nome = "Agente de Engenharia Civil"
    override val responsabilidades = listOf("Analisar projetos", "Controle de Drenagem", "Conformidade Técnica")

    override fun processar(comando: ComandoIA, contexto: ContextoOperacional): ResultadoAgente {
        val workflow = mutableListOf<PassoWorkflow>()
        val alertas = mutableListOf<String>()
        var resumo = "Análise de Engenharia: Fluxo de conformidade ativo."

        // 1. Analisar projetos (Check de declividade e drenagem)
        if (comando.intencaoSugerida == IntencaoOperacional.DRENAGEM || comando.texto.contains("drenagem", true)) {
            resumo = "Assistente de Drenagem: Foco em cota de inversão."
            
            val inclinacao = contexto.inclinacaoMaquinaAtual ?: 0.0
            if (inclinacao < 0.5 && inclinacao != 0.0) {
                alertas.add("ALERTA TÉCNICO: Declividade de escoamento ($inclinacao%) abaixo de 0.5%.")
            }
            
            workflow.addAll(listOf(
                PassoWorkflow(1, "Verificar cota de fundo na estaca atual."),
                PassoWorkflow(2, "Confirmar declividade real da vala."),
                PassoWorkflow(3, "Registrar conformidade da rede.")
            ))
        } else if (comando.intencaoSugerida == IntencaoOperacional.PAVIMENTACAO) {
            resumo = "Assistente de Pavimentação: Controle de espessuras."
            alertas.add("Tolerância rigorosa de ±1cm para CBUQ.")
            workflow.addAll(listOf(
                PassoWorkflow(1, "Medir topo da camada atual."),
                PassoWorkflow(2, "Validar espessura contra sub-leito."),
                PassoWorkflow(3, "Gerar relatório de espessuras para liberação.", true)
            ))
        } else {
            workflow.add(PassoWorkflow(1, "Revisar geometria do projeto ativo."))
            workflow.add(PassoWorkflow(2, "Validar normas técnicas aplicáveis ao trecho."))
        }

        return ResultadoAgente(
            status = ResultadoFerramenta.SUCESSO,
            mensagem = resumo,
            alertas = alertas,
            workflow = workflow,
            acoesSugeridas = if (contexto.moduloAtual == ModuloOperacional.TERRAPLENAGEM) {
                listOf(AcaoAssistente.FECHAR_TURNO)
            } else {
                listOf(AcaoAssistente.REVISAR_DADOS)
            }
        )
    }

    override fun podeLidarCom(intencao: IntencaoOperacional) = intencao == IntencaoOperacional.DRENAGEM || intencao == IntencaoOperacional.PAVIMENTACAO
}

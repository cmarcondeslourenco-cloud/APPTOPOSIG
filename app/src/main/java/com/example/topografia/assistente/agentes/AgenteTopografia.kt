package com.example.topografia.assistente.agentes

import com.example.topografia.assistente.*

class AgenteTopografia : AgenteEspecializado {
    override val nome = "Agente de Topografia"
    override val responsabilidades = listOf("Preparar coleta", "Detectar inconsistências", "Conferir caderneta de campo")

    override fun processar(comando: ComandoIA, contexto: ContextoOperacional): ResultadoAgente {
        val alertas = mutableListOf<String>()
        val workflow = mutableListOf<PassoWorkflow>()

        // 1. Interpretar arquivos (Lógica de Blueprint IA Operacional)
        if (comando.texto.contains("importar", true) || comando.texto.contains("arquivo", true)) {
            workflow.add(PassoWorkflow(1, "Validar cabeçalhos do arquivo (E, N, Z, Código)."))
            workflow.add(PassoWorkflow(2, "Converter coordenadas para DATUM SIRGAS2000."))
        }

        // 2. Detectar inconsistências (Check for outliers ou falhas de preenchimento)
        if (contexto.pontosManuais > (contexto.totalPontos * 0.2)) {
            alertas.add("CRÍTICO: Alta incidência de pontos manuais (${contexto.pontosManuais}). Verifique se houve falha no GNSS.")
        }
        
        // Simulação de detecção de outliers de coordenadas
        if (contexto.totalPontos > 0) {
            workflow.add(PassoWorkflow(workflow.size + 1, "Executar varredura de inconsistências geométricas (Outliers Z)."))
        }

        val proximoPasso = contexto.ultimaEstacaBatida?.let { estaca ->
            PassoWorkflow(1, "Sugerido: conferir a próxima estaca no km ${estaca + 20.0} após validar o eixo.")
        } ?: PassoWorkflow(1, "Registrar a estaca atual antes de sugerir a próxima posição de coleta.")

        return ResultadoAgente(
            status = ResultadoFerramenta.SUCESSO,
            mensagem = "Agente de Topografia: Análise de integridade concluída para '${contexto.nomeProjeto ?: "nenhum projeto ativo"}'.",
            alertas = alertas,
            workflow = workflow.ifEmpty { listOf(
                proximoPasso,
                PassoWorkflow(2, "Conferir código do ponto, altura de antena e qualidade observada antes de salvar.")
            ) },
            acoesSugeridas = listOf(AcaoAssistente.PREPARAR_COLETA, AcaoAssistente.ABRIR_MAPA_TOPOGRAFICO)
        )
    }

    override fun podeLidarCom(intencao: IntencaoOperacional) = intencao == IntencaoOperacional.COLETA_DADOS || intencao == IntencaoOperacional.LOCACAO_PONTOS
}

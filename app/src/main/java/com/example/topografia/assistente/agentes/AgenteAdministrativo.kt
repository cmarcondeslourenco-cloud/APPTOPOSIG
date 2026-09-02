package com.example.topografia.assistente.agentes

import com.example.topografia.assistente.*

class AgenteAdministrativo : AgenteEspecializado {
    override val nome = "Agente Administrativo SIG"
    override val responsabilidades = listOf("Organizar projetos", "Sincronização de dados", "Auditoria Operacional")

    override fun processar(comando: ComandoIA, contexto: ContextoOperacional): ResultadoAgente {
        val alertas = mutableListOf<String>()
        val workflow = mutableListOf<PassoWorkflow>()

        // 1. Sincronização de dados
        if (contexto.modoOffline) {
            alertas.add("Aviso: Dispositivo Offline. ${contexto.totalPontos} pontos pendentes de sincronismo.")
        }
        
        // 2. Organizar projetos
        workflow.addAll(listOf(
            PassoWorkflow(1, "Validar estrutura local do projeto '${contexto.nomeProjeto ?: "Desconhecido"}'."),
            PassoWorkflow(2, "Verificar permissões do operador '${comando.usuario}'."),
            PassoWorkflow(3, "Planejar sincronização com escritório somente quando houver conexão e autorização.", true)
        ))

        return ResultadoAgente(
            status = ResultadoFerramenta.SUCESSO,
            mensagem = "Agente Administrativo: Status de gestão '${if(contexto.projetoAtivo) "ATIVO" else "INATIVO"}'.",
            alertas = alertas,
            workflow = workflow,
            acoesSugeridas = listOf(AcaoAssistente.ABRIR_PROJETOS)
        )
    }

    override fun podeLidarCom(intencao: IntencaoOperacional) = true
}

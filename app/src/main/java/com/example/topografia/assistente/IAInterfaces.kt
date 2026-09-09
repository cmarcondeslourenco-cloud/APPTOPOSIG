package com.example.topografia.assistente

/**
 * Representa um comando enviado para o sistema de IA.
 */
data class ComandoIA(
    val texto: String,
    val intencaoSugerida: IntencaoOperacional? = null,
    val usuario: String = "Operador_SIG"
)

/**
 * Resultado da operação de um agente.
 */
data class ResultadoAgente(
    val status: ResultadoFerramenta,
    val mensagem: String,
    val dados: Any? = null,
    val alertas: List<String> = emptyList(),
    val workflow: List<PassoWorkflow> = emptyList(),
    val acoesSugeridas: List<AcaoAssistente> = emptyList()
)

/**
 * Interface base para todos os agentes especializados.
 */
interface AgenteEspecializado {
    val nome: String
    val responsabilidades: List<String>
    
    fun processar(comando: ComandoIA, contexto: ContextoOperacional): ResultadoAgente
    fun podeLidarCom(intencao: IntencaoOperacional): Boolean
}

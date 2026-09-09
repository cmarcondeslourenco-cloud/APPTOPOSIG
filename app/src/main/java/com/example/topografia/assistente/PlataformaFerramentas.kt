package com.example.topografia.assistente

/** Perfil local provisório; não substitui identidade autenticada. */
enum class PerfilOperacional {
    ADMIN,
    ENGENHEIRO,
    TOPOGRAFO,
    OPERADOR,
    CONSULTA
}

enum class EfeitoFerramenta { NAVEGACAO_LOCAL, PREPARACAO_ASSISTIDA, REVISAO_ASSISTIDA }

data class ToolDefinition(
    val id: String,
    val versao: Int,
    val acao: AcaoAssistente,
    val descricao: String,
    val efeito: EfeitoFerramenta,
    val permissao: PermissaoOperacional,
    val exigeProjetoAtivo: Boolean,
    val exigeConfirmacao: Boolean,
    val suporteOffline: Boolean,
    val risco: String
)

data class ToolRequest(
    val acao: AcaoAssistente,
    val contexto: ContextoOperacional,
    val perfil: PerfilOperacional,
    val confirmada: Boolean
)

data class ToolExecution(
    val definition: ToolDefinition,
    val retorno: RetornoFerramenta,
    val perfil: PerfilOperacional,
    val contextoId: String
)

object PermissionEvaluator {
    fun permissoesDo(perfil: PerfilOperacional): Set<PermissaoOperacional> = when (perfil) {
        PerfilOperacional.ADMIN,
        PerfilOperacional.ENGENHEIRO,
        PerfilOperacional.TOPOGRAFO,
        PerfilOperacional.OPERADOR -> PermissaoOperacional.entries.toSet()
        PerfilOperacional.CONSULTA -> setOf(PermissaoOperacional.NAVEGAR_SIG)
    }
}

object ToolRegistry {
    private val definitions = listOf(
        ToolDefinition("topografia.abrir_mapa", 1, AcaoAssistente.ABRIR_MAPA_TOPOGRAFICO, "Abre o mapa de campo topográfico.", EfeitoFerramenta.NAVEGACAO_LOCAL, PermissaoOperacional.NAVEGAR_SIG, false, false, true, "baixo"),
        ToolDefinition("sig.abrir_mapa", 1, AcaoAssistente.ABRIR_MAPA_SIG, "Abre o mapa SIG local.", EfeitoFerramenta.NAVEGACAO_LOCAL, PermissaoOperacional.NAVEGAR_SIG, false, false, true, "baixo"),
        ToolDefinition("sig.abrir_projetos", 1, AcaoAssistente.ABRIR_PROJETOS, "Abre os projetos SIG locais.", EfeitoFerramenta.NAVEGACAO_LOCAL, PermissaoOperacional.NAVEGAR_SIG, false, false, true, "baixo"),
        ToolDefinition("sig.preparar_coleta", 1, AcaoAssistente.PREPARAR_COLETA, "Prepara a navegação para coleta.", EfeitoFerramenta.PREPARACAO_ASSISTIDA, PermissaoOperacional.PREPARAR_COLETA, true, true, true, "moderado"),
        ToolDefinition("sig.revisar_dados", 1, AcaoAssistente.REVISAR_DADOS, "Abre revisão assistida do projeto.", EfeitoFerramenta.REVISAO_ASSISTIDA, PermissaoOperacional.REVISAR_DADOS, true, true, true, "moderado"),
        ToolDefinition("operacao.fechar_turno", 1, AcaoAssistente.FECHAR_TURNO, "Planeja o fechamento e a exportação após confirmação.", EfeitoFerramenta.REVISAO_ASSISTIDA, PermissaoOperacional.REVISAR_DADOS, true, true, true, "moderado")
    )

    fun listar(): List<ToolDefinition> = definitions

    fun obter(acao: AcaoAssistente): ToolDefinition = definitions.first { it.acao == acao }
}

object ToolExecutor {
    fun executar(request: ToolRequest): ToolExecution {
        val definition = ToolRegistry.obter(request.acao)
        val contextoAutorizado = request.contexto.copy(
            permissoesOperador = PermissionEvaluator.permissoesDo(request.perfil)
        )
        val retorno = ExecutorFerramentasOperacionais.executar(
            acao = definition.acao,
            contexto = contextoAutorizado,
            confirmada = request.confirmada
        )
        return ToolExecution(definition, retorno, request.perfil, request.contexto.identificadorContexto)
    }
}

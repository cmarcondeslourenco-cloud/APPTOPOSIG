package com.example.topografia

import com.example.topografia.assistente.AcaoAssistente

/** Catálogo estático que impede atalhos de outra disciplina na área atual. */
enum class ModuloOperacional(val titulo: String, val ferramentas: Set<String>) {
    LEVANTAMENTO_TOPOGRAFICO(
        "Levantamento Topográfico",
        setOf("coleta", "ponto_manual", "coleta_por_voz", "caderneta", "visor_offline", "mapa_operacional", "perfil_base_rover")
    ),
    TOPOGRAFIA(
        "Topografia",
        setOf("ponto", "linha", "poligono", "medicao", "mapa")
    ),
    AGRIMENSURA(
        "Agrimensura",
        setOf("limites", "divisas", "area", "distancia", "mapa")
    ),
    SIG("SIG", setOf("mapa_sig", "camadas", "feicoes", "projetos", "importar_exportar")),
    TERRAPLENAGEM("Terraplanagem", setOf("analise_assistida", "dados_da_obra")),
    DIVISAO_DE_AREAS("Divisão de Áreas", setOf("vertices", "calculo_geometrico"));

    fun possuiFerramenta(ferramenta: String): Boolean = ferramenta in ferramentas

    fun permite(acao: AcaoAssistente): Boolean = when (this) {
        LEVANTAMENTO_TOPOGRAFICO, TOPOGRAFIA, AGRIMENSURA -> acao in setOf(
            AcaoAssistente.ABRIR_MAPA_TOPOGRAFICO,
            AcaoAssistente.PREPARAR_COLETA,
            AcaoAssistente.FECHAR_TURNO
        )
        SIG -> acao in setOf(
            AcaoAssistente.ABRIR_MAPA_SIG,
            AcaoAssistente.ABRIR_PROJETOS,
            AcaoAssistente.REVISAR_DADOS,
            AcaoAssistente.FECHAR_TURNO
        )
        // A revisão de dados do SIG não é uma tela de terraplenagem. O fechamento
        // apenas apresenta o plano de turno, sem desviar o operador para o SIG.
        TERRAPLENAGEM -> acao == AcaoAssistente.FECHAR_TURNO
        DIVISAO_DE_AREAS -> false
    }
}

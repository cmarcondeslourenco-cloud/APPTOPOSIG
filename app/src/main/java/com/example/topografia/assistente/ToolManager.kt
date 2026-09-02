package com.example.topografia.assistente

import android.content.Context
import com.example.topografia.ModuloOperacional
import com.example.topografia.Obra

/**
 * Gerencia a execução de ferramentas nativas no projeto SIG.
 */
object ToolManager {

    fun executarFerramenta(
        context: Context,
        acao: AcaoAssistente,
        obra: Obra?,
        modulo: ModuloOperacional = ModuloOperacional.SIG,
        perfil: PerfilOperacional = PerfilOperacional.OPERADOR,
        confirmada: Boolean = false
    ): RetornoFerramenta {
        val contextoOperacional = ContextoOperacional.de(obra, modulo)
        val execucao = ToolExecutor.executar(ToolRequest(acao, contextoOperacional, perfil, confirmada))
        AuditoriaAssistente.registrar(
            context,
            "Ferramenta=${execucao.definition.id}; versao=${execucao.definition.versao}; " +
                "perfil=${execucao.perfil}; contexto=${execucao.contextoId}; " +
                "resultado=${execucao.retorno.resultado}"
        )
        return execucao.retorno
    }
}

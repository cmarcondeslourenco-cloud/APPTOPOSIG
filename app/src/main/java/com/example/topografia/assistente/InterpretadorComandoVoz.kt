package com.example.topografia.assistente

import java.util.Locale

/**
 * Converte uma fala livre em uma intenção já suportada pelo assistente.
 * Não produz ações: a Activity mantém a confirmação humana para operações críticas.
 */
object InterpretadorComandoVoz {
    fun interpretar(frase: String): IntencaoOperacional? {
        val texto = frase.lowercase(Locale.ROOT)
        return when {
            texto.contains("terraplen") || texto.contains("massa") || texto.contains("corte") || texto.contains("aterro") -> IntencaoOperacional.TERRAPLENAGEM
            texto.contains("loca") || texto.contains("estaque") || texto.contains("marcar ponto") -> IntencaoOperacional.LOCACAO_PONTOS
            texto.contains("drenagem") || texto.contains("vala") || texto.contains("tubo") -> IntencaoOperacional.DRENAGEM
            texto.contains("paviment") || texto.contains("asfalto") || texto.contains("cbuq") -> IntencaoOperacional.PAVIMENTACAO
            texto.contains("auditoria") || texto.contains("fechamento") || texto.contains("fechar turno") || texto.contains("encerrar turno") -> IntencaoOperacional.AUDITORIA_SESSAO
            texto.contains("coleta") || texto.contains("levantar") || texto.contains("levantamento") || texto.contains("coletar") -> IntencaoOperacional.COLETA_DADOS
            else -> null
        }
    }
}

package com.example.topografia.assistente

import android.util.Log
import com.example.topografia.ModuloOperacional

/**
 * Ponto central de segurança e contexto para o assistente operacional.
 */
object GatewayInteligente {
    private const val TAG = "GatewayOperacional"

    fun validarERotear(comando: ComandoIA, contexto: ContextoOperacional): ResultadoAgente {
        Log.i(TAG, "Processando comando do módulo ${contexto.moduloAtual}: ${comando.texto}")

        // Análises são somente leitura e podem explicar o contexto incompleto.
        // Ações que dependem de projeto continuam bloqueadas no executor tipado.
        val agente = when (comando.intencaoSugerida) {
            IntencaoOperacional.COLETA_DADOS, IntencaoOperacional.LOCACAO_PONTOS -> OrquestradorAgentes.agenteTopografia
            IntencaoOperacional.TERRAPLENAGEM -> OrquestradorAgentes.agenteTerraplanagem
            IntencaoOperacional.DRENAGEM, IntencaoOperacional.PAVIMENTACAO -> OrquestradorAgentes.agenteEngenharia
            IntencaoOperacional.AUDITORIA_SESSAO -> when (contexto.moduloAtual) {
                ModuloOperacional.SIG -> OrquestradorAgentes.agenteAdministrativo
                ModuloOperacional.TERRAPLENAGEM -> OrquestradorAgentes.agenteTerraplanagem
                else -> OrquestradorAgentes.agenteGNSS
            }
            else -> OrquestradorAgentes.agenteAdministrativo
        }

        return agente.processar(comando, contexto)
    }
}

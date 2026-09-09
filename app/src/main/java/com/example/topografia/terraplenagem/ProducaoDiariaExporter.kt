package com.example.topografia.terraplenagem

import com.example.topografia.Obra
import java.util.Locale

object ProducaoDiariaExporter {

    fun gerarCsvProducao(obra: Obra, balanco: BalancoMassasTrecho): String {
        val sb = StringBuilder()
        
        // Cabeçalho do Relatório
        sb.append("RELATORIO DE PRODUCAO DIARIA - TERRAPLENAGEM\n")
        sb.append("Obra:;${obra.nome}\n")
        sb.append("Data:;${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(java.util.Date())}\n\n")
        
        // Seção de Volumes
        sb.append("RESUMO DE VOLUMES (Trecho Acumulado)\n")
        sb.append("Corte Total (m3):;${formatar(balanco.volumeCorteTotal)}\n")
        sb.append("Aterro Total (m3):;${formatar(balanco.volumeAterroTotal)}\n")
        sb.append("Empolamento:;${formatar(balanco.fatorEmpolamento)}\n")
        sb.append("Saldo Material Solto (m3):;${formatar(balanco.saldoMaterialSolto)}\n")
        sb.append("Situacao Logistica:;${balanco.situacaoLogistica}\n\n")
        
        // Seção de Ordens de Serviço
        sb.append("ORDENS DE SERVICO DO TURNO\n")
        sb.append("ID;Maquina;Operador;Atividade;Estacas;Status\n")
        
        obra.ordensServico.forEach { os ->
            sb.append("${os.id};")
            sb.append("${os.maquina};")
            sb.append("${os.operador};")
            sb.append("${os.atividade.name};")
            sb.append("${os.estacaInicial} a ${os.estacaFinal};")
            sb.append("${os.status.name}\n")
        }
        
        return sb.toString()
    }
    
    private fun formatar(valor: Double) = String.format(Locale.US, "%.2f", valor)
}

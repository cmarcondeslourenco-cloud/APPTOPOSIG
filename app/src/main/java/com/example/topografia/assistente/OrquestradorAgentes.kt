package com.example.topografia.assistente

import com.example.topografia.assistente.agentes.*

object OrquestradorAgentes {
    val agenteTopografia = AgenteTopografia()
    val agenteGNSS = AgenteGNSS()
    val agenteTerraplanagem = AgenteTerraplanagem()
    val agenteEngenharia = AgenteEngenharia()
    val agenteAdministrativo = AgenteAdministrativo()
}

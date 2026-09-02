package com.example.topografia

object CamadasPadraoConfig {

    fun carregarTodasAsCamadasPadrao() {
        // Modelos básicos para coleta em campo (sempre disponíveis)
        if (GerenciadorCamadasSig.listaCamadas.none { it.nome == "COLETA LOTES" }) {
            GerenciadorCamadasSig.criarCamada("COLETA LOTES", TipoGeometriaSig.POLIGONO, listOf(
                CampoAtributo("NUMERO", "TEXTO"),
                CampoAtributo("PROPRIETARIO", "TEXTO"),
                CampoAtributo("OBSERVACAO", "TEXTO")
            ))
        }

        if (GerenciadorCamadasSig.listaCamadas.none { it.nome == "COLETA POSTES" }) {
            GerenciadorCamadasSig.criarCamada("COLETA POSTES", TipoGeometriaSig.PONTO, listOf(
                CampoAtributo("CODIGO", "TEXTO"),
                CampoAtributo("TIPO", "TEXTO", listOf("CONCRETO", "MADEIRA", "FERRO")),
                CampoAtributo("REDE", "TEXTO", listOf("MT", "BT", "MT/BT"))
            ))
        }
    }
}

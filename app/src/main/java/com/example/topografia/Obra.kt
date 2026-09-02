package com.example.topografia

import java.io.Serializable

data class Obra(
    val id: Long = System.currentTimeMillis(),
    val nome: String,
    val dataCriacao: String,
    val pontos: MutableList<Point> = mutableListOf(),
    val feicoesSig: MutableList<FeicaoSig> = mutableListOf(),
    val pontosSig: MutableList<PontoSig> = mutableListOf(),
    val entidadesSig: MutableList<EntidadeSig> = mutableListOf(),
    val pontosColetados: MutableList<PontoColetado> = mutableListOf(),
    val camadasCustomizadas: MutableList<CamadaSig> = mutableListOf(),
    /** Contexto técnico próprio da obra. Valores padrão mantêm a leitura das obras legadas. */
    var configuracaoRtk: ConfiguracaoObraRtk = ConfiguracaoObraRtk(),
    /** Gestão de campo: terraplenagem, seções e ordens de serviço. */
    var terraplenagem: com.example.topografia.terraplenagem.RegistroTerraplenagem? = null,
    val basesTerraplenagem: MutableList<com.example.topografia.terraplenagem.BaseTerraplenagem> = mutableListOf(),
    val ordensServico: MutableList<com.example.topografia.terraplenagem.OrdemServicoTerraplenagem> = mutableListOf(),
    val secoesTransversais: MutableList<com.example.topografia.terraplenagem.SecaoTransversal> = mutableListOf()
) : Serializable {
    fun proximoNumeroPontoSig(): Int {
        return if (pontosSig.isEmpty()) 1 else (pontosSig.maxOf { it.numeroPonto } + 1)
    }

    fun proximoNumeroPontoColetado(): Int {
        return if (pontosColetados.isEmpty()) 1 else (pontosColetados.maxOf { it.numeroPonto } + 1)
    }

    /**
     * Retorna uma lista unificada de todas as feições SIG (feicoesSig + pontosColetados convertidos)
     */
    fun obterTodasFeicoesParaExportacao(): List<FeicaoSig> {
        val todas = mutableListOf<FeicaoSig>()
        todas.addAll(feicoesSig)

        for (pc in pontosColetados) {
            todas.add(FeicaoSig(
                id = pc.numeroPonto.toString(),
                camada = pc.camada,
                tipoGeometria = TipoGeometria.PONTO,
                latitude = pc.norte,
                longitude = pc.leste,
                altitude = pc.altitude,
                precisaoMeters = 0.0,
                fontePosicao = if (pc.origensManual) "Manual" else "GNSS",
                atributos = mapOf(
                    "Ponto" to pc.numeroPonto.toString(),
                    "Codigo" to pc.codigo,
                    "Observacao" to pc.observacao,
                    "Data" to pc.dataHora
                ),
                timestamp = pc.dataHora
            ))
        }
        return todas
    }
}

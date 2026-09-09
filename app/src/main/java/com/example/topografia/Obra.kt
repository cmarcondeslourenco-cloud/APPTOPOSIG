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
    var configuracaoRtk: ConfiguracaoObraRtk = ConfiguracaoObraRtk(),
    var configuracao: ConfiguracaoObra = ConfiguracaoObra(),
    /** Gestão de campo: terraplenagem, seções e ordens de serviço. */
    var terraplenagem: com.example.topografia.terraplenagem.RegistroTerraplenagem? = null,
    val basesTerraplenagem: MutableList<com.example.topografia.terraplenagem.BaseTerraplenagem> = mutableListOf(),
    val ordensServico: MutableList<com.example.topografia.terraplenagem.OrdemServicoTerraplenagem> = mutableListOf(),
    val secoesTransversais: MutableList<com.example.topografia.terraplenagem.SecaoTransversal> = mutableListOf(),
    val secoes: MutableList<com.example.topografia.terraplenagem.SecaoTransversal> = mutableListOf(),
    val pontosReferencia: MutableList<Point> = mutableListOf(),
    val codigosMedicao: MutableList<String> = mutableListOf(),
    val anexos: MutableList<AnexoObra> = mutableListOf()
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
                norte = pc.norte,
                este = pc.este,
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

data class AnexoObra(
    val id: String = java.util.UUID.randomUUID().toString(),
    val nome: String,
    val tipo: String, // "PDF", "IMAGEM", "DXF", etc
    val dataAdicao: Long = System.currentTimeMillis(),
    val uriLocal: String,
    val origem: String = "LOCAL"
) : Serializable

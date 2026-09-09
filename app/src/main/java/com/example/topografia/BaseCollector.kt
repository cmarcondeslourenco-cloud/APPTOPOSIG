package com.example.topografia

/**
 * BaseCollector
 * -------------
 * Coleta N épocas (por padrão 10) de posição vindas do receptor e calcula a
 * média aritmética de Norte, Este e Altimetria, gerando um Ponto com
 * codigo = "BASE".
 */
class BaseCollector(private val totalEpocas: Int = 10) {

    init {
        require(totalEpocas > 0) { "totalEpocas deve ser maior que zero." }
    }

    var coletando: Boolean = false
        private set

    private val bufferNorte = mutableListOf<Double>()
    private val bufferEste = mutableListOf<Double>()
    private val bufferAltimetria = mutableListOf<Double>()

    private var nomePontoAtual: String = "BASE01"
    private var codigoAtual: String = "BASE"
    private var onProgressoCallback: ((atual: Int, total: Int) -> Unit)? = null
    private var onConcluidoCallback: ((Point) -> Unit)? = null

    /**
     * Inicia (ou reinicia) a coleta de épocas para a base.
     */
    fun iniciar(
        nomePonto: String = "BASE01",
        codigo: String = "BASE",
        onProgresso: (atual: Int, total: Int) -> Unit,
        onConcluido: (Point) -> Unit
    ) {
        nomePontoAtual = nomePonto
        codigoAtual = codigo
        bufferNorte.clear()
        bufferEste.clear()
        bufferAltimetria.clear()
        onProgressoCallback = onProgresso
        onConcluidoCallback = onConcluido
        coletando = true
    }

    /**
     * Chame este método a cada nova posição (época) recebida do receptor,
     * apenas enquanto `coletando` for true.
     */
    fun adicionarEpoca(norte: Double, este: Double, altimetria: Double) {
        if (!coletando) return

        bufferNorte.add(norte)
        bufferEste.add(este)
        bufferAltimetria.add(altimetria)

        val atual = bufferNorte.size
        onProgressoCallback?.invoke(atual, totalEpocas)
        
        // Adiciona sinal sonoro para cada época
        AudioFeedback.bipEpoca()

        if (atual >= totalEpocas) {
            finalizar()
        }
    }

    /** Cancela a coleta em andamento sem salvar nada. */
    fun cancelar() {
        coletando = false
        bufferNorte.clear()
        bufferEste.clear()
        bufferAltimetria.clear()
    }

    private fun finalizar() {
        coletando = false

        val mediaNorte = bufferNorte.average()
        val mediaEste = bufferEste.average()
        val mediaAltimetria = bufferAltimetria.average()

        val pontoBase = Point(
            name = nomePontoAtual,
            norte = mediaNorte,
            este = mediaEste,
            elevation = mediaAltimetria,
            code = codigoAtual
        )

        AudioFeedback.bipSucesso()
        onConcluidoCallback?.invoke(pontoBase)
    }
}

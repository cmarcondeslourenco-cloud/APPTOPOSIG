package com.example.topografia

import kotlin.math.abs

data class PontoPlano(val este: Double, val norte: Double)

data class ResultadoDivisaoArea(
    val areaTotal: Double,
    val areaParteA: Double,
    val areaParteB: Double,
    val coordenadaEsteDaDivisa: Double,
    val poligonoParteA: List<PontoPlano>,
    val poligonoParteB: List<PontoPlano>
)

/** Conversão explícita de vértices informados pelo operador para o cálculo local. */
object EntradaDivisaoArea {
    fun lerVertices(texto: String): List<PontoPlano> {
        val linhas = texto.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        require(linhas.size >= 3) { "Informe ao menos três vértices, um por linha." }
        return linhas.mapIndexed { indice, linha ->
            val valores = linha.split(Regex("\\s+")).filter(String::isNotBlank)
            require(valores.size == 2) { "Vértice ${indice + 1}: use Este e Norte separados por espaço." }
            PontoPlano(numero(valores[0], indice), numero(valores[1], indice))
        }
    }

    fun lerPercentual(texto: String): Double {
        val percentual = texto.trim().replace(',', '.').toDoubleOrNull()
            ?: throw IllegalArgumentException("Informe o percentual da Parte A.")
        require(percentual in 1.0..99.0) { "O percentual deve estar entre 1 e 99." }
        return percentual / 100.0
    }

    private fun numero(valor: String, indice: Int): Double = valor.replace(',', '.').toDoubleOrNull()
        ?: throw IllegalArgumentException("Vértice ${indice + 1}: coordenada inválida.")
}

/** Motor plano determinístico para teste e apoio; não define limite cadastral. */
object DivisorAreaPlano {
    fun envoltoriaConvexa(pontos: List<PontoPlano>): List<PontoPlano> {
        val ordenados = pontos.distinct().sortedWith(compareBy<PontoPlano> { it.este }.thenBy { it.norte })
        if (ordenados.size <= 2) return ordenados
        fun cruz(a: PontoPlano, b: PontoPlano, c: PontoPlano): Double =
            (b.este - a.este) * (c.norte - a.norte) - (b.norte - a.norte) * (c.este - a.este)
        val inferior = mutableListOf<PontoPlano>()
        for (p in ordenados) {
            while (inferior.size >= 2 && cruz(inferior[inferior.lastIndex - 1], inferior.last(), p) <= 0.0) inferior.removeAt(inferior.lastIndex)
            inferior += p
        }
        val superior = mutableListOf<PontoPlano>()
        for (p in ordenados.asReversed()) {
            while (superior.size >= 2 && cruz(superior[superior.lastIndex - 1], superior.last(), p) <= 0.0) superior.removeAt(superior.lastIndex)
            superior += p
        }
        return inferior.dropLast(1) + superior.dropLast(1)
    }

    fun area(poligono: List<PontoPlano>): Double {
        if (poligono.size < 3) return 0.0
        return abs(poligono.indices.sumOf { i ->
            val atual = poligono[i]
            val proximo = poligono[(i + 1) % poligono.size]
            atual.este * proximo.norte - proximo.este * atual.norte
        }) / 2.0
    }

    fun dividirVertical(poligono: List<PontoPlano>, fracaoParteA: Double): ResultadoDivisaoArea {
        require(poligono.size >= 3) { "São necessários ao menos três vértices." }
        require(fracaoParteA in 0.01..0.99) { "A fração deve estar entre 1% e 99%." }
        val areaTotal = area(poligono)
        require(areaTotal > 0.0) { "Polígono sem área mensurável." }
        var minimo = poligono.minOf { it.este }
        var maximo = poligono.maxOf { it.este }
        repeat(80) {
            val meio = (minimo + maximo) / 2.0
            val areaEsquerda = area(recortar(poligono, meio, manterEsquerda = true))
            if (areaEsquerda < areaTotal * fracaoParteA) minimo = meio else maximo = meio
        }
        val divisa = (minimo + maximo) / 2.0
        val parteA = recortar(poligono, divisa, manterEsquerda = true)
        val parteB = recortar(poligono, divisa, manterEsquerda = false)
        return ResultadoDivisaoArea(areaTotal, area(parteA), area(parteB), divisa, parteA, parteB)
    }

    private fun recortar(poligono: List<PontoPlano>, esteDivisa: Double, manterEsquerda: Boolean): List<PontoPlano> {
        if (poligono.isEmpty()) return emptyList()
        fun dentro(p: PontoPlano) = if (manterEsquerda) p.este <= esteDivisa else p.este >= esteDivisa
        fun intersecao(a: PontoPlano, b: PontoPlano): PontoPlano {
            val delta = b.este - a.este
            if (abs(delta) < 1e-12) return PontoPlano(esteDivisa, a.norte)
            val t = (esteDivisa - a.este) / delta
            return PontoPlano(esteDivisa, a.norte + t * (b.norte - a.norte))
        }
        val saida = mutableListOf<PontoPlano>()
        var anterior = poligono.last()
        for (atual in poligono) {
            val anteriorDentro = dentro(anterior)
            val atualDentro = dentro(atual)
            when {
                anteriorDentro && atualDentro -> saida += atual
                anteriorDentro && !atualDentro -> saida += intersecao(anterior, atual)
                !anteriorDentro && atualDentro -> {
                    saida += intersecao(anterior, atual)
                    saida += atual
                }
            }
            anterior = atual
        }
        return saida
    }
}

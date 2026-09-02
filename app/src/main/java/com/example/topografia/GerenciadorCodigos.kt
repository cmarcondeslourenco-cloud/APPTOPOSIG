package com.example.topografia

object GerenciadorCodigos {
    val listaCodigos = mutableListOf("CERCA", "ARVORE", "POSTE", "POÇO", "PIQUETE", "DIVISA", "EDIFICAÇÃO")

    fun adicionarCodigo(novoCodigo: String) {
        val formatado = novoCodigo.trim().uppercase()
        if (formatado.isNotEmpty() && !listaCodigos.contains(formatado)) {
            listaCodigos.add(formatado)
        }
    }
}

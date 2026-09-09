package com.example.topografia

/**
 * Origem declarada do ponto da caderneta. O valor nulo é reservado a arquivos
 * legados, que devem continuar legíveis sem atribuição retrospectiva de origem.
 */
enum class OrigemDadoCampo(val rotulo: String) {
    LEVANTAMENTO_IMPORTADO("LEVANTAMENTO IMPORTADO"),
    GNSS_AO_VIVO("GNSS AO VIVO"),
    MANUAL("MANUAL"),
    SESSAO_REPRODUZIDA("SESSÃO REPRODUZIDA");

    companion object {
        const val ROTULO_LEGADO_SEM_ORIGEM = "LEGADO SEM ORIGEM DECLARADA"
    }
}

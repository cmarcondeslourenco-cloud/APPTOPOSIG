package com.example.topografia.domain

/** Origem explícita para impedir que interface ou relatórios confundam os dados. */
enum class FonteDadosOperacional {
    GNSS_AO_VIVO,
    LEVANTAMENTO_IMPORTADO,
    SESSAO_REPRODUZIDA
}

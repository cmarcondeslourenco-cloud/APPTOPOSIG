package com.example.topografia

import java.io.Serializable

enum class TipoGeometriaSig {
    PONTO, LINHA, POLIGONO
}

// Modelo de um Atributo pertencente a uma Camada
data class CampoAtributo(
    val nome: String,        // Ex: "Tipo_Material", "Estado_Conservacao"
    val tipoDado: String,    // Ex: "TEXTO", "NUMERO", "DATA"
    val opcoes: List<String>? = null // Para campos de seleção (Spinner)
) : Serializable

// Modelo da Camada SIG
data class CamadaSig(
    val id: String = java.util.UUID.randomUUID().toString(),
    val nome: String,                     // Ex: "Postes de Energia"
    val tipoGeometria: TipoGeometriaSig, // PONTO, LINHA ou POLIGONO
    val atributos: MutableList<CampoAtributo> = mutableListOf(),
    var visivel: Boolean = true,
    var ehImportada: Boolean = false,    // Indica se veio de um GeoJSON externo
    var corHex: String? = null,          // Cor padrão para os elementos desta camada
    var ehFixaDoApp: Boolean = false,    // Camada permanente embutida no APK (assets/camadas)
    var arquivoAsset: String? = null,     // Nome do arquivo em assets/camadas, se ehFixaDoApp = true
    
    // Novas funcionalidades avançadas
    var bloqueada: Boolean = false,      // Bloqueio de edição/seleção
    var filtroRaioAtivo: Boolean = true,  // Se esta camada deve obedecer ao raio de visualização
    var preenchimentoVisivel: Boolean = false // Se polígonos devem ter cor de fundo
) : Serializable

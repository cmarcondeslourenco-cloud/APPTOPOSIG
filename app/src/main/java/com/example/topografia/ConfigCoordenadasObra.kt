package com.example.topografia

object ConfigCoordenadasObra {
    var tipoProjecaoIndex: Int = 0 // 0 = SIRGAS2000, 1 = SAD69, 2 = Local
    var zonaUtmIndex: Int = 4      // Padrão Zona 22 Sul (Abrange grande parte do Sul/Sudeste)
    
    var ptlOrigemNorte: Double = 150000.0
    var ptlOrigemEste: Double = 50000.0
}
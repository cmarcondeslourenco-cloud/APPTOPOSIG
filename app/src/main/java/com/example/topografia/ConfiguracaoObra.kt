package com.example.topografia

import java.io.Serializable

/** Configurações que pertencem à obra, e não ao aparelho. */
data class ConfiguracaoObra(
    var sistemaCoordenadas: SistemaCoordenadasObra = SistemaCoordenadasObra(),
    var medicao: ConfiguracaoMedicaoObra = ConfiguracaoMedicaoObra(),
    var inicioBase: InicioBaseObra? = null,
    var inicioRover: InicioRoverObra? = null
) : Serializable

data class SistemaCoordenadasObra(
    var datumIndex: Int = 0,
    var zonaUtmIndex: Int = 4,
    var origemLocalNorte: Double = 150000.0,
    var origemLocalEste: Double = 50000.0
) : Serializable {
    val datum: DatumObra get() = when(datumIndex) { 1 -> DatumObra.SAD69 else -> DatumObra.SIRGAS2000 }
    val fusoUtm: Int get() = 18 + zonaUtmIndex
    val hemisferio: Char get() = 'S'

    constructor(datum: DatumObra, fusoUtm: Int, hemisferio: Char = 'S') : this(
        datumIndex = if (datum == DatumObra.SAD69) 1 else 0,
        zonaUtmIndex = fusoUtm - 18
    )
}

data class ConfiguracaoMedicaoObra(
    var epocasMinimas: Int = 1,
    var exigirRtkFix: Boolean = true,
    var limitePrecisaoHorizontal: Double = 0.03,
    var limitePrecisaoVertical: Double = 0.05
) : Serializable

data class InicioBaseObra(
    val codigo: String,
    val norte: Double,
    val este: Double,
    val altitudeSolo: Double,
    val alturaAntena: Double,
    val metodo: MetodoInicioBase,
    val equipamentoNome: String? = null,
    val equipamentoMac: String? = null,
    val registradoEm: Long = System.currentTimeMillis()
) : Serializable

enum class MetodoInicioBase { MANUAL, GNSS_AUTONOMO }

data class InicioRoverObra(
    val equipamentoNome: String? = null,
    val equipamentoMac: String? = null,
    val registradoEm: Long = System.currentTimeMillis()
) : Serializable

package com.example.topografia

/** Leitura centralizada das configurações da obra ativa, com compatibilidade legada. */
object ContextoObraAtiva {
    fun sistemaCoordenadas(): SistemaCoordenadasObra {
        return CadernetasActivity.obraAtiva?.configuracao?.sistemaCoordenadas
            ?: SistemaCoordenadasObra(
                ConfigCoordenadasObra.tipoProjecaoIndex,
                ConfigCoordenadasObra.zonaUtmIndex,
                ConfigCoordenadasObra.ptlOrigemNorte,
                ConfigCoordenadasObra.ptlOrigemEste
            )
    }

    fun medicao(): ConfiguracaoMedicaoObra? = CadernetasActivity.obraAtiva?.configuracao?.medicao
}

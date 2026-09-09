package com.example.topografia.domain

import com.example.topografia.transport.IdentificacaoEquipamento

enum class SituacaoCompatibilidadePerfil {
    COMPATIVEL,
    COMPATIVEL_COM_ALERTA,
    NAO_IDENTIFICADO,
    INCOMPATIVEL
}

data class EvidenciaCompatibilidade(
    val campo: String,
    val esperado: String?,
    val detectado: String?,
    val resultado: String
)

data class ResultadoCompatibilidadePerfil(
    val situacao: SituacaoCompatibilidadePerfil,
    val razoes: List<String>,
    val evidencias: List<EvidenciaCompatibilidade>
)

object ValidadorCompatibilidadePerfil {
    fun validar(
        perfil: PerfilReceptor,
        equipamento: IdentificacaoEquipamento?
    ): ResultadoCompatibilidadePerfil {
        if (equipamento == null || listOf(
                equipamento.fabricante,
                equipamento.modelo,
                equipamento.numeroSerie,
                equipamento.firmware,
                equipamento.endereco
            ).all { it.isNullOrBlank() }
        ) {
            return ResultadoCompatibilidadePerfil(
                SituacaoCompatibilidadePerfil.NAO_IDENTIFICADO,
                listOf("Não há identificação detectável do receptor para comparar com o perfil."),
                emptyList()
            )
        }

        val evidencias = mutableListOf<EvidenciaCompatibilidade>()
        val conflitos = mutableListOf<String>()
        val alertas = mutableListOf<String>()

        compararObrigatorio("fabricante", perfil.fabricante, equipamento.fabricante, evidencias, conflitos)
        compararObrigatorio("modelo", perfil.modelo, equipamento.modelo, evidencias, conflitos)
        compararOpcional("número de série", perfil.numeroSerie, equipamento.numeroSerie, evidencias, conflitos, alertas)
        compararOpcional("firmware", perfil.firmware, equipamento.firmware, evidencias, conflitos, alertas)
        compararOpcional("endereço Bluetooth", perfil.enderecoBluetooth, equipamento.endereco, evidencias, conflitos, alertas)

        return when {
            conflitos.isNotEmpty() -> ResultadoCompatibilidadePerfil(
                SituacaoCompatibilidadePerfil.INCOMPATIVEL,
                conflitos,
                evidencias
            )
            alertas.isNotEmpty() -> ResultadoCompatibilidadePerfil(
                SituacaoCompatibilidadePerfil.COMPATIVEL_COM_ALERTA,
                alertas,
                evidencias
            )
            else -> ResultadoCompatibilidadePerfil(
                SituacaoCompatibilidadePerfil.COMPATIVEL,
                listOf("Fabricante e modelo detectados conferem com o perfil selecionado."),
                evidencias
            )
        }
    }

    private fun compararObrigatorio(
        campo: String,
        esperado: String,
        detectado: String?,
        evidencias: MutableList<EvidenciaCompatibilidade>,
        conflitos: MutableList<String>
    ) {
        when {
            detectado.isNullOrBlank() -> {
                evidencias += EvidenciaCompatibilidade(campo, esperado, detectado, "não detectado")
                conflitos += "$campo não foi identificado; não é possível confirmar a compatibilidade."
            }
            normalizar(esperado) != normalizar(detectado) -> {
                evidencias += EvidenciaCompatibilidade(campo, esperado, detectado, "divergente")
                conflitos += "$campo detectado diverge do perfil selecionado."
            }
            else -> evidencias += EvidenciaCompatibilidade(campo, esperado, detectado, "compatível")
        }
    }

    private fun compararOpcional(
        campo: String,
        esperado: String?,
        detectado: String?,
        evidencias: MutableList<EvidenciaCompatibilidade>,
        conflitos: MutableList<String>,
        alertas: MutableList<String>
    ) {
        if (esperado.isNullOrBlank()) return
        when {
            detectado.isNullOrBlank() -> {
                evidencias += EvidenciaCompatibilidade(campo, esperado, detectado, "não detectado")
                alertas += "$campo configurado no perfil não foi confirmado pelo equipamento."
            }
            normalizar(esperado) != normalizar(detectado) -> {
                evidencias += EvidenciaCompatibilidade(campo, esperado, detectado, "divergente")
                conflitos += "$campo detectado diverge do perfil selecionado."
            }
            else -> evidencias += EvidenciaCompatibilidade(campo, esperado, detectado, "compatível")
        }
    }

    private fun normalizar(valor: String): String = valor.trim().lowercase().filter { it.isLetterOrDigit() }
}

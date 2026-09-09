package com.example.topografia

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Registra a Base fixada como ponto P-N-E-Z-CÓDIGO na caderneta da própria obra. */
object RegistroBaseCaderneta {
    const val CODIGO_BASE = "BASE"
    private const val CAMADA_BASE = "BASE"

    fun codigoDaBase(base: BaseObraRtk): String =
        ReferenciaBaseObra.normalizarNome(base.codigo)
            .ifBlank { ReferenciaBaseObra.normalizarNome(base.nomePonto).ifBlank { CODIGO_BASE } }

    fun criarSeAusente(obra: Obra, base: BaseObraRtk, equipamento: String?): PontoColetado? {
        val coordenada = base.utm ?: return null
        if (obra.pontosColetados.any { it.instanteMillis == base.registradaEm && it.observacao.startsWith("BASE DA OBRA") }) return null
        return PontoColetado(
            numeroPonto = obra.proximoNumeroPontoColetado(),
            norte = coordenada.norte,
            este = coordenada.este,
            altitude = coordenada.altitude,
            codigo = codigoDaBase(base),
            camada = CAMADA_BASE,
            dataHora = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date(base.registradaEm)),
            observacao = "BASE DA OBRA · ${base.nomePonto} · ${base.metodo.name} · ${base.epocas} épocas",
            origemDado = if (base.metodo == MetodoBase.MEDIA_GNSS) OrigemDadoCampo.GNSS_AO_VIVO else OrigemDadoCampo.MANUAL,
            equipamento = equipamento,
            alturaAntenaMetros = base.alturaAntenaMetros,
            instanteMillis = base.registradaEm
        )
    }
}

package com.example.topografia

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CoordenadaColetaDados(val norte: Double, val este: Double, val altitude: Double)

/** Regras puras da caderneta; não acessa Bluetooth, UI ou armazenamento. */
object ColetaDadosValidacao {
    fun validarNumeroPonto(numero: Int?, existentes: Collection<Int>): String? = when {
        numero == null || numero <= 0 -> "Informe um número de ponto inteiro maior que zero."
        numero in existentes -> "Já existe um ponto com esse número na obra."
        else -> null
    }

    fun validarManual(coordenada: CoordenadaColetaDados): String? = when {
        coordenada.norte !in 0.0..10_000_000.0 -> "Norte deve estar entre 0 e 10.000.000 m."
        coordenada.este !in 100_000.0..900_000.0 -> "Este deve estar entre 100.000 e 900.000 m."
        !coordenada.altitude.isFinite() -> "Cota inválida."
        else -> null
    }

    fun validarFormulario(codigo: String, alturaAntenaMetros: Double?, operador: String): String? = when {
        codigo.isBlank() -> "Informe o código do ponto."
        alturaAntenaMetros == null || !alturaAntenaMetros.isFinite() || alturaAntenaMetros <= 0.0 ->
            "Informe uma altura de bastão/antena maior que zero."
        operador.isBlank() -> "Informe o operador responsável."
        else -> null
    }

    fun criarPonto(
        obra: Obra,
        coordenada: CoordenadaColetaDados,
        codigo: String,
        camada: String,
        observacao: String,
        origemManual: Boolean,
        dataHora: String = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date()),
        alturaAntenaMetros: Double? = null,
        operador: String? = null,
        equipamento: String? = null,
        observacaoGnss: ObservacaoGnss? = null,
        salvoForaCriterio: Boolean = false,
        motivoExcecaoQualidade: String? = null,
        instanteMillis: Long = System.currentTimeMillis()
    ): PontoColetado = PontoColetado(
        numeroPonto = obra.proximoNumeroPontoColetado(), norte = coordenada.norte, este = coordenada.este,
        altitude = coordenada.altitude, codigo = codigo.ifBlank { "SEM_CODIGO" }, camada = camada.ifBlank { "GERAL" },
        dataHora = dataHora,
        origensManual = origemManual,
        observacao = observacao.trim(),
        origemDado = if (origemManual) OrigemDadoCampo.MANUAL else OrigemDadoCampo.GNSS_AO_VIVO,
        latitudeGeografica = observacaoGnss?.latitude,
        longitudeGeografica = observacaoGnss?.longitude,
        estadoSolucao = observacaoGnss?.solucao,
        qualidadeGga = observacaoGnss?.qualidadeGga,
        satelites = observacaoGnss?.satelites,
        pdop = observacaoGnss?.pdop,
        hdop = observacaoGnss?.hdop,
        vdop = observacaoGnss?.vdop,
        precisaoHorizontalMetros = observacaoGnss?.precisaoHorizontalMetros,
        precisaoVerticalMetros = observacaoGnss?.precisaoVerticalMetros,
        idadeCorrecaoSegundos = observacaoGnss?.idadeCorrecaoSegundos,
        equipamento = equipamento,
        alturaAntenaMetros = alturaAntenaMetros,
        operador = operador?.trim(),
        instanteMillis = instanteMillis,
        salvoForaCriterio = salvoForaCriterio,
        motivoExcecaoQualidade = motivoExcecaoQualidade?.trim()
    )
}

package com.example.topografia.assistente

import java.text.Normalizer
import java.util.Locale

sealed interface ComandoVozColeta {
    data class DefinirAltura(val metrosFormatados: String) : ComandoVozColeta
    data class DefinirCodigo(val codigo: String) : ComandoVozColeta
    data object ColetarPonto : ComandoVozColeta
}

/** Interpreta somente os três comandos de voz admitidos no painel de coleta. */
object InterpretadorComandoVozColeta {
    fun interpretar(frase: String): ComandoVozColeta? {
        val normalizada = semAcentos(frase.trim()).lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        if (Regex("\\bcolet(ar|e) (o )?ponto\\b").containsMatchIn(normalizada)) return ComandoVozColeta.ColetarPonto
        Regex("(?:mudar|alterar|trocar) (?:a )?altura(?: do)? bastao(?: para)? (.+)")
            .find(normalizada)?.groupValues?.getOrNull(1)?.let(::alturaFormatada)?.let {
                return ComandoVozColeta.DefinirAltura(it)
            }
        Regex("(?:mudar|alterar|trocar) (?:o )?codigo(?: para)? (.+)")
            .find(normalizada)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }?.let {
                return ComandoVozColeta.DefinirCodigo(it.uppercase(Locale.ROOT))
            }
        return null
    }

    private fun alturaFormatada(texto: String): String? {
        val limpo = texto.replace("centimetros", "").replace("centimetro", "").replace("cm", "").trim()
        Regex("(\\d+)\\s*[,.]\\s*(\\d{1,2})").find(limpo)?.let { achado ->
            return formatar(achado.groupValues[1].toIntOrNull(), achado.groupValues[2].toIntOrNull())
        }
        val partes = Regex("(.+?)\\s*metros?(?:\\s*e\\s*(.+))?$").find(limpo) ?: return null
        val inteiros = numeroFalado(partes.groupValues[1]) ?: return null
        val centesimos = partes.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }?.let(::numeroFalado) ?: 0
        return formatar(inteiros, centesimos)
    }

    private fun formatar(metros: Int?, centesimos: Int?): String? {
        if (metros == null || centesimos == null || metros !in 0..10 || centesimos !in 0..99) return null
        return "%d.%02d".format(Locale.ROOT, metros, centesimos)
    }

    private fun numeroFalado(texto: String): Int? {
        texto.trim().toIntOrNull()?.let { return it }
        val valores = mapOf(
            "zero" to 0, "um" to 1, "uma" to 1, "dois" to 2, "duas" to 2, "tres" to 3,
            "quatro" to 4, "cinco" to 5, "seis" to 6, "sete" to 7, "oito" to 8, "nove" to 9,
            "dez" to 10, "onze" to 11, "doze" to 12, "treze" to 13, "quatorze" to 14,
            "quinze" to 15, "dezesseis" to 16, "dezessete" to 17, "dezoito" to 18, "dezenove" to 19,
            "vinte" to 20, "trinta" to 30, "quarenta" to 40, "cinquenta" to 50,
            "sessenta" to 60, "setenta" to 70, "oitenta" to 80, "noventa" to 90
        )
        var total = 0
        texto.trim().split(Regex("\\s+")).filter { it != "e" }.forEach { palavra ->
            total += valores[palavra] ?: return null
        }
        return total.takeIf { it in 0..99 }
    }

    private fun semAcentos(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")
}

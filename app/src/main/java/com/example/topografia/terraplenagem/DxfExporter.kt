package com.example.topografia.terraplenagem

import com.example.topografia.Point
import java.util.Locale

/**
 * Exportador minimalista de arquivos DXF (AutoCAD R12 ASCII).
 */
object DxfExporter {

    fun gerarDxfObra(nomeObra: String, pontos: List<Point>, secoes: List<SecaoTransversal>): String {
        val sb = StringBuilder()
        
        // DXF Header
        sb.append("0\nSECTION\n2\nENTITIES\n")

        // 1. Exporta Pontos como Pontos AutoCAD
        pontos.forEach { p ->
            sb.append("0\nPOINT\n")
            sb.append("8\nLEVANTAMENTO_CAMPO\n") // Layer
            sb.append("10\n${formatar(p.este)}\n") // X (Este)
            sb.append("20\n${formatar(p.norte)}\n")  // Y (Norte)
            sb.append("30\n${formatar(p.elevation)}\n") // Z (Cota)
        }

        // 2. Exporta Seções Transversais (Simuladas como linhas transversais ao eixo)
        // Nota: Para um DXF real, precisaríamos do Azimute do eixo. 
        // Aqui exportaremos como blocos de texto informativos na posição do ponto se disponível.
        secoes.forEach { s ->
            // Procura um ponto que tenha o nome da estaca para georreferenciar a seção no DXF
            val pRef = pontos.find { it.name.contains(s.estaca.toInt().toString()) }
            if (pRef != null) {
                sb.append("0\nTEXT\n")
                sb.append("8\nCUBACAO_VOLUMES\n")
                sb.append("10\n${formatar(pRef.este)}\n")
                sb.append("20\n${formatar(pRef.norte)}\n")
                sb.append("30\n${formatar(pRef.elevation)}\n")
                sb.append("40\n2.0\n") // Altura do texto
                sb.append("1\nEST:${s.estaca} C:${s.areaCorte} A:${s.areaAterro}\n")
            }
        }

        // DXF Footer
        sb.append("0\nENDSEC\n0\nEOF\n")
        
        return sb.toString()
    }

    private fun formatar(valor: Double) = String.format(Locale.US, "%.4f", valor)
}

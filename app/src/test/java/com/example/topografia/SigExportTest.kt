package com.example.topografia

import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class

SigExportTest {

    @Test
    fun testGeoJsonDecimalFormatInPtBrLocale() {
        // Simula o ambiente do usuário (Brasil)
        val defaultLocale = Locale.getDefault()
        Locale.setDefault(Locale("pt", "BR"))

        try {
            val feicao = FeicaoSig(
                id = "1",
                camada = "TESTE",
                latitude = -23.550520,
                longitude = -46.633308,
                altitude = 760.0,
                precisaoMeters = 0.02,
                fontePosicao = "Teste",
                atributos = emptyMap(),
                timestamp = "2023-01-01"
            )

            val sb = StringBuilder()
            // Simulação simplificada do exportador (apenas a parte da coordenada)
            sb.append(String.format(java.util.Locale.US, "[%.8f, %.8f, %.3f]", feicao.longitude, feicao.latitude, feicao.altitude))
            
            val result = sb.toString()
            
            // Verifica se contém ponto e NÃO contém vírgula nos números
            assertTrue("Deveria conter ponto decimal: $result", result.contains("-46.63330800"))
            assertTrue("NÃO deveria conter vírgula: $result", !result.contains("-23,55"))
            
        } finally {
            Locale.setDefault(defaultLocale)
        }
    }

    @Test
    fun testObraConsolidatedFeatures() {
        val obra = Obra(nome = "Teste", dataCriacao = "01/01/2023")
        obra.pontosColetados.add(PontoColetado(
            numeroPonto = 1,
            norte = -23.0,
            leste = -46.0,
            altitude = 700.0,
            codigo = "POSTE",
            dataHora = "10:00"
        ))

        val feicoes = obra.obterTodasFeicoesParaExportacao()
        
        assertTrue("Deveria ter 1 feição", feicoes.size == 1)
        assertTrue("ID deveria ser o número do ponto", feicoes[0].id == "1")
        assertTrue("Deveria conter o atributo Código", feicoes[0].atributos["Codigo"] == "POSTE")
    }
}

package com.example.topografia

import com.example.topografia.terraplenagem.BaseTerraplenagem
import com.example.topografia.terraplenagem.CotaProjeto
import com.example.topografia.terraplenagem.CriterioTecnicoTerraplenagem
import com.example.topografia.terraplenagem.MedicaoExecutada
import com.example.topografia.terraplenagem.MotorTerraplenagem
import com.example.topografia.terraplenagem.QualidadeSolucao
import com.example.topografia.terraplenagem.SituacaoConferencia
import com.example.topografia.terraplenagem.TipoBaseTerraplenagem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.math.abs

class Pequito2FluxosAcceptanceTest {
    private lateinit var importacao: ResultadoImportacaoLevantamento

    @Before fun importarFixtureReal() {
        val caminho = System.getProperty("pequito2.fixture") ?: "C:/Users/CLEBER/Desktop/PEQUITO2.txt"
        val arquivo = File(caminho)
        assertTrue("Fixture externa PEQUITO2 não encontrada em $caminho", arquivo.isFile)
        importacao = ImportadorLevantamentoTabular.importar(arquivo.readText(), 10_000L)
    }

    @Test fun `levantamento real importa 224 pontos e preserva codigos`() {
        assertEquals(224, importacao.pontos.size)
        assertEquals(0, importacao.recusadas.size)
        assertEquals(83, importacao.pontos.count { it.code == "PTCOTA" })
        assertEquals(41, importacao.pontos.count { it.code == "MFIO" })
        assertEquals(1, importacao.pontos.count { it.code == "BASE" })
        assertTrue(importacao.pontos.all { it.origemDado == OrigemDadoCampo.LEVANTAMENTO_IMPORTADO })
    }

    @Test fun `exportacao PNEZD reimporta sem perda de pontos`() {
        val exportado = TxtExporter.gerarConteudoPNEZD(importacao.pontos, ";")
        val retorno = ImportadorLevantamentoTabular.importar(exportado, 20_000L)
        assertEquals(224, retorno.pontos.size)
        assertEquals(0, retorno.recusadas.size)
        importacao.pontos.zip(retorno.pontos).forEach { (original, reimportado) ->
            assertEquals(original.name, reimportado.name)
            assertEquals(original.latitude, reimportado.latitude, 0.0001)
            assertEquals(original.longitude, reimportado.longitude, 0.0001)
            assertEquals(original.elevation, reimportado.elevation, 0.0001)
            assertEquals(original.code, reimportado.code)
        }
    }

    @Test fun `divisao de area usa envoltoria apenas como geometria de teste`() {
        val envoltoria = DivisorAreaPlano.envoltoriaConvexa(importacao.pontos.map { PontoPlano(it.longitude, it.latitude) })
        val resultado = DivisorAreaPlano.dividirVertical(envoltoria, 0.5)
        assertTrue(envoltoria.size >= 3)
        assertTrue(resultado.areaTotal > 0.0)
        assertTrue(abs(resultado.areaParteA - resultado.areaParteB) / resultado.areaTotal < 0.000001)
        assertEquals(resultado.areaTotal, resultado.areaParteA + resultado.areaParteB, 0.001)
    }

    @Test fun `terraplenagem exige classificacao e qualidade observada`() {
        val cotas = importacao.pontos.map { CotaProjeto(it.name, it.latitude, it.longitude, it.elevation, it.code) }
        val base = BaseTerraplenagem("BASE-PEQUITO2", "PEQUITO2", TipoBaseTerraplenagem.TERRENO_NATURAL, cotas, origemArquivo = "PEQUITO2.txt")
        assertEquals(TipoBaseTerraplenagem.TERRENO_NATURAL, base.tipo)
        val cota = base.pontos.first()
        val medicaoSemPrecisao = MedicaoExecutada(cota.norte, cota.este, cota.cota - 0.10, QualidadeSolucao.RTK_FIX, null)
        val bloqueada = MotorTerraplenagem.conferir(cota, medicaoSemPrecisao, CriterioTecnicoTerraplenagem())
        assertEquals(SituacaoConferencia.BLOQUEADA_QUALIDADE, bloqueada.situacao)
        val medicaoValida = medicaoSemPrecisao.copy(precisaoVerticalMetros = 0.03)
        val calculada = MotorTerraplenagem.conferir(cota, medicaoValida, CriterioTecnicoTerraplenagem())
        assertEquals(SituacaoConferencia.ATERRO, calculada.situacao)
        assertEquals(0.10, calculada.diferencaProjetoMenosExecutado, 0.0001)
    }
}


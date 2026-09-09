package com.example.topografia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.nio.file.Files

class PersistenciaAquisicaoGnssTest {

    @Test
    fun `persistencia reconstrui cadeia entre observacao e solucao`() {
        val pasta = Files.createTempDirectory("gnss-aquisicao").toFile()
        val registro = registroComSolucao()
        val repositorio = RepositorioArquivoAquisicaoGnss(pasta)

        repositorio.salvar(registro)
        val carregado = repositorio.carregar(registro.sessao.id)

        assertNotNull(carregado)
        assertEquals(registro.observacoesBrutas.single().id, carregado!!.solucoesInterpretadas.single().observacaoOrigemId)
    }

    @Test
    fun `atualizacao preserva copia recuperavel do registro anterior`() {
        val pasta = Files.createTempDirectory("gnss-aquisicao").toFile()
        val repositorio = RepositorioArquivoAquisicaoGnss(pasta)
        val inicial = registroComSolucao()
        repositorio.salvar(inicial)
        repositorio.salvar(inicial.copy(alertas = listOf("alerta novo")))

        assertEquals(true, java.io.File(pasta, "${inicial.sessao.id}.backup.json").exists())
    }

    @Test
    fun `migracao da versao zero gera schema atual`() {
        val registro = registroComSolucao()
        val migrado = RepositorioArquivoAquisicaoGnss(Files.createTempDirectory("gnss-aquisicao").toFile()).migrarVersaoZero(
            RegistroLegadoAquisicaoGnssV0(registro.sessao, registro.perfilReceptor, registro.perfilAntena, registro.observacoesBrutas, registro.solucoesInterpretadas)
        )

        assertEquals(VERSAO_SCHEMA_AQUISICAO_GNSS, migrado.versaoSchema)
    }

    private fun registroComSolucao(): RegistroPersistidoAquisicaoGnss {
        val receptor = PerfilReceptor(id = "receptor-1", fabricante = "GeoMax", modelo = "Zenith25", tipoConexao = "SPP", protocolo = "NMEA", modosSuportados = setOf(ModoOperacao.ROVER), origemConfiguracao = "teste")
        val antena = PerfilAntena(id = "antena-1", nome = "Antena", tipo = "GNSS", metodoMedicao = "Vertical", alturaMetros = 2.0, origem = "teste")
        val sessao = SessaoColeta(id = "sessao-1", obraId = 1, operadorId = "op", perfilReceptorId = receptor.id, perfilReceptorVersao = receptor.versao, perfilAntenaId = antena.id, perfilAntenaVersao = antena.versao, modo = ModoOperacao.ROVER, metodoCorrecao = MetodoCorrecao.BASE_LOCAL, src = "SIRGAS", datum = "SIRGAS", projecao = "UTM", tolerancias = ToleranciasSessao())
        val observacao = ObservacaoGnssBruta(id = "obs-1", sessaoId = sessao.id, recebidaEmMillis = 1, sequencia = 1, sentencaOriginal = "\$GNGGA,teste", checksumValido = null, tipoSentenca = "GGA", origem = "teste")
        val solucao = SolucaoGnssInterpretada(observacaoOrigemId = observacao.id, qualidade = QualidadeGnss.RTK_FIX, latitude = -24.0, longitude = -52.0)
        return RegistroPersistidoAquisicaoGnss(sessao = sessao, perfilReceptor = receptor, perfilAntena = antena, observacoesBrutas = listOf(observacao), solucoesInterpretadas = listOf(solucao))
    }
}

package com.example.topografia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import com.example.topografia.transport.IdentificacaoEquipamento
import org.junit.Test

class SessaoColetaDomainTest {

    @Test
    fun `perfil compativel registra evidencias`() {
        val resultado = ValidadorCompatibilidadePerfil.validar(
            perfilRover(),
            IdentificacaoEquipamento("GeoMax", "Zenith25", endereco = "AA:BB", fonte = "consulta")
        )

        assertEquals(SituacaoCompatibilidadePerfil.COMPATIVEL, resultado.situacao)
        assertTrue(resultado.evidencias.any { it.campo == "modelo" && it.resultado == "compatível" })
    }

    @Test
    fun `perfil sem identificacao retorna nao identificado`() {
        val resultado = ValidadorCompatibilidadePerfil.validar(perfilRover(), null)

        assertEquals(SituacaoCompatibilidadePerfil.NAO_IDENTIFICADO, resultado.situacao)
    }

    @Test
    fun `perfil divergente e incompativel`() {
        val resultado = ValidadorCompatibilidadePerfil.validar(
            perfilRover(),
            IdentificacaoEquipamento("OutraMarca", "OutroModelo", fonte = "consulta")
        )

        assertEquals(SituacaoCompatibilidadePerfil.INCOMPATIVEL, resultado.situacao)
        assertTrue(resultado.razoes.isNotEmpty())
    }

    @Test
    fun `perfil com serial nao confirmado gera alerta`() {
        val resultado = ValidadorCompatibilidadePerfil.validar(
            perfilRover(numeroSerie = "Z25-001"),
            IdentificacaoEquipamento("GeoMax", "Zenith25", fonte = "consulta")
        )

        assertEquals(SituacaoCompatibilidadePerfil.COMPATIVEL_COM_ALERTA, resultado.situacao)
    }

    private fun perfilRover(numeroSerie: String? = null) = PerfilReceptor(
        fabricante = "GeoMax", modelo = "Zenith25", numeroSerie = numeroSerie,
        tipoConexao = "Bluetooth SPP", protocolo = "NMEA",
        modosSuportados = setOf(ModoOperacao.ROVER), origemConfiguracao = "Teste"
    )

    private fun novaSessao() = SessaoColeta(
        obraId = 1L,
        operadorId = "operador-1",
        perfilReceptorId = "receptor-1",
        perfilReceptorVersao = 1,
        perfilAntenaId = "antena-1",
        perfilAntenaVersao = 1,
        modo = ModoOperacao.ROVER,
        metodoCorrecao = MetodoCorrecao.BASE_LOCAL,
        src = "SIRGAS2000 / UTM 22S",
        datum = "SIRGAS2000",
        projecao = "UTM",
        tolerancias = ToleranciasSessao()
    )

    @Test
    fun `sessao percorre fluxo valido ate receber dados`() {
        val recebendo = novaSessao()
            .transicionarPara(EstadoSessao.CONFIGURANDO)
            .transicionarPara(EstadoSessao.AGUARDANDO_CONEXAO)
            .transicionarPara(EstadoSessao.CONECTANDO)
            .transicionarPara(EstadoSessao.CONECTADA)
            .transicionarPara(EstadoSessao.RECEBENDO_DADOS)

        assertEquals(EstadoSessao.RECEBENDO_DADOS, recebendo.estado)
        assertTrue(recebendo.podeTransicionarPara(EstadoSessao.RTK_FIX))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `sessao impede pulo de criada para recebendo dados`() {
        novaSessao().transicionarPara(EstadoSessao.RECEBENDO_DADOS)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `encerramento excepcional exige motivo`() {
        novaSessao().transicionarPara(EstadoSessao.INTERROMPIDA)
    }

    @Test
    fun `encerramento excepcional preserva motivo`() {
        val interrompida = novaSessao().transicionarPara(EstadoSessao.INTERROMPIDA, "Bluetooth desligado")

        assertEquals(EstadoSessao.INTERROMPIDA, interrompida.estado)
        assertEquals("Bluetooth desligado", interrompida.motivoUltimaTransicao)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `antena rejeita altura negativa`() {
        PerfilAntena(nome = "Antena", tipo = "GNSS", metodoMedicao = "Vertical", alturaMetros = -0.01, origem = "Manual")
    }

    @Test
    fun `revisao de receptor exige versao crescente e mesmo id`() {
        val perfil = PerfilReceptor(
            id = "r1", fabricante = "Fabricante", modelo = "Modelo", tipoConexao = "Bluetooth",
            protocolo = "NMEA", modosSuportados = setOf(ModoOperacao.ROVER), origemConfiguracao = "Manual"
        )
        val revisado = perfil.copy(versao = 2, baudRate = 9600)

        assertEquals(revisado, perfil.novaVersao(revisado))
        assertFalse(revisado.ativo.not())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `revisao de receptor rejeita versao igual`() {
        val perfil = PerfilReceptor(
            id = "r1", fabricante = "Fabricante", modelo = "Modelo", tipoConexao = "Bluetooth",
            protocolo = "NMEA", modosSuportados = setOf(ModoOperacao.ROVER), origemConfiguracao = "Manual"
        )
        perfil.novaVersao(perfil.copy(baudRate = 9600))
    }

    @Test
    fun `observacao bruta preserva sentencia e metadados`() {
        val observacao = ObservacaoGnssBruta(
            sessaoId = "s1", recebidaEmMillis = 1L, sequencia = 0,
            sentencaOriginal = "$" + "GNGGA,123519", checksumValido = true,
            tipoSentenca = "GGA", origem = "receptor-1"
        )

        assertEquals("$" + "GNGGA,123519", observacao.sentencaOriginal)
        assertTrue(observacao.checksumValido == true)
    }

    @Test
    fun `politica aceita solucao rtk fix dentro das tolerancias`() {
        val solucao = SolucaoGnssInterpretada(
            observacaoOrigemId = "o1", qualidade = QualidadeGnss.RTK_FIX,
            latitude = -24.0, longitude = -52.0, precisaoHorizontalMetros = 0.02,
            precisaoVerticalMetros = 0.03, pdop = 2.0, satelites = 12, idadeCorrecaoSegundos = 1.0
        )
        val tolerancias = ToleranciasSessao(satelitesMinimos = 10, idadeCorrecaoMaximaSegundos = 2.0)

        assertTrue(PoliticaQualidadeGnss.avaliar(solucao, tolerancias).aceita)
    }

    @Test
    fun `politica rejeita rtk float quando fix e exigido`() {
        val solucao = SolucaoGnssInterpretada(
            observacaoOrigemId = "o1", qualidade = QualidadeGnss.RTK_FLOAT, latitude = -24.0, longitude = -52.0
        )

        val decisao = PoliticaQualidadeGnss.avaliar(solucao, ToleranciasSessao(
            precisaoHorizontalMaximaMetros = null, precisaoVerticalMaximaMetros = null, pdopMaximo = null
        ))

        assertFalse(decisao.aceita)
        assertTrue(decisao.motivos.single().contains("não atende"))
    }

    @Test
    fun `politica rejeita metrica ausente quando limite esta ativo`() {
        val solucao = SolucaoGnssInterpretada(
            observacaoOrigemId = "o1", qualidade = QualidadeGnss.RTK_FIX, latitude = -24.0, longitude = -52.0
        )

        val decisao = PoliticaQualidadeGnss.avaliar(solucao, ToleranciasSessao())

        assertFalse(decisao.aceita)
        assertEquals(3, decisao.motivos.size)
    }
}

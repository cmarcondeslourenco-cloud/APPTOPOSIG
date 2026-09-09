package com.example.topografia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BaseEstatisticaTest {
    @Test fun `perfil anterior nao persiste dados exclusivos da sessao`() {
        val campos = GerenciadorDados.ConfiguracaoBaseRoverPersistida::class.java
            .declaredFields
            .map { it.name }
            .toSet()

        listOf(
            "nomeBase", "alturaAntena", "norte", "este", "altitude",
            "baseMac", "roverMac", "confirmarControlador", "confirmarPerfilRadio"
        ).forEach { campo ->
            assertFalse("O perfil reutilizavel nao pode conter $campo", campos.contains(campo))
        }
    }
    @Test fun `base por media exige minimo de epocas`() {
        val base = BaseObraRtk(
            nomePonto = "M-01", alturaAntenaMetros = 2.0, metodo = MetodoBase.MEDIA_GNSS,
            utm = CoordenadaUtm(7_345_000.0, 250_000.0, 610.0), epocas = 29
        )
        assertEquals(
            "A média GNSS da Base exige pelo menos 30 épocas válidas.",
            ValidacaoSessaoRtk.validarBase(base)
        )
    }

    @Test fun `base por media com trinta epocas vira referencia valida`() {
        val base = BaseObraRtk(
            nomePonto = "M-01", alturaAntenaMetros = 2.0, metodo = MetodoBase.MEDIA_GNSS,
            utm = CoordenadaUtm(7_345_000.0, 250_000.0, 610.0),
            epocas = ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE
        )

        assertNull(ValidacaoSessaoRtk.validarBase(base))
    }
    @Test fun `perfil legado de quatrocentos e sessenta e cinco migra para canal quatro`() {
        val migrado = CatalogoRadioUhfZenith25.corrigirPerfilLegado(
            PerfilRadioUhf(canal = 5, frequenciaMhz = 465.0, protocoloRadio = "TrimTalk", confirmadoNoReceptor = true)
        )

        assertEquals(4, migrado.canal)
        assertEquals(444.0, migrado.frequenciaMhz, 0.0)
        assertEquals(false, migrado.confirmadoNoReceptor)
    }

    @Test fun `perfil canal quatro em quatrocentos e quarenta e quatro e preservado`() {
        val migrado = CatalogoRadioUhfZenith25.corrigirPerfilLegado(
            PerfilRadioUhf(canal = 4, frequenciaMhz = 444.0, protocoloRadio = "TrimTalk", confirmadoNoReceptor = true)
        )

        assertEquals(4, migrado.canal)
        assertEquals(444.0, migrado.frequenciaMhz, 0.0)
        assertEquals("TrimTalk", migrado.protocoloRadio)
        assertEquals(true, migrado.confirmadoNoReceptor)
    }

    @Test fun `base conhecida exige este utm plausivel`() {
        val base = BaseObraRtk(
            nomePonto = "M-01", alturaAntenaMetros = 2.0, metodo = MetodoBase.COORDENADA_CONHECIDA,
            utm = CoordenadaUtm(7_345_000.0, 20_000.0, 610.0)
        )
        assertEquals("Este UTM deve estar entre 100.000 e 900.000 m.", ValidacaoSessaoRtk.validarBase(base))
    }

    @Test fun `catalogo uhf exibe canal quatro em 444 mhz`() {
        assertEquals(4, CatalogoRadioUhfZenith25.canalDaPosicao(4))
        assertEquals(444.0, CatalogoRadioUhfZenith25.frequencia(4)!!, 0.0)
        assertEquals(null, ValidacaoSessaoRtk.validarPerfilRadio(PerfilRadioUhf(canal = 4, frequenciaMhz = 444.0)))
    }

    @Test fun `perfil uhf rejeita frequencia divergente do canal`() {
        val perfil = PerfilRadioUhf(canal = 5, frequenciaMhz = 444.0)
        assertEquals("Frequência UHF não corresponde ao canal selecionado.", ValidacaoSessaoRtk.validarPerfilRadio(perfil))
    }

    @Test fun `perfil observado rejeita mascara fora do intervalo`() {
        val perfil = PerfilObservacaoGnss(mascaraElevacaoGraus = 46)
        assertEquals("Máscara de elevação deve estar entre 0° e 45°.", ValidacaoSessaoRtk.validarPerfilObservacao(perfil))
    }

    @Test fun `perfil observado aceita zenith vinte e cinco registrado`() {
        assertNull(ValidacaoSessaoRtk.validarPerfilObservacao(PerfilObservacaoGnss()))
    }

    @Test fun `sem epocas nao gera base`() {
        assertNull(BaseEstatistica().resultado())
    }

    @Test fun `media preserva norte este e altitude em utm`() {
        val estatistica = BaseEstatistica()
        estatistica.adicionar(CoordenadaUtm(7_345_000.0, 250_000.0, 610.0))
        estatistica.adicionar(CoordenadaUtm(7_345_002.0, 250_004.0, 614.0))
        val resultado = estatistica.resultado()!!
        assertEquals(7_345_001.0, resultado.media.norte, 0.0001)
        assertEquals(250_002.0, resultado.media.este, 0.0001)
        assertEquals(612.0, resultado.media.altitude, 0.0001)
        assertEquals(2, resultado.epocas)
    }

    @Test fun `media confirmada da base preserva coordenada e dispersoes apos reinicio`() {
        val media = MediaBaseGnssConfirmada(
            utm = CoordenadaUtm(7_345_001.0, 250_002.0, 612.0),
            epocas = ValidacaoSessaoRtk.MINIMO_EPOCAS_BASE,
            desvioHorizontal = 0.018,
            desvioVertical = 0.025,
            registradaEm = 1_725_000_000_000L
        )
        val configuracao = ConfiguracaoObraRtk(mediaBaseGnssConfirmada = media)

        assertEquals(30, configuracao.mediaBaseGnssConfirmada?.epocas)
        assertEquals(250_002.0, configuracao.mediaBaseGnssConfirmada?.utm?.este ?: 0.0, 0.0)
        assertEquals(0.018, configuracao.mediaBaseGnssConfirmada?.desvioHorizontal ?: 0.0, 0.0)
    }

    @Test fun `base fixada entra uma vez na caderneta em pnez com codigo do marco`() {
        val obra = Obra(nome = "Obra", dataCriacao = "01/09/2026")
        val base = BaseObraRtk(
            nomePonto = "BASE_01", alturaAntenaMetros = 1.36, metodo = MetodoBase.MEDIA_GNSS,
            utm = CoordenadaUtm(7_345_001.0, 250_002.0, 612.0), epocas = 30, registradaEm = 1_725_000_000_000L,
            coordenadaFixada = true
        )
        val ponto = RegistroBaseCaderneta.criarSeAusente(obra, base, "Zenith")!!
        obra.pontosColetados.add(ponto)

        assertEquals(1, ponto.numeroPonto)
        assertEquals("BASE_01", ponto.codigo)
        assertEquals(7_345_001.0, ponto.norte, 0.0)
        assertEquals(250_002.0, ponto.este, 0.0)
        assertEquals(612.0, ponto.altitude, 0.0)
        assertEquals(OrigemDadoCampo.GNSS_AO_VIVO, ponto.origemDado)
        assertNull(RegistroBaseCaderneta.criarSeAusente(obra, base, "Zenith"))
    }

    @Test fun `reocupacao de BASE_01 sempre usa coordenada da primeira fixacao`() {
        val primeira = BaseObraRtk(
            nomePonto = "BASE_01", alturaAntenaMetros = 1.50,
            utm = CoordenadaUtm(7_342_918.350, 359_378.300, 562.393),
            epocas = 30, registradaEm = 1_725_000_000_000L, coordenadaFixada = true
        )
        val novaMedia = CoordenadaUtm(7_342_918.900, 359_378.850, 562.800)

        val usada = ReferenciaBaseObra.coordenadaParaFixacao(primeira, " base_01 ", novaMedia)

        assertEquals(primeira.utm, usada)
        assertEquals(true, ReferenciaBaseObra.ehMesmoMarco(primeira, "BASE_01"))
    }

    @Test fun `referencia de sessao nao vira permanente nem bloqueia nova validacao`() {
        val sessaoAnterior = BaseObraRtk(
            nomePonto = "M01_VALIDADA", alturaAntenaMetros = 2.0,
            metodo = MetodoBase.COORDENADA_CONHECIDA,
            utm = CoordenadaUtm(7_342_917.925, 359_377.647, 564.201),
            coordenadaFixada = false
        )
        val novaConferencia = CoordenadaUtm(7_342_917.930, 359_377.650, 564.205)

        assertEquals(novaConferencia, ReferenciaBaseObra.coordenadaParaFixacao(sessaoAnterior, "m01_validada", novaConferencia))
    }

    @Test fun `coordenada conhecida legada mesmo marcada fixa continua sendo referencia de sessao`() {
        val informadaNoControlador = BaseObraRtk(
            nomePonto = "M01_VALIDADA", alturaAntenaMetros = 2.0,
            metodo = MetodoBase.COORDENADA_CONHECIDA,
            utm = CoordenadaUtm(7_342_917.925, 359_377.647, 564.201),
            coordenadaFixada = true,
            origemCoordenada = OrigemCoordenadaBase.MANUAL_CONHECIDA
        )

        assertEquals(false, ReferenciaBaseObra.ehMarcoPermanente(informadaNoControlador))
    }

    @Test fun `nmea gga converte hemisferio sul e oeste`() {
        val p = NmeaGga.interpretar("$" + "GNGGA,123519,2334.0000,S,05224.0000,W,4,12,0.9,610.0,M,0.0,M,,")!!
        assertEquals(-23.5666667, p.latitude, 0.00001)
        assertEquals(-52.4, p.longitude, 0.00001)
        assertEquals(4, p.qualidade)
        assertEquals(true, NmeaGga.ehEpocaValida(p))
    }

    @Test fun `gga sem qualidade nao e epoca valida da base`() {
        val p = NmeaGga.interpretar("$" + "GPGGA,123519,2334.0000,S,05224.0000,W,0,00,99.9,610.0,M,0.0,M,,")!!
        assertEquals(false, NmeaGga.ehEpocaValida(p))
    }

    @Test fun `gga de qualquer talker e aceita com checksum na altitude`() {
        val p = NmeaGga.interpretar("$" + "GAGGA,123519,2334.0000,S,05224.0000,W,1,08,0.9,610.0*00")!!
        assertEquals(1, p.qualidade)
        assertEquals(610.0, p.altitude, 0.0)
        assertTrue(NmeaGga.ehEpocaValida(p))
    }

    @Test fun `preparacao libera coleta somente com RTK FIX recente do mesmo rover`() {
        val agora = 1_800_000L
        val base = baseConfirmada()
        val radioBase = PerfilRadioUhf(
            canal = 4,
            frequenciaMhz = 444.0,
            protocoloRadio = ProtocolosUhfZenith25.PACIFIC,
            confirmadoNoReceptor = true
        )
        val radioRover = radioBase.copy(protocoloRadio = ProtocolosUhfZenith25.TRIMTALK)
        val configuracao = ConfiguracaoObraRtk(
            base = base,
            perfilRadioUhf = radioBase,
            perfilRadioUhfRover = radioRover,
            receptorRover = ReceptorObraRtk("GMZ2860291", "10:20:30:40:50:60", agora),
            preparacaoSessao = PreparacaoSessaoRtk(
                nomeBase = base.nomePonto,
                coordenadaBase = base.utm,
                baseConfirmadaEmMillis = agora - 1_000L,
                radioBase = radioBase,
                radioRover = radioRover,
                conferenciaRover = ConferenciaRoverRtk(
                    nomeReceptor = "GMZ2860291",
                    macBluetooth = "10:20:30:40:50:60",
                    qualidadeGga = 4,
                    solucao = EstadoSolucaoGnss.RTK_FIX,
                    satelites = 18,
                    hdop = 0.7,
                    recebidaEmMillis = agora - 5_000L
                )
            )
        )

        assertNull(PreparacaoSessaoRtkValidacao.validarParaColeta(configuracao, agora))
    }

    @Test fun `preparacao bloqueia rover em RTK FLOAT mesmo com NMEA recebido`() {
        val agora = 1_800_000L
        val configuracao = configuracaoPronta(agora).also {
            it.preparacaoSessao = it.preparacaoSessao!!.copy(
                conferenciaRover = it.preparacaoSessao!!.conferenciaRover!!.copy(
                    qualidadeGga = 5,
                    solucao = EstadoSolucaoGnss.RTK_FLOAT
                )
            )
        }

        assertEquals("Rover sem RTK FIX. A última qualidade GGA foi 5.", PreparacaoSessaoRtkValidacao.validarParaColeta(configuracao, agora))
    }

    @Test fun `preparacao bloqueia confirmacao RTK FIX vencida`() {
        val agora = 1_800_000L
        val configuracao = configuracaoPronta(agora).also {
            it.preparacaoSessao = it.preparacaoSessao!!.copy(
                conferenciaRover = it.preparacaoSessao!!.conferenciaRover!!.copy(
                    recebidaEmMillis = agora - PreparacaoSessaoRtkValidacao.VALIDADE_CONFERENCIA_ROVER_MILLIS - 1L
                )
            )
        }

        assertEquals("A confirmação RTK FIX do Rover venceu. Conecte-o novamente e valide uma nova GGA.", PreparacaoSessaoRtkValidacao.validarParaColeta(configuracao, agora))
    }

    private fun configuracaoPronta(agora: Long): ConfiguracaoObraRtk {
        val base = baseConfirmada()
        val radioBase = PerfilRadioUhf(
            canal = 4,
            frequenciaMhz = 444.0,
            protocoloRadio = ProtocolosUhfZenith25.PACIFIC,
            confirmadoNoReceptor = true
        )
        val radioRover = radioBase.copy(protocoloRadio = ProtocolosUhfZenith25.TRIMTALK)
        return ConfiguracaoObraRtk(
            base = base,
            perfilRadioUhf = radioBase,
            perfilRadioUhfRover = radioRover,
            receptorRover = ReceptorObraRtk("GMZ2860291", "10:20:30:40:50:60", agora),
            preparacaoSessao = PreparacaoSessaoRtk(
                nomeBase = base.nomePonto,
                coordenadaBase = base.utm,
                baseConfirmadaEmMillis = agora - 1_000L,
                radioBase = radioBase,
                radioRover = radioRover,
                conferenciaRover = ConferenciaRoverRtk(
                    nomeReceptor = "GMZ2860291",
                    macBluetooth = "10:20:30:40:50:60",
                    qualidadeGga = 4,
                    solucao = EstadoSolucaoGnss.RTK_FIX,
                    recebidaEmMillis = agora - 1_000L
                )
            )
        )
    }

    private fun baseConfirmada() = BaseObraRtk(
        nomePonto = "BASE_01",
        alturaAntenaMetros = 1.36,
        metodo = MetodoBase.COORDENADA_CONHECIDA,
        utm = CoordenadaUtm(7_342_918.350, 359_378.300, 562.393),
        confirmadaNoControlador = true,
        coordenadaFixada = true
    )
}

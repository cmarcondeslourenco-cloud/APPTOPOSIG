package com.example.topografia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BaseEstatisticaTest {
    @Test fun `base por media exige numero minimo de epocas`() {
        val base = BaseObraRtk(
            nomePonto = "M-01", alturaAntenaMetros = 2.0, metodo = MetodoBase.MEDIA_GNSS,
            utm = CoordenadaUtm(7_345_000.0, 250_000.0, 610.0), epocas = 29
        )
        assertEquals("A média GNSS exige ao menos 30 épocas válidas.", ValidacaoSessaoRtk.validarBase(base))
    }

    @Test fun `base conhecida exige este utm plausivel`() {
        val base = BaseObraRtk(
            nomePonto = "M-01", alturaAntenaMetros = 2.0, metodo = MetodoBase.COORDENADA_CONHECIDA,
            utm = CoordenadaUtm(7_345_000.0, 20_000.0, 610.0)
        )
        assertEquals("Este UTM deve estar entre 100.000 e 900.000 m.", ValidacaoSessaoRtk.validarBase(base))
    }

    @Test fun `catalogo uhf associa canal cinco a 445 mhz`() {
        assertEquals(445.0, CatalogoRadioUhfZenith25.frequencia(5)!!, 0.0)
        assertEquals(null, ValidacaoSessaoRtk.validarPerfilRadio(PerfilRadioUhf(canal = 5, frequenciaMhz = 445.0)))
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
        assertEquals(250_002.0, ponto.leste, 0.0)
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
}

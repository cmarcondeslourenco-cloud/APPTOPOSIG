package com.example.topografia

import java.util.Locale
import kotlin.math.sqrt

/**
 * Contrato offline da configuração técnica da obra. A coordenada UTM nunca é
 * confundida com latitude/longitude; a origem local é uma derivação da base.
 */
enum class DatumObra { SIRGAS2000, SAD69 }
enum class MetodoBase { MEDIA_GNSS, COORDENADA_CONHECIDA, ORIGEM_LOCAL }
enum class PerfilBase { RADIO_INTERNO, RADIO_EXTERNO }
enum class OrigemCoordenadaBase(val rotulo: String) {
    MEDIA_GNSS_30_EPOCAS("média GNSS de 30 épocas"),
    MANUAL_CONHECIDA("coordenada conhecida informada"),
    TXT_PNEZD_IMPORTADO("TXT P/N/E/Z/CÓDIGO importado")
}

/**
 * Perfil observado no Zenith 25 pelas capturas fornecidas. Não é um protocolo
 * de escrita: canal e RTCM precisam ser configurados no receptor homologado.
 */
data class PerfilRadioUhf(
    val canal: Int = 4,
    val frequenciaMhz: Double = 444.0,
    val larguraBandaKhz: Int = 25,
    val protocoloRadio: String = "TrimTalk",
    val baudRateExterno: Int = 115200,
    val formatoCorrecao: String = "RTCM3 MSM",
    val idBaseRtk: Int = 0,
    val portaNmea: String = "Bluetooth",
    val baudRateNmea: Int = 115200,
    val ggaSegundos: Int = 1,
    val gsaSegundos: Int = 5,
    val gsvSegundos: Int = 5,
    val rmcSegundos: Int = 1,
    val confirmadoNoReceptor: Boolean = false
)

object ProtocolosUhfZenith25 {
    const val TRIMTALK = "TrimTalk"
    const val PACIFIC = "Pacific Crest GMSK"

    fun perfilTxBaseRxRover() = PerfilRadioUhf(protocoloRadio = PACIFIC)
    fun perfilTxRoverRxBase() = PerfilRadioUhf(protocoloRadio = TRIMTALK)

    fun saoComplementares(txBaseRxRover: PerfilRadioUhf, txRoverRxBase: PerfilRadioUhf): Boolean =
        txBaseRxRover.protocoloRadio == PACIFIC && txRoverRxBase.protocoloRadio == TRIMTALK
}

/**
 * Parâmetros observados no assistente Zenith 25. São uma ficha de conferência
 * por obra: o Android persiste o que o operador aplicou, mas não escreve no
 * firmware do receptor.
 */
data class PerfilObservacaoGnss(
    val modeloAntena: String = "GMXZENITH25",
    val modeloRadioInterno: String = "Microhard nL400",
    val mascaraElevacaoGraus: Int = 15,
    val usarGlonass: Boolean = true,
    val usarBeiDou: Boolean = true,
    val usarGalileo: Boolean = true,
    val usarSbas: Boolean = false,
    val frequenciaPosicaoHz: Int = 1,
    val registrarPosProcessamento: Boolean = false,
    val taxaRegistroSegundos: Int = 1,
    val tipoArquivoBruto: String = "Default (M00)"
)

/**
 * Tabela lida no GeoMax Assistant diretamente nos rádios dos Zenith 25
 * 2860341 e 2860291. Não representa uma tabela universal do fabricante.
 */
object CatalogoRadioUhfZenith25 {
    private val frequencias = mapOf(
        0 to 460.0, 1 to 461.0, 2 to 464.5, 3 to 463.0, 4 to 444.0,
        5 to 465.0, 6 to 466.0, 7 to 467.0, 8 to 468.0, 9 to 469.0,
        10 to 470.0, 11 to 471.0, 12 to 472.0, 13 to 473.0, 14 to 474.0, 15 to 475.0
    )

    fun canalDaPosicao(posicao: Int): Int = posicao
    fun frequencia(canal: Int): Double? = frequencias[canal]
    fun opcoes(): List<String> = frequencias.map { (canal, mhz) -> "Canal $canal · ${"%.3f".format(java.util.Locale.US, mhz)} MHz" }
    fun indiceDoCanal(canal: Int): Int = frequencias.keys.indexOf(canal).coerceAtLeast(0)
    /** Migra o perfil legado salvo como canal 5/465 para o canal operacional 4/444. */
    fun corrigirPerfilLegado(perfil: PerfilRadioUhf): PerfilRadioUhf =
        if (perfil.canal == 5 && perfil.frequenciaMhz == 465.0) {
            perfil.copy(canal = 4, frequenciaMhz = 444.0, confirmadoNoReceptor = false)
        } else {
            perfil
        }
}


data class CoordenadaUtm(val norte: Double, val este: Double, val altitude: Double)

data class BaseObraRtk(
    val nomePonto: String = "",
    val alturaAntenaMetros: Double = 0.0,
    val metodo: MetodoBase = MetodoBase.MEDIA_GNSS,
    val utm: CoordenadaUtm? = null,
    val epocas: Int = 0,
    val desvioPadraoHorizontal: Double? = null,
    val desvioPadraoVertical: Double? = null,
    val perfil: PerfilBase = PerfilBase.RADIO_INTERNO,
    val codigo: String = "",
    val registrarArquivoBruto: Boolean = false,
    val idBaseRtk: Int = 0,
    val confirmadaNoControlador: Boolean = false,
    val registradaEm: Long = 0L,
    /**
     * Após a primeira fixação, N/E/Z pertencem ao marco da obra e não a uma
     * nova observação. Reocupar o mesmo nome apenas reutiliza esta referência.
     */
    val coordenadaFixada: Boolean = false,
    val origemCoordenada: OrigemCoordenadaBase = OrigemCoordenadaBase.MEDIA_GNSS_30_EPOCAS,
    /** Coordenada bruta preservada para auditoria e futuro Shift Base. */
    val coordenadaOriginalCampo: CoordenadaUtm? = utm,
    /** Referência oficial corrigida, quando futuramente definida. */
    val coordenadaCorrigida: CoordenadaUtm? = null,
    /** Vetor N/E/Z aplicado sem destruir a observação original. */
    val vetorShiftBase: CoordenadaUtm? = null
)

/**
 * Foto imutável da média de 30 épocas GGA válidas da Base. Ela pertence à
 * obra, não à tela: reiniciar o aplicativo não pode apagar a coordenada que
 * o operador já observou. Não representa comando enviado ao receptor.
 */
data class MediaBaseGnssConfirmada(
    val utm: CoordenadaUtm,
    val epocas: Int,
    val desvioHorizontal: Double,
    val desvioVertical: Double,
    val registradaEm: Long,
    /** Evita que uma média capturada para BASE_01 seja aplicada em BASE_02. */
    val nomeMarco: String = ""
)

/** Regra de domínio para impedir deriva da referência ao reocupar um marco. */
object ReferenciaBaseObra {
    fun normalizarNome(nome: String): String = nome.trim().uppercase(Locale.ROOT)

    fun ehMesmoMarco(base: BaseObraRtk?, nomeInformado: String): Boolean =
        base?.utm != null && normalizarNome(base.nomePonto) == normalizarNome(nomeInformado)

    /**
     * Uma coordenada digitada a partir do controlador é uma referência de
     * sessão: ela deve ser conferida outra vez no próximo início. Apenas uma
     * referência importada/documentada pode ganhar o comportamento permanente.
     */
    fun ehMarcoPermanente(base: BaseObraRtk?): Boolean =
        base?.coordenadaFixada == true &&
            base.origemCoordenada != OrigemCoordenadaBase.MANUAL_CONHECIDA

    /** A Base previamente registrada vence qualquer nova média do mesmo marco. */
    fun coordenadaParaFixacao(baseExistente: BaseObraRtk?, nomeInformado: String, novaCoordenada: CoordenadaUtm?): CoordenadaUtm? =
        if (ehMarcoPermanente(baseExistente) && ehMesmoMarco(baseExistente, nomeInformado)) baseExistente?.utm else novaCoordenada
}

/** Regras independentes da tela para impedir que uma configuração incompleta vire sessão de campo. */
object ValidacaoSessaoRtk {
    const val MINIMO_EPOCAS_BASE = 30

    fun validarUtm(coordenada: CoordenadaUtm): String? = when {
        coordenada.norte !in 0.0..10_000_000.0 -> "Norte UTM deve estar entre 0 e 10.000.000 m."
        coordenada.este !in 100_000.0..900_000.0 -> "Este UTM deve estar entre 100.000 e 900.000 m."
        !coordenada.altitude.isFinite() -> "Altitude da Base inválida."
        else -> null
    }

    fun validarBase(base: BaseObraRtk): String? = when {
        base.nomePonto.isBlank() -> "Informe o nome do marco/ponto da Base."
        base.alturaAntenaMetros <= 0.0 -> "Informe uma altura de antena maior que zero."
        base.idBaseRtk !in 0..4095 -> "ID RTK da Base deve estar entre 0 e 4095."
        base.utm == null -> "Defina a coordenada da Base."
        base.metodo == MetodoBase.MEDIA_GNSS && base.epocas < MINIMO_EPOCAS_BASE ->
            "A média GNSS da Base exige pelo menos $MINIMO_EPOCAS_BASE épocas válidas."
        else -> validarUtm(base.utm)
    }

    fun validarPerfilRadio(perfil: PerfilRadioUhf): String? = when {
        CatalogoRadioUhfZenith25.frequencia(perfil.canal) == null -> "Canal UHF inexistente no perfil Zenith 25."
        CatalogoRadioUhfZenith25.frequencia(perfil.canal) != perfil.frequenciaMhz -> "Frequência UHF não corresponde ao canal selecionado."
        perfil.larguraBandaKhz != 25 -> "O perfil fornecido prevê largura de banda de 25 kHz."
        perfil.protocoloRadio.isBlank() -> "Informe o protocolo UHF observado neste receptor."
        else -> null
    }

    fun validarPerfilObservacao(perfil: PerfilObservacaoGnss): String? = when {
        perfil.modeloAntena.isBlank() -> "Informe o modelo de antena usado na sessão."
        perfil.modeloRadioInterno.isBlank() -> "Informe o modelo de rádio interno ou externo usado."
        perfil.mascaraElevacaoGraus !in 0..45 -> "Máscara de elevação deve estar entre 0° e 45°."
        perfil.frequenciaPosicaoHz !in setOf(1, 5, 10) -> "Frequência de posição deve ser 1, 5 ou 10 Hz."
        perfil.taxaRegistroSegundos !in setOf(1, 5, 10) -> "Taxa do registro bruto deve ser 1, 5 ou 10 segundos."
        perfil.tipoArquivoBruto !in setOf("Default (M00)", "RINEX 2") -> "Tipo de arquivo bruto não suportado pelo perfil Zenith 25."
        else -> null
    }
}

data class ReceptorObraRtk(
    val nome: String = "",
    val macBluetooth: String = "",
    val conectadoEm: Long = 0L
)

/**
 * Evidência objetiva recebida do Rover antes de abrir a coleta. Os campos são
 * uma fotografia da sentença NMEA: o aplicativo não estima nem inventa
 * precisão quando o receptor não a forneceu.
 */
data class ConferenciaRoverRtk(
    val nomeReceptor: String = "",
    val macBluetooth: String = "",
    val qualidadeGga: Int? = null,
    val solucao: EstadoSolucaoGnss = EstadoSolucaoGnss.NAO_INFORMADO,
    val satelites: Int? = null,
    val pdop: Double? = null,
    val hdop: Double? = null,
    val vdop: Double? = null,
    val precisaoHorizontalMetros: Double? = null,
    val precisaoVerticalMetros: Double? = null,
    val recebidaEmMillis: Long = 0L
)

/**
 * Marco de início ou continuação de uma sessão de campo. Cada nova fixação ou
 * reocupação da Base cria uma preparação nova e invalida a conferência antiga
 * do Rover; assim uma prova de RTK FIX não atravessa silenciosamente sessões.
 */
data class PreparacaoSessaoRtk(
    val nomeBase: String = "",
    val coordenadaBase: CoordenadaUtm? = null,
    val baseConfirmadaEmMillis: Long = 0L,
    /** Transmissão da Base e recepção do Rover: Pacific. */
    val radioBase: PerfilRadioUhf = ProtocolosUhfZenith25.perfilTxBaseRxRover(),
    /** Transmissão do Rover e recepção da Base: TrimTalk. */
    val radioRover: PerfilRadioUhf = ProtocolosUhfZenith25.perfilTxRoverRxBase(),
    val ehContinuacao: Boolean = false,
    val conferenciaRover: ConferenciaRoverRtk? = null
)

/** Regras de abertura de campo, executáveis também fora da interface Android. */
object PreparacaoSessaoRtkValidacao {
    /** GGA é emitida normalmente a 1 Hz; acima de 2 min a confirmação precisa ser refeita. */
    const val VALIDADE_CONFERENCIA_ROVER_MILLIS = 2 * 60 * 1_000L

    fun validarParaColeta(configuracao: ConfiguracaoObraRtk, agoraMillis: Long = System.currentTimeMillis()): String? {
        val base = configuracao.base ?: return "Fixe ou reocupe a Base desta obra antes de abrir a coleta."
        ValidacaoSessaoRtk.validarBase(base)?.let { return it }
        if (!base.confirmadaNoControlador) return "Confirme que a Base foi iniciada no controlador/receptor."
        ValidacaoSessaoRtk.validarPerfilRadio(configuracao.perfilRadioUhf)?.let { return it }
        if (!configuracao.perfilRadioUhf.confirmadoNoReceptor) {
            return "Confirme no receptor o canal, a frequência, a banda e o protocolo UHF da Base."
        }
        if (!perfisRadioCompativeis(configuracao.perfilRadioUhf, configuracao.perfilRadioUhfRover)) {
            return "Base e Rover divergem no enlace UHF: Base TX/Rover RX deve usar Pacific; Rover TX/Base RX deve usar TrimTalk, com canal, frequência, banda, RTCM e ID iguais."
        }
        val preparacao = configuracao.preparacaoSessao
            ?: return "Inicie ou reocupe a Base para criar a preparação desta sessão."
        if (ReferenciaBaseObra.normalizarNome(preparacao.nomeBase) != ReferenciaBaseObra.normalizarNome(base.nomePonto) ||
            preparacao.coordenadaBase != base.utm ||
            preparacao.baseConfirmadaEmMillis <= 0L
        ) {
            return "A preparação não corresponde à Base ativa. Reocupe a Base antes de continuar."
        }
        if (!mesmoPerfilRadio(preparacao.radioBase, configuracao.perfilRadioUhf) ||
            !mesmoPerfilRadio(preparacao.radioRover, configuracao.perfilRadioUhfRover)
        ) {
            return "O perfil UHF foi alterado após a preparação. Reocupe a Base e valide o Rover novamente."
        }
        val rover = preparacao.conferenciaRover
            ?: return "Conecte o Rover e aguarde uma sentença GGA com RTK FIX."
        if (rover.macBluetooth.isBlank() || rover.macBluetooth != configuracao.receptorRover?.macBluetooth) {
            return "A conferência não corresponde ao Rover selecionado. Conecte o Rover novamente."
        }
        if (rover.qualidadeGga != 4 || rover.solucao != EstadoSolucaoGnss.RTK_FIX) {
            return "Rover sem RTK FIX. A última qualidade GGA foi ${rover.qualidadeGga ?: "não informada"}."
        }
        if (rover.recebidaEmMillis <= 0L || agoraMillis - rover.recebidaEmMillis > VALIDADE_CONFERENCIA_ROVER_MILLIS) {
            return "A confirmação RTK FIX do Rover venceu. Conecte-o novamente e valide uma nova GGA."
        }
        return null
    }

    /** Base TX casa com Rover RX (Pacific); Rover TX casa com Base RX (TrimTalk). */
    private fun perfisRadioCompativeis(base: PerfilRadioUhf, rover: PerfilRadioUhf): Boolean =
        mesmoEnlaceRadio(base, rover) &&
            ProtocolosUhfZenith25.saoComplementares(base, rover) &&
            rover.confirmadoNoReceptor

    private fun mesmoPerfilRadio(a: PerfilRadioUhf, b: PerfilRadioUhf): Boolean =
        mesmoEnlaceRadio(a, b) &&
            a.protocoloRadio == b.protocoloRadio &&
            a.confirmadoNoReceptor == b.confirmadoNoReceptor

    private fun mesmoEnlaceRadio(a: PerfilRadioUhf, b: PerfilRadioUhf): Boolean =
        a.canal == b.canal &&
            a.frequenciaMhz == b.frequenciaMhz &&
            a.larguraBandaKhz == b.larguraBandaKhz &&
            a.formatoCorrecao == b.formatoCorrecao &&
            a.idBaseRtk == b.idBaseRtk
}

data class ConfiguracaoObraRtk(
    val sistema: SistemaCoordenadasObra = SistemaCoordenadasObra(),
    var base: BaseObraRtk? = null,
    /** Cadastro da rede de referências; base é somente a referência ativa. */
    var bases: MutableList<BaseObraRtk> = mutableListOf(),
    var mediaBaseGnssConfirmada: MediaBaseGnssConfirmada? = null,
    /** Médias independentes por marco; o campo singular permanece para obras legadas. */
    var mediasBaseGnssConfirmadas: MutableList<MediaBaseGnssConfirmada> = mutableListOf(),
    var receptorBase: ReceptorObraRtk? = null,
    var receptorRover: ReceptorObraRtk? = null,
    /** Base TX / Rover RX: Pacific Crest GMSK. */
    var perfilRadioUhf: PerfilRadioUhf = ProtocolosUhfZenith25.perfilTxBaseRxRover(),
    /** Rover TX / Base RX: TrimTalk. */
    var perfilRadioUhfRover: PerfilRadioUhf = ProtocolosUhfZenith25.perfilTxRoverRxBase(),
    var perfilObservacaoGnss: PerfilObservacaoGnss = PerfilObservacaoGnss(),
    var preparacaoSessao: PreparacaoSessaoRtk? = null,
    var estado: String = "NÃO CONFIGURADA"
)

/** Média e dispersão das épocas já convertidas para UTM. */
class BaseEstatistica {
    private val amostras = java.util.Collections.synchronizedList(mutableListOf<CoordenadaUtm>())

    fun adicionar(amostra: CoordenadaUtm) {
        amostras.add(amostra)
    }

    fun quantidade(): Int = amostras.size

    fun limpar() = amostras.clear()

    fun resultado(): ResultadoBaseEstatistica? {
        // Bloqueia a lista para garantir que a média seja calculada sobre um snapshot estável
        val snapshot = synchronized(amostras) { amostras.toList() }
        if (snapshot.isEmpty()) return null
        
        val media = CoordenadaUtm(
            norte = snapshot.map { it.norte }.average(),
            este = snapshot.map { it.este }.average(),
            altitude = snapshot.map { it.altitude }.average()
        )
        fun desvio(valores: List<Double>): Double {
            if (valores.size < 2) return 0.0
            val mediaValor = valores.average()
            return sqrt(valores.sumOf { (it - mediaValor) * (it - mediaValor) } / (valores.size - 1))
        }
        val sigmaN = desvio(snapshot.map { it.norte })
        val sigmaE = desvio(snapshot.map { it.este })
        return ResultadoBaseEstatistica(
            media = media,
            epocas = snapshot.size,
            desvioHorizontal = sqrt(sigmaN * sigmaN + sigmaE * sigmaE),
            desvioVertical = desvio(snapshot.map { it.altitude })
        )
    }
}


data class ResultadoBaseEstatistica(
    val media: CoordenadaUtm,
    val epocas: Int,
    val desvioHorizontal: Double,
    val desvioVertical: Double
)

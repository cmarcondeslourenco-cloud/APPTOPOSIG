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
    val canal: Int = 5,
    val frequenciaMhz: Double = 445.0,
    val larguraBandaKhz: Int = 25,
    val protocoloRadio: String = "Pacific Crest GMSK",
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

/** Tabela extraída de RadioConfig.xml do GeoMax Assistant Zenith 25 fornecido. */
object CatalogoRadioUhfZenith25 {
    private val frequencias = mapOf(
        0 to 410.0, 1 to 441.0, 2 to 442.0, 3 to 443.0, 4 to 444.0,
        5 to 445.0, 6 to 446.0, 7 to 447.0, 8 to 448.0, 9 to 420.0,
        10 to 430.0, 11 to 440.0, 12 to 450.0, 13 to 460.0, 14 to 470.0, 15 to 480.0
    )

    fun frequencia(canal: Int): Double? = frequencias[canal]
    fun opcoes(): List<String> = frequencias.map { (canal, mhz) -> "Canal $canal · ${"%.3f".format(java.util.Locale.US, mhz)} MHz" }
    fun indiceDoCanal(canal: Int): Int = frequencias.keys.indexOf(canal).coerceAtLeast(0)
}

data class SistemaCoordenadasObra(
    val datum: DatumObra = DatumObra.SIRGAS2000,
    val fusoUtm: Int = 22,
    val hemisferio: Char = 'S'
)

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
    val origemCoordenada: OrigemCoordenadaBase = OrigemCoordenadaBase.MEDIA_GNSS_30_EPOCAS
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

    /** A Base previamente registrada vence qualquer nova média do mesmo marco. */
    fun coordenadaParaFixacao(baseExistente: BaseObraRtk?, nomeInformado: String, novaCoordenada: CoordenadaUtm?): CoordenadaUtm? =
        if (ehMesmoMarco(baseExistente, nomeInformado)) baseExistente?.utm else novaCoordenada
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
            "A média GNSS exige ao menos $MINIMO_EPOCAS_BASE épocas válidas."
        else -> base.utm?.let(::validarUtm) ?: "Defina a coordenada da Base."
    }

    fun validarPerfilRadio(perfil: PerfilRadioUhf): String? = when {
        CatalogoRadioUhfZenith25.frequencia(perfil.canal) == null -> "Canal UHF inexistente no perfil Zenith 25."
        CatalogoRadioUhfZenith25.frequencia(perfil.canal) != perfil.frequenciaMhz -> "Frequência UHF não corresponde ao canal selecionado."
        perfil.larguraBandaKhz != 25 -> "O perfil fornecido prevê largura de banda de 25 kHz."
        perfil.protocoloRadio != "Pacific Crest GMSK" -> "O perfil fornecido prevê Pacific Crest GMSK."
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

data class ConfiguracaoObraRtk(
    val sistema: SistemaCoordenadasObra = SistemaCoordenadasObra(),
    var base: BaseObraRtk? = null,
    /** Cadastro da rede de referências; base é somente a referência ativa. */
    var bases: MutableList<BaseObraRtk> = mutableListOf(),
    var mediaBaseGnssConfirmada: MediaBaseGnssConfirmada? = null,
    var receptorBase: ReceptorObraRtk? = null,
    var receptorRover: ReceptorObraRtk? = null,
    var perfilRadioUhf: PerfilRadioUhf = PerfilRadioUhf(),
    var perfilObservacaoGnss: PerfilObservacaoGnss = PerfilObservacaoGnss(),
    var estado: String = "NÃO CONFIGURADA"
)

/** Média e dispersão das épocas já convertidas para UTM. */
class BaseEstatistica {
    private val amostras = mutableListOf<CoordenadaUtm>()

    fun adicionar(amostra: CoordenadaUtm) {
        amostras.add(amostra)
    }

    fun quantidade(): Int = amostras.size

    fun limpar() = amostras.clear()

    fun resultado(): ResultadoBaseEstatistica? {
        if (amostras.isEmpty()) return null
        val media = CoordenadaUtm(
            norte = amostras.map { it.norte }.average(),
            este = amostras.map { it.este }.average(),
            altitude = amostras.map { it.altitude }.average()
        )
        fun desvio(valores: List<Double>): Double {
            if (valores.size < 2) return 0.0
            val mediaValor = valores.average()
            return sqrt(valores.sumOf { (it - mediaValor) * (it - mediaValor) } / (valores.size - 1))
        }
        val sigmaN = desvio(amostras.map { it.norte })
        val sigmaE = desvio(amostras.map { it.este })
        return ResultadoBaseEstatistica(
            media = media,
            epocas = amostras.size,
            desvioHorizontal = sqrt(sigmaN * sigmaN + sigmaE * sigmaE),
            desvioVertical = desvio(amostras.map { it.altitude })
        )
    }
}

data class ResultadoBaseEstatistica(
    val media: CoordenadaUtm,
    val epocas: Int,
    val desvioHorizontal: Double,
    val desvioVertical: Double
)

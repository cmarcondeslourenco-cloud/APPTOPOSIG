package com.example.topografia.diagnostico

import com.example.topografia.domain.*
import com.example.topografia.transport.EventoTransporteGnss
import com.example.topografia.transport.IdentificacaoEquipamento
import com.example.topografia.transport.MensagemGnssBruta
import java.io.File
import java.util.UUID

data class AlvoEnsaioPassivo(
    val idPerfil: String,
    val numeroSerie: String,
    val enderecoBluetooth: String,
    val modo: ModoOperacao
) {
    companion object {
        private const val MAC_ROVER = "00:13:43:07:13:E5"
        private const val MAC_BASE = "00:13:43:06:CF:60"

        fun paraEndereco(enderecoBluetooth: String): AlvoEnsaioPassivo = when (enderecoBluetooth.uppercase()) {
            MAC_ROVER -> AlvoEnsaioPassivo("rover-gmz2860291", "GMZ2860291", MAC_ROVER, ModoOperacao.ROVER)
            MAC_BASE -> AlvoEnsaioPassivo("base-gmz2860341", "GMZ2860341", MAC_BASE, ModoOperacao.BASE)
            else -> throw IllegalArgumentException("Receptor não autorizado para ensaio passivo: $enderecoBluetooth")
        }
    }
}

class GravadorEnsaioPassivoGnss(diretorio: File, private val alvo: AlvoEnsaioPassivo) {
    private val receptor = PerfilReceptor(
        id = alvo.idPerfil, fabricante = "GeoMax", modelo = "Zenith", numeroSerie = alvo.numeroSerie,
        tipoConexao = "Bluetooth SPP", enderecoBluetooth = alvo.enderecoBluetooth, protocolo = "NMEA",
        sentencasNmea = setOf("GGA", "GSV", "GST", "GSA"), modosSuportados = setOf(alvo.modo), origemConfiguracao = "Ensaio passivo"
    )
    private val antena = PerfilAntena(id = "antena-ensaio-passivo", nome = "Não informada", tipo = "GNSS", metodoMedicao = "Não informado", alturaMetros = 0.0, origem = "Ensaio passivo")
    private var sessao = SessaoColeta(
        id = UUID.randomUUID().toString(), obraId = 1L, operadorId = "diagnostico-debug",
        perfilReceptorId = receptor.id, perfilReceptorVersao = receptor.versao, perfilAntenaId = antena.id, perfilAntenaVersao = antena.versao,
        modo = alvo.modo, metodoCorrecao = MetodoCorrecao.BASE_LOCAL, src = "SIRGAS2000", datum = "SIRGAS2000", projecao = "Geográfica",
        tolerancias = ToleranciasSessao()
    )
    private val repositorio = RepositorioArquivoAquisicaoGnss(diretorio)
    private val observacoes = mutableListOf<ObservacaoGnssBruta>()
    private val solucoes = mutableListOf<SolucaoGnssInterpretada>()
    private val eventos = mutableListOf<EventoAquisicaoPersistido>()
    private val alertas = mutableListOf<String>()
    private var sequencia = 0L

    val idSessao: String get() = sessao.id

    fun registrarMensagem(mensagem: MensagemGnssBruta, monotonicMillis: Long) {
        val analisada = InterpretadorNmeaPassivo.interpretar(mensagem.conteudo)
        val id = "${sessao.id}-${sequencia}"
        val observacao = ObservacaoGnssBruta(id, sessao.id, monotonicMillis, sequencia++, mensagem.conteudo, analisada.checksumValido, analisada.tipo, mensagem.origem)
        observacoes += observacao
        eventos += EventoAquisicaoPersistido(observacao.sequencia, monotonicMillis, if (analisada.completa) "LINHA_COMPLETA" else "LINHA_INCOMPLETA", "bytes=${mensagem.conteudo.toByteArray().size};tipo=${analisada.tipo}")
        if (!analisada.completa) alertas += "Linha ${observacao.sequencia} incompleta ou com checksum inválido."
        if (analisada.completa && analisada.tipo == "GGA" && analisada.latitude != null && analisada.longitude != null && analisada.qualidade != null) {
            solucoes += SolucaoGnssInterpretada(observacaoOrigemId = observacao.id, qualidade = analisada.qualidade, latitude = analisada.latitude, longitude = analisada.longitude, altitudeMetros = analisada.altitudeMetros, satelites = analisada.satelites, pdop = analisada.pdopOuHdop)
            eventos += EventoAquisicaoPersistido(sequencia++, monotonicMillis, "QUALIDADE", analisada.qualidade.name)
        }
        salvar()
    }

    fun registrarEvento(evento: EventoTransporteGnss, monotonicMillis: Long) {
        val detalhe = evento.toString()
        eventos += EventoAquisicaoPersistido(sequencia++, monotonicMillis, "TRANSPORTE", detalhe)
        salvar()
    }

    fun finalizar() { salvar(estadoFinal = sessao.estado) }

    private fun salvar(estadoFinal: EstadoSessao? = null) {
        repositorio.salvar(RegistroPersistidoAquisicaoGnss(
            sessao = sessao,
            perfilReceptor = receptor,
            perfilAntena = antena,
            receptorDetectado = IdentificacaoEquipamento("GeoMax", "Zenith", numeroSerie = alvo.numeroSerie, endereco = alvo.enderecoBluetooth, fonte = "Ensaio físico"),
            eventos = eventos,
            observacoesBrutas = observacoes,
            solucoesInterpretadas = solucoes,
            alertas = alertas,
            estadoFinal = estadoFinal
        ))
    }
}

object ReprodutorEnsaioPassivoGnss {
    fun validar(diretorio: File, sessaoId: String): String {
        val registro = RepositorioArquivoAquisicaoGnss(diretorio).carregar(sessaoId) ?: return "SESSAO_NAO_ENCONTRADA"
        val originais = registro.solucoesInterpretadas.map { it.qualidade }
        val reproduzidas = registro.observacoesBrutas.map { InterpretadorNmeaPassivo.interpretar(it.sentencaOriginal) }
            .filter { it.completa && it.tipo == "GGA" && it.qualidade != null }.map { it.qualidade!! }
        return if (originais == reproduzidas) "REPLAY_APROVADO sessoes=${originais.size}" else "REPLAY_DIVERGENTE original=${originais.size} replay=${reproduzidas.size}"
    }
}

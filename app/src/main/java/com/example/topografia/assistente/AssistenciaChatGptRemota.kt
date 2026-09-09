package com.example.topografia.assistente

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.URI
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * Contrato mínimo enviado ao gateway institucional. Não contém pontos, NMEA,
 * coordenadas, nome da obra, arquivos nem qualquer credencial da OpenAI.
 */
data class ContextoCompartilhavelChatGpt(
    val contextoId: String,
    val intencao: String,
    val projetoAtivo: Boolean,
    val totalPontos: Int,
    val pontosManuais: Int,
    val pontosRtkFix: Int,
    val pontosSemStatusRtk: Int,
    val totalFeicoes: Int,
    val modoOffline: Boolean,
    val statusRtkObservado: String?,
    val precisaoVerticalObservadaMetros: Double?
)

data class SolicitacaoChatGptRemota(
    val pergunta: String,
    val contexto: ContextoCompartilhavelChatGpt
)

data class PropostaAcaoRemota(
    val acao: String,
    val justificativa: String
)

data class RespostaGatewayChatGpt(
    val mensagem: String,
    val propostas: List<PropostaAcaoRemota> = emptyList()
)

enum class EstadoConsultaChatGpt {
    SUCESSO,
    GATEWAY_NAO_CONFIGURADO,
    AUTENTICACAO_AUSENTE,
    FALHA_DE_REDE,
    RESPOSTA_INVALIDA
}

data class ResultadoConsultaChatGpt(
    val estado: EstadoConsultaChatGpt,
    val mensagem: String,
    val acoesPropostas: List<AcaoAssistente> = emptyList()
)

/** Transporte substituível para manter os testes JVM sem rede e sem Android. */
fun interface TransporteGatewayChatGpt {
    fun enviar(endpoint: String, tokenDeSessao: String, solicitacao: SolicitacaoChatGptRemota): RespostaGatewayChatGpt
}

object ContextoChatGptRedutor {
    fun reduzir(intencao: IntencaoOperacional, contexto: ContextoOperacional): ContextoCompartilhavelChatGpt =
        ContextoCompartilhavelChatGpt(
            contextoId = contexto.identificadorContexto,
            intencao = intencao.name,
            projetoAtivo = contexto.projetoAtivo,
            totalPontos = contexto.totalPontos,
            pontosManuais = contexto.pontosManuais,
            pontosRtkFix = contexto.pontosRtkFix,
            pontosSemStatusRtk = contexto.pontosSemStatusRtk,
            totalFeicoes = contexto.totalFeicoes,
            modoOffline = contexto.modoOffline,
            statusRtkObservado = contexto.statusRtkAtual,
            precisaoVerticalObservadaMetros = contexto.precisaoVerticalAtual
        )
}

object ClienteAssistenciaChatGpt {
    fun consultar(
        endpoint: String?,
        tokenDeSessao: String?,
        solicitacao: SolicitacaoChatGptRemota,
        transporte: TransporteGatewayChatGpt = TransporteHttpsGatewayChatGpt
    ): ResultadoConsultaChatGpt {
        val endereco = endpoint?.trim().orEmpty()
        if (!endpointHttpsValido(endereco)) {
            return ResultadoConsultaChatGpt(
                EstadoConsultaChatGpt.GATEWAY_NAO_CONFIGURADO,
                "ChatGPT remoto não configurado. A assistência local continua disponível."
            )
        }
        val token = tokenDeSessao?.trim().orEmpty()
        if (token.isBlank()) {
            return ResultadoConsultaChatGpt(
                EstadoConsultaChatGpt.AUTENTICACAO_AUSENTE,
                "Conexão remota requer sessão autenticada do gateway."
            )
        }

        return try {
            val resposta = transporte.enviar(endereco, token, solicitacao)
            val mensagem = resposta.mensagem.trim()
            if (mensagem.isBlank()) {
                ResultadoConsultaChatGpt(
                    EstadoConsultaChatGpt.RESPOSTA_INVALIDA,
                    "O gateway não devolveu uma orientação utilizável."
                )
            } else {
                ResultadoConsultaChatGpt(
                    estado = EstadoConsultaChatGpt.SUCESSO,
                    mensagem = mensagem,
                    acoesPropostas = resposta.propostas.mapNotNull { proposta ->
                        runCatching { AcaoAssistente.valueOf(proposta.acao) }.getOrNull()
                            ?.takeIf { acao -> ToolRegistry.listar().any { it.acao == acao } }
                    }.distinct()
                )
            }
        } catch (_: Exception) {
            ResultadoConsultaChatGpt(
                EstadoConsultaChatGpt.FALHA_DE_REDE,
                "Não foi possível consultar o gateway. Verifique a conexão e mantenha o fluxo local."
            )
        }
    }

    private fun endpointHttpsValido(endpoint: String): Boolean = runCatching {
        val uri = URI(endpoint)
        uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
    }.getOrDefault(false)
}

/**
 * Implementação de produção: fala exclusivamente com o gateway da aplicação.
 * A chave da OpenAI pertence ao servidor e não participa deste transporte.
 */
object TransporteHttpsGatewayChatGpt : TransporteGatewayChatGpt {
    private const val TIMEOUT_MILLIS = 15_000
    private val gson = Gson()

    override fun enviar(
        endpoint: String,
        tokenDeSessao: String,
        solicitacao: SolicitacaoChatGptRemota
    ): RespostaGatewayChatGpt {
        val conexao = URL(endpoint).openConnection() as HttpsURLConnection
        try {
            conexao.requestMethod = "POST"
            conexao.connectTimeout = TIMEOUT_MILLIS
            conexao.readTimeout = TIMEOUT_MILLIS
            conexao.doOutput = true
            conexao.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conexao.setRequestProperty("Accept", "application/json")
            conexao.setRequestProperty("Authorization", "Bearer $tokenDeSessao")
            OutputStreamWriter(conexao.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(gson.toJson(solicitacao))
            }
            if (conexao.responseCode !in 200..299) {
                throw IllegalStateException("gateway HTTP ${conexao.responseCode}")
            }
            val json = BufferedReader(conexao.inputStream.reader(Charsets.UTF_8)).use { it.readText() }
            return gson.fromJson(json, RespostaGatewayChatGptDto::class.java)?.paraContrato()
                ?: throw IllegalStateException("resposta vazia")
        } finally {
            conexao.disconnect()
        }
    }

    private data class RespostaGatewayChatGptDto(
        @SerializedName("mensagem") val mensagem: String?,
        @SerializedName("propostas") val propostas: List<PropostaAcaoRemota>?
    ) {
        fun paraContrato(): RespostaGatewayChatGpt = RespostaGatewayChatGpt(
            mensagem = mensagem.orEmpty(),
            propostas = propostas.orEmpty()
        )
    }
}

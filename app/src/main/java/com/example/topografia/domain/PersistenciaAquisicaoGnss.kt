package com.example.topografia.domain

import com.example.topografia.transport.IdentificacaoEquipamento
import com.google.gson.Gson
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter

const val VERSAO_SCHEMA_AQUISICAO_GNSS = 1

data class EventoAquisicaoPersistido(
    val sequencia: Long,
    val ocorridoEmMillis: Long,
    val tipo: String,
    val detalhe: String? = null
)

data class RegistroPersistidoAquisicaoGnss(
    val versaoSchema: Int = VERSAO_SCHEMA_AQUISICAO_GNSS,
    val sessao: SessaoColeta,
    val perfilReceptor: PerfilReceptor,
    val perfilAntena: PerfilAntena,
    val receptorDetectado: IdentificacaoEquipamento? = null,
    val eventos: List<EventoAquisicaoPersistido> = emptyList(),
    val observacoesBrutas: List<ObservacaoGnssBruta> = emptyList(),
    val solucoesInterpretadas: List<SolucaoGnssInterpretada> = emptyList(),
    val alertas: List<String> = emptyList(),
    val estadoFinal: EstadoSessao? = null
) {
    init {
        require(versaoSchema == VERSAO_SCHEMA_AQUISICAO_GNSS) { "Schema de aquisição não suportado." }
        require(perfilReceptor.id == sessao.perfilReceptorId && perfilReceptor.versao == sessao.perfilReceptorVersao) {
            "O perfil de receptor persistido deve corresponder à sessão."
        }
        require(perfilAntena.id == sessao.perfilAntenaId && perfilAntena.versao == sessao.perfilAntenaVersao) {
            "O perfil de antena persistido deve corresponder à sessão."
        }
        require(observacoesBrutas.all { it.sessaoId == sessao.id }) { "Há observação vinculada a outra sessão." }
        val idsObservacoes = observacoesBrutas.map { it.id }.toSet()
        require(solucoesInterpretadas.all { it.observacaoOrigemId in idsObservacoes }) {
            "Toda solução deve referenciar uma observação bruta persistida."
        }
    }
}

/**
 * Armazenamento aditivo: usa uma subpasta própria e não lê, move ou altera os
 * JSONs legados de obra. Antes de substituir uma sessão, preserva uma cópia
 * recuperável do arquivo anterior.
 */
class RepositorioArquivoAquisicaoGnss(
    private val diretorioRaiz: File,
    private val gson: Gson = Gson()
) {
    fun salvar(registro: RegistroPersistidoAquisicaoGnss): File {
        if (!diretorioRaiz.exists()) require(diretorioRaiz.mkdirs()) { "Não foi possível criar o diretório de aquisição GNSS." }
        val destino = arquivoDaSessao(registro.sessao.id)
        val temporario = File(diretorioRaiz, "${registro.sessao.id}.tmp")
        val recuperacao = File(diretorioRaiz, "${registro.sessao.id}.backup.json")

        FileOutputStream(temporario).use { stream ->
            OutputStreamWriter(stream, Charsets.UTF_8).use { it.write(gson.toJson(registro)) }
        }
        if (destino.exists()) destino.copyTo(recuperacao, overwrite = true)
        if (destino.exists()) require(destino.delete()) { "Não foi possível preparar a atualização da sessão." }
        require(temporario.renameTo(destino)) { "Não foi possível concluir a gravação atômica da sessão." }
        return destino
    }

    fun carregar(sessaoId: String): RegistroPersistidoAquisicaoGnss? {
        val arquivo = arquivoDaSessao(sessaoId)
        if (!arquivo.exists()) return null
        return gson.fromJson(arquivo.readText(Charsets.UTF_8), RegistroPersistidoAquisicaoGnss::class.java)
    }

    fun migrarVersaoZero(legado: RegistroLegadoAquisicaoGnssV0): RegistroPersistidoAquisicaoGnss =
        RegistroPersistidoAquisicaoGnss(
            sessao = legado.sessao,
            perfilReceptor = legado.perfilReceptor,
            perfilAntena = legado.perfilAntena,
            observacoesBrutas = legado.observacoesBrutas,
            solucoesInterpretadas = legado.solucoesInterpretadas,
            alertas = legado.alertas,
            estadoFinal = legado.estadoFinal
        )

    private fun arquivoDaSessao(sessaoId: String): File {
        require(sessaoId.matches(Regex("[A-Za-z0-9._-]+"))) { "Identificador de sessão inválido para armazenamento." }
        return File(diretorioRaiz, "$sessaoId.json")
    }
}

/** Contrato de migração explícito reservado para o primeiro formato de pré-release. */
data class RegistroLegadoAquisicaoGnssV0(
    val sessao: SessaoColeta,
    val perfilReceptor: PerfilReceptor,
    val perfilAntena: PerfilAntena,
    val observacoesBrutas: List<ObservacaoGnssBruta> = emptyList(),
    val solucoesInterpretadas: List<SolucaoGnssInterpretada> = emptyList(),
    val alertas: List<String> = emptyList(),
    val estadoFinal: EstadoSessao? = null
)

package com.example.topografia

import android.content.Context
import com.google.gson.Gson
import java.io.File

data class PastaRedeGeodesica(
    val id: String,
    var nome: String,
    val paiId: String? = null
)

data class BaseRedeGeodesica(
    val base: BaseObraRtk,
    val obraOrigemId: Long,
    val obraOrigemNome: String,
    val pastaId: String
)

data class DadosRedeGeodesica(
    val pastas: MutableList<PastaRedeGeodesica> = mutableListOf(
        PastaRedeGeodesica("raiz", "Rede Geodésica")
    ),
    val bases: MutableList<BaseRedeGeodesica> = mutableListOf()
)

object RepositorioRedeGeodesica {
    private const val ARQUIVO = "rede_geodesica.json"
    private val gson = Gson()

    @Synchronized
    fun carregar(context: Context): DadosRedeGeodesica {
        val arquivo = File(context.filesDir, ARQUIVO)
        if (!arquivo.isFile) return DadosRedeGeodesica()
        return runCatching { gson.fromJson(arquivo.readText(), DadosRedeGeodesica::class.java) }
            .getOrNull() ?: DadosRedeGeodesica()
    }

    @Synchronized
    fun salvar(context: Context, dados: DadosRedeGeodesica): Boolean =
        runCatching {
            File(context.filesDir, ARQUIVO).writeText(gson.toJson(dados))
        }.isSuccess

    fun adicionarBase(
        context: Context,
        base: BaseObraRtk,
        obra: Obra,
        pastaId: String
    ): Boolean {
        val dados = carregar(context)
        val chave = "${obra.id}|${ReferenciaBaseObra.normalizarNome(base.nomePonto)}"
        dados.bases.removeAll {
            "${it.obraOrigemId}|${ReferenciaBaseObra.normalizarNome(it.base.nomePonto)}" == chave
        }
        dados.bases += BaseRedeGeodesica(base, obra.id, obra.nome, pastaId)
        return salvar(context, dados)
    }
}

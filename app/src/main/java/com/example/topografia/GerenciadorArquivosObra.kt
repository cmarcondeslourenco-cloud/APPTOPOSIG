package com.example.topografia

import android.content.Context
import com.google.gson.Gson
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter

object GerenciadorArquivosObra {

    private const val PASTA_PROJETOS = "projetos"
    private val gson = Gson()

    private fun obterPastaProjetos(context: Context): File {
        val pasta = File(context.filesDir, PASTA_PROJETOS)
        if (!pasta.exists()) {
            pasta.mkdirs()
        }
        return pasta
    }

    /**
     * Salva uma obra individual em um arquivo JSON.
     * Utiliza gravação atômica e sincronização para evitar corrupção por acessos simultâneos.
     */
    @Synchronized
    fun salvarObra(context: Context, obra: Obra): Boolean {
        return try {
            val pasta = obterPastaProjetos(context)
            val arquivoFinal = File(pasta, "${obra.id}.json")
            val arquivoTemp = File(pasta, "${obra.id}.tmp")

            val json = gson.toJson(obra)
            
            FileOutputStream(arquivoTemp).use { fos ->
                OutputStreamWriter(fos).use { writer ->
                    writer.write(json)
                    writer.flush()
                }
            }

            // Estratégia Segura: Rename original para .bak, novo para original, deleta .bak
            val arquivoBackup = File(pasta, "${obra.id}.bak")
            if (arquivoFinal.exists()) {
                if (!arquivoFinal.renameTo(arquivoBackup)) {
                    arquivoFinal.delete() // Fallback se rename falhar (ex: partição cheia)
                }
            }
            
            val sucesso = arquivoTemp.renameTo(arquivoFinal)
            if (sucesso) {
                arquivoBackup.delete()
            } else {
                // Se falhou o novo, tenta restaurar o backup
                if (arquivoBackup.exists()) {
                    arquivoBackup.renameTo(arquivoFinal)
                }
            }
            sucesso
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Carrega uma obra específica pelo seu ID com tratamento de erros robusto.
     */
    fun carregarObra(context: Context, id: Long): Obra? {
        return try {
            val pasta = obterPastaProjetos(context)
            val arquivo = File(pasta, "$id.json")
            if (!arquivo.exists()) return null

            val json = arquivo.readText()
            if (json.isBlank()) return null
            
            gson.fromJson(json, Obra::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            // Se o arquivo estiver corrompido, poderíamos renomeá-lo para .bak
            null
        }
    }

    /**
     * Lista apenas as informações básicas das obras (Nome, ID, Data) para economia de memória.
     */
    fun listarMetadadosObras(context: Context): List<Obra> {
        val lista = mutableListOf<Obra>()
        try {
            val pasta = obterPastaProjetos(context)
            val arquivos = pasta.listFiles { _, name -> name.endsWith(".json") }
            
            arquivos?.forEach { arquivo ->
                arquivo.bufferedReader().use { reader ->
                    val jsonReader = com.google.gson.stream.JsonReader(reader)
                    var id: Long = -1
                    var nome: String = ""
                    var dataCriacao: String = ""

                    jsonReader.beginObject()
                    while (jsonReader.hasNext()) {
                        val key = jsonReader.nextName()
                        when (key) {
                            "id" -> id = jsonReader.nextLong()
                            "nome" -> nome = jsonReader.nextString()
                            "dataCriacao" -> dataCriacao = jsonReader.nextString()
                            else -> jsonReader.skipValue()
                        }
                        // Se já pegamos o que importa, podemos parar de ler este arquivo pesado
                        if (id != -1L && nome.isNotEmpty() && dataCriacao.isNotEmpty()) break
                    }
                    jsonReader.close()

                    if (id != -1L) {
                        lista.add(Obra(
                            id = id,
                            nome = nome,
                            dataCriacao = dataCriacao,
                            pontos = mutableListOf()
                        ))
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("GerenciadorArquivos", "Erro ao listar metadados", e)
        }
        return lista.sortedByDescending { it.id }
    }

    /**
     * Exclui o arquivo de um projeto.
     */
    fun excluirObra(context: Context, id: Long): Boolean {
        val pasta = obterPastaProjetos(context)
        val arquivo = File(pasta, "$id.json")
        return if (arquivo.exists()) arquivo.delete() else true
    }
}

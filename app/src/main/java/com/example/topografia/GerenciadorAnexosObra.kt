package com.example.topografia

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object GerenciadorAnexosObra {

    private fun obterPastaAnexos(context: Context, obraId: Long): File {
        val pasta = File(context.filesDir, "projetos/$obraId/anexos")
        if (!pasta.exists()) pasta.mkdirs()
        return pasta
    }

    fun adicionarAnexo(context: Context, obra: Obra, uri: Uri, nomePersonalizado: String? = null): AnexoObra? {
        return try {
            val nome = nomePersonalizado ?: uri.lastPathSegment ?: "anexo_${System.currentTimeMillis()}"
            val pasta = obterPastaAnexos(context, obra.id)
            val destino = File(pasta, nome)
            
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destino).use { output ->
                    input.copyTo(output)
                }
            }
            
            val anexo = AnexoObra(
                nome = nome,
                tipo = identificarTipo(nome),
                uriLocal = destino.absolutePath
            )
            
            obra.anexos.add(anexo)
            if (GerenciadorArquivosObra.salvarObra(context, obra)) {
                anexo
            } else {
                destino.delete()
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun identificarTipo(nome: String): String {
        return when (val ext = nome.substringAfterLast('.', "").lowercase()) {
            "pdf" -> "PDF"
            "dxf" -> "DXF"
            "dwg" -> "DWG"
            "jpg", "jpeg", "png" -> "IMAGEM"
            "shp", "zip" -> "MAPA"
            else -> ext.uppercase().ifBlank { "OUTRO" }
        }
    }

    fun listarAnexos(context: Context, obraId: Long): List<File> {
        return obterPastaAnexos(context, obraId).listFiles()?.toList() ?: emptyList()
    }
}

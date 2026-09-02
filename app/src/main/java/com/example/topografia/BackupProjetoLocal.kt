package com.example.topografia

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Local, versioned copies of the persisted project JSON. Cloud sync is intentionally out of scope. */
object BackupProjetoLocal {
    private const val DIRECTORY = "backups_projetos"
    private val timestampFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    private val displayFormat = SimpleDateFormat("dd/MM/yyyy — HH:mm", Locale("pt", "BR"))

    fun create(context: Context, obra: Obra): Result<File> = runCatching {
        GerenciadorDados.salvarObra(context, obra)
        val source = File(context.filesDir, "projetos/${obra.id}.json")
        check(source.isFile) { "Arquivo da obra não encontrado." }
        val directory = File(context.getExternalFilesDir(null), DIRECTORY).apply { mkdirs() }
        val destination = File(directory, "${obra.nome.sanitize()}_${timestampFormat.format(Date())}.json")
        source.copyTo(destination, overwrite = false)
        destination
    }

    fun lastBackupLabel(context: Context): String {
        val latest = File(context.getExternalFilesDir(null), DIRECTORY).listFiles()?.maxByOrNull { it.lastModified() }
        return latest?.let { displayFormat.format(Date(it.lastModified())) } ?: "Nenhum backup local"
    }

    private fun String.sanitize() = replace(Regex("[^A-Za-z0-9_-]"), "_").take(48)
}

package com.example.topografia

import java.io.*
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

object ZipFileManager {

    fun extrairZipParaTemp(zipInputStream: InputStream, pastaDestino: File): List<File> {
        val arquivosExtraidos = mutableListOf<File>()
        if (!pastaDestino.exists()) pastaDestino.mkdirs()

        val zis = ZipInputStream(zipInputStream)
        var entry: ZipEntry? = zis.nextEntry

        while (entry != null) {
            val file = File(pastaDestino, entry.name)
            
            // Proteção contra Zip Slip (Path Traversal)
            val canonicalPath = file.canonicalPath
            if (!canonicalPath.startsWith(pastaDestino.canonicalPath)) {
                throw SecurityException("Tentativa de extração fora do diretório seguro: ${entry.name}")
            }

            if (entry.isDirectory) {
                file.mkdirs()
            } else {
                file.parentFile?.mkdirs()
                FileOutputStream(file).use { fos ->
                    val buffer = ByteArray(4096)
                    var len: Int
                    while (zis.read(buffer).also { len = it } > 0) {
                        fos.write(buffer, 0, len)
                    }
                }
                arquivosExtraidos.add(file)
            }
            zis.closeEntry()
            entry = zis.nextEntry
        }
        zis.close()
        return arquivosExtraidos
    }

    fun limparPastaTemp(pasta: File) {
        if (pasta.isDirectory) {
            pasta.listFiles()?.forEach { limparPastaTemp(it) }
        }
        pasta.delete()
    }
}

package com.example.topografia

import android.content.Context
import androidx.appcompat.app.AlertDialog

enum class ModoColeta {
    RTK, GPS_CELULAR
}

fun abrirMenuOpcoesColeta(context: Context, onEscolha: (ModoColeta) -> Unit) {
    val opcoes = arrayOf("Coletar via RTK (GNSS Bluetooth)", "Coletar via GPS do Celular")
    
    AlertDialog.Builder(context)
        .setTitle("Selecione o Modo de Coleta")
        .setItems(opcoes) { _, which ->
            when (which) {
                0 -> onEscolha(ModoColeta.RTK)
                1 -> onEscolha(ModoColeta.GPS_CELULAR)
            }
        }
        .show()
}

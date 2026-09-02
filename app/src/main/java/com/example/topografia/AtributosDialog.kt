package com.example.topografia

import android.content.Context
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AlertDialog

object AtributosDialog {

    fun exibirAtributos(context: Context, entidade: EntidadeSig) {
        val builder = AlertDialog.Builder(context)
        builder.setTitle("Atributos - ${entidade.tipoGeometria}")

        val listaItens = mutableListOf<String>()
        if (entidade.atributos.isEmpty()) {
            listaItens.add("Nenhum atributo encontrado.")
        } else {
            for ((chave, valor) in entidade.atributos) {
                listaItens.add("$chave: $valor")
            }
        }

        val listView = ListView(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_list_item_1, listaItens)
        }

        builder.setView(listView)
        builder.setPositiveButton("Fechar", null)
        builder.show()
    }

    fun exibirAtributosPontoColetado(context: Context, ponto: PontoColetado) {
        val builder = AlertDialog.Builder(context)
        builder.setTitle("Detalhes do Ponto P${ponto.numeroPonto}")

        val listaItens = mutableListOf(
            "Norte: ${ponto.norte}",
            "Leste: ${ponto.leste}",
            "Altitude: ${ponto.altitude}",
            "Código: ${ponto.codigo}",
            "Data/Hora: ${ponto.dataHora}",
            "Origem: ${if (ponto.origensManual) "Manual" else "GNSS"}"
        )

        val listView = ListView(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_list_item_1, listaItens)
        }

        builder.setView(listView)
        builder.setPositiveButton("Fechar", null)
        builder.show()
    }

    fun exibirAtributosPoint(context: Context, ponto: Point) {
        val builder = AlertDialog.Builder(context)
        builder.setTitle("Ponto Topográfico: ${ponto.name}")

        val listaItens = mutableListOf(
            "Norte (Y): ${ponto.latitude}",
            "Leste (X): ${ponto.longitude}",
            "Altitude (Z): ${ponto.elevation}",
            "Código: ${ponto.code}",
            "Status RTK: ${ponto.rtkStatus ?: "N/A"}",
            "Satelites: ${ponto.satelites ?: 0}",
            "Precisão H: ${ponto.precisaoH?.let { "${it}m" } ?: "não informada"}",
            "Precisão V: ${ponto.precisaoV?.let { "${it}m" } ?: "não informada"}"
        )

        val listView = ListView(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_list_item_1, listaItens)
        }

        builder.setView(listView)
        builder.setPositiveButton("Fechar", null)
        builder.show()
    }
}

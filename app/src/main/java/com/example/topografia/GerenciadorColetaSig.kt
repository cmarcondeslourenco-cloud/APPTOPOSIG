package com.example.topografia

import android.content.Context
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.gms.maps.model.LatLng

object GerenciadorColetaSig {

    fun executarColetaDadoSig(
        context: Context,
        camadaAtiva: CamadaSig,
        localizacaoGps: LatLng,
        onDadoSigSalvo: (EntidadeSig) -> Unit
    ) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_coleta_atributos_sig, null)
        val textCamada = view.findViewById<TextView>(R.id.textNomeCamada)
        val containerAtributos = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 16, 0, 16)
        }
        (view as LinearLayout).addView(containerAtributos, 2)
        
        textCamada.text = "Camada Ativa: ${camadaAtiva.nome}"
        
        val mapaViews = mutableMapOf<String, View>()
        
        for (campo in camadaAtiva.atributos) {
            val label = TextView(context).apply {
                text = campo.nome
                textSize = 12f
            }
            containerAtributos.addView(label)

            if (campo.opcoes != null) {
                val spinner = Spinner(context).apply {
                    adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, campo.opcoes)
                }
                containerAtributos.addView(spinner)
                mapaViews[campo.nome] = spinner
            } else {
                val input = EditText(context).apply {
                    hint = campo.nome
                    inputType = when (campo.tipoDado) {
                        "NUMERO" -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                        else -> InputType.TYPE_CLASS_TEXT
                    }
                }
                containerAtributos.addView(input)
                mapaViews[campo.nome] = input
            }
        }

        // Envelopa em um ScrollView para garantir visibilidade em telas pequenas
        val scrollView = android.widget.ScrollView(context)
        scrollView.addView(view)

        AlertDialog.Builder(context)
            .setTitle("Coletar Dado SIG (GPS Celular)")
            .setView(scrollView)
            .setPositiveButton("Salvar Feição") { _, _ ->
                val idFeicao = view.findViewById<EditText>(R.id.edtIdFeicaoSig).text.toString().trim()
                    .ifBlank { System.currentTimeMillis().toString() }
                val obs = view.findViewById<EditText>(R.id.edtObsFeicaoSig).text.toString().trim()

                val mapaAtributos = mutableMapOf<String, String>()
                mapaAtributos["CAMADA"] = camadaAtiva.nome
                mapaAtributos["OBSERVACOES"] = obs
                
                for ((nome, v) in mapaViews) {
                    val valor = when (v) {
                        is EditText -> v.text.toString()
                        is Spinner -> v.selectedItem?.toString() ?: ""
                        else -> ""
                    }
                    mapaAtributos[nome] = valor
                }
                
                val novaFeicaoSig = EntidadeSig(
                    id = idFeicao,
                    tipoGeometria = "Point",
                    coordenadas = listOf(localizacaoGps),
                    atributos = mapaAtributos
                )
                
                onDadoSigSalvo(novaFeicaoSig)
                Toast.makeText(context, "Feição salva na camada ${camadaAtiva.nome}", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    fun iniciarColetaPonto(
        context: Context,
        modo: ModoColeta,
        pontosExistentes: List<PontoColetado>,
        dadosRtk: DadosRtkBluetooth?,
        dadosGpsCelular: LatLng?,
        onPontoSalvo: (PontoColetado) -> Unit
    ) {
        var norte = 0.0
        var leste = 0.0
        var alt = 0.0
        val origemStr: String

        when (modo) {
            ModoColeta.RTK -> {
                origemStr = "RTK GNSS"
                if (dadosRtk != null) {
                    norte = dadosRtk.norte
                    leste = dadosRtk.leste
                    alt = dadosRtk.altitude
                } else {
                    Toast.makeText(context, "Atenção: Receptor RTK desconectado.", Toast.LENGTH_LONG).show()
                }
            }
            ModoColeta.GPS_CELULAR -> {
                origemStr = "GPS Celular"
                if (dadosGpsCelular != null) {
                    norte = dadosGpsCelular.latitude
                    leste = dadosGpsCelular.longitude
                    alt = 0.0
                }
            }
        }

        ColetaPontoDialog.exibirDialogColeta(
            context = context,
            pontosExistentes = pontosExistentes,
            coordNorteDefault = if (norte != 0.0) norte else null,
            coordLesteDefault = if (leste != 0.0) leste else null,
            coordAltitudeDefault = if (alt != 0.0) alt else null,
            onPontoSalvo = { ponto ->
                ponto.codigo += " ($origemStr)"
                onPontoSalvo(ponto)
            }
        )
    }
}

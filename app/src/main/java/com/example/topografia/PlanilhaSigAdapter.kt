package com.example.topografia

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class PlanilhaSigAdapter(private val lista: List<FeicaoSig>) : RecyclerView.Adapter<PlanilhaSigAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val txtId: TextView = view.findViewById(R.id.txtItemSigId)
        val txtCamada: TextView = view.findViewById(R.id.txtItemSigCamada)
        val txtCoords: TextView = view.findViewById(R.id.txtItemSigCoords)
        val txtAtributos: TextView = view.findViewById(R.id.txtItemSigAtributos)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_feicao_sig, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val f = lista[position]
        holder.txtId.text = "ID: ${f.id}"
        holder.txtCamada.text = f.camada
        holder.txtCoords.text = String.format("Lat: %.7f | Lon: %.7f | Alt: %.3f", f.latitude, f.longitude, f.altitude)
        
        val sb = StringBuilder()
        f.atributos.forEach { (k, v) ->
            sb.append("$k: $v\n")
        }
        holder.txtAtributos.text = sb.toString().trim()
    }

    override fun getItemCount() = lista.size
}

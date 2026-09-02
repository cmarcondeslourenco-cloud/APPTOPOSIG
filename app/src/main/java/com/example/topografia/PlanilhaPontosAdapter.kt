package com.example.topografia

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale

class PlanilhaPontosAdapter(private val points: List<Point>) : 
    RecyclerView.Adapter<PlanilhaPontosAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val p: TextView = view.findViewById(R.id.colP)
        val n: TextView = view.findViewById(R.id.colN)
        val e: TextView = view.findViewById(R.id.colE)
        val z: TextView = view.findViewById(R.id.colZ)
        val d: TextView = view.findViewById(R.id.colD)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_planilha_ponto, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val pt = points[position]
        holder.p.text = pt.name
        holder.n.text = String.format(Locale.US, "%.3f", pt.latitude)
        holder.e.text = String.format(Locale.US, "%.3f", pt.longitude)
        holder.z.text = String.format(Locale.US, "%.3f", pt.elevation) // COLUNA Z
        holder.d.text = pt.code
    }

    override fun getItemCount() = points.size
}
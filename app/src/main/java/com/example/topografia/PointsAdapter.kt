package com.example.topografia

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale

class PointsAdapter(
    private val points: MutableList<Point>,
    private val onLongClick: (Point) -> Unit
) : RecyclerView.Adapter<PointsAdapter.PointViewHolder>() {

    class PointViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.textName)
        val coords: TextView = view.findViewById(R.id.textCoords)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PointViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_point, parent, false)
        return PointViewHolder(view)
    }

    override fun onBindViewHolder(holder: PointViewHolder, position: Int) {
        val point = points[position]
        
        // Exibe o Nome/Número do ponto e o Código ao lado entre colchetes (Ex: 100 [MFIO])
        holder.name.text = "${point.name} [${point.code}]"
        
        // Exibe as coordenadas formatadas em metros (Norte/Este) e Altitude com 3 casas decimais
        holder.coords.text = String.format(
            Locale.US,
            "N: %.3f   E: %.3f   Z: %.3f m",
            point.latitude, point.longitude, point.elevation
        )
        
        // Configura o clique longo para disparar a exclusão do ponto
        holder.itemView.setOnLongClickListener {
            onLongClick(point)
            true
        }
    }

    override fun getItemCount(): Int = points.size

    fun updateData(newPoints: List<Point>) {
        points.clear()
        points.addAll(newPoints)
        notifyDataSetChanged()
    }
}
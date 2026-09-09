package com.example.topografia

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ObrasAdapter(
    private val lista: List<Obra>,
    private val onExportClick: ((Obra) -> Unit)? = null,
    private val exibirAcoesSecundarias: Boolean = true,
    private val onClick: (Obra) -> Unit
) : RecyclerView.Adapter<ObrasAdapter.ObraViewHolder>() {

    class ObraViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nome: TextView = view.findViewById(R.id.textNomeObra)
        val data: TextView = view.findViewById(R.id.textDataObra)
        val btnPlanilha: ImageButton = view.findViewById(R.id.btnAbrirPlanilha)
        val btnExport: ImageButton = view.findViewById(R.id.btnExportarSig)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ObraViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_obra, parent, false)
        return ObraViewHolder(view)
    }

    override fun onBindViewHolder(holder: ObraViewHolder, position: Int) {
        val obra = lista[position]
        holder.nome.text = obra.nome
        holder.data.text = obra.dataCriacao
        
        holder.itemView.setOnClickListener { onClick(obra) }
        
        holder.btnPlanilha.visibility = if (exibirAcoesSecundarias) View.VISIBLE else View.GONE
        holder.btnPlanilha.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, PlanilhaSigActivity::class.java).apply {
                putExtra("OBRA_ID", obra.id)
            }
            context.startActivity(intent)
        }
        if (onExportClick != null && exibirAcoesSecundarias) {
            holder.btnExport.visibility = View.VISIBLE
            holder.btnExport.setOnClickListener { onExportClick.invoke(obra) }
        } else {
            holder.btnExport.visibility = View.GONE
        }
    }

    override fun getItemCount() = lista.size
}

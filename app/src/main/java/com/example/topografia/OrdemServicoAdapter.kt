package com.example.topografia

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.topografia.terraplenagem.OrdemServicoTerraplenagem
import com.example.topografia.terraplenagem.StatusOrdemServico

class OrdemServicoAdapter(
    private val lista: List<OrdemServicoTerraplenagem>,
    private val onConcluir: (OrdemServicoTerraplenagem) -> Unit
) : RecyclerView.Adapter<OrdemServicoAdapter.OsViewHolder>() {

    class OsViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val maquina: TextView = view.findViewById(R.id.txtItemOsMaquina)
        val status: TextView = view.findViewById(R.id.txtItemOsStatus)
        val tarefa: TextView = view.findViewById(R.id.txtItemOsTarefa)
        val operador: TextView = view.findViewById(R.id.txtItemOsOperador)
        val btnConcluir: Button = view.findViewById(R.id.btnItemOsConcluir)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OsViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_ordem_servico, parent, false)
        return OsViewHolder(view)
    }

    override fun onBindViewHolder(holder: OsViewHolder, position: Int) {
        val os = lista[position]
        holder.maquina.text = os.maquina
        holder.status.text = os.status.name
        holder.status.setTextColor(when(os.status) {
            StatusOrdemServico.CONCLUIDA -> Color.parseColor("#2E7D32")
            StatusOrdemServico.EM_EXECUCAO -> Color.parseColor("#1976D2")
            StatusOrdemServico.PENDENTE -> Color.parseColor("#FFB300")
            else -> Color.GRAY
        })
        
        holder.tarefa.text = "Atividade: ${os.atividade.name} | Estaca ${os.estacaInicial} a ${os.estacaFinal}"
        holder.operador.text = "Operador: ${os.operador}"
        
        holder.btnConcluir.visibility = if (os.status == StatusOrdemServico.CONCLUIDA) View.GONE else View.VISIBLE
        holder.btnConcluir.setOnClickListener { onConcluir(os) }
    }

    override fun getItemCount() = lista.size
}

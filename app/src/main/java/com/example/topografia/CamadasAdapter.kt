package com.example.topografia

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.RadioButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class CamadasAdapter(
    private val camadas: List<CamadaSig>,
    private var camadaAtivaAtual: CamadaSig?,
    private val onVisibilidadeChanged: (CamadaSig, Boolean) -> Unit,
    private val onCamadaSelecionada: (CamadaSig) -> Unit
) : RecyclerView.Adapter<CamadasAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cbVisibilidade: CheckBox = view.findViewById(R.id.cbVisibilidade)
        val tvNome: TextView = view.findViewById(R.id.tvNomeCamada)
        val tvTipo: TextView = view.findViewById(R.id.tvTipoGeometria)
        val rbAtiva: RadioButton = view.findViewById(R.id.rbAtiva)
        val btnTabela: View = view.findViewById(R.id.btnTabelaAtributos)
        val btnRaio: android.widget.ImageButton = view.findViewById(R.id.btnToggleRaio)
        val btnFill: android.widget.ImageButton = view.findViewById(R.id.btnTogglePreenchimento)
        val btnLock: android.widget.ImageButton = view.findViewById(R.id.btnToggleBloqueio)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_camada_lista, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val camada = camadas[position]
        val context = holder.itemView.context
        
        // Remove listeners antes de setar valores para evitar disparos na reciclagem
        holder.cbVisibilidade.setOnCheckedChangeListener(null)
        holder.rbAtiva.setOnClickListener(null)
        holder.itemView.setOnClickListener(null)

        holder.tvNome.text = camada.nome
        holder.tvTipo.text = camada.tipoGeometria.name
        holder.cbVisibilidade.isChecked = camada.visivel
        holder.rbAtiva.isChecked = (camada.id == camadaAtivaAtual?.id)

        // Atualiza ícones de estado (Raio e Bloqueio)
        updateLayerIcons(holder, camada)

        holder.cbVisibilidade.setOnCheckedChangeListener { _, isChecked ->
            onVisibilidadeChanged(camada, isChecked)
        }

        holder.btnTabela.setOnClickListener {
            // Callback para abrir a planilha da camada
            onTabelaClick?.invoke(camada)
        }

        holder.btnRaio.setOnClickListener {
            camada.filtroRaioAtivo = !camada.filtroRaioAtivo
            updateLayerIcons(holder, camada)
            onConfigChanged?.invoke()
        }

        holder.btnFill.setOnClickListener {
            camada.preenchimentoVisivel = !camada.preenchimentoVisivel
            updateLayerIcons(holder, camada)
            onConfigChanged?.invoke()
        }

        holder.btnLock.setOnClickListener {
            camada.bloqueada = !camada.bloqueada
            updateLayerIcons(holder, camada)
            onConfigChanged?.invoke()
        }

        val selecionarAcao = View.OnClickListener {
            if (camadaAtivaAtual?.id != camada.id) {
                camadaAtivaAtual = camada
                onCamadaSelecionada(camada)
                notifyDataSetChanged()
            }
        }

        holder.itemView.setOnClickListener(selecionarAcao)
        holder.rbAtiva.setOnClickListener(selecionarAcao)
    }

    private fun updateLayerIcons(holder: ViewHolder, camada: CamadaSig) {
        // Ícone de Raio: Verde se ativo, Cinza se inativo
        val colorRaio = if (camada.filtroRaioAtivo) android.graphics.Color.parseColor("#10B981") 
                        else android.graphics.Color.parseColor("#94A3B8")
        holder.btnRaio.setColorFilter(colorRaio)

        // Ícone de Preenchimento: Laranja se ativo, Cinza se inativo
        val colorFill = if (camada.preenchimentoVisivel) android.graphics.Color.parseColor("#FBBF24")
                        else android.graphics.Color.parseColor("#94A3B8")
        holder.btnFill.setColorFilter(colorFill)

        // Ícone de Cadeado: Vermelho se bloqueada, Cinza se aberta
        val colorLock = if (camada.bloqueada) android.graphics.Color.parseColor("#F43F5E") 
                        else android.graphics.Color.parseColor("#94A3B8")
        holder.btnLock.setColorFilter(colorLock)
        holder.btnLock.setImageResource(
            if (camada.bloqueada) android.R.drawable.ic_lock_lock 
            else android.R.drawable.ic_lock_idle_lock
        )
    }

    override fun getItemCount() = camadas.size

    // Callbacks adicionais para as novas funções
    var onTabelaClick: ((CamadaSig) -> Unit)? = null
    var onConfigChanged: (() -> Unit)? = null
}

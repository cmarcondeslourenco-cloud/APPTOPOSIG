package com.example.topografia

import android.content.Context
import android.view.LayoutInflater
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

object GerenciadorCamadasDialog {

    fun exibirDialogCamadas(
        context: Context,
        activeQuadraId: String? = null,
        onCamadaAtivaAlterada: (CamadaSig) -> Unit,
        onAtualizarMapa: () -> Unit,
        onImportarArquivo: () -> Unit
    ) {
        // ⚠️ FORÇA A SINCRONIZAÇÃO DAS CAMADAS COM O PROJETO ATIVO AO ABRIR O MENU
        val obraAtiva = SessaoSIG.projetoAtivo
        if (obraAtiva != null) {
            GerenciadorCamadasSig.sincronizarComProjeto(context, obraAtiva)
        } else {
            // Caso não tenha obra, pelo menos as fixas do sistema
            if (GerenciadorCamadasSig.listaCamadas.isEmpty()) {
                GerenciadorCamadasSig.listaCamadas.addAll(GerenciadorCamadasFixas.obterCamadasComoCamadaSig(context))
            }
        }

        val view = LayoutInflater.from(context).inflate(R.layout.dialog_gerenciar_camadas, null)

        val recyclerView = view.findViewById<RecyclerView>(R.id.rvCamadas)
        val btnCriarCamada = view.findViewById<Button>(R.id.btnAdicionarCamada)
        val btnImportar = view.findViewById<Button>(R.id.btnImportarArquivo)

        val adapter = CamadasAdapter(
            camadas = GerenciadorCamadasSig.listaCamadas,
            camadaAtivaAtual = GerenciadorCamadasSig.camadaAtiva,
            onVisibilidadeChanged = { camada, isVisivel ->
                camada.visivel = isVisivel
                if (camada.ehFixaDoApp) {
                    // Camada fixa: persiste em SharedPreferences (não faz parte da Obra)
                    GerenciadorCamadasFixas.salvarVisibilidade(context, camada.id, isVisivel)
                } else {
                    // Camada da obra: persiste junto com o projeto ativo
                    val obra = SessaoSIG.projetoAtivo
                    if (obra != null) {
                        GerenciadorDados.salvarObra(context, obra)
                    }
                }
                onAtualizarMapa() // Re-desenha o mapa ao alternar a visibilidade
            },
            onCamadaSelecionada = { camada ->
                GerenciadorCamadasSig.camadaAtiva = camada
                onCamadaAtivaAlterada(camada)
                Toast.makeText(context, "Camada Ativa: ${camada.nome}", Toast.LENGTH_SHORT).show()
            }
        ).apply {
            onConfigChanged = { onAtualizarMapa() }
            onTabelaClick = { camada ->
                val intent = android.content.Intent(context, PlanilhaSigActivity::class.java).apply {
                    putExtra("CAMADA_FILTRO_ID", camada.id)
                    putExtra("CAMADA_FILTRO_NOME", camada.nome)
                    putExtra("QUADRA_FILTRO_ID", activeQuadraId)
                }
                context.startActivity(intent)
            }
        }

        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = adapter

        // Ação: Criar Nova Camada
        btnCriarCamada.setOnClickListener {
            CriarCamadaDialog.exibirDialogNovaCamada(context) { novaCamada ->
                val obra = SessaoSIG.projetoAtivo
                if (obra != null) {
                    obra.camadasCustomizadas.add(novaCamada)
                    GerenciadorDados.salvarObra(context, obra)
                }
                adapter.notifyDataSetChanged()
                onAtualizarMapa()
            }
        }

        // Ação: Importar GeoJSON / KML
        btnImportar.setOnClickListener {
            onImportarArquivo()
        }

        AlertDialog.Builder(context)
            .setTitle("Gerenciador de Camadas SIG")
            .setView(view)
            .setPositiveButton("Concluído") { dialog, _ -> dialog.dismiss() }
            .show()
    }
}

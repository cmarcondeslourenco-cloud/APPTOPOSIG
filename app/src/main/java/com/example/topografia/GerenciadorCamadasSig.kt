package com.example.topografia

import java.util.concurrent.CopyOnWriteArrayList

object GerenciadorCamadasSig {

    // Lista thread-safe para suportar leitura em background (renderização do mapa)
    val listaCamadas = CopyOnWriteArrayList<CamadaSig>()
    var camadaAtiva: CamadaSig? = null

    // 1. Limpa todas as camadas existentes
    fun limparTodasAsCamadas() {
        listaCamadas.clear()
        camadaAtiva = null
    }

    // 2. Adiciona uma nova camada do zero
    fun criarCamada(nome: String, tipoGeometria: TipoGeometriaSig, atributos: List<CampoAtributo>): CamadaSig {
        val novaCamada = CamadaSig(
            nome = nome,
            tipoGeometria = tipoGeometria,
            atributos = atributos.toMutableList()
        )
        listaCamadas.add(novaCamada)
        if (camadaAtiva == null) {
            camadaAtiva = novaCamada // Define como ativa se for a primeira
        }
        return novaCamada
    }

    /**
     * Sincroniza a lista global com as camadas da obra + as camadas padrão do sistema
     */
    fun sincronizarComProjeto(context: android.content.Context, obra: Obra) {
        try {
            // Preserva a camada ativa se ela ainda existir após a sincronização
            val idAtivaAnterior = camadaAtiva?.id

            limparTodasAsCamadas()
            
            // 1. Carrega as camadas permanentes embutidas no APK (assets/camadas)
            //    Prioridade máxima: Elas vêm primeiro na lista.
            val camadasFixas = GerenciadorCamadasFixas.obterCamadasComoCamadaSig(context)
            listaCamadas.addAll(camadasFixas)

            // 2. Carrega os modelos de atributo padrão (camadas para coleta)
            CamadasPadraoConfig.carregarTodasAsCamadasPadrao()

            // 3. Adiciona as camadas que o usuário criou ou importou nesta obra
            for (camada in obra.camadasCustomizadas) {
                if (listaCamadas.none { it.id == camada.id }) {
                    listaCamadas.add(camada)
                }
            }
            
            // Restaura a camada ativa ou define a primeira
            camadaAtiva = listaCamadas.find { it.id == idAtivaAnterior } ?: listaCamadas.firstOrNull()
            
            android.util.Log.d("SIG_SYNC", "Sincronização concluída: ${listaCamadas.size} camadas carregadas.")
        } catch (e: Exception) {
            android.util.Log.e("SIG_SYNC", "Erro ao sincronizar camadas", e)
        }
    }
}

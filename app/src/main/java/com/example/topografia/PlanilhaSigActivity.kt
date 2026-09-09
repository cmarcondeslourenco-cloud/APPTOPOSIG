package com.example.topografia

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlanilhaSigActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_planilha_sig)

        val camadaId = intent.getStringExtra("CAMADA_FILTRO_ID")
        val camadaNome = intent.getStringExtra("CAMADA_FILTRO_NOME") ?: "Projeto Ativo"
        val quadraIdFiltro = intent.getStringExtra("QUADRA_FILTRO_ID")
        
        // Se houver um TextView de título no layout, podemos atualizar
        // val txtTitle = findViewById<TextView>(R.id.txtTitlePlanilha)
        // txtTitle?.text = "Tabela: $camadaNome"

        val recycler = findViewById<RecyclerView>(R.id.recyclerPlanilhaSig)
        recycler.layoutManager = LinearLayoutManager(this)

        if (camadaId != null && camadaId.startsWith("FIXA_")) {
            // CARREGAMENTO DE CAMADA PERMANENTE
            Toast.makeText(this, "Carregando atributos de $camadaNome...", Toast.LENGTH_SHORT).show()
            
            lifecycleScope.launch(Dispatchers.IO) {
                // Pegamos as entidades visíveis ou uma amostra
                val entidades = GerenciadorCamadasFixas.obterEntidadesNoViewport(
                    applicationContext, camadaId, 
                    com.google.android.gms.maps.model.LatLngBounds(
                        com.google.android.gms.maps.model.LatLng(-85.0, -180.0),
                        com.google.android.gms.maps.model.LatLng(85.0, 180.0)
                    )
                )
                
                val feicoes = entidades.mapNotNull { e ->
                    // FILTRO DE QUADRA (Se fornecido)
                    if (quadraIdFiltro != null) {
                        val id = e.atributos["idquadra"] ?: e.atributos["mslinkquad"] ?: e.atributos["mslink"]
                        if (id != quadraIdFiltro) return@mapNotNull null
                    }

                    // Conversão para UTM para manter o padrão estrito do projeto
                    val obraAtiva = SessaoSIG.projetoAtivo
                    val sistema = obraAtiva?.configuracaoRtk?.sistema ?: SistemaCoordenadasObra()
                    
                    val p1 = e.coordenadas.firstOrNull()
                    val utm = if (p1 != null) {
                        TransformaUTM.converterParaUtm(p1.latitude, p1.longitude, sistema.fusoUtm, sistema.datum.name)
                    } else null

                    FeicaoSig(
                        id = e.id,
                        camada = camadaNome,
                        tipoGeometria = if (e.tipoGeometria == "Point") TipoGeometria.PONTO 
                                       else if (e.tipoGeometria == "LineString") TipoGeometria.LINHA 
                                       else TipoGeometria.POLIGONO,
                        norte = utm?.norte ?: 0.0,
                        este = utm?.este ?: 0.0,
                        altitude = 0.0,
                        precisaoMeters = 0.0,
                        fontePosicao = "Base GeoJSON",
                        atributos = e.atributos.toMutableMap(),
                        timestamp = "0000-00-00",
                        coordenadas = e.coordenadas.map { c -> 
                            val u = TransformaUTM.converterParaUtm(c.latitude, c.longitude, sistema.fusoUtm, sistema.datum.name)
                            Coordenada(u.norte, u.este, 0.0)
                        }
                    )
                }

                withContext(Dispatchers.Main) {
                    recycler.adapter = PlanilhaSigAdapter(feicoes.toMutableList())
                }
            }
        } else {
            // COMPORTAMENTO PADRÃO: Dados coletados na obra
            val obra = SessaoSIG.projetoAtivo
            if (obra == null) {
                Toast.makeText(this, "Nenhum projeto ativo.", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            if (quadraIdFiltro != null) {
                val filtradas = obra.feicoesSig.filter { e ->
                    val id = e.atributos["idquadra"] ?: e.atributos["mslinkquad"] ?: e.atributos["mslink"]
                    id == quadraIdFiltro
                }
                recycler.adapter = PlanilhaSigAdapter(filtradas.toMutableList())
            } else {
                recycler.adapter = PlanilhaSigAdapter(obra.feicoesSig)
            }
        }

        findViewById<Button>(R.id.btnVoltarPlanilhaSig).setOnClickListener {
            finish()
        }
    }
}

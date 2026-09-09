package com.example.topografia

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MapaVisorActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mapa_visor)
        supportActionBar?.hide()

        val mapFragment = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        // Configuração dos Botões Flutuantes de Zoom de Engenharia
        findViewById<FloatingActionButton>(R.id.fabZoomIn).setOnClickListener {
            if (::mMap.isInitialized) {
                mMap.animateCamera(CameraUpdateFactory.zoomIn())
            }
        }

        findViewById<FloatingActionButton>(R.id.fabZoomOut).setOnClickListener {
            if (::mMap.isInitialized) {
                mMap.animateCamera(CameraUpdateFactory.zoomOut())
            }
        }

        // Botão Voltar Padrão
        findViewById<Button>(R.id.btnVoltarTela).setOnClickListener {
            finish()
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        // Desativa os botões de zoom padrão pequenos do Google para usar os nossos customizados maiores
        mMap.uiSettings.isZoomControlsEnabled = false
        
        // Ativa bússola nativa e barra de escala
        mMap.uiSettings.isCompassEnabled = true

        // Aplica a visualização de satélite ou vetorial com base no ajuste salvo
        atualizarCamadaMapa()
    }

    override fun onResume() {
        super.onResume()
        if (::mMap.isInitialized) {
            atualizarCamadaMapa()
        }
    }

    private fun atualizarCamadaMapa() {
        if (ConfigColetaAutomatizada.mapaSateliteAtivo) {
            // Modo Híbrido: Combina imagem de satélite real com malha viária e divisas
            mMap.mapType = GoogleMap.MAP_TYPE_HYBRID
        } else {
            // Modo Normal: Mapa topográfico limpo padrão
            mMap.mapType = GoogleMap.MAP_TYPE_NORMAL
        }
    }
}

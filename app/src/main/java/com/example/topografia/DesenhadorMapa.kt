package com.example.topografia

import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

object DesenhadorMapa {

    // Adiciona o ponto coletado ou digitado direto no mapa
    fun plotarPontoSimples(googleMap: GoogleMap, ponto: PontoColetado) {
        plotarPontoSimples(googleMap, ponto, LatLng(ponto.norte, ponto.leste))
    }

    fun plotarPontoSimples(googleMap: GoogleMap, ponto: PontoColetado, posicao: LatLng) {
        
        // Define a cor do marcador com base na origem
        val corMarcador = if (ponto.origensManual) {
            BitmapDescriptorFactory.HUE_AZURE // Azul para digitado manualmente
        } else {
            BitmapDescriptorFactory.HUE_RED   // Vermelho para GPS Celular / RTK
        }

        val marker = googleMap.addMarker(
            MarkerOptions()
                .position(posicao)
                .title("P${ponto.numeroPonto} - ${ponto.codigo}")
                .snippet("N: ${ponto.norte}, E: ${ponto.leste}, Z: ${ponto.altitude}")
                .icon(BitmapDescriptorFactory.defaultMarker(corMarcador))
        )
        
        marker?.tag = ponto
    }
}

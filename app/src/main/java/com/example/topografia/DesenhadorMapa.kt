package com.example.topografia

import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

import com.google.android.gms.maps.model.Marker

object DesenhadorMapa {

    // Adiciona o ponto coletado ou digitado direto no mapa. 
    // Exige posição geográfica explícita para evitar confusão entre UTM e Lat/Lon.
    fun plotarPontoSimples(googleMap: GoogleMap, ponto: PontoColetado, posicao: LatLng): Marker? {
        val corMarcador = if (ponto.origensManual) {
            BitmapDescriptorFactory.HUE_AZURE
        } else {
            BitmapDescriptorFactory.HUE_RED
        }

        val codigo = ponto.codigo.ifBlank { "SEM CÓDIGO" }
        val marker = googleMap.addMarker(
            MarkerOptions()
                .position(posicao)
                .title("P${ponto.numeroPonto}")
                .snippet("${codigo} · Z: ${String.format(java.util.Locale.US, "%.3f", ponto.altitude)}")
                .icon(BitmapDescriptorFactory.defaultMarker(corMarcador))
        )

        marker?.tag = ponto
        return marker
    }
}

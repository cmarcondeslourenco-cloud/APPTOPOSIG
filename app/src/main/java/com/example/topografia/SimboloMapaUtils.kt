package com.example.topografia

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory

object SimboloMapaUtils {

    /**
     * Cria um ícone circular pequeno para pontos SIG, evitando poluição visual.
     */
    fun criarPontoCircular(cor: Int = Color.RED, tamanhoDp: Int = 10): BitmapDescriptor {
        val px = (tamanhoDp * 2) // Simples conversão aproximada para escala
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        val paint = Paint().apply {
            color = cor
            isAntiAlias = true
            style = Paint.Style.FILL
        }
        
        val borda = Paint().apply {
            color = Color.WHITE
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        val raio = px / 2f
        canvas.drawCircle(raio, raio, raio - 2, paint)
        canvas.drawCircle(raio, raio, raio - 2, borda)

        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }
}

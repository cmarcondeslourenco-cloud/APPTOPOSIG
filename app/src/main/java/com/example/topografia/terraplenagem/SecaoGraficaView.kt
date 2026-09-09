package com.example.topografia.terraplenagem

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.max
import kotlin.math.min

/**
 * Desenha graficamente a seção transversal: Terreno vs Projeto.
 */
class SecaoGraficaView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private var secao: SecaoTransversal? = null
    private var paramsTalude: ParametrosTalude? = null
    private var cotaProjeto: Double = 0.0

    fun configurar(secao: SecaoTransversal, params: ParametrosTalude, cotaPrj: Double) {
        this.secao = secao
        this.paramsTalude = params
        this.cotaProjeto = cotaPrj
        invalidate()
    }

    private val terrenoPaint = Paint().apply {
        color = Color.parseColor("#795548") // Marrom Terreno
        style = Paint.Style.STROKE
        strokeWidth = 6f
        isAntiAlias = true
    }

    private val projetoPaint = Paint().apply {
        color = Color.parseColor("#1976D2") // Azul Projeto
        style = Paint.Style.STROKE
        strokeWidth = 8f
        isAntiAlias = true
    }

    private val hachuraCortePaint = Paint().apply {
        color = Color.parseColor("#40D32F2F")
        style = Paint.Style.FILL
    }

    private val hachuraAterroPaint = Paint().apply {
        color = Color.parseColor("#401976D2")
        style = Paint.Style.FILL
    }

    private val textPaint = Paint().apply {
        color = Color.BLACK
        textSize = 30f
        isAntiAlias = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = secao ?: return
        val p = paramsTalude ?: return

        val midX = width / 2f
        val midY = height / 2f
        
        val horizontalScale = (width * 0.4f) / max(s.larguraPlataforma, 10.0).toFloat()
        val verticalScale = 50f // 1m = 50px

        val xEsq = midX - (s.larguraPlataforma.toFloat() / 2f) * horizontalScale
        val xDir = midX + (s.larguraPlataforma.toFloat() / 2f) * horizontalScale
        canvas.drawLine(xEsq, midY, xDir, midY, projetoPaint)

        val hCorte = s.areaCorte / max(s.larguraPlataforma, 1.0)
        val hAterro = s.areaAterro / max(s.larguraPlataforma, 1.0)

        val pathTerreno = Path()
        pathTerreno.moveTo(0f, midY + (hCorte.toFloat() - hAterro.toFloat()) * verticalScale)
        pathTerreno.lineTo(width.toFloat(), midY + (hCorte.toFloat() - hAterro.toFloat()) * verticalScale)
        canvas.drawPath(pathTerreno, terrenoPaint)

        canvas.drawText("ESTACA: ${s.estaca}", 20f, 40f, textPaint)
        canvas.drawText("CORTE: ${"%.2f".format(s.areaCorte)} m2", 20f, 80f, textPaint)
    }
}

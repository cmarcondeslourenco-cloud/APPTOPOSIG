package com.example.topografia

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.example.topografia.terraplenagem.OrdemServicoTerraplenagem
import com.example.topografia.terraplenagem.SecaoTransversal
import kotlin.math.max
import kotlin.math.min

class PlotView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    var onPointSelected: ((Point) -> Unit)? = null
    var onSecaoClickListener: ((SecaoTransversal) -> Unit)? = null
    private var renderedPoints: List<Pair<Point, Pair<Float, Float>>> = emptyList()
    var secoes: List<SecaoTransversal> = emptyList()
    var ordensServico: List<OrdemServicoTerraplenagem> = emptyList()
    var modo: ModoDesenho = ModoDesenho.TOPOGRAFIA

    enum class ModoDesenho {
        TOPOGRAFIA,
        TERRAPLENAGEM
    }

    var points: List<Point> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    // Posição em tempo real do Rover
    var roverNorte: Double? = null
    var roverEste: Double? = null
    var showRoverCursor: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    // Controle de Zoom Manual
    var zoomFactor: Float = 1.0f
        set(value) {
            field = value.coerceIn(0.1f, 50.0f)
            invalidate()
        }

    private val pointPaint = Paint().apply {
        color = Color.parseColor("#1B5E20")
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val linePaint = Paint().apply {
        color = Color.parseColor("#FFB300")
        style = Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
    }

    private val textPaint = Paint().apply {
        color = Color.parseColor("#1A1A1A")
        textSize = 26f
        isAntiAlias = true
    }

    private val roverPaint = Paint().apply {
        color = Color.RED
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val roverPath = Path()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        val hasPoints = points.isNotEmpty()
        val hasRover = showRoverCursor && roverNorte != null && roverEste != null
        
        if (!hasPoints && !hasRover) return

        val padding = 80f
        
        // Determina os limites considerando pontos e cursor (se ativo)
        var minN = Double.MAX_VALUE
        var maxN = Double.MIN_VALUE
        var minE = Double.MAX_VALUE
        var maxE = Double.MIN_VALUE

        points.forEach {
            minN = min(minN, it.norte)
            maxN = max(maxN, it.norte)
            minE = min(minE, it.este)
            maxE = max(maxE, it.este)
        }

        if (hasRover) {
            minN = min(minN, roverNorte!!)
            maxN = max(maxN, roverNorte!!)
            minE = min(minE, roverEste!!)
            maxE = max(maxE, roverEste!!)
        }

        // Caso inicial ou único ponto
        if (minN == maxN) { maxN += 1.0; minN -= 1.0 }
        if (minE == maxE) { maxE += 1.0; minE -= 1.0 }

        val northRange = max(maxN - minN, 0.000001)
        val eastRange = max(maxE - minE, 0.000001)

        val drawableWidth = width - 2 * padding
        val drawableHeight = height - 2 * padding

        // Aplica o zoomFactor na escala automática
        // Uma única escala para N e E preserva a proporção no visor plano.
        val scale = VisorOfflineDados.escalaProporcional(
            intervaloNorte = northRange,
            intervaloEste = eastRange,
            larguraUtil = drawableWidth,
            alturaUtil = drawableHeight,
            zoom = zoomFactor
        )

        val actualDrawWidth = eastRange * scale
        val actualDrawHeight = northRange * scale
        val offsetX = padding + (drawableWidth - actualDrawWidth) / 2f
        val offsetY = padding + (drawableHeight - actualDrawHeight) / 2f

        fun project(norte: Double, este: Double): Pair<Float, Float> {
            val x = (offsetX + (este - minE) * scale).toFloat()
            val y = (offsetY + (maxN - norte) * scale).toFloat()
            return x to y
        }

        // Desenha as linhas do polígono
        val projected = points.map { project(it.norte, it.este) }
        renderedPoints = points.zip(projected)
        if (projected.size >= 3) {
            for (i in projected.indices) {
                val (x1, y1) = projected[i]
                val (x2, y2) = projected[(i + 1) % projected.size]
                canvas.drawLine(x1, y1, x2, y2, linePaint)
            }
        } else if (projected.size == 2) {
            val (x1, y1) = projected[0]
            val (x2, y2) = projected[1]
            canvas.drawLine(x1, y1, x2, y2, linePaint)
        }

        // Desenha os círculos nos pontos
        points.forEachIndexed { index, point ->
            val (x, y) = projected[index]
            canvas.drawCircle(x, y, 10f, pointPaint)
            val label = "${point.name} - ${point.code}"
            canvas.drawText(label, x + 14f, y - 14f, textPaint)
        }

        // Desenha o Cursor Rover (Triângulo)
        if (hasRover) {
            val (rx, ry) = project(roverNorte!!, roverEste!!)
            
            roverPath.reset()
            roverPath.moveTo(rx, ry - 20f) // Topo
            roverPath.lineTo(rx - 15f, ry + 15f) // Base Esquerda
            roverPath.lineTo(rx + 15f, ry + 15f) // Base Direita
            roverPath.close()
            
            canvas.drawPath(roverPath, roverPaint)
            canvas.drawText("ROVER", rx + 20f, ry + 20f, roverPaint.apply { textSize = 22f })
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP || renderedPoints.isEmpty()) return true

        val selected = renderedPoints.minByOrNull { (_, coordinate) ->
            val dx = coordinate.first - event.x
            val dy = coordinate.second - event.y
            dx * dx + dy * dy
        }
        selected?.let { (point, coordinate) ->
            val dx = coordinate.first - event.x
            val dy = coordinate.second - event.y
            if (dx * dx + dy * dy <= 48f * 48f) onPointSelected?.invoke(point)
        }
        return true
    }
}

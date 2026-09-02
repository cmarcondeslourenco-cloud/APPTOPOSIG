package com.example.topografia

import com.google.android.gms.maps.model.LatLng
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Leitor simplificado de Shapefiles (.shp) para Android.
 * Focado em converter geometrias binárias (Ponto, Polilinha, Polígono) para o Google Maps.
 */
object ShapefileReader {

    sealed class Shape {
        data class Point(val position: LatLng) : Shape()
        data class Polyline(val parts: List<List<LatLng>>) : Shape()
        data class Polygon(val parts: List<List<LatLng>>) : Shape()
    }

    fun lerShapefile(file: File): List<Shape> {
        val inputStream = DataInputStream(FileInputStream(file))
        val shapes = mutableListOf<Shape>()

        try {
            // 1. Cabeçalho (100 bytes)
            val headerBuffer = ByteBuffer.allocate(100)
            inputStream.readFully(headerBuffer.array())
            headerBuffer.order(ByteOrder.BIG_ENDIAN)
            
            val fileCode = headerBuffer.getInt(0)
            if (fileCode != 9994) throw Exception("Não é um arquivo Shapefile válido.")

            // 2. Registros
            while (inputStream.available() > 0) {
                // Registro Header (8 bytes)
                val recordNum = inputStream.readInt() // Big Endian
                val contentLen = inputStream.readInt() * 2 // Em bytes

                val recordBuffer = ByteBuffer.allocate(contentLen)
                inputStream.readFully(recordBuffer.array())
                recordBuffer.order(ByteOrder.LITTLE_ENDIAN)

                val shapeType = recordBuffer.getInt(0)
                
                when (shapeType) {
                    1 -> { // Point
                        val x = recordBuffer.getDouble(4)
                        val y = recordBuffer.getDouble(12)
                        shapes.add(Shape.Point(LatLng(y, x)))
                    }
                    3, 5 -> { // Polyline (3) or Polygon (5)
                        val numParts = recordBuffer.getInt(36)
                        val numPoints = recordBuffer.getInt(40)
                        
                        val partOffsets = IntArray(numParts)
                        for (i in 0 until numParts) {
                            partOffsets[i] = recordBuffer.getInt(44 + i * 4)
                        }

                        val allPoints = mutableListOf<LatLng>()
                        val pointsStart = 44 + numParts * 4
                        for (i in 0 until numPoints) {
                            val x = recordBuffer.getDouble(pointsStart + i * 16)
                            val y = recordBuffer.getDouble(pointsStart + i * 16 + 8)
                            allPoints.add(LatLng(y, x))
                        }

                        val parts = mutableListOf<List<LatLng>>()
                        for (i in 0 until numParts) {
                            val start = partOffsets[i]
                            val end = if (i < numParts - 1) partOffsets[i + 1] else numPoints
                            parts.add(allPoints.subList(start, end))
                        }

                        if (shapeType == 3) shapes.add(Shape.Polyline(parts))
                        else shapes.add(Shape.Polygon(parts))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            inputStream.close()
        }

        return shapes
    }
}

package com.example.topografia

import com.google.android.gms.maps.model.LatLng
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Leitor simplificado de Shapefiles (.shp) para Android.
 * Focado em converter geometrias binárias (Ponto, Polilinha, Polígono) para o Google Maps.
 */
object ShapefileReader {

    fun lerShapefile(file: File, fuso: Int = 22, datum: String = "SIRGAS2000"): List<EntidadeSig> {
        val inputStream = DataInputStream(FileInputStream(file))
        val entidades = mutableListOf<EntidadeSig>()

        try {
            val headerBuffer = ByteBuffer.allocate(100)
            inputStream.readFully(headerBuffer.array())
            headerBuffer.order(ByteOrder.BIG_ENDIAN)
            
            val fileCode = headerBuffer.getInt(0)
            if (fileCode != 9994) return emptyList()

            var idCounter = 0
            while (inputStream.available() > 0) {
                val recordNum = inputStream.readInt()
                val contentLen = inputStream.readInt() * 2

                val recordBuffer = ByteBuffer.allocate(contentLen)
                inputStream.readFully(recordBuffer.array())
                recordBuffer.order(ByteOrder.LITTLE_ENDIAN)

                val shapeType = recordBuffer.getInt(0)
                
                when (shapeType) {
                    1 -> { // Point
                        val x = recordBuffer.getInt(4) // Verificando se é int ou double
                        // Shapefile spec diz double, mas vamos ler como double
                        val dx = recordBuffer.getDouble(4)
                        val dy = recordBuffer.getDouble(12)
                        
                        val pos = converterParaWgs84(dx, dy, fuso, datum)
                        entidades.add(EntidadeSig(
                            id = "SHP_${idCounter++}",
                            tipoGeometria = "Point",
                            coordenadas = listOf(pos)
                        ))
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
                            val dx = recordBuffer.getDouble(pointsStart + i * 16)
                            val dy = recordBuffer.getDouble(pointsStart + i * 16 + 8)
                            allPoints.add(converterParaWgs84(dx, dy, fuso, datum))
                        }

                        if (shapeType == 3) {
                            for (i in 0 until numParts) {
                                val start = partOffsets[i]
                                val end = if (i < numParts - 1) partOffsets[i + 1] else numPoints
                                entidades.add(EntidadeSig(
                                    id = "SHP_${idCounter++}",
                                    tipoGeometria = "LineString",
                                    coordenadas = allPoints.subList(start, end)
                                ))
                            }
                        } else {
                            // Polygon
                            for (i in 0 until numParts) {
                                val start = partOffsets[i]
                                val end = if (i < numParts - 1) partOffsets[i + 1] else numPoints
                                entidades.add(EntidadeSig(
                                    id = "SHP_${idCounter++}",
                                    tipoGeometria = "Polygon",
                                    coordenadas = allPoints.subList(start, end)
                                ))
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            inputStream.close()
        }

        return entidades
    }

    private fun converterParaWgs84(x: Double, y: Double, fuso: Int, datum: String): LatLng {
        // Se as coordenadas parecerem geográficas (Lat/Lon), assume que já estão prontas.
        if (abs(x) <= 180.0 && abs(y) <= 90.0) {
            return LatLng(y, x)
        }
        
        // Caso contrário, tenta converter de UTM para Geográfica usando o TransformaUTM do projeto.
        return try {
            val res = TransformaUTM.converterParaGeografica(y, x, fuso, 'S', datum)
            LatLng(res.latitude, res.longitude)
        } catch (e: Exception) {
            // Fallback: se falhar, retorna como se fosse lat/lon (mesmo estando errado, evita crash)
            LatLng(y, x)
        }
    }
}

package com.example.topografia.terraplenagem

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.atan2
import kotlin.math.PI

/**
 * Gerencia os sensores inerciais (IMU) para determinar a inclinação da lâmina.
 * Assume que o dispositivo está fixado verticalmente ou paralelo à lâmina.
 */
class BladeSensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private var gravity: FloatArray? = null
    private var geomagnetic: FloatArray? = null

    private var offsetRollRad: Double = 0.0
    private var offsetPitchRad: Double = 0.0

    var onInclinationChanged: ((rollPercent: Double, pitchPercent: Double) -> Unit)? = null

    fun start() {
        accelerometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        magnetometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    /** Define a posição atual como o ponto zero (0.0%). */
    fun calibrar() {
        val g = gravity
        val m = geomagnetic
        if (g != null && m != null) {
            val r = FloatArray(9)
            val i = FloatArray(9)
            if (SensorManager.getRotationMatrix(r, i, g, m)) {
                val orientation = FloatArray(3)
                SensorManager.getOrientation(r, orientation)
                offsetRollRad = orientation[2].toDouble()
                offsetPitchRad = orientation[1].toDouble()
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) gravity = event.values
        if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) geomagnetic = event.values

        if (gravity != null && geomagnetic != null) {
            val r = FloatArray(9)
            val i = FloatArray(9)
            if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
                val orientation = FloatArray(3)
                SensorManager.getOrientation(r, orientation)
                
                // Roll (Inclinação Lateral) - em radianos, aplicando offset
                val rollRad = orientation[2].toDouble() - offsetRollRad
                // Pitch (Inclinação Longitudinal) - em radianos, aplicando offset
                val pitchRad = orientation[1].toDouble() - offsetPitchRad

                // Converte para percentual de declividade (tan(ângulo) * 100)
                val rollPercent = kotlin.math.tan(rollRad) * 100.0
                val pitchPercent = kotlin.math.tan(pitchRad) * 100.0

                onInclinationChanged?.invoke(rollPercent, pitchPercent)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}

package com.seastride.app.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlin.math.sqrt

/**
 * MotionSensors: detects Walking/Running using accelerometer + gyroscope,
 * and counts steps using TYPE_STEP_COUNTER if available.
 */
class MotionSensors(context: Context, private val onUpdate: (String, Int) -> Unit) : SensorEventListener {

    private val mgr = context.getSystemService(SensorManager::class.java)
    private val accel: Sensor? = mgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyro: Sensor? = mgr.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val stepCounter: Sensor? = mgr.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    private var emaMag = 9.8 // gravity baseline for accelerometer
    private var emaGyro = 0.0 // smoothed rotation magnitude
    private var steps = 0

    fun start() {
        accel?.let { mgr.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        gyro?.let { mgr.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        stepCounter?.let { mgr.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun stop() {
        mgr.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val (x, y, z) = event.values
                val mag = sqrt((x * x + y * y + z * z).toDouble())
                val alpha = 0.1
                emaMag = alpha * mag + (1 - alpha) * emaMag
                Log.d("MotionSensors", "Accel mag=$mag, emaMag=$emaMag")
            }
            Sensor.TYPE_GYROSCOPE -> {
                val (gx, gy, gz) = event.values
                val rotMag = sqrt((gx * gx + gy * gy + gz * gz).toDouble())
                val alpha = 0.1
                emaGyro = alpha * rotMag + (1 - alpha) * emaGyro
                Log.d("MotionSensors", "Gyro rotMag=$rotMag, emaGyro=$emaGyro")
            }
            Sensor.TYPE_STEP_COUNTER -> {
                steps = event.values[0].toInt()
                Log.d("MotionSensors", "Steps=$steps")
            }
        }

        // Fuse accelerometer + gyroscope for activity label
        val status = when {
            emaMag > 13.0 || emaGyro > 2.5 -> "Running"
            emaMag > 10.5 || emaGyro > 1.0 -> "Walking"
            else -> "Idle"
        }

        onUpdate(status, steps)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

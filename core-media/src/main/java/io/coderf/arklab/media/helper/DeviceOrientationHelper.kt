package io.coderf.arklab.media.helper

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * 获取手机俯角仰角等信息
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/3/20 23:22
 * @updated 2026/12/1
 */
class DeviceOrientationHelper(context: Context?) {

    private val sensorManager: SensorManager? =
        context?.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private var yaw: Float = 0f
    private var pitch: Float = 0f
    private var roll: Float = 0f

    private var hasData: Boolean = false

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val values = event?.values ?: return
            val rotationMatrix = FloatArray(9)
            SensorManager.getRotationMatrixFromVector(rotationMatrix, values)
            val orientation = FloatArray(3)
            SensorManager.getOrientation(rotationMatrix, orientation)
            yaw = Math.toDegrees(orientation[0].toDouble()).toFloat()
            pitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
            roll = Math.toDegrees(orientation[2].toDouble()).toFloat()
            hasData = true
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun start() {
        val manager = sensorManager ?: return
        val sensor = rotationSensor ?: return
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {
        sensorManager?.unregisterListener(listener)
    }

    fun getCurrentOrientation(): OrientationData? {
        if (!hasData) {
            return null
        }
        return OrientationData(yaw, pitch, roll)
    }

    class OrientationData(
        var yaw: Float,
        var pitch: Float,
        var roll: Float,
    ) {
        override fun toString(): String {
            return "OrientationData{yaw=$yaw, pitch=$pitch, roll=$roll}"
        }
    }
}
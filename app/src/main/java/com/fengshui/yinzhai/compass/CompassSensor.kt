package com.fengshui.yinzhai.compass

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * 罗盘传感器封装:TYPE_ROTATION_VECTOR 融合读数 + 磁场干扰/精度/倾斜监测 + 低通平滑。
 * 磁偏角:默认 0(与传统罗盘一致用磁北);设置页可开启真北并填磁偏角。
 */
class CompassSensor(context: Context) {

    data class State(
        val bearing: Double = 0.0,
        val accuracy: Int = SensorManager.SENSOR_STATUS_UNRELIABLE,
        val tiltDeg: Double = 0.0,
        val fieldUaT: Double = 0.0,
        val hasRotationSensor: Boolean = true,
    ) {
        val accurate: Boolean get() = accuracy == SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        /** 地磁正常 25~65μT,过弱或过强视为受金属/磁场干扰 */
        val interference: Boolean get() = fieldUaT > 0.0 && (fieldUaT < 20.0 || fieldUaT > 90.0)
        val level: Boolean get() = tiltDeg <= 5.0
    }

    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val magSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val prefs = context.getSharedPreferences("fengshui_settings", Context.MODE_PRIVATE)
    /** 真北偏移(度),东偏为正 */
    private val declination: Double
        get() = if (prefs.getBoolean("useTrueNorth", false)) prefs.getFloat("declination", 0f).toDouble() else 0.0

    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    private var smoothBearing: Double? = null

    private val _state = MutableStateFlow(State(hasRotationSensor = rotationSensor != null))
    val state: StateFlow<State> = _state.asStateFlow()

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    val azimuth = Math.toDegrees(orientation[0].toDouble())
                    val north = (azimuth + 360.0) % 360.0 + declination
                    val smoothed = smoothBearing?.let { smooth(it, north) } ?: north
                    smoothBearing = smoothed
                    val tilt = Math.toDegrees(
                        atan2(sqrt(orientation[1] * orientation[1] + orientation[2] * orientation[2]).toDouble(), 1.0),
                    )
                    _state.value = _state.value.copy(bearing = (smoothed + 360.0) % 360.0, tiltDeg = tilt)
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    val magnitude = sqrt(
                        event.values[0] * event.values[0] + event.values[1] * event.values[1] + event.values[2] * event.values[2].toDouble(),
                    )
                    _state.value = _state.value.copy(fieldUaT = magnitude)
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
            if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                _state.value = _state.value.copy(accuracy = accuracy)
            }
        }
    }

    /** 低通系数:与上次读数差越大跟踪越快,静止时更稳 */
    private fun smooth(prev: Double, now: Double): Double {
        var diff = now - prev
        while (diff > 180.0) diff -= 360.0
        while (diff < -180.0) diff += 360.0
        val alpha = if (abs(diff) > 3.0) 0.35 else 0.15
        return prev + diff * alpha
    }

    fun start() {
        smoothBearing = null
        rotationSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
        magSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() {
        sm.unregisterListener(listener)
    }
}

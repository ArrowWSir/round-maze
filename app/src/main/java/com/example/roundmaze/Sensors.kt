package com.example.roundmaze

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/** The latest gravity reading, or null until the sensor has reported. */
@Composable
fun rememberGravity(): State<Vec?> {
    val context = LocalContext.current
    val reading = remember { mutableStateOf<Vec?>(null) }
    LifecycleResumeEffect(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                reading.value = Vec(event.values[0], event.values[1])
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onPauseOrDispose {
            manager.unregisterListener(listener)
            reading.value = null
        }
    }
    return reading
}

class Haptics(context: Context) {
    private val vibrator = context.getSystemService(Vibrator::class.java)

    fun bump() = vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))

    fun spotted() = vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 90, 60, 90), -1))

    fun caught() = vibrator.vibrate(VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE))

    fun key() = vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))

    fun gate() = vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))

    fun teleport() = vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 30, 40, 30, 40, 30), -1))

    fun win() = vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 60, 80, 60, 80, 160), -1))
}

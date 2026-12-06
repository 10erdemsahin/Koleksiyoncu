package com.koleksiyoncu.app.util

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/**
 * Sensör özelliği: İvmeölçer ile telefonun sallanmasını algılar.
 * Ana ekranda telefon sallandığında rastgele bir koleksiyon ürünü önerilir ("Salla-Keşfet").
 *
 * Hesaplama: üç eksendeki ivmenin bileşkesi yerçekimine (g) bölünür. Sonuç belirli bir
 * eşiği (2.7 g) aşarsa ve son sallamadan bu yana yeterli süre geçtiyse sallama sayılır.
 */
class ShakeDetector(private val onShake: () -> Unit) : SensorEventListener {

    private var lastShakeTime = 0L

    override fun onSensorChanged(event: SensorEvent) {
        val gX = event.values[0] / SensorManager.GRAVITY_EARTH
        val gY = event.values[1] / SensorManager.GRAVITY_EARTH
        val gZ = event.values[2] / SensorManager.GRAVITY_EARTH
        val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)

        if (gForce > SHAKE_THRESHOLD_G) {
            val now = System.currentTimeMillis()
            if (now - lastShakeTime > SHAKE_INTERVAL_MS) {
                lastShakeTime = now
                onShake()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    /** Dinlemeyi başlatır; cihazda ivmeölçer yoksa false döner. */
    fun start(sensorManager: SensorManager): Boolean {
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return false
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
        return true
    }

    fun stop(sensorManager: SensorManager) = sensorManager.unregisterListener(this)

    private companion object {
        const val SHAKE_THRESHOLD_G = 2.7f
        const val SHAKE_INTERVAL_MS = 1500L
    }
}

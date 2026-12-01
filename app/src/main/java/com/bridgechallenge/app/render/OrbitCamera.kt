package com.bridgechallenge.app.render

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hedef noktasi etrafinda donen kamera (saf matematik, Filament'e bagimli degil -> birim testli).
 * Koordinat sistemi: Y yukari, sag-elli.
 */
class OrbitCamera(
    private val defaultTarget: FloatArray = floatArrayOf(0f, 6f, 0f),
    private val defaultDistance: Float = 70f,
    private val defaultAzimuth: Float = 0.7f,
    private val defaultElevation: Float = 0.28f,
) {
    var targetX = defaultTarget[0]; private set
    var targetY = defaultTarget[1]; private set
    var targetZ = defaultTarget[2]; private set
    var distance = defaultDistance; private set
    var azimuth = defaultAzimuth; private set
    var elevation = defaultElevation; private set

    var minDistance = 5f
    var maxDistance = 400f

    fun orbit(deltaAzimuth: Float, deltaElevation: Float) {
        azimuth += deltaAzimuth
        elevation = (elevation + deltaElevation).coerceIn(MIN_ELEVATION, MAX_ELEVATION)
    }

    /** scale > 1 yaklastirir (parmaklar ayrilirken). */
    fun zoom(scale: Float) {
        if (scale <= 0f) return
        distance = (distance / scale).coerceIn(minDistance, maxDistance)
    }

    /** Ekran duzleminde kaydirma; dx, dy "dunya birimi" cinsinden degil, mesafeyle orantili kullanilir. */
    fun pan(dx: Float, dy: Float) {
        val r = right()
        val u = up()
        val k = distance
        targetX += (-dx * r[0] + dy * u[0]) * k
        targetY += (-dx * r[1] + dy * u[1]) * k
        targetZ += (-dx * r[2] + dy * u[2]) * k
    }

    fun reset() {
        targetX = defaultTarget[0]; targetY = defaultTarget[1]; targetZ = defaultTarget[2]
        distance = defaultDistance
        azimuth = defaultAzimuth
        elevation = defaultElevation
    }

    fun eye(out: FloatArray = FloatArray(3)): FloatArray {
        val ce = cos(elevation)
        out[0] = targetX + distance * ce * sin(azimuth)
        out[1] = targetY + distance * sin(elevation)
        out[2] = targetZ + distance * ce * cos(azimuth)
        return out
    }

    fun right(): FloatArray = floatArrayOf(cos(azimuth), 0f, -sin(azimuth))

    fun up(): FloatArray {
        val f = forward()
        val r = right()
        // up = right x forward
        return normalize(
            floatArrayOf(
                r[1] * f[2] - r[2] * f[1],
                r[2] * f[0] - r[0] * f[2],
                r[0] * f[1] - r[1] * f[0],
            )
        )
    }

    fun forward(): FloatArray {
        val ce = cos(elevation)
        return floatArrayOf(-ce * sin(azimuth), -sin(elevation), -ce * cos(azimuth))
    }

    private fun normalize(v: FloatArray): FloatArray {
        val l = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
        return if (l > 0f) floatArrayOf(v[0] / l, v[1] / l, v[2] / l) else v
    }

    companion object {
        const val MIN_ELEVATION = -0.15f   // zemin altina cok inmesin (kopru alt cekimi icin hafif negatif serbest)
        const val MAX_ELEVATION = 1.50f
    }
}

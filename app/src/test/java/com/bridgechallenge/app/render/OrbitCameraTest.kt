package com.bridgechallenge.app.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class OrbitCameraTest {

    private fun dist(a: FloatArray, cam: OrbitCamera): Float {
        val dx = a[0] - cam.targetX; val dy = a[1] - cam.targetY; val dz = a[2] - cam.targetZ
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    @Test fun eyeIsAtConfiguredDistanceFromTarget() {
        val cam = OrbitCamera()
        assertEquals(cam.distance, dist(cam.eye(), cam), 1e-3f)
        cam.orbit(1.3f, 0.2f)
        assertEquals(cam.distance, dist(cam.eye(), cam), 1e-3f)
    }

    @Test fun elevationIsClamped() {
        val cam = OrbitCamera()
        cam.orbit(0f, 100f)
        assertEquals(OrbitCamera.MAX_ELEVATION, cam.elevation, 1e-6f)
        cam.orbit(0f, -100f)
        assertEquals(OrbitCamera.MIN_ELEVATION, cam.elevation, 1e-6f)
    }

    @Test fun zoomIsClampedAndDirectional() {
        val cam = OrbitCamera()
        val d0 = cam.distance
        cam.zoom(2f)
        assertTrue(cam.distance < d0)
        cam.zoom(1e6f)
        assertEquals(cam.minDistance, cam.distance, 1e-4f)
        cam.zoom(1e-6f)
        assertEquals(cam.maxDistance, cam.distance, 1e-3f)
    }

    @Test fun basisIsOrthonormal() {
        val cam = OrbitCamera()
        cam.orbit(2.1f, 0.4f)
        val f = cam.forward(); val r = cam.right(); val u = cam.up()
        fun dot(a: FloatArray, b: FloatArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
        assertEquals(1f, dot(f, f), 1e-4f)
        assertEquals(1f, dot(r, r), 1e-4f)
        assertEquals(1f, dot(u, u), 1e-4f)
        assertEquals(0f, dot(f, r), 1e-4f)
        assertEquals(0f, dot(f, u), 1e-4f)
        assertEquals(0f, dot(r, u), 1e-4f)
        assertTrue("up should point mostly upward", u[1] > 0f)
    }

    @Test fun resetRestoresDefaults() {
        val cam = OrbitCamera()
        val e0 = cam.eye()
        cam.orbit(1f, 0.3f); cam.zoom(3f); cam.pan(0.1f, 0.1f)
        cam.reset()
        val e1 = cam.eye()
        for (i in 0..2) assertTrue(abs(e0[i] - e1[i]) < 1e-4f)
    }
}

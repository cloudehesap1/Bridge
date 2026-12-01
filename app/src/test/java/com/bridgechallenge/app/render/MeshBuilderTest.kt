package com.bridgechallenge.app.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class MeshBuilderTest {

    @Test fun boxHasExpectedCounts() {
        val m = MeshBuilder.box(0f, 0f, 0f, 2f, 4f, 6f)
        assertEquals(24, m.vertexCount)
        assertEquals(36, m.indexCount)
        assertTrue(m.indices.all { it in 0 until m.vertexCount })
    }

    @Test fun boxTrianglesWindCounterClockwiseOutward() {
        val m = MeshBuilder.box(1f, 2f, 3f, 2f, 4f, 6f)
        for (t in 0 until m.indexCount / 3) {
            val a = m.indices[t * 3]; val b = m.indices[t * 3 + 1]; val c = m.indices[t * 3 + 2]
            fun p(i: Int, k: Int) = m.positions[i * 3 + k]
            val e1 = floatArrayOf(p(b, 0) - p(a, 0), p(b, 1) - p(a, 1), p(b, 2) - p(a, 2))
            val e2 = floatArrayOf(p(c, 0) - p(a, 0), p(c, 1) - p(a, 1), p(c, 2) - p(a, 2))
            val n = floatArrayOf(
                e1[1] * e2[2] - e1[2] * e2[1],
                e1[2] * e2[0] - e1[0] * e2[2],
                e1[0] * e2[1] - e1[1] * e2[0],
            )
            val dot = n[0] * m.normals[a * 3] + n[1] * m.normals[a * 3 + 1] + n[2] * m.normals[a * 3 + 2]
            assertTrue("triangle $t winds inward", dot > 0f)
        }
    }

    @Test fun boxBoundsMatchInput() {
        val m = MeshBuilder.box(1f, 2f, 3f, 2f, 4f, 6f)
        val b = m.boundsCenterAndHalfExtent()
        assertEquals(1f, b[0], 1e-5f); assertEquals(2f, b[1], 1e-5f); assertEquals(3f, b[2], 1e-5f)
        assertEquals(1f, b[3], 1e-5f); assertEquals(2f, b[4], 1e-5f); assertEquals(3f, b[5], 1e-5f)
    }

    @Test fun groundPlaneNormalsPointUp() {
        val m = MeshBuilder.groundPlane(10f, 0f)
        for (i in 0 until m.vertexCount) assertEquals(1f, m.normals[i * 3 + 1], 0f)
    }

    /** q * (0,0,1) == n olmali ve q birim uzunlukta olmali. */
    @Test fun tangentQuaternionRotatesZToNormal() {
        val normals = listOf(
            floatArrayOf(0f, 1f, 0f), floatArrayOf(0f, -1f, 0f), floatArrayOf(1f, 0f, 0f),
            floatArrayOf(-1f, 0f, 0f), floatArrayOf(0f, 0f, 1f), floatArrayOf(0f, 0f, -1f),
            floatArrayOf(0.3f, 0.5f, -0.8f),
        )
        for (raw in normals) {
            val l = sqrt(raw[0] * raw[0] + raw[1] * raw[1] + raw[2] * raw[2])
            val n = floatArrayOf(raw[0] / l, raw[1] / l, raw[2] / l)
            val q = MeshBuilder.tangentQuaternion(n[0], n[1], n[2])
            val (x, y, z, w) = q.toList()
            assertEquals(1f, x * x + y * y + z * z + w * w, 1e-4f)
            // (0,0,1) dondurme: R * z = third column of rotation matrix
            val rx = 2f * (x * z + w * y)
            val ry = 2f * (y * z - w * x)
            val rz = 1f - 2f * (x * x + y * y)
            assertEquals(n[0], rx, 1e-4f)
            assertEquals(n[1], ry, 1e-4f)
            assertEquals(n[2], rz, 1e-4f)
        }
    }
}

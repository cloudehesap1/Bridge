package com.bridgechallenge.app.render

import kotlin.math.sqrt

/** CPU tarafi uclar-normaller-indeksler. Filament'e bagimli degil (birim testli). */
class MeshData(
    val positions: FloatArray,   // xyz
    val normals: FloatArray,     // xyz, birim uzunluk
    val indices: IntArray,
) {
    val vertexCount: Int get() = positions.size / 3
    val indexCount: Int get() = indices.size

    fun boundsCenterAndHalfExtent(): FloatArray {
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (i in 0 until vertexCount) {
            val x = positions[i * 3]; val y = positions[i * 3 + 1]; val z = positions[i * 3 + 2]
            if (x < minX) minX = x; if (x > maxX) maxX = x
            if (y < minY) minY = y; if (y > maxY) maxY = y
            if (z < minZ) minZ = z; if (z > maxZ) maxZ = z
        }
        return floatArrayOf(
            (minX + maxX) / 2, (minY + maxY) / 2, (minZ + maxZ) / 2,
            (maxX - minX) / 2, (maxY - minY) / 2, (maxZ - minZ) / 2,
        )
    }
}

object MeshBuilder {

    /** Eksen hizali kutu: 24 uc (yuz basina ayri normal), 36 indeks. */
    fun box(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float): MeshData {
        val hx = sx / 2; val hy = sy / 2; val hz = sz / 2
        val pos = ArrayList<Float>(72)
        val nor = ArrayList<Float>(72)
        val idx = ArrayList<Int>(36)

        // her yuz: normal + 4 kose (dis'a bakan sargi sirasi: CCW)
        data class Face(val n: FloatArray, val c: Array<FloatArray>)
        val faces = listOf(
            Face(floatArrayOf(1f, 0f, 0f), arrayOf(floatArrayOf(hx, -hy, hz), floatArrayOf(hx, -hy, -hz), floatArrayOf(hx, hy, -hz), floatArrayOf(hx, hy, hz))),
            Face(floatArrayOf(-1f, 0f, 0f), arrayOf(floatArrayOf(-hx, -hy, -hz), floatArrayOf(-hx, -hy, hz), floatArrayOf(-hx, hy, hz), floatArrayOf(-hx, hy, -hz))),
            Face(floatArrayOf(0f, 1f, 0f), arrayOf(floatArrayOf(-hx, hy, hz), floatArrayOf(hx, hy, hz), floatArrayOf(hx, hy, -hz), floatArrayOf(-hx, hy, -hz))),
            Face(floatArrayOf(0f, -1f, 0f), arrayOf(floatArrayOf(-hx, -hy, -hz), floatArrayOf(hx, -hy, -hz), floatArrayOf(hx, -hy, hz), floatArrayOf(-hx, -hy, hz))),
            Face(floatArrayOf(0f, 0f, 1f), arrayOf(floatArrayOf(-hx, -hy, hz), floatArrayOf(hx, -hy, hz), floatArrayOf(hx, hy, hz), floatArrayOf(-hx, hy, hz))),
            Face(floatArrayOf(0f, 0f, -1f), arrayOf(floatArrayOf(hx, -hy, -hz), floatArrayOf(-hx, -hy, -hz), floatArrayOf(-hx, hy, -hz), floatArrayOf(hx, hy, -hz))),
        )
        for (f in faces) {
            val base = pos.size / 3
            for (corner in f.c) {
                pos.add(cx + corner[0]); pos.add(cy + corner[1]); pos.add(cz + corner[2])
                nor.add(f.n[0]); nor.add(f.n[1]); nor.add(f.n[2])
            }
            idx.addAll(listOf(base, base + 1, base + 2, base, base + 2, base + 3))
        }
        return MeshData(pos.toFloatArray(), nor.toFloatArray(), idx.toIntArray())
    }

    /** Y = [y] duzleminde, merkezli XZ zemin. */
    fun groundPlane(halfSize: Float, y: Float): MeshData {
        val pos = floatArrayOf(
            -halfSize, y, halfSize,
            halfSize, y, halfSize,
            halfSize, y, -halfSize,
            -halfSize, y, -halfSize,
        )
        val nor = floatArrayOf(0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f)
        return MeshData(pos, nor, intArrayOf(0, 1, 2, 0, 2, 3))
    }

    /**
     * Normal -> TANGENTS quaterniyonu (x, y, z, w): yerel +Z eksenini verilen normale tasiyan en kisa yay donusu.
     * Filament, yuzey yonelimini bu quaterniyondan okur. (Normal haritasi Asama 3'te gercek tegetle degistirilecek.)
     */
    fun tangentQuaternion(nx: Float, ny: Float, nz: Float, out: FloatArray = FloatArray(4)): FloatArray {
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        val x = nx / len; val y = ny / len; val z = nz / len
        if (z < -0.999999f) {
            // z -> -z: x ekseni etrafinda 180 derece
            out[0] = 1f; out[1] = 0f; out[2] = 0f; out[3] = 0f
            return out
        }
        // eksen = (0,0,1) x n = (-y, x, 0); w = 1 + dot
        var qx = -y; var qy = x; var qz = 0f; var qw = 1f + z
        val ql = sqrt(qx * qx + qy * qy + qz * qz + qw * qw)
        qx /= ql; qy /= ql; qz /= ql; qw /= ql
        out[0] = qx; out[1] = qy; out[2] = qz; out[3] = qw
        return out
    }
}

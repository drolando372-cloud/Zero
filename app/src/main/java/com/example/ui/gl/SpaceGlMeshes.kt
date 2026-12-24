package com.example.ui.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Mallas geométricas 3D reales para OpenGL ES 2.0:
 * Esferas UV, asteroides rocosos facetados, anillos planetarios, arcos Dyson/estación,
 * cubos modulares y naves espaciales tridimensionales.
 */
class GlMesh(
    vertices: FloatArray, // Interleaved: x, y, z, nx, ny, nz, u, v (8 floats por vértice)
    val indices: ShortArray,
    val drawMode: Int = GLES20.GL_TRIANGLES
) {
    val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    val indexBuffer: ShortBuffer = ByteBuffer
        .allocateDirect(indices.size * 2)
        .order(ByteOrder.nativeOrder())
        .asShortBuffer()
        .apply {
            put(indices)
            position(0)
        }

    val indexCount: Int = indices.size

    fun bindAttributes(posLoc: Int, normLoc: Int, uvLoc: Int) {
        val stride = 8 * 4
        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        if (normLoc >= 0) {
            vertexBuffer.position(3)
            GLES20.glEnableVertexAttribArray(normLoc)
            GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        }
        if (uvLoc >= 0) {
            vertexBuffer.position(6)
            GLES20.glEnableVertexAttribArray(uvLoc)
            GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        }
    }

    fun draw() {
        indexBuffer.position(0)
        GLES20.glDrawElements(drawMode, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)
    }

    fun unbindAttributes(posLoc: Int, normLoc: Int, uvLoc: Int) {
        GLES20.glDisableVertexAttribArray(posLoc)
        if (normLoc >= 0) GLES20.glDisableVertexAttribArray(normLoc)
        if (uvLoc >= 0) GLES20.glDisableVertexAttribArray(uvLoc)
    }
}

object SpaceGlMeshes {

    /**
     * Esfera UV 3D de alta resolución con coordenadas equirectangulares coherentes con ProceduralGlobeRenderer.
     */
    fun createUvSphere(stacks: Int = 36, slices: Int = 54): GlMesh {
        val verts = FloatArray((stacks + 1) * (slices + 1) * 8)
        val inds = ShortArray(stacks * slices * 6)
        var vi = 0
        for (st in 0..stacks) {
            val v = st.toFloat() / stacks
            val phi = (0.5f - v) * PI.toFloat() // +pi/2 (polo norte +Y) -> -pi/2 (polo sur -Y)
            val cosPhi = cos(phi)
            val sinPhi = sin(phi)
            for (sl in 0..slices) {
                val u = sl.toFloat() / slices
                val theta = u * 2f * PI.toFloat() - PI.toFloat()
                val nx = cosPhi * sin(theta)
                val ny = sinPhi
                val nz = cosPhi * cos(theta)
                verts[vi++] = nx
                verts[vi++] = ny
                verts[vi++] = nz
                verts[vi++] = nx
                verts[vi++] = ny
                verts[vi++] = nz
                verts[vi++] = u
                verts[vi++] = v
            }
        }
        var ii = 0
        val stride = slices + 1
        for (st in 0 until stacks) {
            for (sl in 0 until slices) {
                val p1 = (st * stride + sl).toShort()
                val p2 = ((st + 1) * stride + sl).toShort()
                val p3 = ((st + 1) * stride + sl + 1).toShort()
                val p4 = (st * stride + sl + 1).toShort()
                inds[ii++] = p1
                inds[ii++] = p2
                inds[ii++] = p3
                inds[ii++] = p1
                inds[ii++] = p3
                inds[ii++] = p4
            }
        }
        return GlMesh(verts, inds)
    }

    /**
     * Asteroide rocoso 3D esculpido deterministamente con crestas y cráteres.
     */
    fun createAsteroid(seed: Int, stacks: Int = 16, slices: Int = 24): GlMesh {
        val verts = FloatArray((stacks + 1) * (slices + 1) * 8)
        val inds = ShortArray(stacks * slices * 6)
        val s1 = (seed * 0.37f) + 1.3f
        val s2 = (seed * 0.71f) + 2.9f
        var vi = 0
        for (st in 0..stacks) {
            val v = st.toFloat() / stacks
            val phi = (0.5f - v) * PI.toFloat()
            val cosPhi = cos(phi)
            val sinPhi = sin(phi)
            for (sl in 0..slices) {
                val u = sl.toFloat() / slices
                val theta = u * 2f * PI.toFloat()
                val dx = cosPhi * sin(theta)
                val dy = sinPhi
                val dz = cosPhi * cos(theta)
                val ridge = 1f +
                    0.22f * sin(dx * 3.2f + s1) * cos(dy * 2.8f - s2) +
                    0.14f * sin(dz * 5.4f + s2) +
                    0.09f * cos((dx + dy) * 7.5f + s1)
                val x = dx * ridge * 1.16f
                val y = dy * ridge * 0.78f
                val z = dz * ridge * 0.96f
                val len = sqrt(x * x + y * y + z * z).coerceAtLeast(0.001f)
                verts[vi++] = x
                verts[vi++] = y
                verts[vi++] = z
                verts[vi++] = x / len
                verts[vi++] = y / len
                verts[vi++] = z / len
                verts[vi++] = u
                verts[vi++] = v
            }
        }
        var ii = 0
        val stride = slices + 1
        for (st in 0 until stacks) {
            for (sl in 0 until slices) {
                val p1 = (st * stride + sl).toShort()
                val p2 = ((st + 1) * stride + sl).toShort()
                val p3 = ((st + 1) * stride + sl + 1).toShort()
                val p4 = (st * stride + sl + 1).toShort()
                inds[ii++] = p1
                inds[ii++] = p2
                inds[ii++] = p3
                inds[ii++] = p1
                inds[ii++] = p3
                inds[ii++] = p4
            }
        }
        return GlMesh(verts, inds)
    }

    /**
     * Disco anular 3D en el plano XZ para anillos planetarios reales con sombra proyectada.
     */
    fun createAnnulus(innerR: Float = 1.22f, outerR: Float = 2.24f, segments: Int = 96): GlMesh {
        val verts = FloatArray((segments + 1) * 2 * 8)
        val inds = ShortArray(segments * 6)
        var vi = 0
        for (i in 0..segments) {
            val u = i.toFloat() / segments
            val ang = u * 2f * PI.toFloat()
            val c = cos(ang)
            val s = sin(ang)
            // Vértice interior (v = 0)
            verts[vi++] = c * innerR
            verts[vi++] = 0f
            verts[vi++] = s * innerR
            verts[vi++] = 0f
            verts[vi++] = 1f
            verts[vi++] = 0f
            verts[vi++] = u
            verts[vi++] = 0f
            // Vértice exterior (v = 1)
            verts[vi++] = c * outerR
            verts[vi++] = 0f
            verts[vi++] = s * outerR
            verts[vi++] = 0f
            verts[vi++] = 1f
            verts[vi++] = 0f
            verts[vi++] = u
            verts[vi++] = 1f
        }
        var ii = 0
        for (i in 0 until segments) {
            val a = (i * 2).toShort()
            val b = (i * 2 + 1).toShort()
            val c = (i * 2 + 2).toShort()
            val d = (i * 2 + 3).toShort()
            inds[ii++] = a
            inds[ii++] = b
            inds[ii++] = d
            inds[ii++] = a
            inds[ii++] = d
            inds[ii++] = c
        }
        return GlMesh(verts, inds)
    }

    /**
     * Arco/Toro 3D en el plano XZ para segmentos del Anillo de Dyson, anillos de estaciones y escudos.
     */
    fun createTorusArc(
        majorR: Float = 1.0f,
        tubeR: Float = 0.045f,
        tubularSegs: Int = 40,
        radialSegs: Int = 8,
        sweepRad: Float = (2.0 * PI).toFloat()
    ): GlMesh {
        val verts = FloatArray((tubularSegs + 1) * (radialSegs + 1) * 8)
        val inds = ShortArray(tubularSegs * radialSegs * 6)
        var vi = 0
        for (i in 0..tubularSegs) {
            val u = i.toFloat() / tubularSegs
            val theta = u * sweepRad
            val ct = cos(theta)
            val st = sin(theta)
            for (j in 0..radialSegs) {
                val v = j.toFloat() / radialSegs
                val phi = v * 2f * PI.toFloat()
                val cp = cos(phi)
                val sp = sin(phi)
                val r = majorR + tubeR * cp
                val x = r * ct
                val y = tubeR * sp
                val z = r * st
                val nx = cp * ct
                val ny = sp
                val nz = cp * st
                verts[vi++] = x
                verts[vi++] = y
                verts[vi++] = z
                verts[vi++] = nx
                verts[vi++] = ny
                verts[vi++] = nz
                verts[vi++] = u
                verts[vi++] = v
            }
        }
        var ii = 0
        val stride = radialSegs + 1
        for (i in 0 until tubularSegs) {
            for (j in 0 until radialSegs) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                val c = ((i + 1) * stride + j + 1).toShort()
                val d = (i * stride + j + 1).toShort()
                inds[ii++] = a
                inds[ii++] = b
                inds[ii++] = c
                inds[ii++] = a
                inds[ii++] = c
                inds[ii++] = d
            }
        }
        return GlMesh(verts, inds)
    }

    /**
     * Cubo unitario 3D con normales reales para módulos de estación espacial y pasarelas.
     */
    fun createUnitBox(): GlMesh {
        val raw = mutableListOf<Float>()
        val idx = mutableListOf<Short>()
        fun addFace(
            p0: FloatArray, p1: FloatArray, p2: FloatArray, p3: FloatArray,
            n: FloatArray
        ) {
            val base = (raw.size / 8).toShort()
            val pts = arrayOf(p0, p1, p2, p3)
            val uvs = arrayOf(floatArrayOf(0f, 0f), floatArrayOf(1f, 0f), floatArrayOf(1f, 1f), floatArrayOf(0f, 1f))
            for (k in 0..3) {
                raw.add(pts[k][0]); raw.add(pts[k][1]); raw.add(pts[k][2])
                raw.add(n[0]); raw.add(n[1]); raw.add(n[2])
                raw.add(uvs[k][0]); raw.add(uvs[k][1])
            }
            idx.add(base); idx.add((base + 1).toShort()); idx.add((base + 2).toShort())
            idx.add(base); idx.add((base + 2).toShort()); idx.add((base + 3).toShort())
        }
        val h = 0.5f
        addFace(floatArrayOf(-h, -h, h), floatArrayOf(h, -h, h), floatArrayOf(h, h, h), floatArrayOf(-h, h, h), floatArrayOf(0f, 0f, 1f))
        addFace(floatArrayOf(h, -h, -h), floatArrayOf(-h, -h, -h), floatArrayOf(-h, h, -h), floatArrayOf(h, h, -h), floatArrayOf(0f, 0f, -1f))
        addFace(floatArrayOf(-h, h, h), floatArrayOf(h, h, h), floatArrayOf(h, h, -h), floatArrayOf(-h, h, -h), floatArrayOf(0f, 1f, 0f))
        addFace(floatArrayOf(-h, -h, -h), floatArrayOf(h, -h, -h), floatArrayOf(h, -h, h), floatArrayOf(-h, -h, h), floatArrayOf(0f, -1f, 0f))
        addFace(floatArrayOf(h, -h, h), floatArrayOf(h, -h, -h), floatArrayOf(h, h, -h), floatArrayOf(h, h, h), floatArrayOf(1f, 0f, 0f))
        addFace(floatArrayOf(-h, -h, -h), floatArrayOf(-h, -h, h), floatArrayOf(-h, h, h), floatArrayOf(-h, h, -h), floatArrayOf(-1f, 0f, 0f))
        return GlMesh(raw.toFloatArray(), idx.toShortArray())
    }

    /**
     * Casco 3D afilado de nave espacial apuntando hacia +Z (con alas, puente y popa plana).
     */
    fun createSpacecraftHull(isCapital: Boolean = false): GlMesh {
        val raw = mutableListOf<Float>()
        val idx = mutableListOf<Short>()
        val w = if (isCapital) 0.56f else 0.72f
        val h = if (isCapital) 0.28f else 0.22f
        val nose = floatArrayOf(0f, 0f, 1.25f)
        val topBridge = floatArrayOf(0f, h, -0.35f)
        val botKeel = floatArrayOf(0f, -h * 0.85f, -0.35f)
        val leftWing = floatArrayOf(-w, -0.02f, -0.78f)
        val rightWing = floatArrayOf(w, -0.02f, -0.78f)
        val sternCenter = floatArrayOf(0f, 0.02f, -0.95f)

        fun pushTri(a: FloatArray, b: FloatArray, c: FloatArray) {
            val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
            val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
            nx /= len; ny /= len; nz /= len
            val base = (raw.size / 8).toShort()
            for (pt in arrayOf(a, b, c)) {
                raw.add(pt[0]); raw.add(pt[1]); raw.add(pt[2])
                raw.add(nx); raw.add(ny); raw.add(nz)
                raw.add(0.5f); raw.add(0.5f)
            }
            idx.add(base); idx.add((base + 1).toShort()); idx.add((base + 2).toShort())
        }

        // Lomo superior
        pushTri(nose, leftWing, topBridge)
        pushTri(nose, topBridge, rightWing)
        // Quilla inferior
        pushTri(nose, botKeel, leftWing)
        pushTri(nose, rightWing, botKeel)
        // Popa y motores
        pushTri(topBridge, leftWing, sternCenter)
        pushTri(topBridge, sternCenter, rightWing)
        pushTri(botKeel, sternCenter, leftWing)
        pushTri(botKeel, rightWing, sternCenter)

        return GlMesh(raw.toFloatArray(), idx.toShortArray())
    }

    /**
     * Anillo de línea cerrada en el plano XZ para trayectorias orbitales suaves.
     */
    fun createOrbitRingLines(segments: Int = 96): GlMesh {
        val verts = FloatArray(segments * 8)
        val inds = ShortArray(segments)
        for (i in 0 until segments) {
            val ang = (i.toFloat() / segments) * 2f * PI.toFloat()
            val off = i * 8
            verts[off] = cos(ang)
            verts[off + 1] = 0f
            verts[off + 2] = sin(ang)
            verts[off + 3] = 0f; verts[off + 4] = 1f; verts[off + 5] = 0f
            verts[off + 6] = i.toFloat() / segments; verts[off + 7] = 0f
            inds[i] = i.toShort()
        }
        return GlMesh(verts, inds, GLES20.GL_LINE_LOOP)
    }
}

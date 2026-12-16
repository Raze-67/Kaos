package com.example.ui.arena3d

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class GlColor(val r: Float, val g: Float, val b: Float, val a: Float = 1f) {
    fun shaded(factor: Float): GlColor = GlColor(
        (r * factor).coerceIn(0f, 1f),
        (g * factor).coerceIn(0f, 1f),
        (b * factor).coerceIn(0f, 1f),
        a
    )
}

/**
 * Fast vertex accumulator with interleaved (pos3, normal3, color4) = 10 floats per vertex.
 */
class MeshBuilder(initialFloats: Int = 65536) {
    private var data = FloatArray(initialFloats)
    var floatCount: Int = 0
        private set

    val vertexCount: Int
        get() = floatCount / FLOATS_PER_VERTEX

    fun clear() {
        floatCount = 0
    }

    private fun ensureCapacity(extraFloats: Int) {
        val needed = floatCount + extraFloats
        if (needed > data.size) {
            var newSize = data.size * 2
            while (newSize < needed) newSize *= 2
            data = data.copyOf(newSize)
        }
    }

    fun pushVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        c: GlColor
    ) {
        ensureCapacity(FLOATS_PER_VERTEX)
        val i = floatCount
        data[i] = x
        data[i + 1] = y
        data[i + 2] = z
        data[i + 3] = nx
        data[i + 4] = ny
        data[i + 5] = nz
        data[i + 6] = c.r
        data[i + 7] = c.g
        data[i + 8] = c.b
        data[i + 9] = c.a
        floatCount = i + FLOATS_PER_VERTEX
    }

    fun addTri(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        c: GlColor
    ) {
        val ux = x1 - x0
        val uy = y1 - y0
        val uz = z1 - z0
        val vx = x2 - x0
        val vy = y2 - y0
        val vz = z2 - z0
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = hypot(hypot(nx, ny), nz).coerceAtLeast(1e-5f)
        nx /= len
        ny /= len
        nz /= len
        pushVertex(x0, y0, z0, nx, ny, nz, c)
        pushVertex(x1, y1, z1, nx, ny, nz, c)
        pushVertex(x2, y2, z2, nx, ny, nz, c)
    }

    fun addQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        c: GlColor
    ) {
        pushVertex(x0, y0, z0, nx, ny, nz, c)
        pushVertex(x1, y1, z1, nx, ny, nz, c)
        pushVertex(x2, y2, z2, nx, ny, nz, c)
        pushVertex(x0, y0, z0, nx, ny, nz, c)
        pushVertex(x2, y2, z2, nx, ny, nz, c)
        pushVertex(x3, y3, z3, nx, ny, nz, c)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        sideColor: GlColor,
        topColor: GlColor = sideColor.shaded(1.08f),
        bottomColor: GlColor = sideColor.shaded(0.72f),
        yawRad: Float = 0f,
        pitchRad: Float = 0f,
        rollRad: Float = 0f
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val cosY = cos(yawRad); val sinY = sin(yawRad)
        val cosP = cos(pitchRad); val sinP = sin(pitchRad)
        val cosR = cos(rollRad); val sinR = sin(rollRad)

        fun tx(lx: Float, ly: Float, lz: Float): Float {
            // Roll around Z -> Pitch around X -> Yaw around Y
            val rx = lx * cosR - ly * sinR
            val ry = lx * sinR + ly * cosR
            val pz = ry * sinP + lz * cosP
            return cx + rx * cosY - pz * sinY
        }

        fun ty(lx: Float, ly: Float, lz: Float): Float {
            val ry = lx * sinR + ly * cosR
            val py = ry * cosP - lz * sinP
            return cy + py
        }

        fun tz(lx: Float, ly: Float, lz: Float): Float {
            val rx = lx * cosR - ly * sinR
            val ry = lx * sinR + ly * cosR
            val pz = ry * sinP + lz * cosP
            return cz + rx * sinY + pz * cosY
        }

        fun nVec(nx0: Float, ny0: Float, nz0: Float): Triple<Float, Float, Float> {
            val rx = nx0 * cosR - ny0 * sinR
            val ry = nx0 * sinR + ny0 * cosR
            val py = ry * cosP - nz0 * sinP
            val pz = ry * sinP + nz0 * cosP
            return Triple(rx * cosY - pz * sinY, py, rx * sinY + pz * cosY)
        }

        // 8 local corners
        val flbX = tx(-hx, -hy, hz); val flbY = ty(-hx, -hy, hz); val flbZ = tz(-hx, -hy, hz)
        val frbX = tx(hx, -hy, hz); val frbY = ty(hx, -hy, hz); val frbZ = tz(hx, -hy, hz)
        val frtX = tx(hx, hy, hz); val frtY = ty(hx, hy, hz); val frtZ = tz(hx, hy, hz)
        val fltX = tx(-hx, hy, hz); val fltY = ty(-hx, hy, hz); val fltZ = tz(-hx, hy, hz)

        val brbX = tx(hx, -hy, -hz); val brbY = ty(hx, -hy, -hz); val brbZ = tz(hx, -hy, -hz)
        val blbX = tx(-hx, -hy, -hz); val blbY = ty(-hx, -hy, -hz); val blbZ = tz(-hx, -hy, -hz)
        val bltX = tx(-hx, hy, -hz); val bltY = ty(-hx, hy, -hz); val bltZ = tz(-hx, hy, -hz)
        val brtX = tx(hx, hy, -hz); val brtY = ty(hx, hy, -hz); val brtZ = tz(hx, hy, -hz)

        val (fnx, fny, fnz) = nVec(0f, 0f, 1f)
        addQuad(flbX, flbY, flbZ, frbX, frbY, frbZ, frtX, frtY, frtZ, fltX, fltY, fltZ, fnx, fny, fnz, sideColor)

        val (bnx, bny, bnz) = nVec(0f, 0f, -1f)
        addQuad(brbX, brbY, brbZ, blbX, blbY, blbZ, bltX, bltY, bltZ, brtX, brtY, brtZ, bnx, bny, bnz, sideColor.shaded(0.90f))

        val (rnx, rny, rnz) = nVec(1f, 0f, 0f)
        addQuad(frbX, frbY, frbZ, brbX, brbY, brbZ, brtX, brtY, brtZ, frtX, frtY, frtZ, rnx, rny, rnz, sideColor.shaded(0.96f))

        val (lnx, lny, lnz) = nVec(-1f, 0f, 0f)
        addQuad(blbX, blbY, blbZ, flbX, flbY, flbZ, fltX, fltY, fltZ, bltX, bltY, bltZ, lnx, lny, lnz, sideColor.shaded(0.88f))

        val (tnx, tny, tnz) = nVec(0f, 1f, 0f)
        addQuad(fltX, fltY, fltZ, frtX, frtY, frtZ, brtX, brtY, brtZ, bltX, bltY, bltZ, tnx, tny, tnz, topColor)

        val (dnx, dny, dnz) = nVec(0f, -1f, 0f)
        addQuad(blbX, blbY, blbZ, brbX, brbY, brbZ, frbX, frbY, frbZ, flbX, flbY, flbZ, dnx, dny, dnz, bottomColor)
    }

    /**
     * Adds an articulated limb box positioned at (offX, offY, offZ) relative to a joint pivot,
     * rotated by pitchRad around the joint's local X axis and yawRad around world Y.
     */
    fun addJointedBox(
        pivotX: Float, pivotY: Float, pivotZ: Float,
        offX: Float, offY: Float, offZ: Float,
        sx: Float, sy: Float, sz: Float,
        sideColor: GlColor,
        topColor: GlColor = sideColor.shaded(1.06f),
        bottomColor: GlColor = sideColor.shaded(0.75f),
        yawRad: Float = 0f,
        pitchRad: Float = 0f,
        rollRad: Float = 0f
    ) {
        val cosY = cos(yawRad); val sinY = sin(yawRad)
        val cosP = cos(pitchRad); val sinP = sin(pitchRad)
        val cosR = cos(rollRad); val sinR = sin(rollRad)

        val rx = offX * cosR - offY * sinR
        val ry = offX * sinR + offY * cosR
        val py = ry * cosP - offZ * sinP
        val pz = ry * sinP + offZ * cosP

        val cx = pivotX + rx * cosY - pz * sinY
        val cy = pivotY + py
        val cz = pivotZ + rx * sinY + pz * cosY

        addBox(cx, cy, cz, sx, sy, sz, sideColor, topColor, bottomColor, yawRad, pitchRad, rollRad)
    }

    fun addCylinder(
        cx: Float, yBottom: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float, height: Float,
        segments: Int,
        sideColor: GlColor,
        capColor: GlColor = sideColor.shaded(1.08f)
    ) {
        val yTop = yBottom + height
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val bx0 = cx + c0 * radiusBottom; val bz0 = cz + s0 * radiusBottom
            val bx1 = cx + c1 * radiusBottom; val bz1 = cz + s1 * radiusBottom
            val tx0 = cx + c0 * radiusTop; val tz0 = cz + s0 * radiusTop
            val tx1 = cx + c1 * radiusTop; val tz1 = cz + s1 * radiusTop

            val nx = cos((a0 + a1) * 0.5f)
            val nz = sin((a0 + a1) * 0.5f)
            addQuad(bx0, yBottom, bz0, bx1, yBottom, bz1, tx1, yTop, tz1, tx0, yTop, tz0, nx, 0.2f, nz, sideColor)

            if (radiusTop > 0.05f) {
                addTri(cx, yTop, cz, tx0, yTop, tz0, tx1, yTop, tz1, capColor)
            }
        }
    }

    fun addCone(
        cx: Float, yBottom: Float, cz: Float,
        radius: Float, height: Float,
        segments: Int,
        color: GlColor
    ) {
        val yTop = yBottom + height
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val bx0 = cx + cos(a0) * radius; val bz0 = cz + sin(a0) * radius
            val bx1 = cx + cos(a1) * radius; val bz1 = cz + sin(a1) * radius
            addTri(bx0, yBottom, bz0, bx1, yBottom, bz1, cx, yTop, cz, color)
        }
    }

    fun addOctahedron(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        color: GlColor,
        yawRad: Float = 0f
    ) {
        val topY = cy + ry
        val botY = cy - ry
        val cosY = cos(yawRad); val sinY = sin(yawRad)
        fun rot(lx: Float, lz: Float) = floatArrayOf(cx + lx * cosY - lz * sinY, cy, cz + lx * sinY + lz * cosY)
        val pts = arrayOf(
            rot(rx, 0f),
            rot(0f, rz),
            rot(-rx, 0f),
            rot(0f, -rz)
        )
        for (i in 0 until 4) {
            val p0 = pts[i]
            val p1 = pts[(i + 1) % 4]
            addTri(p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], cx, topY, cz, color.shaded(1.10f))
            addTri(p1[0], p1[1], p1[2], p0[0], p0[1], p0[2], cx, botY, cz, color.shaded(0.82f))
        }
    }

    fun addLowPolyTree(
        cx: Float, baseY: Float, cz: Float,
        scale: Float,
        trunkColor: GlColor,
        leafColor: GlColor
    ) {
        addCylinder(cx, baseY, cz, 2.6f * scale, 1.8f * scale, 11f * scale, 6, trunkColor)
        addCone(cx, baseY + 9f * scale, cz, 9.5f * scale, 14f * scale, 6, leafColor)
        addCone(cx, baseY + 17f * scale, cz, 7.2f * scale, 12f * scale, 6, leafColor.shaded(1.12f))
    }

    fun addHollowWallRing(
        cx: Float, cz: Float,
        radius: Float, yBottom: Float, height: Float,
        segments: Int,
        color: GlColor
    ) {
        val yTop = yBottom + height
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val x0 = cx + cos(a0) * radius; val z0 = cz + sin(a0) * radius
            val x1 = cx + cos(a1) * radius; val z1 = cz + sin(a1) * radius
            val nx = cos((a0 + a1) * 0.5f)
            val nz = sin((a0 + a1) * 0.5f)
            addQuad(x0, yBottom, z0, x1, yBottom, z1, x1, yTop, z1, x0, yTop, z0, nx, 0f, nz, color)
            addQuad(x1, yBottom, z1, x0, yBottom, z0, x0, yTop, z0, x1, yTop, z1, -nx, 0f, -nz, color)
        }
    }

    fun toDirectFloatBuffer(reuse: FloatBuffer? = null): FloatBuffer {
        val buf = if (reuse != null && reuse.capacity() >= floatCount) {
            reuse.clear()
            reuse
        } else {
            ByteBuffer.allocateDirect(data.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
        }
        buf.put(data, 0, floatCount)
        buf.position(0)
        return buf
    }

    companion object {
        const val FLOATS_PER_VERTEX = 10
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

class KaosGlShader {
    var programId: Int = 0
        private set
    var uMvpLocation: Int = 0
        private set
    var uCameraPosLocation: Int = 0
        private set
    var uFogColorLocation: Int = 0
        private set
    var aPosLocation: Int = 0
        private set
    var aNormalLocation: Int = 0
        private set
    var aColorLocation: Int = 0
        private set

    fun init() {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
        }
        uMvpLocation = GLES20.glGetUniformLocation(programId, "uMvp")
        uCameraPosLocation = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uFogColorLocation = GLES20.glGetUniformLocation(programId, "uFogColor")
        aPosLocation = GLES20.glGetAttribLocation(programId, "aPos")
        aNormalLocation = GLES20.glGetAttribLocation(programId, "aNormal")
        aColorLocation = GLES20.glGetAttribLocation(programId, "aColor")
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec4 aColor;
            varying vec3 vNormal;
            varying vec4 vColor;
            varying vec3 vWorldPos;
            void main() {
                vWorldPos = aPos;
                vNormal = normalize(aNormal);
                vColor = aColor;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uCameraPos;
            uniform vec3 uFogColor;
            varying vec3 vNormal;
            varying vec4 vColor;
            varying vec3 vWorldPos;
            void main() {
                vec3 sunDir = normalize(vec3(0.45, 0.82, 0.35));
                vec3 fillDir = normalize(vec3(-0.55, 0.40, -0.45));
                vec3 n = normalize(vNormal);
                float ndotl = max(dot(n, sunDir), 0.0);
                float fill = max(dot(n, fillDir), 0.0);
                float hemi = 0.58 + 0.42 * clamp(n.y, -1.0, 1.0);
                vec3 lit = vColor.rgb * (0.44 * hemi + 0.62 * ndotl + 0.16 * fill);
                // Crisp sunlit sky specular accent
                vec3 viewDir = normalize(uCameraPos - vWorldPos);
                vec3 halfDir = normalize(sunDir + viewDir);
                float spec = pow(max(dot(n, halfDir), 0.0), 22.0) * 0.22;
                lit += vec3(0.92, 0.97, 1.0) * spec;
                // Gentle atmospheric horizon fog for 3D depth without lag
                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp((dist - 620.0) / 1450.0, 0.0, 0.68);
                vec3 finalRgb = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, vColor.a);
            }
        """
    }
}

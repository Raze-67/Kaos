package com.example.ui.arena3d

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.CharacterId
import com.example.model.FusionShieldMode
import com.example.ui.viewmodel.BattleUiState
import com.example.ui.viewmodel.EnemyCombatant
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class KaosArenaGlRenderer(
    @Suppress("unused") private val appContext: Context
) : GLSurfaceView.Renderer {

    @Volatile
    var currentState: BattleUiState = BattleUiState()

    @Volatile
    var cameraYaw: Float = -1.5708f

    @Volatile
    var cameraPitch: Float = 0.38f

    private val litShader = KaosGlShader()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var staticVboId: Int = 0
    private var staticVertexCount: Int = 0

    private val dynamicMesh = MeshBuilder(65536)
    private val translucentMesh = MeshBuilder(16384)
    private var dynamicBuffer: FloatBuffer? = null
    private var translucentBuffer: FloatBuffer? = null

    private var prevPlayerX = 700f
    private var prevPlayerZ = 1160f
    private var walkPhase = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.24f, 0.58f, 0.94f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        litShader.init()

        val staticMesh = MeshBuilder(65536)
        KaosWorldGeometry.buildStaticWorld(staticMesh)
        staticVertexCount = staticMesh.vertexCount
        val staticBuf = staticMesh.toDirectFloatBuffer()

        val buffers = IntArray(1)
        GLES20.glGenBuffers(1, buffers, 0)
        staticVboId = buffers[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, staticVboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, staticMesh.floatCount * 4, staticBuf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 56f, aspect, 6f, 2800f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val state = currentState
        val now = state.currentTimeMs
        val skySplitting = now < state.skySplitUntilMs

        if (skySplitting) {
            val pulse = 0.5f + 0.5f * sin((now % 400L) / 60f)
            GLES20.glClearColor(0.18f + 0.22f * pulse, 0.22f + 0.34f * pulse, 0.58f + 0.32f * pulse, 1f)
        } else {
            GLES20.glClearColor(0.24f, 0.58f, 0.94f, 1f)
        }
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val yaw = cameraYaw
        val pitch = cameraPitch.coerceIn(0.16f, 1.12f)
        val nowSec = (System.currentTimeMillis() % 1_000_000L) / 1000f

        val px = state.playerX
        val pz = state.playerY
        val py = KaosWorldGeometry.terrainHeightAt(px, pz)

        val stepDist = hypot(px - prevPlayerX, pz - prevPlayerZ)
        if (stepDist > 0.25f) {
            walkPhase += stepDist * 0.28f
        } else {
            walkPhase *= 0.80f
        }
        prevPlayerX = px
        prevPlayerZ = pz

        // True Third-Person 3D Camera trailing behind the hero looking out over the arena
        val camDist = 148f
        val horizDist = camDist * cos(pitch)
        val eyeX = px - cos(yaw) * horizDist
        val eyeY = py + 24f + camDist * sin(pitch)
        val eyeZ = pz - sin(yaw) * horizDist
        val lookX = px + cos(yaw) * 40f
        val lookY = py + 17f
        val lookZ = pz + sin(yaw) * 40f

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val fogR = if (skySplitting) 0.34f else 0.26f
        val fogG = if (skySplitting) 0.44f else 0.60f
        val fogB = if (skySplitting) 0.86f else 0.94f

        // Pass 1: Static Full-3D Modular Islands, Bridges, Fortress, Waterfalls, Trees & Clouds
        GLES20.glUseProgram(litShader.programId)
        GLES20.glUniformMatrix4fv(litShader.uMvpLocation, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(litShader.uCameraPosLocation, eyeX, eyeY, eyeZ)
        GLES20.glUniform3f(litShader.uFogColorLocation, fogR, fogG, fogB)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, staticVboId)
        bindLitAttributes()
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, staticVertexCount)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

        // Pass 2: Dynamic Full-3D Entities (Heroes, Bosses, Fighter Jet, Chests, Weapons, Projectiles)
        dynamicMesh.clear()
        translucentMesh.clear()
        buildDynamicLitGeometry(state, nowSec, px, py, pz)

        if (dynamicMesh.vertexCount > 0) {
            val buf = dynamicMesh.toDirectFloatBuffer(dynamicBuffer)
            dynamicBuffer = buf
            drawLitClientBuffer(buf, dynamicMesh.vertexCount)
        }

        // Pass 3: Translucent 3D Shields, Shadows, Slashes, Sky-Split Rift & Zone Storm Cylinder
        if (translucentMesh.vertexCount > 0) {
            val tBuf = translucentMesh.toDirectFloatBuffer(translucentBuffer)
            translucentBuffer = tBuf
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            drawLitClientBuffer(tBuf, translucentMesh.vertexCount)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }
    }

    private fun bindLitAttributes() {
        val stride = MeshBuilder.STRIDE_BYTES
        GLES20.glEnableVertexAttribArray(litShader.aPosLocation)
        GLES20.glEnableVertexAttribArray(litShader.aNormalLocation)
        GLES20.glEnableVertexAttribArray(litShader.aColorLocation)
        GLES20.glVertexAttribPointer(litShader.aPosLocation, 3, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glVertexAttribPointer(litShader.aNormalLocation, 3, GLES20.GL_FLOAT, false, stride, 12)
        GLES20.glVertexAttribPointer(litShader.aColorLocation, 4, GLES20.GL_FLOAT, false, stride, 24)
    }

    private fun drawLitClientBuffer(buf: FloatBuffer, vertexCount: Int) {
        val stride = MeshBuilder.STRIDE_BYTES
        GLES20.glEnableVertexAttribArray(litShader.aPosLocation)
        GLES20.glEnableVertexAttribArray(litShader.aNormalLocation)
        GLES20.glEnableVertexAttribArray(litShader.aColorLocation)
        buf.position(0)
        GLES20.glVertexAttribPointer(litShader.aPosLocation, 3, GLES20.GL_FLOAT, false, stride, buf)
        buf.position(3)
        GLES20.glVertexAttribPointer(litShader.aNormalLocation, 3, GLES20.GL_FLOAT, false, stride, buf)
        buf.position(6)
        GLES20.glVertexAttribPointer(litShader.aColorLocation, 4, GLES20.GL_FLOAT, false, stride, buf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    private fun buildDynamicLitGeometry(
        state: BattleUiState,
        t: Float,
        px: Float,
        py: Float,
        pz: Float
    ) {
        val now = state.currentTimeMs
        val lite = state.performanceLiteMode

        // 1. Animated Windmill Blades, Lagoon Crystal & Orbiting 3D Fighter Jet
        if (!lite) {
            val millAngle = t * 1.4f
            for (blade in 0 until 4) {
                val a = millAngle + blade * HALF_PI
                dynamicMesh.addBox(410f + cos(a) * 18f, 60f + sin(a) * 18f, 1192f, 5f, 22f, 2.5f, ROYAL_BLUE, WHITE, ROYAL_BLUE, rollRad = a - HALF_PI)
            }
            dynamicMesh.addOctahedron(700f, 64f + sin(t * 2.4f) * 3.5f, 658f, 10f, 15f, 10f, CYAN_GLOW, yawRad = t * 1.1f)

            val orbitAngle = t * 0.28f
            val jx = 700f + cos(orbitAngle) * 440f
            val jz = 660f + sin(orbitAngle) * 380f
            val jy = 215f + sin(t * 1.5f) * 8f
            val jetHeading = atan2(380f * cos(orbitAngle), -440f * sin(orbitAngle))
            KaosCharacterMesh3D.drawFighterJet3D(dynamicMesh, jx, jy, jz, jetHeading, t)
        }

        // 2. Full 3D Treasure Chests
        val showRarityHint = state.characterId == CharacterId.INVENTOR
        state.chests.filter { !it.isOpened }.forEach { chest ->
            val cy = KaosWorldGeometry.terrainHeightAt(chest.x, chest.y)
            KaosCharacterMesh3D.drawChest3D(dynamicMesh, translucentMesh, chest, cy, t, showRarityHint)
        }

        // 3. Full 3D Ground Loot Weapons & The Two Hammers
        state.groundLoot.forEach { loot ->
            val ly = KaosWorldGeometry.terrainHeightAt(loot.x, loot.y)
            KaosCharacterMesh3D.drawGroundLoot3D(dynamicMesh, translucentMesh, loot, ly, t)
        }

        // 4. Land Mines
        state.mines.forEach { mine ->
            val my = KaosWorldGeometry.terrainHeightAt(mine.x, mine.y)
            dynamicMesh.addCylinder(mine.x, my + 0.2f, mine.y, 8f, 6.5f, 2.2f, 8, DARK_SLATE, CRIMSON_ALERT)
            val pulse = if (((t * 5f).toInt() % 2) == 0) CRIMSON_ALERT else GOLD_LUXURY
            dynamicMesh.addOctahedron(mine.x, my + 3.5f, mine.y, 3f, 2.5f, 3f, pulse)
        }

        // 5. Full 3D Enemies & Bosses (Zero 2D Billboards!)
        state.enemies.filter { it.isAlive }.forEach { enemy ->
            val ey = KaosWorldGeometry.terrainHeightAt(enemy.x, enemy.y)
            val shadowR = if (enemy.isBoss) 28f else 15f
            translucentMesh.addCylinder(enemy.x, ey + 0.08f, enemy.y, shadowR, shadowR, 0.3f, 12, SOFT_SHADOW, SOFT_SHADOW)

            val frozen = now < enemy.frozenUntilMs
            val enemyWalk = if (frozen) 0f else t * 6.5f + enemy.x * 0.05f
            val enemyAim = if (enemy.isBoss) atan2(pz - enemy.y, px - enemy.x) else enemy.moveAngle

            when {
                enemy.isHilalBoss -> {
                    drawKaosVoidBoss3D(enemy, ey, enemyAim, t, lite)
                }
                enemy.isNassrawiBoss -> {
                    KaosCharacterMesh3D.drawWingedMechBoss3D(dynamicMesh, translucentMesh, enemy, ey, enemyAim, t, lite)
                }
                else -> {
                    dynamicMesh.addCylinder(enemy.x, ey + 0.15f, enemy.y, 13f, 12f, 1.0f, 12, CRIMSON_ALERT)
                    KaosCharacterMesh3D.drawHero3D(
                        mesh = dynamicMesh,
                        translucentMesh = translucentMesh,
                        x = enemy.x,
                        y = ey + 0.5f,
                        z = enemy.y,
                        aimAngle = enemyAim,
                        characterId = enemy.characterId,
                        walkPhase = enemyWalk,
                        isAttacking = (now - enemy.lastShotMs) < 260L,
                        isPlayer = false,
                        hasNevesSkin = false,
                        isFrozen = frozen,
                        isInvisible = false,
                        weaponCategory = enemy.weapon.category,
                        t = t
                    )
                }
            }

            if (state.nearestTargetId == enemy.id) {
                val lockR = if (enemy.isBoss) 32f else 18f
                translucentMesh.addHollowWallRing(enemy.x, enemy.y, lockR, ey + 1f, 5f, 14, GlColor(0.98f, 0.80f, 0.16f, 0.65f))
                val wpY = ey + (if (enemy.isBoss) 62f else 38f) + sin(t * 5f) * 2.5f
                dynamicMesh.addOctahedron(enemy.x, wpY, enemy.y, 4.5f, 6.5f, 4.5f, GOLD_LUXURY, yawRad = t * 2f)
            }

            val barScale = if (enemy.isBoss) 2.4f else 1.0f
            val headH = if (enemy.isNassrawiBoss) 62f else if (enemy.isHilalBoss) 56f else 37f
            drawHealthBar3D(enemy.x, ey + headH, enemy.y, enemy.hp, enemy.maxHp, barScale, enemy.isBoss)

            if (frozen) {
                translucentMesh.addOctahedron(enemy.x, ey + 18f, enemy.y, 15f, 22f, 15f, GlColor(0.55f, 0.90f, 1f, 0.45f))
            }
        }

        // 6. Full 3D Articulated Player Hero + Ring + Objective Guide Arrow
        translucentMesh.addCylinder(px, py + 0.08f, pz, 17f, 17f, 0.3f, 12, SOFT_SHADOW, SOFT_SHADOW)
        val baseRingCol = when {
            state.hasCompletedFusion -> GOLD_LUXURY
            state.isFusionActive -> VOID_PURPLE
            state.hasNevesSkin -> GOLD_LUXURY
            else -> ELECTRIC_BLUE
        }
        dynamicMesh.addCylinder(px, py + 0.20f, pz, 14.5f, 13.5f, 1.2f, 14, baseRingCol, CYAN_GLOW)

        val isAttacking = now < state.meleeSlashUntilMs
        KaosCharacterMesh3D.drawHero3D(
            mesh = dynamicMesh,
            translucentMesh = translucentMesh,
            x = px,
            y = py + 0.6f,
            z = pz,
            aimAngle = state.aimAngle,
            characterId = state.characterId,
            walkPhase = walkPhase,
            isAttacking = isAttacking,
            isPlayer = true,
            hasNevesSkin = state.hasNevesSkin,
            isFrozen = false,
            isInvisible = now < state.invisibleUntilMs,
            weaponCategory = state.equippedWeapon.category,
            t = t
        )

        val guideTarget = state.groundLoot.firstOrNull { it.isThorsHammer || it.isNetheriteBreaker }
            ?.let { it.x to it.y }
            ?: state.enemies.firstOrNull { it.isAlive && it.id == state.nearestTargetId }?.let { it.x to it.y }
            ?: state.enemies.firstOrNull { it.isAlive && it.isHilalBoss }?.let { it.x to it.y }
        if (guideTarget != null) {
            val gAngle = atan2(guideTarget.second - pz, guideTarget.first - px)
            val gx = px + cos(gAngle) * 23f
            val gz = pz + sin(gAngle) * 23f
            dynamicMesh.addBox(gx, py + 1.8f, gz, 5f, 2f, 9f, GOLD_LUXURY, CYAN_GLOW, GOLD_LUXURY, yawRad = gAngle - HALF_PI)
        }

        // Spawn Shield, Fusion Shield, Hyper-Focus & Melee Slash
        if (now < state.spawnShieldUntilMs || state.shield > 0 || now < state.zoneImmunityUntilMs) {
            translucentMesh.addHollowWallRing(px, pz, 18f, py + 2f, 20f, 14, GlColor(0.20f, 0.85f, 1f, 0.30f))
        }
        if (state.isFusionActive && now < state.fusionShieldUntilMs) {
            when (state.fusionShieldMode) {
                FusionShieldMode.FULL_IMMUNITY -> {
                    translucentMesh.addHollowWallRing(px, pz, 23f, py + 1f, 34f, 16, GlColor(0.25f, 0.95f, 1f, 0.50f))
                    translucentMesh.addOctahedron(px, py + 41f, pz, 12f, 6f, 12f, GlColor(0.98f, 0.82f, 0.2f, 0.45f))
                }
                FusionShieldMode.HALF_REDUCTION -> {
                    translucentMesh.addHollowWallRing(px, pz, 21f, py + 2f, 22f, 14, GlColor(0.98f, 0.78f, 0.16f, 0.38f))
                }
                FusionShieldMode.NONE -> Unit
            }
        }
        if (now < state.hyperFocusUntilMs) {
            translucentMesh.addHollowWallRing(px, pz, 24f, py + 4f, 6f, 14, GlColor(0.98f, 0.78f, 0.14f, 0.46f))
        }
        if (isAttacking) {
            val aimYaw = state.aimAngle - HALF_PI
            val sx = px + cos(state.aimAngle) * 22f
            val sz = pz + sin(state.aimAngle) * 22f
            val slashCol = when {
                state.hasCompletedFusion -> GlColor(0.65f, 0.45f, 1.0f, 0.72f)
                state.hasNevesSkin -> GlColor(0.98f, 0.80f, 0.16f, 0.65f)
                else -> GlColor(0.42f, 0.90f, 1f, 0.65f)
            }
            val slashWidth = if (state.hasCompletedFusion) 48f else 36f
            translucentMesh.addBox(sx, py + 15f, sz, slashWidth, 4.5f, 15f, slashCol, slashCol, slashCol, yawRad = aimYaw)
        }

        // Sky-Splitting Lightning Bolts & Sky Rift
        if (now < state.skySplitUntilMs) {
            drawSkySplitLightning3D(px, pz, t)
        }

        // 7. 3D Projectiles
        state.projectiles.forEach { proj ->
            val pyWorld = KaosWorldGeometry.terrainHeightAt(proj.x, proj.y) + 15f
            val col = when {
                proj.isMindas || proj.isGold -> GOLD_LUXURY
                proj.ownerId == "player" -> CYAN_GLOW
                else -> CRIMSON_ALERT
            }
            val size = if (proj.isMindas) 5.5f else 3.5f
            dynamicMesh.addOctahedron(proj.x, pyWorld, proj.y, size, size, size, col, yawRad = t * 6f)
        }

        // 8. Showdown Arena Ring + Safe Zone Storm Cylinder
        if (state.showdownArenaActive) {
            translucentMesh.addHollowWallRing(700f, 700f, 170f, 13f, 22f, if (lite) 20 else 36, GlColor(0.98f, 0.78f, 0.16f, 0.42f))
        }
        translucentMesh.addHollowWallRing(
            cx = state.zoneCenterX,
            cz = state.zoneCenterY,
            radius = state.zoneRadius.coerceAtLeast(35f),
            yBottom = 0f,
            height = 175f,
            segments = if (lite) 24 else 42,
            color = GlColor(0.18f, 0.76f, 1.0f, 0.24f)
        )
    }

    private fun drawKaosVoidBoss3D(
        enemy: EnemyCombatant,
        y: Float,
        aimRad: Float,
        t: Float,
        lite: Boolean
    ) {
        val yaw = aimRad - HALF_PI
        val cosY = cos(yaw)
        val sinY = sin(yaw)
        fun rx(lx: Float, lz: Float): Float = enemy.x + lx * cosY - lz * sinY
        fun rz(lx: Float, lz: Float): Float = enemy.y + lx * sinY + lz * cosY

        val hover = sin(t * 2.8f) * 2.4f
        val by = y + hover

        translucentMesh.addHollowWallRing(enemy.x, enemy.y, 28f, y + 0.5f, 16f, 16, GlColor(0.62f, 0.22f, 0.98f, 0.44f))
        dynamicMesh.addCylinder(enemy.x, y + 0.2f, enemy.y, 25f, 22f, 1.6f, 14, VOID_CORE, VOID_PURPLE)

        dynamicMesh.addBox(rx(-6f, 0f), by + 9f, rz(-6f, 0f), 6.5f, 17f, 7.5f, NETHERITE_METAL, NETHERITE_SPECULAR, VOID_CORE, yawRad = yaw)
        dynamicMesh.addBox(rx(6f, 0f), by + 9f, rz(6f, 0f), 6.5f, 17f, 7.5f, NETHERITE_METAL, NETHERITE_SPECULAR, VOID_CORE, yawRad = yaw)

        dynamicMesh.addBox(enemy.x, by + 26f, enemy.y, 19f, 18f, 11f, NETHERITE_METAL, NETHERITE_SPECULAR, VOID_CORE, yawRad = yaw)
        dynamicMesh.addBox(rx(0f, 5.8f), by + 26f, rz(0f, 5.8f), 7.5f, 8.5f, 2.2f, VOID_PURPLE, VOID_MAGENTA, VOID_PURPLE, yawRad = yaw)

        dynamicMesh.addBox(rx(-13.5f, 0f), by + 32f, rz(-13.5f, 0f), 8f, 8f, 10f, NETHERITE_SPECULAR, VOID_PURPLE, NETHERITE_METAL, yawRad = yaw)
        dynamicMesh.addBox(rx(13.5f, 0f), by + 32f, rz(13.5f, 0f), 8f, 8f, 10f, NETHERITE_SPECULAR, VOID_PURPLE, NETHERITE_METAL, yawRad = yaw)

        dynamicMesh.addBox(enemy.x, by + 40f, enemy.y, 9.5f, 9.5f, 9.5f, VOID_CORE, NETHERITE_SPECULAR, VOID_CORE, yawRad = yaw)
        dynamicMesh.addBox(rx(0f, 4.9f), by + 40.5f, rz(0f, 4.9f), 6.8f, 2.2f, 1.5f, CYAN_GLOW, yawRad = yaw)
        dynamicMesh.addCone(rx(-4.5f, 0f), by + 44.5f, rz(-4.5f, 0f), 2.8f, 8f, 5, NETHERITE_SPECULAR)
        dynamicMesh.addCone(rx(4.5f, 0f), by + 44.5f, rz(4.5f, 0f), 2.8f, 8f, 5, NETHERITE_SPECULAR)

        val hx = rx(14f, 8f)
        val hz = rz(14f, 8f)
        dynamicMesh.addCylinder(hx, by + 16f, hz, 1.6f, 1.6f, 16f, 6, NETHERITE_METAL)
        dynamicMesh.addBox(hx, by + 33f, hz, 11f, 7f, 7f, NETHERITE_SPECULAR, VOID_PURPLE, VOID_CORE, yawRad = yaw)

        if (!lite) {
            for (s in 0 until 3) {
                val sa = t * 2.2f + s * (2f * PI.toFloat() / 3f)
                dynamicMesh.addOctahedron(
                    enemy.x + cos(sa) * 24f,
                    by + 28f + sin(t * 3f + s) * 3f,
                    enemy.y + sin(sa) * 24f,
                    3.2f, 5.2f, 3.2f,
                    VOID_PURPLE
                )
            }
        }
    }

    private fun drawSkySplitLightning3D(px: Float, pz: Float, t: Float) {
        translucentMesh.addBox(700f, 250f, 700f, 620f, 12f, 36f, GlColor(0.65f, 0.35f, 1f, 0.72f), CYAN_GLOW, VOID_PURPLE, yawRad = 0.45f)
        val strikeSpots = listOf(
            px to pz, 700f to 605f, 540f to 580f, 860f to 580f, 560f to 820f, 840f to 820f
        )
        strikeSpots.forEachIndexed { idx, (sx, sz) ->
            val offset = sin(t * 25f + idx) * 9f
            translucentMesh.addBox(sx + offset, 130f, sz, 7f, 230f, 7f, GlColor(0.60f, 0.94f, 1f, 0.85f))
        }
        val shockR = 30f + ((t * 180f) % 160f)
        translucentMesh.addHollowWallRing(px, pz, shockR, 15f, 18f, 18, GlColor(0.35f, 0.90f, 1f, 0.55f))
    }

    private fun drawHealthBar3D(x: Float, y: Float, z: Float, hp: Int, maxHp: Int, scale: Float, isBoss: Boolean) {
        val ratio = (hp.toFloat() / maxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        val totalW = 16f * scale
        val fillW = totalW * ratio
        dynamicMesh.addBox(x, y, z, totalW + 1.5f, 2.8f, 1.6f, DARK_SLATE, DARK_SLATE, DARK_SLATE, yawRad = cameraYaw - HALF_PI)
        if (fillW > 0.2f) {
            val fillCol = if (isBoss) GOLD_LUXURY else HP_GREEN
            dynamicMesh.addBox(x, y + 0.2f, z, fillW, 2.2f, 2.0f, fillCol, fillCol, fillCol, yawRad = cameraYaw - HALF_PI)
        }
    }

    companion object {
        private const val HALF_PI = (PI / 2.0).toFloat()
        private val WHITE = GlColor(0.96f, 0.98f, 1.00f, 1f)
        private val ROYAL_BLUE = GlColor(0.08f, 0.39f, 0.88f, 1f)
        private val ELECTRIC_BLUE = GlColor(0.11f, 0.44f, 0.95f, 1f)
        private val CYAN_GLOW = GlColor(0.22f, 0.84f, 1.00f, 1f)
        private val GOLD_LUXURY = GlColor(0.98f, 0.76f, 0.14f, 1f)
        private val VOID_CORE = GlColor(0.08f, 0.05f, 0.14f, 1f)
        private val VOID_PURPLE = GlColor(0.68f, 0.34f, 0.98f, 1f)
        private val VOID_MAGENTA = GlColor(0.90f, 0.32f, 0.92f, 1f)
        private val NETHERITE_METAL = GlColor(0.22f, 0.20f, 0.27f, 1f)
        private val NETHERITE_SPECULAR = GlColor(0.42f, 0.38f, 0.50f, 1f)
        private val CRIMSON_ALERT = GlColor(0.92f, 0.20f, 0.24f, 1f)
        private val DARK_SLATE = GlColor(0.15f, 0.18f, 0.24f, 1f)
        private val HP_GREEN = GlColor(0.18f, 0.82f, 0.38f, 1f)
        private val SOFT_SHADOW = GlColor(0.02f, 0.04f, 0.10f, 0.36f)
    }
}

package com.example.ui.arena3d

import com.example.model.CharacterId
import com.example.model.WeaponCategory
import com.example.model.WeaponRarity
import com.example.ui.viewmodel.EnemyCombatant
import com.example.ui.viewmodel.GroundLoot
import com.example.ui.viewmodel.IslandChest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure 3D articulated character, boss, fighter jet, treasure chest, and weapon meshes.
 * Replaces all 2D flat billboard standees with real 3D geometry.
 */
object KaosCharacterMesh3D {

    private const val HALF_PI = (PI / 2.0).toFloat()

    private val white = GlColor(0.96f, 0.98f, 1.00f, 1f)
    private val royalBlue = GlColor(0.08f, 0.40f, 0.90f, 1f)
    private val electricBlue = GlColor(0.14f, 0.56f, 0.98f, 1f)
    private val deepNavy = GlColor(0.06f, 0.16f, 0.38f, 1f)
    private val cyanGlow = GlColor(0.24f, 0.88f, 1.00f, 1f)
    private val gold = GlColor(0.98f, 0.78f, 0.16f, 1f)
    private val crimson = GlColor(0.88f, 0.20f, 0.24f, 1f)
    private val darkCrimson = GlColor(0.45f, 0.08f, 0.14f, 1f)
    private val skinTone = GlColor(0.92f, 0.75f, 0.60f, 1f)
    private val silverSteel = GlColor(0.78f, 0.82f, 0.88f, 1f)
    private val darkSlate = GlColor(0.16f, 0.19f, 0.25f, 1f)
    private val netheriteMetal = GlColor(0.22f, 0.20f, 0.27f, 1f)
    private val netheriteSpecular = GlColor(0.45f, 0.41f, 0.54f, 1f)
    private val voidCore = GlColor(0.08f, 0.05f, 0.14f, 1f)
    private val voidPurple = GlColor(0.68f, 0.34f, 0.98f, 1f)
    private val voidMagenta = GlColor(0.92f, 0.34f, 0.94f, 1f)
    private val purpleInf = GlColor(0.60f, 0.28f, 0.94f, 1f)

    fun drawHero3D(
        mesh: MeshBuilder,
        translucentMesh: MeshBuilder,
        x: Float,
        y: Float,
        z: Float,
        aimAngle: Float,
        characterId: CharacterId,
        walkPhase: Float,
        isAttacking: Boolean,
        isPlayer: Boolean,
        hasNevesSkin: Boolean,
        isFrozen: Boolean,
        isInvisible: Boolean,
        weaponCategory: WeaponCategory,
        t: Float
    ) {
        val targetMesh = if (isInvisible) translucentMesh else mesh
        val alpha = if (isInvisible) 0.42f else 1f
        fun col(c: GlColor): GlColor = if (isFrozen) {
            GlColor(0.55f, 0.90f, 1.0f, alpha)
        } else if (alpha < 1f) {
            c.copy(a = alpha)
        } else c

        val yaw = aimAngle - HALF_PI
        val stride = sin(walkPhase)
        val legSwing = stride * 0.56f
        val armSwing = -stride * 0.45f
        val bob = kotlin.math.abs(stride) * 1.1f
        val by = y + bob

        val primaryArmor = col(
            when {
                hasNevesSkin -> gold
                !isPlayer -> crimson
                characterId == CharacterId.SHADOW -> deepNavy
                else -> royalBlue
            }
        )
        val secondaryArmor = col(
            when {
                hasNevesSkin -> royalBlue
                !isPlayer -> darkCrimson
                characterId == CharacterId.SHADOW -> electricBlue
                else -> white
            }
        )
        val accentColor = col(
            when {
                hasNevesSkin -> cyanGlow
                !isPlayer -> gold
                else -> cyanGlow
            }
        )

        // Hip Pivot (y + 10.5) & Articulated Legs + Boots
        val hipY = by + 10.5f
        targetMesh.addJointedBox(x, hipY, z, -3.1f, -4.8f, 0f, 4.4f, 9.5f, 4.8f, primaryArmor, secondaryArmor, darkSlate, yaw, legSwing)
        targetMesh.addJointedBox(x, hipY, z, -3.1f, -9.2f, 0.6f, 4.6f, 2.8f, 5.8f, darkSlate, secondaryArmor, darkSlate, yaw, legSwing)
        targetMesh.addJointedBox(x, hipY, z, 3.1f, -4.8f, 0f, 4.4f, 9.5f, 4.8f, primaryArmor, secondaryArmor, darkSlate, yaw, -legSwing)
        targetMesh.addJointedBox(x, hipY, z, 3.1f, -9.2f, 0.6f, 4.6f, 2.8f, 5.8f, darkSlate, secondaryArmor, darkSlate, yaw, -legSwing)

        // Armored Torso + Belt + Chest Crest
        targetMesh.addBox(x, by + 16.5f, z, 11.2f, 11.8f, 6.8f, secondaryArmor, primaryArmor, deepNavy, yawRad = yaw)
        targetMesh.addJointedBox(x, by + 11.8f, z, 0f, 0f, 0f, 11.6f, 2.2f, 7.2f, col(darkSlate), accentColor, col(darkSlate), yaw)
        targetMesh.addJointedBox(x, by + 17.4f, z, 0f, 0f, 3.6f, 5.0f, 4.8f, 1.2f, accentColor, accentColor, primaryArmor, yaw)

        // Shoulder Pauldrons
        val pauldronSize = if (characterId == CharacterId.GUARDIAN) 6.2f else 4.8f
        targetMesh.addJointedBox(x, by + 21.2f, z, -7.2f, 0f, 0f, pauldronSize, 4.2f, 5.8f, primaryArmor, accentColor, deepNavy, yaw)
        targetMesh.addJointedBox(x, by + 21.2f, z, 7.2f, 0f, 0f, pauldronSize, 4.2f, 5.8f, primaryArmor, accentColor, deepNavy, yaw)

        // Hero Head + Helmet / Visor / Class Gear
        val headY = by + 26.2f
        val headSkin = col(if (characterId == CharacterId.SHADOW) deepNavy else skinTone)
        targetMesh.addBox(x, headY, z, 7.2f, 7.2f, 7.2f, headSkin, primaryArmor, headSkin, yawRad = yaw)

        when (characterId) {
            CharacterId.FALCON -> {
                // Royal Helmet Crown & Flowing Cape
                targetMesh.addJointedBox(x, headY, z, 0f, 2.6f, 0f, 7.8f, 3.0f, 7.8f, primaryArmor, col(gold), primaryArmor, yaw)
                targetMesh.addJointedBox(x, headY, z, 0f, 0.8f, 3.8f, 5.6f, 1.8f, 1.0f, accentColor, accentColor, accentColor, yaw)
                targetMesh.addJointedBox(x, by + 21f, z, 0f, -6.5f, -4.5f, 9.6f, 13.5f, 1.4f, primaryArmor, col(gold), primaryArmor, yaw, pitchRad = 0.24f + stride * 0.08f)
            }
            CharacterId.INVENTOR -> {
                // Tech Visor Goggles & Dual Jet-Pack
                targetMesh.addJointedBox(x, headY, z, 0f, 2.8f, 0f, 7.6f, 2.6f, 7.6f, secondaryArmor, primaryArmor, secondaryArmor, yaw)
                targetMesh.addJointedBox(x, headY, z, 0f, 0.8f, 3.8f, 6.6f, 2.2f, 1.3f, col(cyanGlow), col(white), col(cyanGlow), yaw)
                targetMesh.addJointedBox(x, by + 17.5f, z, -2.4f, 0f, -4.6f, 3.4f, 8.2f, 3.4f, primaryArmor, accentColor, col(darkSlate), yaw)
                targetMesh.addJointedBox(x, by + 17.5f, z, 2.4f, 0f, -4.6f, 3.4f, 8.2f, 3.4f, primaryArmor, accentColor, col(darkSlate), yaw)
            }
            CharacterId.GUARDIAN -> {
                // Crested Knight Helm
                targetMesh.addJointedBox(x, headY, z, 0f, 1.4f, 0f, 8.4f, 6.2f, 8.4f, primaryArmor, secondaryArmor, primaryArmor, yaw)
                targetMesh.addJointedBox(x, headY, z, 0f, 4.8f, -0.4f, 2.2f, 3.2f, 7.2f, col(gold), col(gold), primaryArmor, yaw)
                targetMesh.addJointedBox(x, headY, z, 0f, 0.6f, 4.3f, 5.4f, 1.6f, 1.0f, accentColor, accentColor, accentColor, yaw)
            }
            CharacterId.SHADOW -> {
                // Ninja Cowl + Glowing Cyan Eyes + Twin Back Scabbards
                targetMesh.addJointedBox(x, headY, z, 0f, 2.4f, 0f, 7.8f, 3.6f, 7.8f, col(deepNavy), col(deepNavy), col(deepNavy), yaw)
                targetMesh.addJointedBox(x, headY, z, 0f, 0.6f, 3.8f, 5.6f, 1.5f, 1.0f, col(cyanGlow), col(cyanGlow), col(cyanGlow), yaw)
                targetMesh.addJointedBox(x, by + 18f, z, -1.2f, 1.5f, -4.2f, 1.8f, 15f, 1.4f, col(silverSteel), col(cyanGlow), col(darkSlate), yaw, rollRad = 0.45f)
                targetMesh.addJointedBox(x, by + 18f, z, 1.2f, 1.5f, -4.2f, 1.8f, 15f, 1.4f, col(silverSteel), col(cyanGlow), col(darkSlate), yaw, rollRad = -0.45f)
            }
            CharacterId.SAGE -> {
                // Hooded Cloak + Floating 3D Knowledge Tome!
                targetMesh.addJointedBox(x, headY, z, 0f, 2.2f, -0.4f, 8.4f, 5.0f, 8.6f, primaryArmor, col(gold), primaryArmor, yaw)
                targetMesh.addJointedBox(x, by + 20f, z, 0f, -6.8f, -4.2f, 10.4f, 14.5f, 1.6f, primaryArmor, secondaryArmor, primaryArmor, yaw, pitchRad = 0.16f)
                val tomeY = by + 23f + sin(t * 3.5f) * 1.8f
                val cosY = cos(yaw); val sinY = sin(yaw)
                val tx = x + (-10.5f) * cosY
                val tz = z + (-10.5f) * sinY
                targetMesh.addBox(tx, tomeY, tz, 4.8f, 5.8f, 1.8f, col(gold), col(cyanGlow), col(royalBlue), yawRad = t * 1.8f)
            }
        }

        // Articulated Arms + Held 3D Weapons
        val shoulderY = by + 20.5f
        val rightArmPitch = when {
            isAttacking -> -1.45f + sin(t * 24f) * 0.65f
            !weaponCategory.isMelee -> -1.22f
            else -> -0.45f - armSwing
        }
        val leftArmPitch = if (weaponCategory == WeaponCategory.FUSED_DUAL_HAMMERS) {
            if (isAttacking) -1.45f else -0.55f
        } else {
            armSwing
        }

        // Left Arm
        targetMesh.addJointedBox(x, shoulderY, z, -7.2f, -4.2f, 0f, 3.6f, 9.0f, 3.8f, secondaryArmor, primaryArmor, headSkin, yaw, leftArmPitch)
        // Right Arm
        targetMesh.addJointedBox(x, shoulderY, z, 7.2f, -4.2f, 0f, 3.6f, 9.0f, 3.8f, secondaryArmor, primaryArmor, headSkin, yaw, rightArmPitch)

        // Held 3D Weapon(s) attached to hand position
        val cosY = cos(yaw); val sinY = sin(yaw)
        val rHandOffY = -8.5f * cos(rightArmPitch)
        val rHandOffZ = -8.5f * sin(rightArmPitch)
        val rHandX = x + 7.2f * cosY - rHandOffZ * sinY
        val rHandY = shoulderY + rHandOffY
        val rHandZ = z + 7.2f * sinY + rHandOffZ * cosY

        if (weaponCategory == WeaponCategory.FUSED_DUAL_HAMMERS) {
            val lHandOffY = -8.5f * cos(leftArmPitch)
            val lHandOffZ = -8.5f * sin(leftArmPitch)
            val lHandX = x + (-7.2f) * cosY - lHandOffZ * sinY
            val lHandY = shoulderY + lHandOffY
            val lHandZ = z + (-7.2f) * sinY + lHandOffZ * cosY
            drawWeaponModel3D(targetMesh, WeaponCategory.NETHERITE_BREAKER, lHandX, lHandY, lHandZ, yaw, leftArmPitch + 0.6f, hasNevesSkin)
            drawWeaponModel3D(targetMesh, WeaponCategory.THORS_HAMMER, rHandX, rHandY, rHandZ, yaw, rightArmPitch + 0.6f, hasNevesSkin)
        } else {
            drawWeaponModel3D(targetMesh, weaponCategory, rHandX, rHandY, rHandZ, yaw, rightArmPitch + 0.65f, hasNevesSkin)
        }
    }

    fun drawWeaponModel3D(
        mesh: MeshBuilder,
        category: WeaponCategory,
        x: Float,
        y: Float,
        z: Float,
        yaw: Float,
        pitch: Float,
        isGolden: Boolean
    ) {
        val trim = if (isGolden) gold else cyanGlow
        when (category) {
            WeaponCategory.SWORD -> {
                mesh.addJointedBox(x, y, z, 0f, 0f, 2f, 1.4f, 1.4f, 5f, gold, gold, darkSlate, yaw, pitch)
                mesh.addJointedBox(x, y, z, 0f, 0f, 4.8f, 5.2f, 1.6f, 1.6f, gold, trim, darkSlate, yaw, pitch)
                mesh.addJointedBox(x, y, z, 0f, 0f, 12.5f, 1.8f, 0.9f, 14.5f, silverSteel, trim, silverSteel, yaw, pitch)
            }
            WeaponCategory.SPEAR -> {
                mesh.addJointedBox(x, y, z, 0f, 0f, 9f, 1.3f, 1.3f, 22f, darkSlate, gold, darkSlate, yaw, pitch)
                mesh.addJointedBox(x, y, z, 0f, 0f, 21.5f, 3.0f, 1.2f, 5.5f, cyanGlow, white, royalBlue, yaw, pitch)
            }
            WeaponCategory.MACE, WeaponCategory.HAMMER -> {
                mesh.addJointedBox(x, y, z, 0f, 0f, 6.5f, 1.5f, 1.5f, 14f, darkSlate, gold, darkSlate, yaw, pitch)
                mesh.addJointedBox(x, y, z, 0f, 0f, 14f, 7.6f, 5.2f, 5.2f, silverSteel, trim, darkSlate, yaw, pitch)
            }
            WeaponCategory.THORS_HAMMER -> {
                mesh.addJointedBox(x, y, z, 0f, 0f, 6.5f, 1.8f, 1.8f, 14f, gold, cyanGlow, darkSlate, yaw, pitch)
                mesh.addJointedBox(x, y, z, 0f, 0f, 14.5f, 9.5f, 6.2f, 6.4f, silverSteel, cyanGlow, royalBlue, yaw, pitch)
            }
            WeaponCategory.NETHERITE_BREAKER, WeaponCategory.FUSED_DUAL_HAMMERS -> {
                mesh.addJointedBox(x, y, z, 0f, 0f, 6.5f, 1.8f, 1.8f, 14f, netheriteMetal, voidPurple, voidCore, yaw, pitch)
                mesh.addJointedBox(x, y, z, 0f, 0f, 14.5f, 9.6f, 6.4f, 6.4f, netheriteSpecular, voidPurple, voidCore, yaw, pitch)
            }
            WeaponCategory.SHOTGUN -> {
                mesh.addJointedBox(x, y, z, 0f, 0f, 2f, 2.2f, 2.8f, 6.5f, royalBlue, white, deepNavy, yaw, pitch)
                mesh.addJointedBox(x, y, z, 0f, 0.5f, 9.5f, 1.8f, 2.0f, 11.5f, white, royalBlue, darkSlate, yaw, pitch)
                mesh.addJointedBox(x, y, z, 0f, 0.7f, 15.8f, 2.1f, 2.1f, 1.6f, cyanGlow, cyanGlow, royalBlue, yaw, pitch)
            }
            WeaponCategory.GOLD_MG, WeaponCategory.MINDAS -> {
                mesh.addJointedBox(x, y, z, 0f, 0.2f, 6f, 2.2f, 2.8f, 13f, gold, white, darkSlate, yaw, pitch)
                mesh.addJointedBox(x, y, z, 0f, -1.6f, 6.5f, 2.0f, 2.6f, 3.0f, darkSlate, gold, darkSlate, yaw, pitch)
                mesh.addJointedBox(x, y, z, 0f, 0.5f, 14.5f, 1.4f, 1.4f, 6.5f, gold, cyanGlow, darkSlate, yaw, pitch)
            }
            WeaponCategory.INFINITY_STRIKER, WeaponCategory.INFINITY_SNIPER -> {
                val len = if (category == WeaponCategory.INFINITY_SNIPER) 19f else 13f
                mesh.addJointedBox(x, y, z, 0f, 0.3f, 7f, 2.0f, 2.6f, len, purpleInf, cyanGlow, deepNavy, yaw, pitch)
                mesh.addJointedBox(x, y, z, 0f, 2.0f, 6f, 1.3f, 1.3f, 5.5f, cyanGlow, white, deepNavy, yaw, pitch)
            }
            WeaponCategory.MINES -> {
                mesh.addCylinder(x, y - 1f, z, 3.8f, 3.2f, 2.0f, 8, darkSlate, crimson)
            }
        }
    }

    /**
     * Full 3D Winged Mech Boss (replaces 2D mech sprite!).
     */
    fun drawWingedMechBoss3D(
        mesh: MeshBuilder,
        translucentMesh: MeshBuilder,
        enemy: EnemyCombatant,
        y: Float,
        aimAngle: Float,
        t: Float,
        lite: Boolean
    ) {
        val yaw = aimAngle - HALF_PI
        val hover = sin(t * 2.6f) * 3.0f
        val by = y + hover
        val jetFlame = if (((t * 14f).toInt() % 2) == 0) cyanGlow else gold

        // Glowing aura ring
        translucentMesh.addHollowWallRing(enemy.x, enemy.y, 28f, y + 0.5f, 14f, 16, GlColor(0.98f, 0.78f, 0.16f, 0.40f))

        // Heavy Mechanical Legs
        val legMove = sin(t * 4.5f) * 0.25f
        mesh.addJointedBox(enemy.x, by + 20f, enemy.y, -7.5f, -9.5f, 0f, 6.8f, 19f, 8.2f, darkSlate, silverSteel, darkSlate, yaw, legMove)
        mesh.addJointedBox(enemy.x, by + 20f, enemy.y, 7.5f, -9.5f, 0f, 6.8f, 19f, 8.2f, darkSlate, silverSteel, darkSlate, yaw, -legMove)

        // Armored Cockpit Torso + Glowing Reactor Core
        mesh.addBox(enemy.x, by + 31f, enemy.y, 22f, 20f, 14f, crimson, gold, darkSlate, yawRad = yaw)
        mesh.addJointedBox(enemy.x, by + 32f, enemy.y, 0f, 0f, 7.5f, 8.5f, 8.5f, 2.5f, cyanGlow, white, royalBlue, yaw)

        // Mech Visor Head
        mesh.addBox(enemy.x, by + 46f, enemy.y, 10.5f, 9.5f, 10f, silverSteel, gold, darkSlate, yawRad = yaw)
        mesh.addJointedBox(enemy.x, by + 46f, enemy.y, 0f, 0.5f, 5.2f, 7.5f, 2.4f, 1.4f, gold, white, crimson, yaw)

        // Twin Shoulder Missile Pods
        mesh.addJointedBox(enemy.x, by + 42f, enemy.y, -15f, 0f, 1f, 8f, 8f, 11f, gold, crimson, darkSlate, yaw)
        mesh.addJointedBox(enemy.x, by + 42f, enemy.y, 15f, 0f, 1f, 8f, 8f, 11f, gold, crimson, darkSlate, yaw)

        // Swept Mechanical Jet Wings!
        mesh.addJointedBox(enemy.x, by + 35f, enemy.y, -24f, 5f, -6f, 26f, 3.2f, 14f, silverSteel, royalBlue, darkSlate, yaw, rollRad = 0.28f)
        mesh.addJointedBox(enemy.x, by + 35f, enemy.y, 24f, 5f, -6f, 26f, 3.2f, 14f, silverSteel, royalBlue, darkSlate, yaw, rollRad = -0.28f)
        if (!lite) {
            mesh.addJointedBox(enemy.x, by + 29f, enemy.y, -5f, 0f, -9f, 4.2f, 4.2f, 6f, jetFlame, white, jetFlame, yaw)
            mesh.addJointedBox(enemy.x, by + 29f, enemy.y, 5f, 0f, -9f, 4.2f, 4.2f, 6f, jetFlame, white, jetFlame, yaw)
        }
    }

    /**
     * Full 3D Swept-Wing Fighter Jet orbiting the sky (replaces 2D jet image!).
     */
    fun drawFighterJet3D(
        mesh: MeshBuilder,
        x: Float,
        y: Float,
        z: Float,
        headingAngle: Float,
        t: Float
    ) {
        val yaw = headingAngle - HALF_PI
        val bankRoll = -0.26f
        val flame = if (((t * 18f).toInt() % 2) == 0) cyanGlow else gold

        // Main Fuselage & Nose
        mesh.addBox(x, y, z, 11f, 8.5f, 48f, silverSteel, white, darkSlate, yawRad = yaw, rollRad = bankRoll)
        mesh.addJointedBox(x, y, z, 0f, 0f, 29f, 6.2f, 5.2f, 15f, darkSlate, silverSteel, darkSlate, yaw, rollRad = bankRoll)
        // Cockpit Glass Canopy
        mesh.addJointedBox(x, y, z, 0f, 5.0f, 11f, 5.6f, 4.2f, 14f, cyanGlow, white, royalBlue, yaw, rollRad = bankRoll)
        // Swept Delta Wings (Royal Blue & Crimson-Trimmed Alloy)
        mesh.addJointedBox(x, y, z, -24f, 0f, -3f, 38f, 2.2f, 20f, royalBlue, silverSteel, darkSlate, yaw, rollRad = bankRoll)
        mesh.addJointedBox(x, y, z, 24f, 0f, -3f, 38f, 2.2f, 20f, royalBlue, silverSteel, darkSlate, yaw, rollRad = bankRoll)
        // Wingtip Missiles
        mesh.addJointedBox(x, y, z, -42f, 0f, -4f, 2.4f, 2.4f, 14f, crimson, white, darkSlate, yaw, rollRad = bankRoll)
        mesh.addJointedBox(x, y, z, 42f, 0f, -4f, 2.4f, 2.4f, 14f, crimson, white, darkSlate, yaw, rollRad = bankRoll)
        // Twin Angled Tail Fins
        mesh.addJointedBox(x, y, z, -7f, 8.5f, -19f, 2.4f, 14f, 11f, crimson, white, royalBlue, yaw, rollRad = bankRoll + 0.25f)
        mesh.addJointedBox(x, y, z, 7f, 8.5f, -19f, 2.4f, 14f, 11f, crimson, white, royalBlue, yaw, rollRad = bankRoll - 0.25f)
        // Afterburners
        mesh.addJointedBox(x, y, z, -3.4f, 0f, -27f, 3.6f, 3.6f, 7f, flame, white, flame, yaw, rollRad = bankRoll)
        mesh.addJointedBox(x, y, z, 3.4f, 0f, -27f, 3.6f, 3.6f, 7f, flame, white, flame, yaw, rollRad = bankRoll)
    }

    /**
     * Full 3D Treasure Chest (Blue/White Standard & Glowing Gold Quiz Chest).
     */
    fun drawChest3D(
        mesh: MeshBuilder,
        translucentMesh: MeshBuilder,
        chest: IslandChest,
        y: Float,
        t: Float,
        showRarityHint: Boolean
    ) {
        val bodyCol = if (chest.isGolden) gold else royalBlue
        val trimCol = if (chest.isGolden) royalBlue else white
        val latchCol = cyanGlow
        val yaw = (chest.x * 0.013f + chest.y * 0.007f)

        // Contact shadow & glow ring
        translucentMesh.addCylinder(chest.x, y + 0.08f, chest.y, 16f, 15f, 0.35f, 10, GlColor(0.02f, 0.05f, 0.12f, 0.36f))
        if (chest.isGolden) {
            translucentMesh.addHollowWallRing(chest.x, chest.y, 17f, y + 0.4f, 10f, 12, GlColor(0.98f, 0.80f, 0.16f, 0.38f))
        }

        // Chest Base
        mesh.addBox(chest.x, y + 5.0f, chest.y, 18f, 9.5f, 13f, bodyCol, trimCol, deepNavy, yawRad = yaw)
        // Corner Trim Straps
        mesh.addJointedBox(chest.x, y + 5.0f, chest.y, -7.2f, 0f, 0f, 2.2f, 10.2f, 13.8f, trimCol, trimCol, deepNavy, yaw)
        mesh.addJointedBox(chest.x, y + 5.0f, chest.y, 7.2f, 0f, 0f, 2.2f, 10.2f, 13.8f, trimCol, trimCol, deepNavy, yaw)
        // Domed 3D Lid
        mesh.addBox(chest.x, y + 11.4f, chest.y, 19.2f, 4.2f, 14.2f, trimCol, bodyCol, deepNavy, yawRad = yaw)
        mesh.addBox(chest.x, y + 14.1f, chest.y, 15.0f, 2.2f, 10.5f, bodyCol, trimCol, bodyCol, yawRad = yaw)
        // Glowing Front Lock Clasp
        mesh.addJointedBox(chest.x, y + 9.2f, chest.y, 0f, 0f, 7.1f, 3.8f, 4.4f, 1.4f, latchCol, white, royalBlue, yaw)

        // Floating Rarity Gem above Golden or Inventor-scanned chests
        if (chest.isGolden || showRarityHint) {
            val dotCol = when (chest.previewRarity) {
                WeaponRarity.INFINITY -> purpleInf
                WeaponRarity.LEGENDARY -> gold
                WeaponRarity.EPIC -> voidMagenta
                else -> cyanGlow
            }
            mesh.addOctahedron(chest.x, y + 22f + sin(t * 3.2f + chest.x) * 2.2f, chest.y, 4.2f, 5.8f, 4.2f, dotCol, yawRad = t * 1.6f)
        }
    }

    /**
     * Full 3D Ground Loot Pedestal + Rotating 3D Weapon Model (replaces 2D gun image!).
     */
    fun drawGroundLoot3D(
        mesh: MeshBuilder,
        translucentMesh: MeshBuilder,
        loot: GroundLoot,
        y: Float,
        t: Float
    ) {
        val glow = when {
            loot.isThorsHammer -> cyanGlow
            loot.isNetheriteBreaker -> voidPurple
            loot.weapon.rarity == WeaponRarity.MYTHIC_BOSS -> gold
            loot.weapon.rarity == WeaponRarity.INFINITY -> purpleInf
            else -> electricBlue
        }
        mesh.addCylinder(loot.x, y + 0.2f, loot.y, 15f, 13f, 1.6f, 12, glow.shaded(0.8f), glow)
        if (loot.isThorsHammer || loot.isNetheriteBreaker) {
            val pillarCol = if (loot.isThorsHammer) GlColor(0.22f, 0.88f, 1f, 0.34f) else GlColor(0.68f, 0.34f, 0.98f, 0.38f)
            translucentMesh.addHollowWallRing(loot.x, loot.y, 18f, y + 1f, 32f, 14, pillarCol)
            mesh.addCylinder(loot.x, y + 2f, loot.y, 2.2f, 2.2f, 17f, 6, gold)
            val headCol = if (loot.isThorsHammer) silverSteel else netheriteMetal
            val trimCol = if (loot.isThorsHammer) cyanGlow else voidPurple
            mesh.addBox(loot.x, y + 19f, loot.y, 16f, 9.5f, 9.5f, headCol, trimCol, darkSlate, yawRad = t * 1.5f)
        } else {
            val hoverY = y + 8.5f + sin(t * 3.2f + loot.x) * 2.0f
            drawWeaponModel3D(
                mesh = mesh,
                category = loot.weapon.category,
                x = loot.x,
                y = hoverY,
                z = loot.y,
                yaw = t * 1.4f,
                pitch = 0.15f,
                isGolden = loot.weapon.rarity == WeaponRarity.LEGENDARY || loot.weapon.rarity == WeaponRarity.MYTHIC_BOSS
            )
        }
    }
}

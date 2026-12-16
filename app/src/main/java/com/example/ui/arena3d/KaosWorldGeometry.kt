package com.example.ui.arena3d

/**
 * Full 3D Low-Poly Modular Islands World for KAOS.
 * Built completely out of 3D geometry (multi-tier cliffs, sandy beaches, blue & white modular
 * tiles, bridges with railings, castles, waterfalls, trees, tech crystals, and sky clouds)
 * — zero 2D flat map posters!
 */
object KaosWorldGeometry {

    private val oceanDeep = GlColor(0.04f, 0.23f, 0.54f, 1f)
    private val oceanSurface = GlColor(0.08f, 0.45f, 0.84f, 1f)
    private val oceanShallow = GlColor(0.16f, 0.68f, 0.94f, 1f)
    private val waterFoam = GlColor(0.84f, 0.96f, 1.00f, 1f)
    private val waterfallCyan = GlColor(0.45f, 0.88f, 1.00f, 0.94f)
    private val sandGold = GlColor(0.89f, 0.82f, 0.62f, 1f)
    private val cliffStone = GlColor(0.42f, 0.46f, 0.54f, 1f)
    private val darkBasalt = GlColor(0.19f, 0.21f, 0.28f, 1f)
    private val marbleWhite = GlColor(0.95f, 0.97f, 1.00f, 1f)
    private val frostIce = GlColor(0.84f, 0.92f, 0.99f, 1f)
    private val royalBlue = GlColor(0.08f, 0.39f, 0.88f, 1f)
    private val electricBlue = GlColor(0.13f, 0.52f, 0.98f, 1f)
    private val deepNavy = GlColor(0.05f, 0.19f, 0.44f, 1f)
    private val energyCyan = GlColor(0.22f, 0.84f, 1.00f, 1f)
    private val goldTrim = GlColor(0.96f, 0.74f, 0.14f, 1f)
    private val mysticPurple = GlColor(0.56f, 0.26f, 0.92f, 1f)
    private val woodBrown = GlColor(0.48f, 0.32f, 0.20f, 1f)
    private val treeTeal = GlColor(0.12f, 0.58f, 0.68f, 1f)
    private val treeBlue = GlColor(0.15f, 0.48f, 0.84f, 1f)
    private val cloudWhite = GlColor(0.96f, 0.98f, 1.00f, 0.95f)

    fun terrainHeightAt(x: Float, z: Float): Float {
        // North: Al-Hilal Fortress (400..1000, 70..380)
        if (x in 400f..1000f && z in 70f..380f) return 24f
        // Central Lagoon Island (450..950, 450..940)
        if (x in 450f..950f && z in 450f..940f) {
            val dx = x - 700f
            val dz = z - 700f
            return if (dx * dx + dz * dz < 46f * 46f) 16.5f else 13f
        }
        // West Tech Isle (70..420, 440..960)
        if (x in 70f..420f && z in 440f..960f) return 17f
        // East Volcanic & Energy Rift Isle (980..1330, 440..960)
        if (x in 980f..1330f && z in 440f..960f) return 19f
        // South Landing Shores (320..1080, 1010..1330)
        if (x in 320f..1080f && z in 1010f..1330f) return 13f
        // 4 Bridges
        if (x in 635f..765f && z in 360f..470f) return 18.5f
        if (x in 635f..765f && z in 920f..1030f) return 13.5f
        if (x in 400f..475f && z in 635f..765f) return 15.5f
        if (x in 925f..1000f && z in 635f..765f) return 16.5f
        return 1.5f
    }

    fun buildStaticWorld(mesh: MeshBuilder) {
        mesh.clear()

        // 1. Multi-layered 3D Ocean Horizon
        mesh.addBox(700f, -8f, 700f, 3800f, 12f, 3800f, oceanDeep, oceanSurface, oceanDeep)
        // Brighter inner lagoon water plane
        mesh.addBox(700f, -0.8f, 700f, 1420f, 2f, 1420f, oceanShallow, oceanShallow, oceanDeep)

        // 2. Five Modular 3D Islands (White/Blue architectural surfaces + stepped cliff bases + sea-foam)
        buildModularIslandBase(
            mesh = mesh,
            cx = 700f, cz = 225f, sx = 600f, sz = 310f,
            topY = 24f, cliffColor = cliffStone, deckColor = marbleWhite,
            trimColor = royalBlue, accentColor = frostIce, sandyShore = false
        )
        buildModularIslandBase(
            mesh = mesh,
            cx = 700f, cz = 695f, sx = 500f, sz = 490f,
            topY = 13f, cliffColor = cliffStone, deckColor = frostIce,
            trimColor = electricBlue, accentColor = marbleWhite, sandyShore = true
        )
        buildModularIslandBase(
            mesh = mesh,
            cx = 245f, cz = 700f, sx = 350f, sz = 520f,
            topY = 17f, cliffColor = cliffStone, deckColor = marbleWhite,
            trimColor = energyCyan, accentColor = frostIce, sandyShore = false
        )
        buildModularIslandBase(
            mesh = mesh,
            cx = 1155f, cz = 700f, sx = 350f, sz = 520f,
            topY = 19f, cliffColor = darkBasalt, deckColor = GlColor(0.28f, 0.32f, 0.42f, 1f),
            trimColor = royalBlue, accentColor = GlColor(0.36f, 0.40f, 0.50f, 1f), sandyShore = false
        )
        buildModularIslandBase(
            mesh = mesh,
            cx = 700f, cz = 1170f, sx = 760f, sz = 320f,
            topY = 13f, cliffColor = cliffStone, deckColor = marbleWhite,
            trimColor = royalBlue, accentColor = frostIce, sandyShore = true
        )

        // 3. Modular Grid Floor Plaques on Islands for crisp 3D depth cues while walking
        buildModularFloorTiles(mesh)

        // 4. Four Walkable 3D Bridges with Side Railings & Arched Piers
        buildBridge3D(mesh, cx = 700f, cz = 415f, sx = 125f, sz = 110f, deckY = 18.5f, alongZ = true)
        buildBridge3D(mesh, cx = 700f, cz = 975f, sx = 125f, sz = 110f, deckY = 13.5f, alongZ = true)
        buildBridge3D(mesh, cx = 437f, cz = 700f, sx = 76f, sz = 125f, deckY = 15.5f, alongZ = false)
        buildBridge3D(mesh, cx = 962f, cz = 700f, sx = 76f, sz = 125f, deckY = 16.5f, alongZ = false)

        // 5. Landmarks & Environmental Props on each Island
        buildNorthCitadel(mesh)
        buildCentralLagoonPlaza(mesh)
        buildWestTechSanctuary(mesh)
        buildEastEnergyRift(mesh)
        buildSouthLandingShores(mesh)

        // 6. Distant Decorative Floating Sky Islands & Clouds (gives true 3D skyline!)
        buildSkylineAndClouds(mesh)
    }

    private fun buildModularIslandBase(
        mesh: MeshBuilder,
        cx: Float, cz: Float,
        sx: Float, sz: Float,
        topY: Float,
        cliffColor: GlColor,
        deckColor: GlColor,
        trimColor: GlColor,
        accentColor: GlColor,
        sandyShore: Boolean
    ) {
        // Sea-foam water rim
        mesh.addBox(cx, 0.4f, cz, sx + 26f, 0.8f, sz + 26f, waterFoam, waterFoam, oceanShallow)
        if (sandyShore) {
            mesh.addBox(cx, 2.2f, cz, sx + 14f, 3.2f, sz + 14f, sandGold, sandGold, cliffColor)
        }
        // Lower rocky cliff tier
        mesh.addBox(cx, (topY - 2f) * 0.5f, cz, sx - 2f, topY - 2f, sz - 2f, cliffColor, cliffColor, darkBasalt)
        // Architectural blue trim collar under the island cap
        mesh.addBox(cx, topY - 1.4f, cz, sx + 4f, 1.8f, sz + 4f, trimColor, trimColor, deepNavy)
        // Clean modular top deck
        mesh.addBox(cx, topY - 0.35f, cz, sx, 0.7f, sz, deckColor, deckColor, trimColor)
        // Raised decorative outer curb strips
        mesh.addBox(cx, topY + 0.1f, cz - sz * 0.5f + 5f, sx, 0.4f, 10f, accentColor, accentColor, trimColor)
        mesh.addBox(cx, topY + 0.1f, cz + sz * 0.5f - 5f, sx, 0.4f, 10f, accentColor, accentColor, trimColor)
    }

    private fun buildModularFloorTiles(mesh: MeshBuilder) {
        // Central Lagoon geometric blue-and-white tiles
        val cy = 13.06f
        for (ix in -2..2) {
            for (iz in -2..2) {
                if ((ix + iz) % 2 == 0) {
                    mesh.addBox(
                        700f + ix * 84f, cy, 695f + iz * 84f,
                        68f, 0.16f, 68f,
                        marbleWhite, marbleWhite, frostIce
                    )
                } else {
                    mesh.addBox(
                        700f + ix * 84f, cy, 695f + iz * 84f,
                        62f, 0.14f, 62f,
                        electricBlue.shaded(0.95f), electricBlue, royalBlue
                    )
                }
            }
        }

        // West Tech Isle hexagonal-style pads
        val wy = 17.06f
        listOf(170f to 560f, 315f to 560f, 170f to 840f, 315f to 840f, 245f to 700f).forEach { (tx, tz) ->
            mesh.addCylinder(tx, wy, tz, 44f, 42f, 0.35f, 8, frostIce, marbleWhite)
            mesh.addCylinder(tx, wy + 0.25f, tz, 24f, 24f, 0.25f, 8, electricBlue, energyCyan)
        }

        // South Coastal Courtyard tiles
        val sy = 13.06f
        for (kx in -3..3) {
            val col = if (kx % 2 == 0) frostIce else royalBlue.shaded(0.9f)
            mesh.addBox(700f + kx * 95f, sy, 1170f, 76f, 0.18f, 140f, col, col, deepNavy)
        }
    }

    private fun buildBridge3D(
        mesh: MeshBuilder,
        cx: Float, cz: Float,
        sx: Float, sz: Float,
        deckY: Float,
        alongZ: Boolean
    ) {
        // Stone piers in the water
        val pierOffset = if (alongZ) sx * 0.42f else sz * 0.42f
        if (alongZ) {
            mesh.addCylinder(cx - pierOffset, -1f, cz, 8f, 7f, deckY + 1f, 8, cliffStone)
            mesh.addCylinder(cx + pierOffset, -1f, cz, 8f, 7f, deckY + 1f, 8, cliffStone)
        } else {
            mesh.addCylinder(cx, -1f, cz - pierOffset, 8f, 7f, deckY + 1f, 8, cliffStone)
            mesh.addCylinder(cx, -1f, cz + pierOffset, 8f, 7f, deckY + 1f, 8, cliffStone)
        }

        // Bridge underside & white deck
        mesh.addBox(cx, deckY - 1.4f, cz, sx, 1.8f, sz, deepNavy, royalBlue, deepNavy)
        mesh.addBox(cx, deckY - 0.3f, cz, sx, 0.6f, sz, marbleWhite, marbleWhite, frostIce)

        // Side guardrails
        if (alongZ) {
            mesh.addBox(cx - sx * 0.5f + 3f, deckY + 2.2f, cz, 5f, 4.4f, sz, royalBlue, energyCyan, deepNavy)
            mesh.addBox(cx + sx * 0.5f - 3f, deckY + 2.2f, cz, 5f, 4.4f, sz, royalBlue, energyCyan, deepNavy)
        } else {
            mesh.addBox(cx, deckY + 2.2f, cz - sz * 0.5f + 3f, sx, 4.4f, 5f, royalBlue, energyCyan, deepNavy)
            mesh.addBox(cx, deckY + 2.2f, cz + sz * 0.5f - 3f, sx, 4.4f, 5f, royalBlue, energyCyan, deepNavy)
        }
    }

    private fun buildNorthCitadel(mesh: MeshBuilder) {
        val baseY = 24f
        // Royal Boss Battle Arena Ring around (700, 215)
        mesh.addCylinder(700f, baseY + 0.05f, 215f, 70f, 68f, 0.6f, 24, royalBlue, energyCyan)
        mesh.addCylinder(700f, baseY + 0.35f, 215f, 54f, 54f, 0.4f, 20, marbleWhite, frostIce)

        // Grand Castle Keep along North Rim (z=82..136)
        mesh.addBox(700f, baseY + 22f, 96f, 220f, 44f, 42f, marbleWhite, marbleWhite, deepNavy)
        // Royal blue parapet roof rim
        mesh.addBox(700f, baseY + 45f, 96f, 228f, 5f, 48f, royalBlue, energyCyan, deepNavy)
        // Arched Citadel Gatehouse
        mesh.addBox(700f, baseY + 18f, 121f, 60f, 36f, 14f, royalBlue, goldTrim, deepNavy)
        mesh.addBox(700f, baseY + 13f, 128.5f, 28f, 26f, 3f, deepNavy, goldTrim, deepNavy)

        // Central Citadel Spire
        mesh.addCylinder(700f, baseY + 44f, 96f, 30f, 26f, 54f, 12, marbleWhite, marbleWhite)
        mesh.addCone(700f, baseY + 98f, 96f, 34f, 42f, 12, royalBlue)
        mesh.addOctahedron(700f, baseY + 146f, 96f, 7f, 11f, 7f, goldTrim)

        // 4 Corner Castle Towers
        listOf(575f to 84f, 825f to 84f, 580f to 135f, 820f to 135f).forEach { (tx, tz) ->
            mesh.addCylinder(tx, baseY, tz, 20f, 18f, 68f, 10, marbleWhite, frostIce)
            mesh.addCone(tx, baseY + 68f, tz, 25f, 32f, 10, royalBlue)
            mesh.addOctahedron(tx, baseY + 104f, tz, 4.5f, 6.5f, 4.5f, goldTrim)
        }

        // Low-poly Castle Courtyard Cover Walls & Banners (cleanly outside chest/spawn zones)
        listOf(450f to 180f, 950f to 180f, 450f to 320f, 950f to 320f).forEach { (bx, bz) ->
            mesh.addBox(bx, baseY + 8f, bz, 26f, 16f, 12f, marbleWhite, royalBlue, cliffStone)
        }

        // Twin 3D Waterfalls pouring from North Citadel down to Lagoon!
        listOf(525f, 875f).forEach { wx ->
            mesh.addBox(wx, 12f, 386f, 44f, 25f, 14f, waterfallCyan, waterFoam, waterfallCyan)
            mesh.addCylinder(wx, 0.5f, 398f, 32f, 22f, 3.5f, 12, waterFoam, waterfallCyan)
        }
    }

    private fun buildCentralLagoonPlaza(mesh: MeshBuilder) {
        val baseY = 16.5f
        // Elevated Thor's Hammer Pedestal at (700, 700)
        mesh.addCylinder(700f, 13f, 700f, 48f, 44f, 3.5f, 16, royalBlue, frostIce)
        mesh.addCylinder(700f, baseY, 700f, 30f, 27f, 1.4f, 16, marbleWhite, energyCyan)

        // Crescent Monolith Gate behind Pedestal
        mesh.addBox(676f, baseY + 19f, 658f, 9f, 38f, 9f, energyCyan, marbleWhite, royalBlue)
        mesh.addBox(724f, baseY + 19f, 658f, 9f, 38f, 9f, energyCyan, marbleWhite, royalBlue)
        mesh.addBox(700f, baseY + 40f, 658f, 58f, 9f, 11f, marbleWhite, energyCyan, royalBlue)

        // Tactical 3D Cover Crates & Modular Trees around Lagoon edges
        listOf(505f to 510f, 895f to 510f, 505f to 890f, 895f to 890f).forEach { (px, pz) ->
            mesh.addLowPolyTree(px, 13f, pz, 1.15f, woodBrown, treeBlue)
        }
        listOf(605f to 560f, 795f to 560f, 605f to 825f, 795f to 825f).forEach { (cx, cz) ->
            mesh.addBox(cx, 13f + 5f, cz, 16f, 10f, 16f, royalBlue, marbleWhite, deepNavy, yawRad = 0.35f)
        }
    }

    private fun buildWestTechSanctuary(mesh: MeshBuilder) {
        val baseY = 17f
        listOf(125f to 495f, 365f to 495f, 125f to 905f, 365f to 905f).forEachIndexed { idx, (cx, cz) ->
            val col = if (idx % 2 == 0) mysticPurple else energyCyan
            mesh.addCylinder(cx, baseY, cz, 14f, 11f, 6f, 8, marbleWhite, royalBlue)
            mesh.addOctahedron(cx, baseY + 22f, cz, 10f, 20f, 10f, col)
        }
        // Clean tech cover barriers & blue pines
        listOf(130f to 700f, 355f to 765f).forEach { (bx, bz) ->
            mesh.addBox(bx, baseY + 6f, bz, 18f, 12f, 28f, marbleWhite, energyCyan, deepNavy)
        }
        mesh.addLowPolyTree(145f, baseY, 610f, 1.1f, woodBrown, treeTeal)
        mesh.addLowPolyTree(145f, baseY, 795f, 1.2f, woodBrown, treeBlue)
    }

    private fun buildEastEnergyRift(mesh: MeshBuilder) {
        val baseY = 19f
        listOf(1045f to 505f, 1275f to 520f, 1045f to 895f, 1275f to 885f).forEachIndexed { idx, (rx, rz) ->
            mesh.addCone(rx, baseY, rz, 22f, 36f + (idx % 2) * 14f, 5, darkBasalt)
            mesh.addOctahedron(rx, baseY + 10f, rz + 17f, 6f, 11f, 6f, energyCyan)
        }
        // Glowing Energy Rift Fissure Strip
        mesh.addBox(1265f, baseY + 0.3f, 700f, 28f, 0.8f, 180f, energyCyan, waterFoam, royalBlue)
        // Watchtower
        mesh.addCylinder(1255f, baseY, 700f, 16f, 13f, 44f, 8, darkBasalt, royalBlue)
        mesh.addBox(1255f, baseY + 46f, 700f, 34f, 8f, 34f, royalBlue, energyCyan, darkBasalt)
    }

    private fun buildSouthLandingShores(mesh: MeshBuilder) {
        val baseY = 13f
        // Windmill Tower at (410, 1180)
        mesh.addCylinder(410f, baseY, 1180f, 17f, 12f, 52f, 8, marbleWhite, royalBlue)
        mesh.addCone(410f, baseY + 52f, 1180f, 15f, 17f, 8, royalBlue)
        // Coastal Blue-and-White Pavilions
        listOf(960f to 1110f, 960f to 1250f).forEach { (px, pz) ->
            mesh.addBox(px, baseY + 9f, pz, 34f, 18f, 26f, marbleWhite, royalBlue, cliffStone)
            mesh.addCone(px, baseY + 18f, pz, 24f, 14f, 4, royalBlue)
        }
        // Wooden Pier Dock extending south into the sea
        mesh.addBox(700f, 4.5f, 1365f, 38f, 2.2f, 90f, woodBrown, woodBrown.shaded(1.1f), darkBasalt)
        listOf(375f to 1070f, 1020f to 1070f, 375f to 1275f, 1020f to 1275f).forEach { (tx, tz) ->
            mesh.addLowPolyTree(tx, baseY, tz, 1.25f, woodBrown, treeTeal)
        }
    }

    private fun buildSkylineAndClouds(mesh: MeshBuilder) {
        // Low-poly 3D Cloud Clusters floating high in the sky
        val clouds = listOf(
            Triple(220f, 240f, 140f),
            Triple(1180f, 250f, 160f),
            Triple(120f, 225f, 1180f),
            Triple(1280f, 235f, 1220f),
            Triple(700f, 275f, -180f),
            Triple(700f, 265f, 1580f)
        )
        clouds.forEach { (cx, cy, cz) ->
            mesh.addBox(cx, cy, cz, 120f, 18f, 56f, cloudWhite, cloudWhite, frostIce)
            mesh.addBox(cx - 34f, cy + 12f, cz + 6f, 58f, 16f, 42f, cloudWhite, cloudWhite, frostIce)
            mesh.addBox(cx + 30f, cy + 10f, cz - 8f, 52f, 14f, 38f, cloudWhite, cloudWhite, frostIce)
        }

        // Distant decorative floating sky-islets beyond arena edges
        listOf(
            Triple(-260f, 75f, 320f),
            Triple(1660f, 88f, 420f),
            Triple(1640f, 68f, 1080f),
            Triple(-240f, 82f, 1060f)
        ).forEach { (ix, iy, iz) ->
            mesh.addCylinder(ix, iy - 55f, iz, 10f, 75f, 51f, 6, cliffStone, cliffStone)
            mesh.addCylinder(ix, iy - 4f, iz, 78f, 82f, 6f, 8, royalBlue, marbleWhite)
            mesh.addLowPolyTree(ix - 15f, iy + 2f, iz + 10f, 1.5f, woodBrown, treeBlue)
            mesh.addOctahedron(ix + 22f, iy + 18f, iz - 12f, 10f, 18f, 10f, energyCyan)
        }
    }
}

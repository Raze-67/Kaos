package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CharacterId
import com.example.model.FusionShieldMode
import com.example.model.PowerCardType
import com.example.model.QuizTriggerType
import com.example.model.WeaponCategory
import com.example.ui.arena3d.Kaos3DArenaView
import com.example.ui.theme.KaosCyanShield
import com.example.ui.theme.KaosDanger
import com.example.ui.theme.KaosDeepNavy
import com.example.ui.theme.KaosElectricBlue
import com.example.ui.theme.KaosFrostSurface
import com.example.ui.theme.KaosGold
import com.example.ui.theme.KaosGoldDark
import com.example.ui.theme.KaosPureWhite
import com.example.ui.theme.KaosPurpleInfinity
import com.example.ui.theme.KaosRoyalBlue
import com.example.ui.theme.KaosSkyBlue
import com.example.ui.theme.KaosSuccess
import com.example.ui.viewmodel.ARENA_SIZE
import com.example.ui.viewmodel.ActiveQuizModal
import com.example.ui.viewmodel.BattleResultSummary
import com.example.ui.viewmodel.BattleUiState
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BattleArenaScreen(
    state: BattleUiState,
    onMove: (Float, Float) -> Unit,
    onFire: (Boolean) -> Unit,
    onInteract: () -> Unit,
    onSwapWeapon: () -> Unit,
    onUseCard: (PowerCardType) -> Unit,
    onUseSageSkill: () -> Unit,
    onAnswerQuiz: (Int) -> Unit,
    onDismissBossBanner: () -> Unit,
    onTogglePerformanceMode: () -> Unit,
    onExitArena: (BattleResultSummary?) -> Unit
) {
    BackHandler {
        onExitArena(state.resultSummary)
    }

    val now = state.currentTimeMs
    val hasSpawnShield = now < state.spawnShieldUntilMs
    val spawnShieldRemSec = ((state.spawnShieldUntilMs - now).coerceAtLeast(0L) / 1000L).toInt() + 1
    val hasFusionShield = now < state.fusionShieldUntilMs && state.fusionShieldMode != FusionShieldMode.NONE
    val isSkySplitFlash = now < state.skySplitUntilMs
    val isHyperFocus = now < state.hyperFocusUntilMs
    val isInvisible = now < state.invisibleUntilMs
    val hasZoneShield = now < state.zoneImmunityUntilMs

    var cameraYaw by remember { mutableFloatStateOf(-1.5708f) }
    var cameraPitch by remember { mutableFloatStateOf(0.38f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF073B6F))
    ) {
        // 1. Real-Time 3D OpenGL ES 2.0 Modular Islands Battle Royale Arena
        Kaos3DArenaView(
            state = state,
            cameraYaw = cameraYaw,
            cameraPitch = cameraPitch,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        cameraYaw += dragAmount.x * 0.0055f
                        cameraPitch = (cameraPitch + dragAmount.y * 0.0035f).coerceIn(0.16f, 1.12f)
                    }
                }
        )

        // Sky-Split Lightning Flash Overlay
        AnimatedVisibility(
            visible = isSkySplitFlash,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x557DD3FC))
            )
        }

        // Compact Top-End Minimap Radar Overlay
        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 68.dp, end = 12.dp)
                .size(96.dp)
        ) {
            val mapSize = size.minDimension
            drawRoundRect(
                color = KaosDeepNavy.copy(alpha = 0.78f),
                topLeft = Offset.Zero,
                size = Size(mapSize, mapSize),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
            )
            drawRoundRect(
                color = KaosSkyBlue,
                topLeft = Offset.Zero,
                size = Size(mapSize, mapSize),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )
            val mScale = mapSize / ARENA_SIZE
            drawCircle(
                color = KaosSkyBlue.copy(alpha = 0.65f),
                radius = state.zoneRadius * mScale,
                center = Offset(state.zoneCenterX * mScale, state.zoneCenterY * mScale),
                style = Stroke(width = 1.3.dp.toPx())
            )
            state.enemies.filter { it.isAlive }.forEach { e ->
                if (e.isBoss || hypot(e.x - state.playerX, e.y - state.playerY) < 420f) {
                    drawCircle(
                        color = if (e.isBoss) KaosGold else KaosDanger,
                        radius = if (e.isBoss) 3.5.dp.toPx() else 2.2.dp.toPx(),
                        center = Offset(e.x * mScale, e.y * mScale)
                    )
                }
            }
            drawCircle(
                color = KaosPureWhite,
                radius = 3.2.dp.toPx(),
                center = Offset(state.playerX * mScale, state.playerY * mScale)
            )
        }

        // 2. Top Battle HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // HP & Shield Bar with Hero Portrait
                Surface(
                    color = KaosDeepNavy.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_kaos_characters),
                            contentDescription = "صورة البطل",
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, if (state.hasNevesSkin) KaosGold else KaosSkyBlue, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "HP ${state.hp}/${state.maxHp}  •  درع ${state.shield}",
                                color = KaosPureWhite,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { state.hp.toFloat() / state.maxHp.toFloat() },
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = KaosSuccess,
                                trackColor = Color.White.copy(alpha = 0.2f)
                            )
                            if (state.shield > 0) {
                                Spacer(modifier = Modifier.height(3.dp))
                                LinearProgressIndicator(
                                    progress = { state.shield.toFloat() / state.maxShield.toFloat() },
                                    modifier = Modifier
                                        .width(126.dp)
                                        .height(4.dp)
                                        .clip(CircleShape),
                                    color = KaosCyanShield,
                                    trackColor = Color.White.copy(alpha = 0.15f)
                                )
                            }
                        }
                    }
                }

                // Alive / Eliminations / Zone / Exit
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HudBadge("أحياء: ${state.aliveCount}", KaosDeepNavy)
                    HudBadge("إقصاء: ${state.eliminations}", KaosRoyalBlue)
                    HudBadge("الزون: ${state.nextZoneShrinkSec}ث", Color(0xFF0284C7))
                    IconButton(
                        onClick = { onExitArena(state.resultSummary) },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(KaosDeepNavy.copy(alpha = 0.86f))
                            .testTag("exit_battle_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "خروج", tint = KaosPureWhite)
                    }
                }
            }

            // Active Buffs, Performance Mode, Spawn/Fusion Shields & 3D Camera Hint Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = KaosDeepNavy.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable {
                        cameraYaw = -1.5708f
                        cameraPitch = 0.38f
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "إعادة ضبط الكاميرا ثلاثية الأبعاد",
                            tint = KaosSkyBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "3D • اسحب للتدوير",
                            color = KaosPureWhite,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Surface(
                    color = if (state.performanceLiteMode) Color(0xFF0F766E).copy(alpha = 0.92f) else KaosDeepNavy.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clickable { onTogglePerformanceMode() }
                        .testTag("toggle_performance_button")
                ) {
                    Text(
                        text = if (state.performanceLiteMode) "أداء خفيف ⚡" else "جودة 3D ✨",
                        color = KaosPureWhite,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
                if (hasSpawnShield) {
                    HudBadge("حماية البداية: ${spawnShieldRemSec}ث", Color(0xFF0369A1))
                }
                if (hasFusionShield) {
                    HudBadge(
                        state.fusionShieldMode.arabicLabel,
                        if (state.fusionShieldMode == FusionShieldMode.FULL_IMMUNITY) KaosGoldDark else KaosElectricBlue
                    )
                }
                HudBadge("سلسلة الإجابات: ${state.answerStreak}/3", if (isHyperFocus) KaosGoldDark else KaosDeepNavy)
                if (isHyperFocus) HudBadge("التركيز الخارق!", KaosGoldDark)
                if (isInvisible) HudBadge("تخفّي الظل", KaosPurpleInfinity)
                if (hasZoneShield) HudBadge("حماية الزون", KaosSuccess)
                if (state.hasNevesSkin) HudBadge("نيفيز الذهبي", KaosGoldDark)
            }

            // Two-Hammers Collection & Fusion Ritual Progress Card
            if (state.hasThorsHammer || state.hasNetheriteBreaker || state.isFusionActive || state.hasCompletedFusion) {
                Surface(
                    color = if (state.hasCompletedFusion) KaosGold.copy(alpha = 0.94f) else KaosDeepNavy.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .border(
                            1.5.dp,
                            if (state.isFusionActive || state.hasCompletedFusion) KaosGold else KaosSkyBlue,
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                        when {
                            state.isFusionActive -> {
                                val progress = (1f - state.fusionRemainingSec.toFloat() / state.fusionTotalSec.coerceAtLeast(1).toFloat())
                                    .coerceIn(0f, 1f)
                                Text(
                                    text = "⚡ طقوس دمج المطرقتين: ${state.fusionRemainingSec}ث • ${state.fusionShieldMode.arabicLabel}",
                                    color = KaosGold,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .width(220.dp)
                                        .height(5.dp)
                                        .clip(CircleShape),
                                    color = KaosGold,
                                    trackColor = Color.White.copy(alpha = 0.2f)
                                )
                            }
                            state.hasCompletedFusion -> {
                                Text(
                                    text = "⚡ المطرقتان المندمجتان — قتال الحسم!",
                                    color = KaosDeepNavy,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            else -> {
                                val thorTxt = if (state.hasThorsHammer) "مطرقة ثور ✓" else "مطرقة ثور (فوزان+)"
                                val nethTxt = if (state.hasNetheriteBreaker) "كسر النذرايت ✓" else "كسر النذرايت (البوس/الصناديق)"
                                Text(
                                    text = "$thorTxt  •  $nethTxt",
                                    color = KaosPureWhite,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.showdownArenaActive && !state.matchEnded) {
                Surface(
                    color = Color(0xFFB91C1C).copy(alpha = 0.92f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Text(
                        text = "⚔️ ساحة الحسم النهائية — المواجهة الأخيرة!",
                        color = KaosPureWhite,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Boss / Event Banners
            AnimatedVisibility(visible = state.bossDialogueBanner != null) {
                Surface(
                    color = KaosGold,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clickable { onDismissBossBanner() }
                ) {
                    Text(
                        text = state.bossDialogueBanner.orEmpty(),
                        color = KaosDeepNavy,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            AnimatedVisibility(visible = state.eventToast != null) {
                Surface(
                    color = KaosDeepNavy.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = state.eventToast.orEmpty(),
                        color = KaosSkyBlue,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // 3. Bottom Controls: Left Virtual Joystick + Right Action Cluster & Cards
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Left: Virtual Movement Joystick (transformed by 3D camera yaw)
            VirtualJoystick(
                onMove = { jx, jy ->
                    val fwd = -jy
                    val wx = fwd * cos(cameraYaw) + jx * (-sin(cameraYaw))
                    val wy = fwd * sin(cameraYaw) + jx * cos(cameraYaw)
                    onMove(wx, wy)
                },
                modifier = Modifier.testTag("movement_joystick")
            )

            // Right: Cards, Weapon HUD, Interact & Fire
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Power Cards Bar
                if (state.cards.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.cards.forEach { card ->
                            Surface(
                                color = KaosPureWhite.copy(alpha = 0.94f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .clickable { onUseCard(card) }
                                    .border(1.5.dp, KaosElectricBlue, RoundedCornerShape(12.dp))
                            ) {
                                Text(
                                    text = card.arabicName,
                                    color = KaosDeepNavy,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Equipped Weapon Badge + Art Preview + Swap
                Surface(
                    color = KaosDeepNavy.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.equippedWeapon.category == WeaponCategory.SHOTGUN) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hilali_shotgun),
                                contentDescription = "شوزن الهلالي",
                                modifier = Modifier
                                    .size(width = 48.dp, height = 28.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Column {
                            Text(
                                text = state.equippedWeapon.category.arabicName +
                                    if (state.hasNevesSkin) " (ذهبي)" else "",
                                color = if (state.hasNevesSkin) KaosGold else KaosPureWhite,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = state.equippedWeapon.rarity.arabicName,
                                color = KaosSkyBlue,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        if (state.secondaryWeapon != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = onSwapWeapon,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("swap_weapon_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = "تبديل السلاح",
                                    tint = KaosPureWhite
                                )
                            }
                        }
                    }
                }

                // Nearby Interact Prompt Pill (easy guidance for players)
                val interactLabel = state.nearbyInteractLabel
                if (interactLabel != null) {
                    Surface(
                        color = KaosGold,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = interactLabel,
                            color = KaosDeepNavy,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Action Buttons Row (Sage Skill, Open Chest/Loot, Hold-to-Fire Attack)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.characterId == CharacterId.SAGE && !state.sageHelpUsed) {
                        Button(
                            onClick = onUseSageSkill,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = KaosPurpleInfinity),
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("sage_skill_button"),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "فزعة الحكيم")
                        }
                    }

                    Button(
                        onClick = onInteract,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = KaosGold, contentColor = KaosDeepNavy),
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("interact_loot_button"),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Filled.Inventory2, contentDescription = "فتح صندوق أو التقاط")
                    }

                    Surface(
                        shape = CircleShape,
                        color = when {
                            state.hasCompletedFusion -> KaosGold
                            state.hasNevesSkin -> KaosGold
                            else -> KaosElectricBlue
                        },
                        contentColor = if (state.hasCompletedFusion || state.hasNevesSkin) KaosDeepNavy else KaosPureWhite,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(3.dp, KaosPureWhite, CircleShape)
                            .testTag("attack_button")
                            .semantics { contentDescription = "إطلاق أو هجوم" }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        onFire(true)
                                        try {
                                            tryAwaitRelease()
                                        } finally {
                                            onFire(false)
                                        }
                                    }
                                )
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = "إطلاق أو هجوم",
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Educational Quiz Overlay Modal
        val quiz = state.activeQuiz
        if (quiz != null) {
            QuizOverlayModal(
                quiz = quiz,
                hasDeleteTwoCard = PowerCardType.DELETE_TWO in state.cards,
                canUseSageHelp = state.characterId == CharacterId.SAGE && !state.sageHelpUsed,
                onUseDeleteTwo = { onUseCard(PowerCardType.DELETE_TWO) },
                onUseSageHelp = onUseSageSkill,
                onAnswer = onAnswerQuiz
            )
        }

        // 5. Match Summary Modal
        val summary = state.resultSummary
        if (summary != null) {
            MatchResultOverlay(
                summary = summary,
                onContinue = { onExitArena(summary) }
            )
        }
    }
}

@Composable
private fun HudBadge(text: String, bg: Color) {
    Surface(
        color = bg.copy(alpha = 0.88f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = text,
            color = KaosPureWhite,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxRadiusPx = 110f
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(124.dp)
            .clip(CircleShape)
            .background(KaosDeepNavy.copy(alpha = 0.55f))
            .border(2.dp, KaosSkyBlue.copy(alpha = 0.7f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxRadiusPx) {
                            Offset(raw.x / dist * maxRadiusPx, raw.y / dist * maxRadiusPx)
                        } else raw
                        knobOffset = clamped
                        onMove(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(48.dp)
                .clip(CircleShape)
                .background(KaosPureWhite.copy(alpha = 0.92f))
                .border(2.dp, KaosElectricBlue, CircleShape)
        )
    }
}

@Composable
private fun QuizOverlayModal(
    quiz: ActiveQuizModal,
    hasDeleteTwoCard: Boolean,
    canUseSageHelp: Boolean,
    onUseDeleteTwo: () -> Unit,
    onUseSageHelp: () -> Unit,
    onAnswer: (Int) -> Unit
) {

    val headerTitle = when (quiz.triggerType) {
        QuizTriggerType.GOLDEN_CHEST -> "صندوق الإجابة الذهبية (لوت أسطوري!)"
        QuizTriggerType.KNOWLEDGE_ZONE -> "الزون المعرفي — احمِ نفسك 15 ثانية!"
        QuizTriggerType.SUDDEN_DEATH -> "جولة الحسم — آخر لاعبين!"
        QuizTriggerType.FUSION_RITUAL -> "طقوس دمج المطرقتين — أسرع بالدمج والدرع!"
        else -> "سؤال المعركة"
    }

    val headerBg = when (quiz.triggerType) {
        QuizTriggerType.GOLDEN_CHEST, QuizTriggerType.FUSION_RITUAL -> KaosGold
        else -> KaosElectricBlue
    }
    val headerFg = when (quiz.triggerType) {
        QuizTriggerType.GOLDEN_CHEST, QuizTriggerType.FUSION_RITUAL -> KaosDeepNavy
        else -> KaosPureWhite
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = KaosPureWhite),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = headerBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = headerTitle,
                            color = headerFg,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${quiz.remainingSeconds} ث",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (quiz.remainingSeconds <= 4) KaosDanger else KaosDeepNavy
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { quiz.remainingSeconds.toFloat() / quiz.totalSeconds.coerceAtLeast(1).toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = if (quiz.remainingSeconds <= 4) KaosDanger else KaosElectricBlue
                )

                if (quiz.triggerType == QuizTriggerType.FUSION_RITUAL) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "صح: -10ث + درع 0% ضرر  •  نصف صح: -5ث + درع 50%  •  خطأ: +5ث",
                        style = MaterialTheme.typography.labelSmall,
                        color = KaosGoldDark,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${quiz.question.subject.arabicName} • ${quiz.question.term.arabicName} • ${quiz.question.difficulty.arabicLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = KaosRoyalBlue
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = quiz.question.prompt,
                    style = MaterialTheme.typography.titleMedium,
                    color = KaosDeepNavy,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                quiz.question.options.forEachIndexed { index, option ->
                    val eliminated = index in quiz.eliminatedOptionIndices
                    OutlinedButton(
                        onClick = { onAnswer(index) },
                        enabled = !eliminated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("quiz_option_$index"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = if (eliminated) "تم حذف الخيار" else option,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (hasDeleteTwoCard || canUseSageHelp) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hasDeleteTwoCard) {
                            Button(
                                onClick = onUseDeleteTwo,
                                colors = ButtonDefaults.buttonColors(containerColor = KaosFrostSurface, contentColor = KaosDeepNavy),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("حذف إجابتين")
                            }
                        }
                        if (canUseSageHelp) {
                            Button(
                                onClick = onUseSageHelp,
                                colors = ButtonDefaults.buttonColors(containerColor = KaosPurpleInfinity, contentColor = KaosPureWhite),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.FlashOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("فزعة الحكيم")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchResultOverlay(
    summary: BattleResultSummary,
    onContinue: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = KaosDeepNavy),
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, if (summary.victory) KaosGold else KaosSkyBlue, RoundedCornerShape(26.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = if (summary.victory) Icons.Filled.EmojiEvents else Icons.Filled.Shield,
                    contentDescription = null,
                    tint = if (summary.victory) KaosGold else KaosSkyBlue,
                    modifier = Modifier.size(54.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (summary.victory) "انتصار كاوس الملكي! (#1)" else "انتهت المعركة — المركز #${summary.placement}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = KaosPureWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "الإقصاءات: ${summary.eliminations}  •  إجابات صحيحة: ${summary.correctAnswers}",
                    style = MaterialTheme.typography.titleMedium,
                    color = KaosSkyBlue
                )

                if (summary.completedFusion) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(color = Color(0xFF0369A1), shape = RoundedCornerShape(12.dp)) {
                        Text(
                            text = "⚡ أكملت دمج المطرقتين وشققت السماء!",
                            color = KaosPureWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }

                if (summary.unlockedNevesInMatch) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(color = KaosGold, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            text = "حصلت على سكن نيفيز الذهبي الأسطوري!",
                            color = KaosDeepNavy,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (summary.defeatedNassrawiBoss) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "هزمت البوس كايوس — سيد الفويد والنذرايت!",
                        color = KaosGold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                // Champions & Honor Board (لوحة الأبطال والتكريم)
                if (summary.honorBoard.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = Color(0xFF0F294A),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, KaosGold.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "لوحة الأبطال والتكريم",
                                    tint = KaosGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "لوحة الأبطال والتكريم",
                                    color = KaosGold,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            summary.honorBoard.forEach { award ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = award.title,
                                            color = KaosSkyBlue,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = award.playerName,
                                            color = KaosPureWhite,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    Text(
                                        text = award.statText,
                                        color = KaosGold,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("match_result_continue_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KaosElectricBlue,
                        contentColor = KaosPureWhite
                    )
                ) {
                    Text("العودة إلى اللوبي وحفظ التقدّم", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

package com.example.ui.viewmodel

import com.example.data.GameCatalog
import com.example.model.CharacterId
import com.example.model.FusionShieldMode
import com.example.model.HonorAward
import com.example.model.PowerCardType
import com.example.model.QuizQuestion
import com.example.model.QuizTriggerType
import com.example.model.WeaponCategory
import com.example.model.WeaponRarity
import com.example.model.WeaponSpec

const val ARENA_SIZE = 1400f

data class IslandChest(
    val id: String,
    val x: Float,
    val y: Float,
    val isGolden: Boolean,
    val isOpened: Boolean = false,
    val previewRarity: WeaponRarity
)

data class GroundLoot(
    val id: String,
    val x: Float,
    val y: Float,
    val weapon: WeaponSpec,
    val isThorsHammer: Boolean = false,
    val isNetheriteBreaker: Boolean = false
)

data class LandMine(
    val id: String,
    val x: Float,
    val y: Float,
    val ownerId: String,
    val damage: Int
)

data class Projectile(
    val id: String,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val ownerId: String,
    val damage: Int,
    val isGold: Boolean,
    val isMindas: Boolean,
    val distanceTraveled: Float = 0f,
    val maxRange: Float
)

data class EnemyCombatant(
    val id: String,
    val name: String,
    val characterId: CharacterId,
    val x: Float,
    val y: Float,
    val hp: Int,
    val maxHp: Int,
    val shield: Int,
    val weapon: WeaponSpec,
    val isBoss: Boolean = false,
    val isHilalBoss: Boolean = false,
    val isNassrawiBoss: Boolean = false,
    val frozenUntilMs: Long = 0L,
    val lastShotMs: Long = 0L,
    val moveAngle: Float = 0f,
    val isAlive: Boolean = true
)

data class ActiveQuizModal(
    val question: QuizQuestion,
    val triggerType: QuizTriggerType,
    val chestId: String? = null,
    val remainingSeconds: Int,
    val totalSeconds: Int,
    val eliminatedOptionIndices: Set<Int> = emptySet()
)

data class BattleResultSummary(
    val victory: Boolean,
    val placement: Int,
    val eliminations: Int,
    val correctAnswers: Int,
    val unlockedNevesInMatch: Boolean,
    val defeatedNassrawiBoss: Boolean,
    val completedFusion: Boolean = false,
    val honorBoard: List<HonorAward> = emptyList()
)

data class BattleUiState(
    val matchStarted: Boolean = false,
    val matchEnded: Boolean = false,
    val resultSummary: BattleResultSummary? = null,
    val playerName: String = "بطل كاوس",
    val characterId: CharacterId = CharacterId.FALCON,
    val totalWinsBeforeMatch: Long = 0L,
    val hasNevesSkin: Boolean = false,
    val unlockedNevesJustNow: Boolean = false,
    val playerX: Float = 700f,
    val playerY: Float = 1160f,
    val aimAngle: Float = -1.57f,
    val hp: Int = 100,
    val maxHp: Int = 100,
    val shield: Int = 0,
    val maxShield: Int = 100,
    val equippedWeapon: WeaponSpec = GameCatalog.specFor(WeaponCategory.SWORD, WeaponRarity.COMMON),
    val secondaryWeapon: WeaponSpec? = null,
    val cards: List<PowerCardType> = listOf(PowerCardType.DELETE_TWO),
    val doubleNextReward: Boolean = false,
    val answerStreak: Int = 0,
    val spawnShieldUntilMs: Long = 0L,
    val hyperFocusUntilMs: Long = 0L,
    val speedBoostUntilMs: Long = 0L,
    val invisibleUntilMs: Long = 0L,
    val zoneImmunityUntilMs: Long = 0L,
    val revealedUntilMs: Long = 0L,
    val sageHelpUsed: Boolean = false,
    val specialChargeReady: Boolean = false,
    val eliminations: Int = 0,
    val correctAnswers: Int = 0,
    val zonePhase: Int = 1,
    val zoneCenterX: Float = 700f,
    val zoneCenterY: Float = 680f,
    val zoneRadius: Float = 660f,
    val nextZoneShrinkSec: Int = 22,
    val aliveCount: Int = 10,
    val enemies: List<EnemyCombatant> = emptyList(),
    val chests: List<IslandChest> = emptyList(),
    val groundLoot: List<GroundLoot> = emptyList(),
    val mines: List<LandMine> = emptyList(),
    val projectiles: List<Projectile> = emptyList(),
    val activeQuiz: ActiveQuizModal? = null,
    val bossDialogueBanner: String? = null,
    val eventToast: String? = null,
    val nassrawiSpawned: Boolean = false,
    val suddenDeathTriggered: Boolean = false,
    val meleeSlashUntilMs: Long = 0L,
    val currentTimeMs: Long = 0L,
    // Two Hammers Fusion Ritual & Showdown Arena
    val hasThorsHammer: Boolean = false,
    val hasNetheriteBreaker: Boolean = false,
    val isFusionActive: Boolean = false,
    val hasCompletedFusion: Boolean = false,
    val fusionRemainingSec: Int = 0,
    val fusionTotalSec: Int = 35,
    val fusionShieldMode: FusionShieldMode = FusionShieldMode.NONE,
    val fusionShieldUntilMs: Long = 0L,
    val skySplitUntilMs: Long = 0L,
    val showdownArenaActive: Boolean = false,
    val nearestTargetId: String? = null,
    val nearbyInteractLabel: String? = null,
    val performanceLiteMode: Boolean = false
)

package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CurriculumBank
import com.example.data.GameCatalog
import com.example.model.AcademicSubject
import com.example.model.AcademicTerm
import com.example.model.CharacterId
import com.example.model.FusionShieldMode
import com.example.model.HonorAward
import com.example.model.PlayerProfile
import com.example.model.PowerCardType
import com.example.model.QuizDifficulty
import com.example.model.QuizTriggerType
import com.example.model.WeaponCategory
import com.example.model.WeaponRarity
import com.example.model.WeaponSpec
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class BattleViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(BattleUiState())
    val uiState: StateFlow<BattleUiState> = _uiState.asStateFlow()

    private var allowedSubjects: List<AcademicSubject> = listOf(AcademicSubject.SCIENCE)
    private var selectedTerm: AcademicTerm = AcademicTerm.TERM_1
    private val askedQuestionIds = mutableSetOf<String>()

    private var moveVectorX = 0f
    private var moveVectorY = 0f
    private var isFiring = false
    private var lastPlayerShotMs = 0L
    private var lastFusionQuizMs = 0L
    private var gameLoopJob: Job? = null
    private var quizTimerJob: Job? = null
    private var toastClearJob: Job? = null

    fun startMatch(
        profile: PlayerProfile,
        subjects: List<AcademicSubject>,
        term: AcademicTerm,
        roomPlayerNames: List<String> = emptyList()
    ) {
        gameLoopJob?.cancel()
        quizTimerJob?.cancel()
        askedQuestionIds.clear()
        allowedSubjects = subjects
            .filter { it == AcademicSubject.SCIENCE }
            .ifEmpty { listOf(AcademicSubject.SCIENCE) }
        selectedTerm = term

        val charId = CharacterId.fromId(profile.selectedCharacterId)
        val startShield = if (charId == CharacterId.GUARDIAN) 45 else 15
        val now = System.currentTimeMillis()
        lastFusionQuizMs = now

        val enemyNames = (roomPlayerNames.filter { it != profile.displayName } + listOf(
            "صقر الشمال", "نمر الجنوب", "عاشق الموج", "برق القلعة",
            "فارس العلم", "ذئب الجزيرة", "سهم المعرفة", "قائد الفرسان", "حارس القاع"
        )).distinct().take(9)

        val spawnCoords = listOf(
            240f to 620f, 310f to 840f, 1140f to 620f, 1120f to 830f,
            520f to 580f, 880f to 580f, 540f to 850f, 860f to 850f, 450f to 1160f
        )

        val rivalEnemies = enemyNames.mapIndexed { idx, name ->
            val (ex, ey) = spawnCoords[idx % spawnCoords.size]
            val rivalWeapon = when (idx % 4) {
                0 -> GameCatalog.specFor(WeaponCategory.SWORD, WeaponRarity.COMMON)
                1 -> GameCatalog.specFor(WeaponCategory.GOLD_MG, WeaponRarity.RARE)
                2 -> GameCatalog.specFor(WeaponCategory.SPEAR, WeaponRarity.COMMON)
                else -> GameCatalog.specFor(WeaponCategory.SHOTGUN, WeaponRarity.RARE)
            }
            EnemyCombatant(
                id = "rival_$idx",
                name = name,
                characterId = CharacterId.entries[idx % CharacterId.entries.size],
                x = ex,
                y = ey,
                hp = 90,
                maxHp = 90,
                shield = if (idx % 3 == 0) 20 else 0,
                weapon = rivalWeapon,
                moveAngle = Random.nextFloat() * 6.28f
            )
        }

        // Boss KAOS: Void Entity wearing shiny metallic Netherite Armor at North Citadel (القلعة الهلالية)
        val kaosVoidBoss = EnemyCombatant(
            id = "boss_kaos_void",
            name = "البوس كايوس (الفراغ)",
            characterId = CharacterId.SHADOW,
            x = 700f,
            y = 215f,
            hp = 280,
            maxHp = 280,
            shield = 90,
            weapon = GameCatalog.specFor(WeaponCategory.NETHERITE_BREAKER),
            isBoss = true,
            isHilalBoss = true
        )

        val chests = listOf(
            IslandChest("chest_1", 560f, 1100f, isGolden = false, previewRarity = WeaponRarity.RARE),
            IslandChest("chest_2", 840f, 1120f, isGolden = true, previewRarity = WeaponRarity.LEGENDARY),
            IslandChest("chest_3", 230f, 700f, isGolden = true, previewRarity = WeaponRarity.INFINITY),
            IslandChest("chest_4", 320f, 540f, isGolden = false, previewRarity = WeaponRarity.EPIC),
            IslandChest("chest_5", 1160f, 690f, isGolden = true, previewRarity = WeaponRarity.LEGENDARY),
            IslandChest("chest_6", 1070f, 870f, isGolden = false, previewRarity = WeaponRarity.RARE),
            IslandChest("chest_7", 560f, 690f, isGolden = false, previewRarity = WeaponRarity.EPIC),
            IslandChest("chest_8", 850f, 690f, isGolden = true, previewRarity = WeaponRarity.INFINITY),
            IslandChest("chest_9", 520f, 270f, isGolden = false, previewRarity = WeaponRarity.LEGENDARY),
            IslandChest("chest_10", 880f, 270f, isGolden = true, previewRarity = WeaponRarity.INFINITY)
        )

        // Central Pedestal: Thor's Hammer (2+ Wins to lift)
        val initialLoot = listOf(
            GroundLoot(
                id = "loot_thor_hammer",
                x = 700f,
                y = 700f,
                weapon = GameCatalog.specFor(WeaponCategory.THORS_HAMMER),
                isThorsHammer = true
            ),
            GroundLoot(
                id = "loot_mines_bridge",
                x = 700f,
                y = 970f,
                weapon = GameCatalog.specFor(WeaponCategory.MINES, WeaponRarity.RARE)
            )
        )

        _uiState.value = BattleUiState(
            matchStarted = true,
            playerName = profile.displayName,
            characterId = charId,
            totalWinsBeforeMatch = profile.totalWins,
            hasNevesSkin = profile.nevesSkinUnlocked,
            shield = startShield,
            spawnShieldUntilMs = now + 10_000L,
            equippedWeapon = GameCatalog.specFor(WeaponCategory.SWORD, WeaponRarity.COMMON),
            secondaryWeapon = GameCatalog.specFor(WeaponCategory.SPEAR, WeaponRarity.COMMON),
            cards = listOf(PowerCardType.DELETE_TWO, PowerCardType.DOUBLE_REWARD),
            enemies = rivalEnemies + kaosVoidBoss,
            chests = chests,
            groundLoot = initialLoot,
            aliveCount = rivalEnemies.size + 1,
            currentTimeMs = now,
            eventToast = "تم تفعيل درع حماية البداية (10 ثوانٍ)! اجمع المطرقتين أو اهزم البوس كايوس!"
        )

        startLoop()
    }

    fun togglePerformanceMode() {
        _uiState.update { it.copy(performanceLiteMode = !it.performanceLiteMode) }
        val lite = _uiState.value.performanceLiteMode
        showToast(if (lite) "تم تفعيل وضع الأداء الخفيف لفريمات مستقرة" else "تم تفعيل الجودة ثلاثية الأبعاد الكاملة")
    }

    fun setMovement(dx: Float, dy: Float) {
        moveVectorX = dx.coerceIn(-1f, 1f)
        moveVectorY = dy.coerceIn(-1f, 1f)
        if (hypot(moveVectorX, moveVectorY) > 0.15f) {
            _uiState.update { it.copy(aimAngle = atan2(moveVectorY, moveVectorX)) }
        }
    }

    fun setFiring(firing: Boolean) {
        isFiring = firing
        if (firing) {
            performAttack()
        }
    }

    fun swapWeapons() {
        _uiState.update { state ->
            if (state.hasCompletedFusion) return@update state
            val sec = state.secondaryWeapon ?: return@update state
            state.copy(
                equippedWeapon = sec,
                secondaryWeapon = state.equippedWeapon
            )
        }
        if (!_uiState.value.hasCompletedFusion) {
            showToast("تم التبديل إلى ${_uiState.value.equippedWeapon.category.arabicName}")
        } else {
            showToast("أنت تقاتل بالمطرقتين المندمجتين فقط بعد شق السماء!")
        }
    }

    fun triggerInteract() {
        val state = _uiState.value
        if (state.activeQuiz != null || state.matchEnded) return

        val nearChest = state.chests
            .filter { !it.isOpened && hypot(it.x - state.playerX, it.y - state.playerY) < 82f }
            .minByOrNull { hypot(it.x - state.playerX, it.y - state.playerY) }

        if (nearChest != null) {
            if (nearChest.isGolden) {
                openQuizModal(
                    triggerType = QuizTriggerType.GOLDEN_CHEST,
                    difficulty = QuizDifficulty.HARD,
                    chestId = nearChest.id
                )
            } else {
                openQuizModal(
                    triggerType = QuizTriggerType.CHEST_LOOT,
                    difficulty = QuizDifficulty.MEDIUM,
                    chestId = nearChest.id
                )
            }
            return
        }

        val nearLoot = state.groundLoot
            .filter { hypot(it.x - state.playerX, it.y - state.playerY) < 82f }
            .minByOrNull { hypot(it.x - state.playerX, it.y - state.playerY) }

        if (nearLoot != null) {
            pickupGroundLoot(nearLoot)
        } else {
            showToast("اقترب من صندوق أو إحدى المطرقتين للتفاعل")
        }
    }

    private fun pickupGroundLoot(loot: GroundLoot) {
        val state = _uiState.value
        if (loot.isThorsHammer && state.totalWinsBeforeMatch < 2L) {
            showToast("مطرقة ثور مغروسة في الساحة! تُفتح بعد تحقيق فوزين (2 Wins) فأكثر")
            return
        }

        if (state.hasCompletedFusion && !loot.isThorsHammer && !loot.isNetheriteBreaker) {
            showToast("تم حذف باقي الأسلحة بعد شق السماء — تقاتل بالمطرقتين المندمجتين فقط!")
            return
        }

        val picked = loot.weapon
        val gotThor = state.hasThorsHammer || loot.isThorsHammer || picked.category == WeaponCategory.THORS_HAMMER
        val gotNetherite = state.hasNetheriteBreaker || loot.isNetheriteBreaker || picked.category == WeaponCategory.NETHERITE_BREAKER

        val currentEquipped = state.equippedWeapon
        val canReplacePrimary = currentEquipped.rarity != WeaponRarity.INFINITY ||
            picked.rarity == WeaponRarity.INFINITY ||
            picked.rarity == WeaponRarity.MYTHIC_BOSS

        _uiState.update { s ->
            val remainingLoot = s.groundLoot.filterNot { it.id == loot.id }
            if (canReplacePrimary) {
                s.copy(
                    equippedWeapon = picked,
                    secondaryWeapon = currentEquipped,
                    groundLoot = remainingLoot,
                    hasThorsHammer = gotThor,
                    hasNetheriteBreaker = gotNetherite
                )
            } else {
                s.copy(
                    secondaryWeapon = picked,
                    groundLoot = remainingLoot,
                    hasThorsHammer = gotThor,
                    hasNetheriteBreaker = gotNetherite
                )
            }
        }
        showToast("حصلت على ${picked.category.arabicName}!")
        checkAndStartTwoHammersFusion()
    }

    private fun checkAndStartTwoHammersFusion() {
        val state = _uiState.value
        if (state.hasThorsHammer && state.hasNetheriteBreaker &&
            !state.isFusionActive && !state.hasCompletedFusion
        ) {
            val now = System.currentTimeMillis()
            lastFusionQuizMs = now
            _uiState.update {
                it.copy(
                    isFusionActive = true,
                    fusionTotalSec = 35,
                    fusionRemainingSec = 35,
                    fusionShieldMode = FusionShieldMode.NONE,
                    fusionShieldUntilMs = 0L,
                    bossDialogueBanner = "بدأت طقوس دمج المطرقتين (35ث)! أجب لتسريع الدمج وتفعيل الدرع!"
                )
            }
            showToast("جمعت مطرقة ثور + مطرقة كسر النذرايت! بدأ الدمج!")
            openQuizModal(QuizTriggerType.FUSION_RITUAL, QuizDifficulty.MEDIUM)
        }
    }

    fun usePowerCard(card: PowerCardType) {
        val state = _uiState.value
        if (card !in state.cards || state.matchEnded) return

        when (card) {
            PowerCardType.DELETE_TWO -> {
                val quiz = state.activeQuiz
                if (quiz == null) {
                    showToast("استخدم بطاقة حذف إجابتين أثناء ظهور السؤال!")
                    return
                }
                val wrongIndices = quiz.question.options.indices
                    .filter {
                        it != quiz.question.correctIndex &&
                            it != quiz.question.nearCorrectIndex &&
                            it !in quiz.eliminatedOptionIndices
                    }
                    .shuffled()
                    .take(2)
                _uiState.update { s ->
                    s.copy(
                        cards = removeFirstCard(s.cards, card),
                        activeQuiz = s.activeQuiz?.copy(
                            eliminatedOptionIndices = s.activeQuiz.eliminatedOptionIndices + wrongIndices
                        )
                    )
                }
                showToast("تم حذف خيارين خاطئين!")
            }

            PowerCardType.FREEZE_ENEMY -> {
                val nearest = state.enemies
                    .filter { it.isAlive }
                    .minByOrNull { hypot(it.x - state.playerX, it.y - state.playerY) }
                if (nearest == null || hypot(nearest.x - state.playerX, nearest.y - state.playerY) > 440f) {
                    showToast("لا يوجد خصم قريب لتجميده")
                    return
                }
                val freezeEnd = System.currentTimeMillis() + 4500L
                _uiState.update { s ->
                    s.copy(
                        cards = removeFirstCard(s.cards, card),
                        enemies = s.enemies.map {
                            if (it.id == nearest.id) it.copy(frozenUntilMs = freezeEnd) else it
                        }
                    )
                }
                showToast("تم تجميد ${nearest.name}!")
            }

            PowerCardType.DOUBLE_REWARD -> {
                _uiState.update { s ->
                    s.copy(
                        cards = removeFirstCard(s.cards, card),
                        doubleNextReward = true
                    )
                }
                showToast("مكافأة السؤال التالي مضاعفة 2x!")
            }
        }
    }

    fun useSageSkill() {
        val state = _uiState.value
        if (state.characterId != CharacterId.SAGE || state.sageHelpUsed || state.matchEnded) return
        val activeQuiz = state.activeQuiz
        if (activeQuiz != null) {
            _uiState.update { it.copy(sageHelpUsed = true) }
            answerQuiz(activeQuiz.question.correctIndex)
            showToast("فزعة الحكيم حلّت السؤال عنك تلقائياً!")
        } else {
            _uiState.update {
                it.copy(
                    sageHelpUsed = true,
                    shield = (it.shield + 50).coerceAtMost(it.maxShield)
                )
            }
            showToast("فزعة الحكيم: +50 درع طاقة فوري!")
        }
    }

    fun answerQuiz(optionIndex: Int) {
        val quiz = _uiState.value.activeQuiz ?: return
        quizTimerJob?.cancel()
        val now = System.currentTimeMillis()
        when {
            optionIndex == quiz.question.correctIndex -> handleCorrectQuiz(quiz, now)
            optionIndex == quiz.question.nearCorrectIndex -> handleHalfCorrectQuiz(quiz, now)
            else -> handleWrongQuiz(quiz, now)
        }
    }

    private fun handleCorrectQuiz(quiz: ActiveQuizModal, now: Long) {
        val state = _uiState.value
        val multiplier = if (state.doubleNextReward) 2 else 1
        val newStreak = state.answerStreak + 1

        val shieldGain = (if (state.characterId == CharacterId.GUARDIAN) 35 else 25) * multiplier
        val hpGain = (if (state.characterId == CharacterId.FALCON) 25 else 15) * multiplier

        var hyperFocusUntil = state.hyperFocusUntilMs
        if (newStreak >= 3) hyperFocusUntil = now + 12000L

        val invisibleUntil = if (state.characterId == CharacterId.SHADOW) now + 4000L else state.invisibleUntilMs
        val zoneImmunityUntil = if (quiz.triggerType == QuizTriggerType.KNOWLEDGE_ZONE) now + 15000L else state.zoneImmunityUntilMs

        var unlockedNeves = false
        var newLootWeapon: WeaponSpec? = null
        var newCard: PowerCardType? = null
        var gotNetheriteFromChest = false

        if (quiz.triggerType == QuizTriggerType.GOLDEN_CHEST || quiz.triggerType == QuizTriggerType.CHEST_LOOT) {
            val isGolden = quiz.triggerType == QuizTriggerType.GOLDEN_CHEST
            val roll = Random.nextFloat()
            newLootWeapon = when {
                isGolden && roll < 0.42f -> {
                    gotNetheriteFromChest = true
                    GameCatalog.specFor(WeaponCategory.NETHERITE_BREAKER)
                }
                isGolden && roll < 0.72f -> GameCatalog.specFor(WeaponCategory.INFINITY_SNIPER)
                isGolden -> GameCatalog.specFor(WeaponCategory.INFINITY_STRIKER)
                roll < 0.25f -> {
                    gotNetheriteFromChest = true
                    GameCatalog.specFor(WeaponCategory.NETHERITE_BREAKER)
                }
                roll < 0.48f -> GameCatalog.specFor(WeaponCategory.GOLD_MG, WeaponRarity.EPIC)
                roll < 0.75f -> GameCatalog.specFor(WeaponCategory.SHOTGUN, WeaponRarity.LEGENDARY)
                else -> GameCatalog.specFor(WeaponCategory.HAMMER, WeaponRarity.EPIC)
            }
            newCard = PowerCardType.entries.random()

            val nevesChance = if (isGolden) 0.25f else 0.10f
            if (!state.hasNevesSkin && Random.nextFloat() < nevesChance) {
                unlockedNeves = true
            }
        } else if (quiz.triggerType == QuizTriggerType.SUDDEN_DEATH) {
            newLootWeapon = GameCatalog.specFor(WeaponCategory.INFINITY_SNIPER)
        }

        // Fusion Ritual progress & Full Immunity Shield (0% Damage!)
        val isFusing = state.isFusionActive
        val newFusionSec = if (isFusing) (state.fusionRemainingSec - 10).coerceAtLeast(0) else state.fusionRemainingSec
        val newFusionShieldMode = if (isFusing) FusionShieldMode.FULL_IMMUNITY else state.fusionShieldMode
        val newFusionShieldUntil = if (isFusing) now + 11_000L else state.fusionShieldUntilMs

        _uiState.update { s ->
            val updatedChests = if (quiz.chestId != null) {
                s.chests.map { if (it.id == quiz.chestId) it.copy(isOpened = true) else it }
            } else s.chests

            val currentPrimary = s.equippedWeapon
            val allowWeaponChange = !s.hasCompletedFusion && newLootWeapon != null
            val shouldSwapPrimary = allowWeaponChange && (
                currentPrimary.rarity != WeaponRarity.INFINITY ||
                    newLootWeapon!!.rarity == WeaponRarity.INFINITY ||
                    newLootWeapon.rarity == WeaponRarity.MYTHIC_BOSS
                )

            val updatedPrimary = if (shouldSwapPrimary && newLootWeapon != null) newLootWeapon else currentPrimary
            val updatedSecondary = if (allowWeaponChange && !shouldSwapPrimary && newLootWeapon != null) newLootWeapon else s.secondaryWeapon

            s.copy(
                activeQuiz = null,
                chests = updatedChests,
                hp = (s.hp + hpGain).coerceAtMost(s.maxHp),
                shield = (s.shield + shieldGain).coerceAtMost(s.maxShield),
                doubleNextReward = false,
                answerStreak = if (newStreak >= 3) 0 else newStreak,
                hyperFocusUntilMs = hyperFocusUntil,
                speedBoostUntilMs = now + 6000L * multiplier,
                invisibleUntilMs = invisibleUntil,
                zoneImmunityUntilMs = zoneImmunityUntil,
                specialChargeReady = true,
                correctAnswers = s.correctAnswers + 1,
                equippedWeapon = updatedPrimary,
                secondaryWeapon = updatedSecondary,
                cards = if (newCard != null && s.cards.size < 4) s.cards + newCard else s.cards,
                hasNevesSkin = s.hasNevesSkin || unlockedNeves,
                unlockedNevesJustNow = s.unlockedNevesJustNow || unlockedNeves,
                hasNetheriteBreaker = s.hasNetheriteBreaker || gotNetheriteFromChest,
                fusionRemainingSec = newFusionSec,
                fusionShieldMode = newFusionShieldMode,
                fusionShieldUntilMs = newFusionShieldUntil
            )
        }

        val toast = when {
            isFusing -> "إجابة صحيحة! -10 ثوانٍ من الدمج + درع حماية كامل (0% ضرر)!"
            gotNetheriteFromChest -> "حصلت على مطرقة كسر النذرايت من الصندوق!"
            unlockedNeves -> "حظ أسطوري! حصلت على سكن نيفيز الذهبي!"
            newStreak >= 3 -> "التركيز الخارق مفعّل! +سرعة وتوهّج!"
            quiz.triggerType == QuizTriggerType.KNOWLEDGE_ZONE -> "إجابة صحيحة! درع الزون لمدة 15 ثانية!"
            newLootWeapon != null -> "إجابة صحيحة! حصلت على ${newLootWeapon.category.arabicName}!"
            else -> "إجابة صحيحة! +$shieldGain درع و +$hpGain طاقة"
        }
        showToast(toast)

        if (isFusing && newFusionSec <= 0) {
            triggerSkySplitClimax()
        } else {
            checkAndStartTwoHammersFusion()
        }
    }

    private fun handleHalfCorrectQuiz(quiz: ActiveQuizModal, now: Long) {
        val state = _uiState.value
        val isFusing = state.isFusionActive
        val newFusionSec = if (isFusing) (state.fusionRemainingSec - 5).coerceAtLeast(0) else state.fusionRemainingSec
        val newFusionShieldMode = if (isFusing) FusionShieldMode.HALF_REDUCTION else state.fusionShieldMode
        val newFusionShieldUntil = if (isFusing) now + 10_000L else state.fusionShieldUntilMs

        _uiState.update { s ->
            val updatedChests = if (quiz.chestId != null) {
                s.chests.map { if (it.id == quiz.chestId) it.copy(isOpened = true) else it }
            } else s.chests

            s.copy(
                activeQuiz = null,
                chests = updatedChests,
                hp = (s.hp + 8).coerceAtMost(s.maxHp),
                shield = (s.shield + 12).coerceAtMost(s.maxShield),
                doubleNextReward = false,
                zoneImmunityUntilMs = if (quiz.triggerType == QuizTriggerType.KNOWLEDGE_ZONE) now + 8000L else s.zoneImmunityUntilMs,
                correctAnswers = s.correctAnswers + 1,
                fusionRemainingSec = newFusionSec,
                fusionShieldMode = newFusionShieldMode,
                fusionShieldUntilMs = newFusionShieldUntil
            )
        }

        val toast = if (isFusing) {
            "إجابة قريبة (نصف صح)! تسريع الدمج -5ث + درع يقلل الضرر 50%!"
        } else {
            "إجابة قريبة (نصف صح)! +12 درع و +8 طاقة"
        }
        showToast(toast)

        if (isFusing && newFusionSec <= 0) {
            triggerSkySplitClimax()
        }
    }

    private fun handleWrongQuiz(quiz: ActiveQuizModal, now: Long) {
        val state = _uiState.value
        val isFusing = state.isFusionActive
        val delayedFusionSec = if (isFusing) (state.fusionRemainingSec + 5).coerceAtMost(45) else state.fusionRemainingSec

        _uiState.update { s ->
            val updatedChests = if (quiz.chestId != null && quiz.triggerType == QuizTriggerType.CHEST_LOOT) {
                s.chests.map { if (it.id == quiz.chestId) it.copy(isOpened = true) else it }
            } else s.chests

            s.copy(
                activeQuiz = null,
                chests = updatedChests,
                answerStreak = 0,
                doubleNextReward = false,
                revealedUntilMs = if (quiz.triggerType == QuizTriggerType.KNOWLEDGE_ZONE) now + 5000L else s.revealedUntilMs,
                fusionRemainingSec = delayedFusionSec,
                fusionShieldMode = FusionShieldMode.NONE,
                fusionShieldUntilMs = 0L
            )
        }
        val msg = when {
            isFusing -> "أخطأت! تأخّر الدمج +5 ثوانٍ وبقيت بدون درع حماية!"
            quiz.triggerType == QuizTriggerType.KNOWLEDGE_ZONE -> "إجابة خاطئة! تم كشف موقعك لـ 5 ثوانٍ!"
            else -> "إجابة خاطئة — حاول مرة أخرى!"
        }
        showToast(msg)
    }

    /**
     * Climax when Two-Hammers Fusion completes:
     * Sky splits with lightning & thunder, all other weapons are deleted,
     * player equips Dual Fused Hammers exclusively, and lightning strikes everyone except 1 challenger!
     */
    private fun triggerSkySplitClimax() {
        val now = System.currentTimeMillis()
        val state = _uiState.value
        if (state.hasCompletedFusion || state.matchEnded) return

        val aliveEnemies = state.enemies.filter { it.isAlive }
        // Keep ONE final challenger for the Showdown Arena duel
        val finalChallenger = aliveEnemies.maxByOrNull { it.hp + (if (it.isBoss) 50 else 0) }
        var lightningKills = 0
        val afterLightningEnemies = state.enemies.map { e ->
            if (!e.isAlive) e
            else if (finalChallenger != null && e.id == finalChallenger.id) {
                e.copy(
                    x = 700f,
                    y = 605f,
                    hp = e.hp.coerceAtMost(180).coerceAtLeast(110),
                    shield = 0
                )
            } else {
                lightningKills += 1
                e.copy(hp = 0, shield = 0, isAlive = false, id = "${e.id}_counted")
            }
        }

        val fusedWeapon = GameCatalog.specFor(WeaponCategory.FUSED_DUAL_HAMMERS)
        _uiState.update { s ->
            s.copy(
                isFusionActive = false,
                hasCompletedFusion = true,
                fusionRemainingSec = 0,
                fusionShieldMode = FusionShieldMode.NONE,
                skySplitUntilMs = now + 4800L,
                showdownArenaActive = true,
                equippedWeapon = fusedWeapon,
                secondaryWeapon = null,
                groundLoot = emptyList(),
                enemies = afterLightningEnemies,
                eliminations = s.eliminations + lightningKills,
                aliveCount = if (finalChallenger != null) 2 else 1,
                zoneCenterX = 700f,
                zoneCenterY = 700f,
                zoneRadius = 175f,
                playerX = 700f,
                playerY = 740f,
                hp = (s.hp + 35).coerceAtMost(s.maxHp),
                shield = s.maxShield,
                bossDialogueBanner = "انشقّت السماء بالبرق والرعد! تم حذف الأسلحة وتبقّى خصم واحد في ساحة الحسم!"
            )
        }
        showToast("اكتمل دمج المطرقتين! الصاعقة أصابت الجميع إلا خصماً واحداً!")

        if (finalChallenger == null) {
            finishMatch(victory = true, defeatedNassrawi = true)
        }
    }

    private fun openQuizModal(
        triggerType: QuizTriggerType,
        difficulty: QuizDifficulty,
        chestId: String? = null
    ) {
        if (_uiState.value.activeQuiz != null) return
        val question = CurriculumBank.pickQuestion(
            allowedSubjects = allowedSubjects,
            term = selectedTerm,
            preferredDifficulty = difficulty,
            recentlyAskedIds = askedQuestionIds,
            preferEasy = true
        )
        askedQuestionIds.add(question.id)
        if (askedQuestionIds.size > 30) askedQuestionIds.clear()

        val baseSec = when (triggerType) {
            QuizTriggerType.GOLDEN_CHEST -> 12
            QuizTriggerType.FUSION_RITUAL -> 11
            else -> 14
        }
        val bonusSec = if (_uiState.value.characterId == CharacterId.INVENTOR) 3 else 0
        val totalSec = baseSec + bonusSec

        _uiState.update {
            it.copy(
                activeQuiz = ActiveQuizModal(
                    question = question,
                    triggerType = triggerType,
                    chestId = chestId,
                    remainingSeconds = totalSec,
                    totalSeconds = totalSec
                )
            )
        }

        quizTimerJob?.cancel()
        quizTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val cur = _uiState.value.activeQuiz ?: break
                if (cur.remainingSeconds <= 1) {
                    handleWrongQuiz(cur, System.currentTimeMillis())
                    break
                } else {
                    _uiState.update { s ->
                        s.copy(activeQuiz = s.activeQuiz?.copy(remainingSeconds = cur.remainingSeconds - 1))
                    }
                }
            }
        }
    }

    fun performAttack() {
        val state = _uiState.value
        if (state.matchEnded || state.activeQuiz != null) return
        val now = System.currentTimeMillis()
        val weapon = state.equippedWeapon
        val fireRateMultiplier = if (now < state.hyperFocusUntilMs) 0.72f else 1f
        if (now - lastPlayerShotMs < (weapon.cooldownMs * fireRateMultiplier).toLong()) return
        lastPlayerShotMs = now

        val dmgMultiplier = if (state.specialChargeReady) 1.35f else 1f
        val finalDamage = (weapon.damage * dmgMultiplier).toInt()
        if (state.specialChargeReady) {
            _uiState.update { it.copy(specialChargeReady = false) }
        }

        val nearestTarget = state.enemies
            .filter { it.isAlive }
            .minByOrNull { hypot(it.x - state.playerX, it.y - state.playerY) }
        val shotAngle = if (nearestTarget != null &&
            hypot(nearestTarget.x - state.playerX, nearestTarget.y - state.playerY) <= weapon.range + 85f
        ) {
            atan2(nearestTarget.y - state.playerY, nearestTarget.x - state.playerX)
        } else {
            state.aimAngle
        }

        if (weapon.category.isTrap) {
            val mine = LandMine(
                id = "mine_${now}_${Random.nextInt(999)}",
                x = state.playerX + cos(shotAngle) * 24f,
                y = state.playerY + sin(shotAngle) * 24f,
                ownerId = "player",
                damage = finalDamage
            )
            _uiState.update { it.copy(mines = (it.mines + mine).takeLast(8)) }
            showToast("تم زرع لغم أرضي!")
            return
        }

        if (weapon.category.isMelee) {
            val isNetheriteBreaker = weapon.category == WeaponCategory.NETHERITE_BREAKER ||
                weapon.category == WeaponCategory.FUSED_DUAL_HAMMERS
            _uiState.update { s ->
                val hitEnemies = s.enemies.map { enemy ->
                    if (!enemy.isAlive) enemy
                    else {
                        val dist = hypot(enemy.x - s.playerX, enemy.y - s.playerY)
                        if (dist <= weapon.range + 12f) {
                            val vsKaosBonus = if (isNetheriteBreaker && enemy.isHilalBoss) (finalDamage * 1.55f).toInt() else finalDamage
                            applyDamageToEnemy(enemy, vsKaosBonus, isMindas = false)
                        } else enemy
                    }
                }
                s.copy(
                    aimAngle = shotAngle,
                    meleeSlashUntilMs = now + 240L,
                    enemies = hitEnemies
                )
            }
            processEnemyDeaths()
            return
        }

        val isMindas = weapon.category == WeaponCategory.MINDAS
        val pellets = weapon.pellets.coerceAtLeast(1)
        val spreadTotal = if (pellets > 1) 0.44f else 0f
        val newBullets = (0 until pellets).map { i ->
            val offset = if (pellets == 1) 0f else (-spreadTotal / 2f) + (spreadTotal * i / (pellets - 1))
            val a = shotAngle + offset
            Projectile(
                id = "p_${now}_${i}_${Random.nextInt(9999)}",
                x = state.playerX + cos(a) * 22f,
                y = state.playerY + sin(a) * 22f,
                vx = cos(a) * weapon.projectileSpeed,
                vy = sin(a) * weapon.projectileSpeed,
                ownerId = "player",
                damage = finalDamage,
                isGold = state.hasNevesSkin || weapon.category == WeaponCategory.GOLD_MG,
                isMindas = isMindas,
                maxRange = weapon.range
            )
        }
        _uiState.update {
            it.copy(
                aimAngle = shotAngle,
                projectiles = it.projectiles + newBullets
            )
        }
    }

    private fun applyPlayerDamage(
        rawDmg: Int,
        now: Long,
        curHp: Int,
        curShield: Int,
        spawnShieldUntil: Long,
        fusionActive: Boolean,
        fusionShieldMode: FusionShieldMode,
        fusionShieldUntil: Long
    ): Pair<Int, Int> {
        if (now < spawnShieldUntil) return curHp to curShield

        val reductionFactor = if (fusionActive && now < fusionShieldUntil) {
            when (fusionShieldMode) {
                FusionShieldMode.FULL_IMMUNITY -> 0f
                FusionShieldMode.HALF_REDUCTION -> 0.5f
                FusionShieldMode.NONE -> 1f
            }
        } else 1f

        val dmg = (rawDmg * reductionFactor).toInt()
        if (dmg <= 0) return curHp to curShield

        return if (curShield >= dmg) {
            curHp to (curShield - dmg)
        } else {
            val rem = dmg - curShield
            (curHp - rem).coerceAtLeast(0) to 0
        }
    }

    private fun startLoop() {
        gameLoopJob = viewModelScope.launch {
            var lastTickMs = System.currentTimeMillis()
            var zoneCountdownAccMs = 0L

            while (true) {
                delay(33L)
                val now = System.currentTimeMillis()
                val dt = ((now - lastTickMs).coerceIn(10L, 80L)) / 1000f
                lastTickMs = now

                val cur = _uiState.value
                if (cur.matchEnded) break

                if (cur.activeQuiz != null) {
                    _uiState.update { it.copy(currentTimeMs = now) }
                    continue
                }

                // 1. Update player movement
                var speed = 235f
                if (cur.characterId == CharacterId.FALCON) speed *= 1.15f
                if (now < cur.speedBoostUntilMs) speed *= 1.25f
                if (now < cur.hyperFocusUntilMs) speed *= 1.25f
                if (cur.hasCompletedFusion) speed *= 1.15f
                if (isInWater(cur.playerX, cur.playerY)) speed *= 0.72f

                val newPx = (cur.playerX + moveVectorX * speed * dt).coerceIn(60f, ARENA_SIZE - 60f)
                val newPy = (cur.playerY + moveVectorY * speed * dt).coerceIn(60f, ARENA_SIZE - 60f)

                if (isFiring) {
                    performAttack()
                }

                // 2. Fusion Ritual countdown & periodic Fusion Question
                var fusionRemSec = cur.fusionRemainingSec
                var triggerFusionQuiz = false
                if (cur.isFusionActive) {
                    if (now - lastFusionQuizMs >= 7500L) {
                        lastFusionQuizMs = now
                        triggerFusionQuiz = true
                    }
                    // Tick down 1s per elapsed second via accumulator approximation
                    if ((now / 1000L) != ((now - (dt * 1000f).toLong()) / 1000L)) {
                        fusionRemSec = (fusionRemSec - 1).coerceAtLeast(0)
                    }
                }

                // 3. Zone countdown & shrink
                zoneCountdownAccMs += (dt * 1000f).toLong()
                var zonePhase = cur.zonePhase
                var zoneRadius = cur.zoneRadius
                var nextShrinkSec = (22 - (zoneCountdownAccMs / 1000L).toInt()).coerceAtLeast(0)
                var triggerKnowledgeQuiz = false

                if (zoneCountdownAccMs >= 22000L && zonePhase < 5) {
                    zoneCountdownAccMs = 0L
                    zonePhase += 1
                    zoneRadius = (zoneRadius * 0.72f).coerceAtLeast(165f)
                    nextShrinkSec = 22
                    if (!cur.isFusionActive && !cur.showdownArenaActive) {
                        triggerKnowledgeQuiz = true
                    }
                }

                var playerHp = cur.hp
                var playerShield = cur.shield
                val distFromZone = hypot(newPx - cur.zoneCenterX, newPy - cur.zoneCenterY)
                if (distFromZone > zoneRadius && now >= cur.zoneImmunityUntilMs) {
                    if (Random.nextFloat() < dt * 1.2f) {
                        val nextPair = applyPlayerDamage(
                            3 + zonePhase, now, playerHp, playerShield,
                            cur.spawnShieldUntilMs, cur.isFusionActive, cur.fusionShieldMode, cur.fusionShieldUntilMs
                        )
                        playerHp = nextPair.first
                        playerShield = nextPair.second
                    }
                }

                // 4. Move & AI-simulate enemies (gentle balanced difficulty)
                val newEnemyProjectiles = mutableListOf<Projectile>()
                val playerInvisible = now < cur.invisibleUntilMs
                val updatedEnemies = cur.enemies.map { enemy ->
                    if (!enemy.isAlive) enemy
                    else if (now < enemy.frozenUntilMs) enemy
                    else {
                        val distToPlayer = hypot(newPx - enemy.x, newPy - enemy.y)
                        val canSeePlayer = !playerInvisible && (distToPlayer < 350f || now < cur.revealedUntilMs)
                        var angle = enemy.moveAngle
                        var ex = enemy.x
                        var ey = enemy.y

                        if (canSeePlayer) {
                            angle = atan2(newPy - enemy.y, newPx - enemy.x)
                            if (distToPlayer > if (enemy.weapon.category.isMelee) 58f else 195f) {
                                val es = if (enemy.isBoss) 90f else 125f
                                ex += cos(angle) * es * dt
                                ey += sin(angle) * es * dt
                            }
                            val enemyCd = (enemy.weapon.cooldownMs * 2.1f).toLong().coerceAtLeast(750L)
                            if (distToPlayer < enemy.weapon.range + 35f && now - enemy.lastShotMs > enemyCd) {
                                if (enemy.weapon.category.isMelee) {
                                    if (distToPlayer <= enemy.weapon.range) {
                                        val nextPair = applyPlayerDamage(
                                            (enemy.weapon.damage * 0.40f).toInt().coerceAtLeast(6),
                                            now, playerHp, playerShield,
                                            cur.spawnShieldUntilMs, cur.isFusionActive, cur.fusionShieldMode, cur.fusionShieldUntilMs
                                        )
                                        playerHp = nextPair.first
                                        playerShield = nextPair.second
                                    }
                                } else {
                                    newEnemyProjectiles.add(
                                        Projectile(
                                            id = "ep_${enemy.id}_$now",
                                            x = enemy.x + cos(angle) * 20f,
                                            y = enemy.y + sin(angle) * 20f,
                                            vx = cos(angle) * (enemy.weapon.projectileSpeed * 0.68f),
                                            vy = sin(angle) * (enemy.weapon.projectileSpeed * 0.68f),
                                            ownerId = enemy.id,
                                            damage = (enemy.weapon.damage * 0.42f).toInt().coerceAtLeast(5),
                                            isGold = false,
                                            isMindas = false,
                                            maxRange = enemy.weapon.range
                                        )
                                    )
                                }
                                return@map enemy.copy(
                                    x = ex.coerceIn(70f, ARENA_SIZE - 70f),
                                    y = ey.coerceIn(70f, ARENA_SIZE - 70f),
                                    moveAngle = angle,
                                    lastShotMs = now
                                )
                            }
                        } else {
                            val distEnemyZone = hypot(enemy.x - cur.zoneCenterX, enemy.y - cur.zoneCenterY)
                            if (distEnemyZone > zoneRadius * 0.85f) {
                                angle = atan2(cur.zoneCenterY - enemy.y, cur.zoneCenterX - enemy.x)
                            } else if (Random.nextFloat() < 0.03f) {
                                angle += Random.nextFloat() * 1.8f - 0.9f
                            }
                            val es = if (enemy.isBoss) 50f else 98f
                            ex += cos(angle) * es * dt
                            ey += sin(angle) * es * dt
                        }

                        enemy.copy(
                            x = ex.coerceIn(70f, ARENA_SIZE - 70f),
                            y = ey.coerceIn(70f, ARENA_SIZE - 70f),
                            moveAngle = angle
                        )
                    }
                }

                // 5. Advance projectiles & resolve collisions
                val remainingMines = cur.mines.toMutableList()
                val enemiesAfterMines = updatedEnemies.map { enemy ->
                    if (!enemy.isAlive) enemy
                    else {
                        val triggeredMine = remainingMines.firstOrNull {
                            it.ownerId != enemy.id && hypot(it.x - enemy.x, it.y - enemy.y) < 38f
                        }
                        if (triggeredMine != null) {
                            remainingMines.remove(triggeredMine)
                            applyDamageToEnemy(enemy, triggeredMine.damage, isMindas = false)
                        } else enemy
                    }
                }.toMutableList()

                val survivingProjectiles = mutableListOf<Projectile>()
                val allProjectiles = _uiState.value.projectiles + newEnemyProjectiles
                for (proj in allProjectiles) {
                    val nx = proj.x + proj.vx * dt
                    val ny = proj.y + proj.vy * dt
                    val stepDist = hypot(proj.vx * dt, proj.vy * dt)
                    val totalDist = proj.distanceTraveled + stepDist
                    if (nx < 0f || nx > ARENA_SIZE || ny < 0f || ny > ARENA_SIZE || totalDist > proj.maxRange) {
                        continue
                    }

                    if (proj.ownerId == "player") {
                        val hitIdx = enemiesAfterMines.indexOfFirst {
                            it.isAlive && hypot(it.x - nx, it.y - ny) < (if (it.isBoss) 38f else 26f)
                        }
                        if (hitIdx >= 0) {
                            enemiesAfterMines[hitIdx] = applyDamageToEnemy(
                                enemiesAfterMines[hitIdx],
                                proj.damage,
                                isMindas = proj.isMindas
                            )
                            continue
                        }
                    } else {
                        if (hypot(newPx - nx, newPy - ny) < 22f) {
                            val nextPair = applyPlayerDamage(
                                proj.damage, now, playerHp, playerShield,
                                cur.spawnShieldUntilMs, cur.isFusionActive, cur.fusionShieldMode, cur.fusionShieldUntilMs
                            )
                            playerHp = nextPair.first
                            playerShield = nextPair.second
                            continue
                        }
                    }

                    survivingProjectiles.add(proj.copy(x = nx, y = ny, distanceTraveled = totalDist))
                }

                // Compute helpful target lock & interact hints
                val nearestAlive = enemiesAfterMines
                    .filter { it.isAlive }
                    .minByOrNull { hypot(it.x - newPx, it.y - newPy) }
                val nearestTargetId = if (nearestAlive != null && hypot(nearestAlive.x - newPx, nearestAlive.y - newPy) <= 360f) {
                    nearestAlive.id
                } else null

                val nearChestHint = cur.chests.firstOrNull { !it.isOpened && hypot(it.x - newPx, it.y - newPy) < 82f }
                val nearLootHint = cur.groundLoot.firstOrNull { hypot(it.x - newPx, it.y - newPy) < 82f }
                val interactLabel = when {
                    nearChestHint?.isGolden == true -> "افتح الصندوق الذهبي"
                    nearChestHint != null -> "افتح الصندوق"
                    nearLootHint?.isThorsHammer == true ->
                        if (cur.totalWinsBeforeMatch >= 2L) "ارفع مطرقة ثور!" else "مطرقة ثور (فوزان+)"
                    nearLootHint?.isNetheriteBreaker == true -> "التقط مطرقة كسر النذرايت!"
                    nearLootHint != null -> "التقط ${nearLootHint.weapon.category.arabicName}"
                    else -> null
                }

                val activeFusionShieldMode = if (cur.isFusionActive && now < cur.fusionShieldUntilMs) {
                    cur.fusionShieldMode
                } else FusionShieldMode.NONE

                _uiState.update { s ->
                    s.copy(
                        playerX = newPx,
                        playerY = newPy,
                        hp = playerHp,
                        shield = playerShield,
                        zonePhase = zonePhase,
                        zoneRadius = zoneRadius,
                        nextZoneShrinkSec = nextShrinkSec,
                        enemies = enemiesAfterMines,
                        mines = remainingMines,
                        projectiles = survivingProjectiles,
                        currentTimeMs = now,
                        fusionRemainingSec = fusionRemSec,
                        fusionShieldMode = activeFusionShieldMode,
                        nearestTargetId = nearestTargetId,
                        nearbyInteractLabel = interactLabel
                    )
                }

                processEnemyDeaths()

                if (playerHp <= 0) {
                    if (_uiState.value.isFusionActive) {
                        _uiState.update { it.copy(isFusionActive = false, fusionShieldMode = FusionShieldMode.NONE) }
                        showToast("سقطت أثناء الدمج — انتهى الدمج!")
                    }
                    finishMatch(victory = false)
                    break
                }

                if (_uiState.value.isFusionActive && fusionRemSec <= 0) {
                    triggerSkySplitClimax()
                } else if (triggerFusionQuiz && !_uiState.value.matchEnded && _uiState.value.activeQuiz == null) {
                    openQuizModal(QuizTriggerType.FUSION_RITUAL, QuizDifficulty.MEDIUM)
                } else if (triggerKnowledgeQuiz && !_uiState.value.matchEnded && _uiState.value.activeQuiz == null) {
                    openQuizModal(QuizTriggerType.KNOWLEDGE_ZONE, QuizDifficulty.MEDIUM)
                }
            }
        }
    }

    private fun applyDamageToEnemy(
        enemy: EnemyCombatant,
        damage: Int,
        isMindas: Boolean
    ): EnemyCombatant {
        val effectiveDmg = when {
            isMindas && enemy.isNassrawiBoss -> 155
            isMindas && !enemy.isBoss -> enemy.hp + enemy.shield + 50
            isMindas && enemy.isHilalBoss -> 170
            else -> damage
        }

        val afterShield = if (enemy.shield >= effectiveDmg) {
            enemy.copy(shield = enemy.shield - effectiveDmg)
        } else {
            val rem = effectiveDmg - enemy.shield
            enemy.copy(shield = 0, hp = (enemy.hp - rem).coerceAtLeast(0))
        }
        return if (afterShield.hp <= 0) afterShield.copy(isAlive = false) else afterShield
    }

    private fun processEnemyDeaths() {
        val state = _uiState.value
        val aliveNonBoss = state.enemies.count { it.isAlive && !it.isBoss } + 1
        val aliveAll = state.enemies.count { it.isAlive } + 1

        val kaosBoss = state.enemies.firstOrNull { it.isHilalBoss }
        var newGroundLoot = state.groundLoot
        var bossBanner = state.bossDialogueBanner
        var newEnemies = state.enemies
        var nassrawiSpawned = state.nassrawiSpawned
        var suddenDeathTriggered = state.suddenDeathTriggered
        var defeatedNassrawi = false

        if (kaosBoss != null && !kaosBoss.isAlive && kaosBoss.id != "boss_kaos_processed") {
            newEnemies = newEnemies.map {
                if (it.id == kaosBoss.id) it.copy(id = "boss_kaos_processed") else it
            }
            newGroundLoot = newGroundLoot + GroundLoot(
                id = "loot_netherite_breaker_boss",
                x = kaosBoss.x,
                y = kaosBoss.y,
                weapon = GameCatalog.specFor(WeaponCategory.NETHERITE_BREAKER),
                isNetheriteBreaker = true
            )
            bossBanner = "سقط البوس كايوس (درع النذرايت)! التقط مطرقة كسر النذرايت!"
        }

        val nassrawiBoss = newEnemies.firstOrNull { it.isNassrawiBoss }
        if (nassrawiBoss != null && !nassrawiBoss.isAlive && nassrawiBoss.id != "boss_nassrawi_processed") {
            newEnemies = newEnemies.map {
                if (it.id == nassrawiBoss.id) it.copy(id = "boss_nassrawi_processed") else it
            }
            defeatedNassrawi = true
            bossBanner = "سقط الزعيم الآلي في ساحة الحسم!"
            if (!state.hasCompletedFusion) {
                newGroundLoot = newGroundLoot + GroundLoot(
                    id = "loot_nassrawi_trophy",
                    x = nassrawiBoss.x,
                    y = nassrawiBoss.y,
                    weapon = GameCatalog.specFor(WeaponCategory.INFINITY_SNIPER)
                )
            }
        }

        var elimDelta = 0
        newEnemies = newEnemies.map { e ->
            if (!e.isAlive && !e.id.endsWith("_counted") && !e.id.endsWith("_processed")) {
                elimDelta += 1
                e.copy(id = "${e.id}_counted")
            } else if (!e.isAlive && e.id.endsWith("_processed") && !e.id.endsWith("_counted")) {
                elimDelta += 1
                e.copy(id = "${e.id}_counted")
            } else e
        }

        // Mid-match Mech Boss / Showdown Convergence
        if (!nassrawiSpawned && aliveNonBoss <= 5) {
            nassrawiSpawned = true
            val supremeBoss = EnemyCombatant(
                id = "boss_nassrawi_supreme",
                name = "الزعيم الآلي الأعظم",
                characterId = CharacterId.FALCON,
                x = 700f,
                y = 620f,
                hp = 260,
                maxHp = 260,
                shield = 0,
                weapon = GameCatalog.specFor(WeaponCategory.GOLD_MG, WeaponRarity.LEGENDARY),
                isBoss = true,
                isNassrawiBoss = true
            )
            newEnemies = newEnemies + supremeBoss
            bossBanner = "نزل الزعيم الآلي الأعظم وسط الساحة — اقترب موعد ساحة الحسم!"
        }

        var triggerSuddenDeathQuiz = false
        var showdownActive = state.showdownArenaActive
        if (!suddenDeathTriggered && aliveAll == 2 && state.activeQuiz == null) {
            suddenDeathTriggered = true
            showdownActive = true
            if (!state.hasCompletedFusion) {
                triggerSuddenDeathQuiz = true
            }
        }

        _uiState.update { s ->
            s.copy(
                enemies = newEnemies,
                groundLoot = newGroundLoot,
                eliminations = s.eliminations + elimDelta,
                aliveCount = aliveAll,
                nassrawiSpawned = nassrawiSpawned,
                suddenDeathTriggered = suddenDeathTriggered,
                showdownArenaActive = showdownActive,
                zoneCenterX = if (showdownActive) 700f else s.zoneCenterX,
                zoneCenterY = if (showdownActive) 700f else s.zoneCenterY,
                zoneRadius = if (showdownActive) s.zoneRadius.coerceAtMost(195f) else s.zoneRadius,
                bossDialogueBanner = bossBanner
            )
        }

        if (aliveAll <= 1 && !_uiState.value.matchEnded) {
            finishMatch(victory = true, defeatedNassrawi = defeatedNassrawi)
            return
        }

        if (triggerSuddenDeathQuiz) {
            openQuizModal(QuizTriggerType.SUDDEN_DEATH, QuizDifficulty.HARD)
        }
    }

    private fun finishMatch(victory: Boolean, defeatedNassrawi: Boolean = false) {
        gameLoopJob?.cancel()
        quizTimerJob?.cancel()
        val state = _uiState.value
        val placement = if (victory) 1 else state.aliveCount.coerceAtLeast(2)
        val nassrawiDead = defeatedNassrawi || state.enemies.any { it.isNassrawiBoss && !it.isAlive }
        val kaosDead = state.enemies.any { it.isHilalBoss && !it.isAlive }

        val topRival = state.enemies.firstOrNull { !it.isBoss && it.isAlive }
            ?: state.enemies.firstOrNull { !it.isBoss }

        val honorBoard = buildList {
            add(
                HonorAward(
                    title = "بطل ساحة الحسم",
                    playerName = if (victory) state.playerName else (topRival?.name ?: "فارس الجزيرة"),
                    statText = if (victory) "المركز #1" else "المركز #$placement"
                )
            )
            add(
                HonorAward(
                    title = "سيد الإقصاءات",
                    playerName = state.playerName,
                    statText = "${state.eliminations} إقصاء"
                )
            )
            add(
                HonorAward(
                    title = "عميد المعرفة",
                    playerName = state.playerName,
                    statText = "${state.correctAnswers} إجابة"
                )
            )
            if (state.hasCompletedFusion || kaosDead) {
                add(
                    HonorAward(
                        title = if (state.hasCompletedFusion) "أسطورة دمج المطرقتين" else "قاهر البوس كايوس",
                        playerName = state.playerName,
                        statText = if (state.hasCompletedFusion) "شق السماء!" else "كسر النذرايت"
                    )
                )
            }
        }

        _uiState.update {
            it.copy(
                matchEnded = true,
                isFusionActive = false,
                activeQuiz = null,
                resultSummary = BattleResultSummary(
                    victory = victory,
                    placement = placement,
                    eliminations = it.eliminations,
                    correctAnswers = it.correctAnswers,
                    unlockedNevesInMatch = it.unlockedNevesJustNow,
                    defeatedNassrawiBoss = nassrawiDead,
                    completedFusion = it.hasCompletedFusion,
                    honorBoard = honorBoard
                )
            )
        }
    }

    fun dismissBossBanner() {
        _uiState.update { it.copy(bossDialogueBanner = null) }
    }

    private fun showToast(msg: String) {
        toastClearJob?.cancel()
        _uiState.update { it.copy(eventToast = msg) }
        toastClearJob = viewModelScope.launch {
            delay(3600L)
            _uiState.update { if (it.eventToast == msg) it.copy(eventToast = null) else it }
        }
    }

    private fun removeFirstCard(list: List<PowerCardType>, target: PowerCardType): List<PowerCardType> {
        val idx = list.indexOf(target)
        return if (idx < 0) list else list.toMutableList().apply { removeAt(idx) }
    }

    private fun isInWater(x: Float, y: Float): Boolean {
        val onNorthCastle = x in 400f..1000f && y in 70f..380f
        val onCenterLagoon = x in 450f..950f && y in 450f..940f
        val onWestTech = x in 70f..420f && y in 440f..960f
        val onEastDesert = x in 980f..1330f && y in 440f..960f
        val onSouthShore = x in 320f..1080f && y in 1010f..1330f
        val onNorthBridge = x in 640f..760f && y in 360f..470f
        val onSouthBridge = x in 640f..760f && y in 920f..1030f
        val onWestBridge = x in 400f..470f && y in 640f..760f
        val onEastBridge = x in 930f..1000f && y in 640f..760f
        return !(onNorthCastle || onCenterLagoon || onWestTech || onEastDesert || onSouthShore ||
            onNorthBridge || onSouthBridge || onWestBridge || onEastBridge)
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        quizTimerJob?.cancel()
    }
}

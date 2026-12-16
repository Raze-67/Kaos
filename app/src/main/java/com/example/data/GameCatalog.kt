package com.example.data

import com.example.model.AcademicSubject
import com.example.model.AcademicTerm
import com.example.model.CharacterHero
import com.example.model.CharacterId
import com.example.model.WeaponCategory
import com.example.model.WeaponRarity
import com.example.model.WeaponSpec

object GameCatalog {
    val characters: List<CharacterHero> = listOf(
        CharacterHero(
            id = CharacterId.INVENTOR,
            arabicName = "العالِم الميداني",
            title = "المخترع",
            styleDescription = "نظارات ذكية ودرع تقني مستقبلي باللونين الأزرق والأبيض",
            skillTitle = "رادار المعرفة",
            skillDescription = "يكشف ندرة اللوت داخل الصندوق قبل فتحه، ويمنح +3 ثوانٍ إضافية للإجابة على الأسئلة."
        ),
        CharacterHero(
            id = CharacterId.FALCON,
            arabicName = "فارس الصحراء",
            title = "الصقر",
            styleDescription = "زي تراثي عصري بعباءة ووشاح ملكي",
            skillTitle = "انطلاقة الصقر",
            skillDescription = "سرعة حركة عالية في الجزر المفتوحة، ويعبّئ +15 طاقة (HP) تلقائياً عند كل إجابة صحيحة."
        ),
        CharacterHero(
            id = CharacterId.GUARDIAN,
            arabicName = "حارس الحصن",
            title = "المدرّع",
            styleDescription = "درع ثقيل وهيبة دفاعية ملكية",
            skillTitle = "حصن لا يُخترق",
            skillDescription = "يبدأ الجيم بدرع إضافي (+40)، وكل إجابة صحيحة تقوّي درعه بشكل أكبر (+30)."
        ),
        CharacterHero(
            id = CharacterId.SHADOW,
            arabicName = "النينجا الخفي",
            title = "الظل",
            styleDescription = "قناع تكتيكي وخفة حركة عالية",
            skillTitle = "اختفاء الظل",
            skillDescription = "يختفي عن الأعداء لمدة 4 ثوانٍ بعد الإجابة الصحيحة للمباغتة أو الهروب."
        ),
        CharacterHero(
            id = CharacterId.SAGE,
            arabicName = "المُعلّم الأسطوري",
            title = "الحكيم",
            styleDescription = "عصا طاقة وكتاب معرفة عائم بجانبه",
            skillTitle = "فزعة الحكيم",
            skillDescription = "يمتلك قدرة فزعة تمنحه درع طوارئ فوري أو تحلّ سؤالاً صعباً تلقائياً مرة واحدة في الجيم."
        )
    )

    fun characterById(id: CharacterId): CharacterHero =
        characters.firstOrNull { it.id == id } ?: characters.first()

    val weaponArsenal: List<WeaponSpec> = listOf(
        WeaponSpec(
            category = WeaponCategory.SPEAR,
            rarity = WeaponRarity.COMMON,
            damage = 28,
            range = 105f,
            cooldownMs = 520L,
            projectileSpeed = 0f,
            description = "رمح طويل المدى لضربات دقيقة من مسافة آمنة."
        ),
        WeaponSpec(
            category = WeaponCategory.MACE,
            rarity = WeaponRarity.RARE,
            damage = 34,
            range = 88f,
            cooldownMs = 680L,
            projectileSpeed = 0f,
            description = "صولجان ثقيل يدفع الخصوم بقوة صدمة."
        ),
        WeaponSpec(
            category = WeaponCategory.SWORD,
            rarity = WeaponRarity.RARE,
            damage = 30,
            range = 82f,
            cooldownMs = 380L,
            projectileSpeed = 0f,
            description = "سيف سريع الهجوم للاشتباكات القريبة."
        ),
        WeaponSpec(
            category = WeaponCategory.GOLD_MG,
            rarity = WeaponRarity.EPIC,
            damage = 16,
            range = 340f,
            cooldownMs = 150L,
            projectileSpeed = 680f,
            description = "رشاش ذهبي سريع الإطلاق يمطر الخصوم بوابل من الطلقات."
        ),
        WeaponSpec(
            category = WeaponCategory.MINES,
            rarity = WeaponRarity.RARE,
            damage = 65,
            range = 65f,
            cooldownMs = 900L,
            projectileSpeed = 0f,
            description = "ألغام أرضية تنفجر فور اقتراب الأعداء في المعابر والجسور."
        ),
        WeaponSpec(
            category = WeaponCategory.SHOTGUN,
            rarity = WeaponRarity.LEGENDARY,
            damage = 18,
            range = 240f,
            cooldownMs = 760L,
            projectileSpeed = 590f,
            pellets = 5,
            description = "شوزن الهلالي التكتيكي يطلق 5 شظايا طاقة زرقاء فتاكة عن قرب."
        ),
        WeaponSpec(
            category = WeaponCategory.HAMMER,
            rarity = WeaponRarity.EPIC,
            damage = 44,
            range = 92f,
            cooldownMs = 820L,
            projectileSpeed = 0f,
            description = "مطرقة قتالية ساحقة تسبب ضرراً دائرياً حول البطل."
        ),
        WeaponSpec(
            category = WeaponCategory.INFINITY_STRIKER,
            rarity = WeaponRarity.INFINITY,
            damage = 26,
            range = 420f,
            cooldownMs = 140L,
            projectileSpeed = 800f,
            description = "سلاح اللانهاية الهجومي: أقوى فئة ولا يُستبدل بأي سلاح عادي."
        ),
        WeaponSpec(
            category = WeaponCategory.INFINITY_SNIPER,
            rarity = WeaponRarity.INFINITY,
            damage = 88,
            range = 560f,
            cooldownMs = 950L,
            projectileSpeed = 1050f,
            description = "قنّاص اللانهاية: دقة فائقة وضرر خارق من أقصى الجزيرة."
        ),
        WeaponSpec(
            category = WeaponCategory.THORS_HAMMER,
            rarity = WeaponRarity.MYTHIC_BOSS,
            damage = 84,
            range = 140f,
            cooldownMs = 580L,
            projectileSpeed = 0f,
            description = "مطرقة ثور الأسطورية: تُفتح بعد تحقيق فوزين (2 Wins) فأكثر وتندمج مع مطرقة النذرايت!"
        ),
        WeaponSpec(
            category = WeaponCategory.NETHERITE_BREAKER,
            rarity = WeaponRarity.MYTHIC_BOSS,
            damage = 88,
            range = 135f,
            cooldownMs = 600L,
            projectileSpeed = 0f,
            description = "مطرقة كسر النذرايت: تسقط من البوس كايوس أو الصناديق النادرة، تخترق درع النذرايت وتبدأ طقوس الدمج!"
        ),
        WeaponSpec(
            category = WeaponCategory.FUSED_DUAL_HAMMERS,
            rarity = WeaponRarity.MYTHIC_BOSS,
            damage = 145,
            range = 175f,
            cooldownMs = 420L,
            projectileSpeed = 0f,
            description = "المطرقتان المندمجتان: قوة الرعد وكسر النذرايت معاً بعد شق السماء — سلاحك الحاسم في الساحة!"
        ),
        WeaponSpec(
            category = WeaponCategory.MINDAS,
            rarity = WeaponRarity.MYTHIC_BOSS,
            damage = 150,
            range = 580f,
            cooldownMs = 680L,
            projectileSpeed = 1150f,
            description = "سلاح المايندس: يسقط من الزعماء، طلقة قوية ورصاص لا ينتهي!"
        )
    )

    fun specFor(category: WeaponCategory, rarityOverride: WeaponRarity? = null): WeaponSpec {
        val base = weaponArsenal.first { it.category == category }
        if (rarityOverride == null || base.rarity == WeaponRarity.INFINITY || base.rarity == WeaponRarity.MYTHIC_BOSS) {
            return base
        }
        val multiplier = when (rarityOverride) {
            WeaponRarity.COMMON -> 0.85f
            WeaponRarity.RARE -> 1.0f
            WeaponRarity.EPIC -> 1.18f
            WeaponRarity.LEGENDARY -> 1.38f
            else -> 1.0f
        }
        return base.copy(
            rarity = rarityOverride,
            damage = (base.damage * multiplier).toInt().coerceAtLeast(10)
        )
    }

    val allSubjects: List<AcademicSubject> = listOf(AcademicSubject.SCIENCE)
    val allTerms: List<AcademicTerm> = AcademicTerm.entries
}

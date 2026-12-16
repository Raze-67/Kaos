package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "بطل كاوس",
    val selectedCharacterId: String = "falcon",
    val nevesSkinUnlocked: Boolean = false,
    val goldenCharacters: List<String> = emptyList(),
    val totalWins: Long = 0L,
    val totalCorrectAnswers: Long = 0L,
    val totalMatches: Long = 0L,
    val totalEliminations: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val status: String = "waiting",
    val subjects: List<String> = listOf("العلوم"),
    val term: String = "الترم الأول",
    val maxPlayers: Long = 8L,
    val memberUids: List<String> = emptyList(),
    val memberProfiles: List<String> = emptyList(),
    val winnerName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedMembers(): List<RoomMemberSummary> = memberProfiles.mapNotNull { raw ->
        val parts = raw.split("|")
        if (parts.size >= 4) {
            RoomMemberSummary(
                uid = parts[0],
                name = parts[1],
                characterId = parts[2],
                nevesUnlocked = parts[3].toBooleanStrictOrNull() ?: false
            )
        } else null
    }
}

data class RoomMemberSummary(
    val uid: String,
    val name: String,
    val characterId: String,
    val nevesUnlocked: Boolean
)

@Keep
@IgnoreExtraProperties
data class NevesAnnouncement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "",
    val message: String = "",
    val type: String = "neves_skin",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class AcademicSubject(val arabicName: String) {
    TAWHID("التوحيد"),
    TAFSIR("التفسير"),
    HADITH("الحديث"),
    MATH("الرياضيات"),
    SCIENCE("العلوم"),
    ENGLISH("الإنجليزي"),
    CHINESE("اللغة الصينية")
}

enum class AcademicTerm(val arabicName: String) {
    TERM_1("الترم الأول"),
    TERM_2("الترم الثاني")
}

enum class QuizDifficulty(val arabicLabel: String) {
    EASY("سهل"),
    MEDIUM("متوسط"),
    HARD("صعب")
}

data class QuizQuestion(
    val id: String,
    val subject: AcademicSubject,
    val term: AcademicTerm,
    val difficulty: QuizDifficulty,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val nearCorrectIndex: Int? = null,
    val pronunciationText: String? = null
)

enum class CharacterId(val id: String) {
    INVENTOR("inventor"),
    FALCON("falcon"),
    GUARDIAN("guardian"),
    SHADOW("shadow"),
    SAGE("sage");

    companion object {
        fun fromId(raw: String): CharacterId =
            entries.firstOrNull { it.id == raw } ?: FALCON
    }
}

data class CharacterHero(
    val id: CharacterId,
    val arabicName: String,
    val title: String,
    val styleDescription: String,
    val skillTitle: String,
    val skillDescription: String
)

enum class WeaponRarity(val arabicName: String, val tierRank: Int) {
    COMMON("شائع", 1),
    RARE("نادر", 2),
    EPIC("ملحمي", 3),
    LEGENDARY("أسطوري", 4),
    INFINITY("لانهائي", 5),
    MYTHIC_BOSS("زعيم / خارق", 6)
}

enum class WeaponCategory(val arabicName: String, val isMelee: Boolean, val isTrap: Boolean = false) {
    SPEAR("الرمح", true),
    MACE("الصولجان", true),
    SWORD("السيف", true),
    GOLD_MG("الرشاش الذهبي", false),
    MINES("الألغام", false, isTrap = true),
    SHOTGUN("شوزن الهلالي", false),
    HAMMER("المطرقة", true),
    INFINITY_STRIKER("سترايكر اللانهاية", false),
    INFINITY_SNIPER("قنّاص اللانهاية", false),
    THORS_HAMMER("مطرقة ثور", true),
    NETHERITE_BREAKER("مطرقة كسر النذرايت", true),
    FUSED_DUAL_HAMMERS("المطرقتان المندمجتان", true),
    MINDAS("سلاح المايندس", false)
}

data class WeaponSpec(
    val category: WeaponCategory,
    val rarity: WeaponRarity,
    val damage: Int,
    val range: Float,
    val cooldownMs: Long,
    val projectileSpeed: Float,
    val pellets: Int = 1,
    val description: String
)

enum class PowerCardType(val arabicName: String, val description: String) {
    DELETE_TWO("حذف إجابتين", "تحذف خيارين خاطئين لتسهيل السؤال أثناء الاشتباك"),
    FREEZE_ENEMY("تجميد الخصم", "تجمّد أقرب خصم وتجبره على سؤال سريع لـ 4 ثوانٍ"),
    DOUBLE_REWARD("مضاعفة النقاط", "تضاعف مكافأة السؤال التالي (درع مضاعف أو طاقة مضاعفة)")
}

enum class QuizTriggerType {
    CHEST_LOOT,
    GOLDEN_CHEST,
    KNOWLEDGE_ZONE,
    SUDDEN_DEATH,
    FREEZE_ESCAPE,
    FUSION_RITUAL
}

enum class FusionShieldMode(val arabicLabel: String) {
    NONE("بدون درع"),
    HALF_REDUCTION("درع دمج 50%"),
    FULL_IMMUNITY("درع حماية كامل 0% ضرر")
}

data class HonorAward(
    val title: String,
    val playerName: String,
    val statText: String
)

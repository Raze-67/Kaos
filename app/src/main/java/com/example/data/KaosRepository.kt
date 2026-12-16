package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CharacterId
import com.example.model.MatchRoom
import com.example.model.NevesAnnouncement
import com.example.model.PlayerProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class KaosRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google للمتابعة.")
    }

    fun observePlayerProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID mismatch" }
        val path = "players/$uid"
        emitAll(
            db.collection("players").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        PlayerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensurePlayerProfile(defaultDisplayName: String): Result<PlayerProfile> {
        var docPath = "players/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("players").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val profile = existing.toObject(
                    PlayerProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: PlayerProfile(userId = uid)
                Result.success(profile)
            } else {
                val safeName = sanitizeDisplayName(defaultDisplayName)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "selectedCharacterId" to CharacterId.FALCON.id,
                    "nevesSkinUnlocked" to false,
                    "goldenCharacters" to emptyList<String>(),
                    "totalWins" to 0L,
                    "totalCorrectAnswers" to 0L,
                    "totalMatches" to 0L,
                    "totalEliminations" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                val created = docRef.get().await().toObject(
                    PlayerProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: PlayerProfile(userId = uid, displayName = safeName)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(newName: String): Result<Unit> {
        var docPath = "players/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeName = sanitizeDisplayName(newName)
            val docRef = db.collection("players").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun selectCharacter(characterId: CharacterId): Result<Unit> {
        var docPath = "players/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("players").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "selectedCharacterId" to characterId.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        wonMatch: Boolean,
        correctAnswers: Int,
        eliminations: Int,
        unlockedNevesInMatch: Boolean,
        characterId: CharacterId,
        currentProfile: PlayerProfile
    ): Result<Boolean> {
        var docPath = "players/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("players").document(uid)
            docPath = docRef.path

            val newWins = (currentProfile.totalWins + if (wonMatch) 1L else 0L).coerceAtMost(100000L)
            val newCorrect = (currentProfile.totalCorrectAnswers + correctAnswers.toLong()).coerceAtMost(1000000L)
            val newMatches = (currentProfile.totalMatches + 1L).coerceAtMost(100000L)
            val newElims = (currentProfile.totalEliminations + eliminations.toLong()).coerceAtMost(1000000L)
            val nevesTotal = currentProfile.nevesSkinUnlocked || unlockedNevesInMatch

            val updatedGolden = currentProfile.goldenCharacters.toMutableList()
            val shouldUnlockGolden = newWins >= 2L || newCorrect >= 50L
            if (shouldUnlockGolden && characterId.id !in updatedGolden && updatedGolden.size < 5) {
                updatedGolden.add(characterId.id)
            }

            docRef.update(
                mapOf(
                    "totalWins" to newWins,
                    "totalCorrectAnswers" to newCorrect,
                    "totalMatches" to newMatches,
                    "totalEliminations" to newElims,
                    "nevesSkinUnlocked" to nevesTotal,
                    "goldenCharacters" to updatedGolden,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val newlyUnlockedNeves = unlockedNevesInMatch && !currentProfile.nevesSkinUnlocked
            if (newlyUnlockedNeves) {
                publishNevesAnnouncement(uid, currentProfile.displayName)
            }
            Result.success(newlyUnlockedNeves)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishNevesAnnouncement(uid: String, playerName: String): Result<Unit> {
        val annId = "neves_${uid.take(8)}_${System.currentTimeMillis()}"
        val path = "announcements/$annId"
        return try {
            val safeName = sanitizeDisplayName(playerName)
            val msg = "اللاعب $safeName حصل على سكن نيفيز الذهبي!"
            db.collection("announcements").document(annId).set(
                mapOf(
                    "userId" to uid,
                    "playerName" to safeName,
                    "message" to msg.take(140),
                    "type" to "neves_skin",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeNevesAnnouncements(): Flow<List<NevesAnnouncement>> = flow {
        val uid = requireUserId()
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .whereEqualTo("type", "neves_skin")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NevesAnnouncement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }.take(10)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWaitingRooms(): Flow<List<MatchRoom>> = flow {
        val uid = requireUserId()
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereEqualTo("status", "waiting")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<MatchRoom?> = flow {
        val uid = requireUserId()
        val normalized = roomCode.trim().uppercase()
        val path = "rooms/$normalized"
        emitAll(
            db.collection("rooms").document(normalized)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        MatchRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createRoom(
        profile: PlayerProfile,
        subjects: List<String>,
        term: String,
        maxPlayers: Long
    ): Result<String> {
        val code = "KAOS-${Random.nextInt(1000, 9999)}"
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            val safeHostName = sanitizeDisplayName(profile.displayName)
            val safeSubjects = subjects.take(8).ifEmpty { listOf("التوحيد", "الرياضيات") }
            val safeTerm = if (term == "الترم الثاني") "الترم الثاني" else "الترم الأول"
            val safeMax = maxPlayers.coerceIn(2L, 12L)
            val memberEntry = "$uid|$safeHostName|${profile.selectedCharacterId}|${profile.nevesSkinUnlocked}"

            val payload = mapOf(
                "roomCode" to code,
                "hostId" to uid,
                "hostName" to safeHostName,
                "status" to "waiting",
                "subjects" to safeSubjects,
                "term" to safeTerm,
                "maxPlayers" to safeMax,
                "memberUids" to listOf(uid),
                "memberProfiles" to listOf(memberEntry),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(roomCode: String, profile: PlayerProfile): Result<MatchRoom> {
        val normalized = roomCode.trim().uppercase()
        val path = "rooms/$normalized"
        return try {
            val uid = requireUserId()
            require(normalized.matches(Regex("^[A-Z0-9\\-]{3,20}$"))) {
                "رمز الغرفة غير صالح (مثال: KAOS-4829)"
            }
            val docRef = db.collection("rooms").document(normalized)
            val snapshot = docRef.get().await()
            val room = snapshot.toObject(
                MatchRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: throw IllegalStateException("لم يتم العثور على غرفة بهذا الرمز")

            if (room.status != "waiting") {
                throw IllegalStateException("المعركة قد بدأت بالفعل أو انتهت في هذه الغرفة")
            }

            if (uid !in room.memberUids) {
                if (room.memberUids.size >= room.maxPlayers) {
                    throw IllegalStateException("الغرفة ممتلئة باللاعبين")
                }
                val safeName = sanitizeDisplayName(profile.displayName)
                val entry = "$uid|$safeName|${profile.selectedCharacterId}|${profile.nevesSkinUnlocked}"
                val newUids = (room.memberUids + uid).distinct().take(12)
                val newProfiles = (room.memberProfiles.filterNot { it.startsWith("$uid|") } + entry).take(12)
                docRef.update(
                    mapOf(
                        "memberUids" to newUids,
                        "memberProfiles" to newProfiles,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val updated = docRef.get().await().toObject(
                MatchRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: room
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomSettings(
        roomCode: String,
        subjects: List<String>,
        term: String,
        maxPlayers: Long
    ): Result<Unit> {
        val normalized = roomCode.trim().uppercase()
        val path = "rooms/$normalized"
        return try {
            requireUserId()
            val safeSubjects = subjects.take(8).ifEmpty { listOf("التوحيد", "الرياضيات") }
            val safeTerm = if (term == "الترم الثاني") "الترم الثاني" else "الترم الأول"
            val safeMax = maxPlayers.coerceIn(2L, 12L)
            db.collection("rooms").document(normalized).update(
                mapOf(
                    "subjects" to safeSubjects,
                    "term" to safeTerm,
                    "maxPlayers" to safeMax,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startRoomMatch(roomCode: String): Result<Unit> {
        val normalized = roomCode.trim().uppercase()
        val path = "rooms/$normalized"
        return try {
            requireUserId()
            db.collection("rooms").document(normalized).update(
                mapOf(
                    "status" to "playing",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun finishRoomMatch(roomCode: String, winnerName: String): Result<Unit> {
        val normalized = roomCode.trim().uppercase()
        val path = "rooms/$normalized"
        return try {
            requireUserId()
            db.collection("rooms").document(normalized).update(
                mapOf(
                    "status" to "finished",
                    "winnerName" to sanitizeDisplayName(winnerName),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(room: MatchRoom): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rooms").document(room.roomCode)
            if (room.hostId == uid) {
                docRef.delete().await()
            } else {
                val remainingUids = room.memberUids.filterNot { it == uid }
                val remainingProfiles = room.memberProfiles.filterNot { it.startsWith("$uid|") }
                if (remainingUids.isEmpty()) {
                    docRef.delete().await()
                } else {
                    docRef.update(
                        mapOf(
                            "memberUids" to remainingUids,
                            "memberProfiles" to remainingProfiles,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeDisplayName(raw: String): String {
        val cleaned = raw.replace("|", " ").trim().take(30)
        return if (cleaned.length >= 2) cleaned else "بطل كاوس"
    }
}

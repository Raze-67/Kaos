package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KaosRepository
import com.example.model.AcademicSubject
import com.example.model.AcademicTerm
import com.example.model.CharacterId
import com.example.model.MatchRoom
import com.example.model.NevesAnnouncement
import com.example.model.PlayerProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class LobbyViewModel(
    private val repository: KaosRepository,
    private val currentUserId: String,
    private val defaultDisplayName: String
) : ViewModel() {

    private val _activeRoomCode = MutableStateFlow<String?>(null)
    val activeRoomCode: StateFlow<String?> = _activeRoomCode.asStateFlow()

    private val _selectedSubjects = MutableStateFlow(
        listOf(AcademicSubject.SCIENCE)
    )
    val selectedSubjects: StateFlow<List<AcademicSubject>> = _selectedSubjects.asStateFlow()

    private val _selectedTerm = MutableStateFlow(AcademicTerm.TERM_1)
    val selectedTerm: StateFlow<AcademicTerm> = _selectedTerm.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensurePlayerProfile(defaultDisplayName)
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "تعذّر تهيئة ملف اللاعب"
                }
        }
    }

    val playerProfileState: StateFlow<UiState<PlayerProfile>> =
        repository.observePlayerProfile(currentUserId)
            .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
                if (profile != null) UiState.Success(profile) else UiState.Loading
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing profile", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "تعذّر تحميل الملف الشخصي"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val announcementsState: StateFlow<UiState<List<NevesAnnouncement>>> =
        repository.observeNevesAnnouncements()
            .map<List<NevesAnnouncement>, UiState<List<NevesAnnouncement>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing announcements", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "تعذّر تحميل الإعلانات"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val waitingRoomsState: StateFlow<UiState<List<MatchRoom>>> =
        repository.observeWaitingRooms()
            .map<List<MatchRoom>, UiState<List<MatchRoom>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing rooms", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "تعذّر تحميل الغرف"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeRoomState: StateFlow<MatchRoom?> =
        _activeRoomCode
            .flatMapLatest { code ->
                if (code.isNullOrBlank()) flowOf(null)
                else repository.observeRoom(code)
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing active room", firestoreError ?: error)
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = null
            )

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun toggleSubject(subject: AcademicSubject) {
        val current = _selectedSubjects.value
        val updated = if (subject in current) {
            if (current.size > 1) current - subject else current
        } else {
            current + subject
        }
        _selectedSubjects.value = updated
    }

    fun selectTerm(term: AcademicTerm) {
        _selectedTerm.value = term
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateDisplayName(name)
                .onSuccess { _bannerMessage.value = "تم تحديث اسم البطل بنجاح" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "تعذّر تحديث الاسم" }
            _isBusy.value = false
        }
    }

    fun selectCharacter(characterId: CharacterId) {
        viewModelScope.launch {
            repository.selectCharacter(characterId)
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "تعذّر تغيير الشخصية" }
        }
    }

    fun createRoom(maxPlayers: Long = 8L) {
        val profile = (playerProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val subjects = _selectedSubjects.value.map { it.arabicName }
            val term = _selectedTerm.value.arabicName
            repository.createRoom(profile, subjects, term, maxPlayers)
                .onSuccess { code ->
                    _activeRoomCode.value = code
                    _bannerMessage.value = "تم إنشاء الغرفة $code بنجاح!"
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "تعذّر إنشاء الغرفة" }
            _isBusy.value = false
        }
    }

    fun joinRoom(roomCode: String) {
        val profile = (playerProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinRoom(roomCode, profile)
                .onSuccess { room ->
                    _activeRoomCode.value = room.roomCode
                    _bannerMessage.value = "تم الانضمام إلى الغرفة ${room.roomCode}"
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "تعذّر الانضمام للغرفة" }
            _isBusy.value = false
        }
    }

    fun syncHostSettings(maxPlayers: Long) {
        val room = activeRoomState.value ?: return
        if (room.hostId != currentUserId) return
        viewModelScope.launch {
            repository.updateRoomSettings(
                roomCode = room.roomCode,
                subjects = _selectedSubjects.value.map { it.arabicName },
                term = _selectedTerm.value.arabicName,
                maxPlayers = maxPlayers
            ).onFailure {
                _bannerMessage.value = it.localizedMessage ?: "تعذّر حفظ إعدادات الغرفة"
            }
        }
    }

    fun hostStartMatch() {
        val room = activeRoomState.value ?: return
        if (room.hostId != currentUserId) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.startRoomMatch(room.roomCode)
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "تعذّر بدء المعركة" }
            _isBusy.value = false
        }
    }

    fun leaveActiveRoom() {
        val room = activeRoomState.value
        _activeRoomCode.value = null
        if (room != null) {
            viewModelScope.launch {
                repository.leaveRoom(room)
            }
        }
    }

    fun recordMatchOutcome(
        wonMatch: Boolean,
        correctAnswers: Int,
        eliminations: Int,
        unlockedNevesInMatch: Boolean,
        characterId: CharacterId,
        roomCode: String?
    ) {
        val profile = (playerProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.recordMatchResult(
                wonMatch = wonMatch,
                correctAnswers = correctAnswers,
                eliminations = eliminations,
                unlockedNevesInMatch = unlockedNevesInMatch,
                characterId = characterId,
                currentProfile = profile
            ).onSuccess { newlyUnlockedNeves ->
                if (newlyUnlockedNeves) {
                    _bannerMessage.value = "مبارك! حصلت على سكن نيفيز الذهبي الأسطوري وتم نشر الإعلان!"
                }
            }
            if (!roomCode.isNullOrBlank() && wonMatch) {
                repository.finishRoomMatch(roomCode, profile.displayName)
            }
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    private companion object {
        const val TAG = "LobbyViewModel"
    }
}

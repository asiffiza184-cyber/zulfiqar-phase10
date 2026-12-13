package com.zulfiqaresports.app.ui.players

import android.app.Application
import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zulfiqaresports.app.data.PlayerRepository
import com.zulfiqaresports.app.data.OfflineChangeJournal
import com.zulfiqaresports.app.domain.PlayerInputValidator
import com.zulfiqaresports.app.data.local.PlayerEntity
import com.zulfiqaresports.app.data.local.PlayerRecordHistoryRow
import com.zulfiqaresports.app.data.local.ZulfiqarDatabase
import com.zulfiqaresports.app.AppRuntime
import com.zulfiqaresports.app.security.audit.AuditActorStore
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlayerRegistryViewModel(application: Application) : AndroidViewModel(application) {
    private val database = ZulfiqarDatabase.getInstance(application)
    private val repository = PlayerRepository(
        database,
        database.playerDao(),
        OfflineChangeJournal(),
        AppRuntime.auditLogger(application),
        { AuditActorStore.current(application) }
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _showArchived = MutableStateFlow(false)
    val showArchived: StateFlow<Boolean> = _showArchived.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _profilePlayerId = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val profilePlayer: StateFlow<PlayerEntity?> = _profilePlayerId
        .flatMapLatest { id -> if (id == null) flowOf(null) else database.playerDao().observeById(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val profileHistory: StateFlow<List<PlayerRecordHistoryRow>> = _profilePlayerId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else database.recordDao().observePlayerRecordHistory(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun openProfile(playerId: String) {
        _profilePlayerId.value = playerId
    }

    fun closeProfile() {
        _profilePlayerId.value = null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val players: StateFlow<List<PlayerEntity>> = combine(
        _searchQuery,
        _showArchived
    ) { query, includeArchived -> query to includeArchived }
        .flatMapLatest { (query, includeArchived) ->
            if (query.isBlank()) {
                repository.observePlayers(includeArchived)
            } else {
                val digits = query.filter(Char::isDigit)
                repository.searchPlayers(query.trim(), digits, includeArchived)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun updateSearchQuery(value: String) {
        _searchQuery.value = value.take(80)
    }

    fun setShowArchived(value: Boolean) {
        _showArchived.value = value
    }

    fun clearMessage() {
        _message.value = null
    }

    fun savePlayer(
        existing: PlayerEntity?,
        rawName: String,
        rawPhone: String,
        rawUid: String
    ) {
        viewModelScope.launch {
            val input = try {
                PlayerInputValidator.validate(rawName, rawPhone, rawUid)
            } catch (error: IllegalArgumentException) {
                _message.value = error.message ?: "Player details check karein."
                return@launch
            }
            val name = input.name
            val phone = input.phone
            val uid = input.freeFireUid

            val now = System.currentTimeMillis()
            val player = if (existing == null) {
                PlayerEntity(
                    id = UUID.randomUUID().toString(),
                    playerName = name,
                    phoneNumber = phone,
                    freeFireUid = uid,
                    createdAt = now,
                    updatedAt = now
                )
            } else {
                existing.copy(
                    playerName = name,
                    phoneNumber = phone,
                    freeFireUid = uid,
                    updatedAt = now
                )
            }

            try {
                if (existing == null) {
                    repository.insert(player)
                    _message.value = "Player successfully registered."
                } else {
                    val changed = repository.update(player)
                    _message.value = if (changed > 0) "Player details updated." else "Player record nahi mila."
                }
            } catch (_: SQLiteConstraintException) {
                _message.value = "Yeh Free Fire UID pehle se registered hai."
            } catch (_: Exception) {
                _message.value = "Player save nahi ho saka. Dobara try karein."
            }
        }
    }

    fun archivePlayer(player: PlayerEntity) {
        changeArchiveState(player, archived = true)
    }

    fun restorePlayer(player: PlayerEntity) {
        changeArchiveState(player, archived = false)
    }

    private fun changeArchiveState(player: PlayerEntity, archived: Boolean) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            try {
                val changed = repository.setArchived(
                    playerId = player.id,
                    archived = archived,
                    archivedAt = if (archived) now else null,
                    updatedAt = now
                )
                _message.value = when {
                    changed == 0 -> "Player record nahi mila."
                    archived -> "Player archive kar diya gaya."
                    else -> "Player dobara active kar diya gaya."
                }
            } catch (_: Exception) {
                _message.value = "Player status update nahi ho saka."
            }
        }
    }
}

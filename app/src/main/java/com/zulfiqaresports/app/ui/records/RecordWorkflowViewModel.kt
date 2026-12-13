package com.zulfiqaresports.app.ui.records

import android.app.Application
import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zulfiqaresports.app.data.RecordRepository
import com.zulfiqaresports.app.data.csv.MatchStatisticsCsvRow
import com.zulfiqaresports.app.data.csv.CsvImportPreview
import com.zulfiqaresports.app.data.csv.MatchStatisticsCsvCodec
import com.zulfiqaresports.app.data.OfflineChangeJournal
import com.zulfiqaresports.app.data.local.PlayerEntity
import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordListRow
import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.data.local.RecordTeamEntity
import com.zulfiqaresports.app.data.local.LifetimePlayerStatsRow
import com.zulfiqaresports.app.data.local.ZulfiqarDatabase
import com.zulfiqaresports.app.AppRuntime
import com.zulfiqaresports.app.security.audit.AuditActorStore
import com.zulfiqaresports.app.domain.PlayerInputValidator
import com.zulfiqaresports.app.domain.RecordRanking
import com.zulfiqaresports.app.domain.ScoreCalculator
import com.zulfiqaresports.app.domain.BrTeamLayout
import com.zulfiqaresports.app.domain.BrTeamRanking
import com.zulfiqaresports.app.domain.BrTeamScoring
import com.zulfiqaresports.app.domain.CsMatchOutcome
import com.zulfiqaresports.app.domain.CsMatchOutcomeCalculator
import com.zulfiqaresports.app.domain.LoneWolfMatchOutcome
import com.zulfiqaresports.app.domain.LoneWolfMatchOutcomeCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

class RecordWorkflowViewModel(application: Application) : AndroidViewModel(application) {
    private val database = ZulfiqarDatabase.getInstance(application)
    private val repository = RecordRepository(
        database, database.recordDao(), database.playerDao(), database.scoringSettingsDao(),
        OfflineChangeJournal(),
        AppRuntime.auditLogger(application),
        { AuditActorStore.current(application) }
    )

    private val _activeRecordId = MutableStateFlow<String?>(null)
    private val _playerSearchQuery = MutableStateFlow("")
    private val _message = MutableStateFlow<String?>(null)
    private val _isCreatingRecord = MutableStateFlow(false)
    private val _pendingWriteCount = MutableStateFlow(0)
    private val writeQueue = Channel<QueuedWrite>(Channel.UNLIMITED)

    private data class QueuedWrite(
        val failureMessage: String,
        val successMessage: String? = null,
        val clearMessageOnSuccess: Boolean = false,
        val action: suspend () -> Unit,
        val completion: ((Result<Unit>) -> Unit)? = null
    )

    val message: StateFlow<String?> = _message.asStateFlow()
    val pendingWriteCount: StateFlow<Int> = _pendingWriteCount.asStateFlow()
    val isCreatingRecord: StateFlow<Boolean> = _isCreatingRecord.asStateFlow()
    val playerSearchQuery: StateFlow<String> = _playerSearchQuery.asStateFlow()

    val lifetimeLeaderboard: StateFlow<List<LifetimePlayerStatsRow>> = repository.observeLifetimeLeaderboard()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val records: StateFlow<List<RecordListRow>> = repository.observeRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeRecord: StateFlow<RecordEntity?> = _activeRecordId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeRecord(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val slots: StateFlow<List<RecordSlotRow>> = _activeRecordId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeSlots(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeRanking: StateFlow<RecordRanking?> = combine(activeRecord, slots) { record, currentSlots ->
        record?.takeIf { it.tournamentMode == "BR" && it.tournamentFormat == BrTeamLayout.SOLO }
            ?.let { ScoreCalculator.calculate(it, currentSlots) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val teams: StateFlow<List<RecordTeamEntity>> = _activeRecordId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeTeams(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeTeamRanking: StateFlow<BrTeamRanking?> = combine(activeRecord, slots, teams) { record, currentSlots, currentTeams ->
        record?.takeIf { it.tournamentMode == "BR" && it.tournamentFormat in setOf(BrTeamLayout.DUO, BrTeamLayout.SQUAD) }
            ?.let { BrTeamScoring.calculate(it, currentSlots, currentTeams) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val activeCsOutcome: StateFlow<CsMatchOutcome?> = combine(activeRecord, slots, teams) { record, currentSlots, currentTeams ->
        record?.takeIf { it.tournamentMode == "CS" }
            ?.let { CsMatchOutcomeCalculator.calculate(it, currentSlots, currentTeams) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val activeLoneWolfOutcome: StateFlow<LoneWolfMatchOutcome?> = combine(activeRecord, slots, teams) { record, currentSlots, currentTeams ->
        record?.takeIf { it.tournamentMode == "LONE_WOLF" }
            ?.let { LoneWolfMatchOutcomeCalculator.calculate(it, currentSlots, currentTeams) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        // Maintain the legacy backup metadata table on clean installs. It is not exposed
        // in Settings and is not read by the current scoring engine.
        viewModelScope.launch { runCatching { repository.ensureScoringSettings() } }

        // All record-slot mutations share one FIFO queue. This prevents fast keystrokes
        // from being saved out of order and prevents a queued stat write landing on a
        // newly-assigned player after an immediate replacement.
        viewModelScope.launch {
            for (write in writeQueue) {
                val result = try {
                    write.action()
                    Result.success(Unit)
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Result.failure(error)
                }
                if (result.isSuccess) {
                    when {
                        write.successMessage != null -> _message.value = write.successMessage
                        write.clearMessageOnSuccess -> _message.value = null
                    }
                } else {
                    _message.value = result.exceptionOrNull()?.message ?: write.failureMessage
                }
                runCatching { write.completion?.invoke(result) }
                _pendingWriteCount.value = (_pendingWriteCount.value - 1).coerceAtLeast(0)
            }
        }
    }

    private fun enqueueWrite(
        failureMessage: String,
        successMessage: String? = null,
        clearMessageOnSuccess: Boolean = false,
        completion: ((Result<Unit>) -> Unit)? = null,
        action: suspend () -> Unit
    ) {
        val result = writeQueue.trySend(
            QueuedWrite(failureMessage, successMessage, clearMessageOnSuccess, action, completion)
        )
        if (result.isSuccess) {
            _pendingWriteCount.value += 1
        } else {
            _message.value = "Local save queue available nahi hai. App dobara khol kar try karein."
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val availablePlayers: StateFlow<List<PlayerEntity>> = combine(
        _activeRecordId,
        _playerSearchQuery
    ) { recordId, query -> recordId to query }
        .flatMapLatest { (recordId, query) ->
            if (recordId == null) flowOf(emptyList())
            else repository.searchAvailablePlayers(recordId, query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun openRecord(recordId: String) {
        _activeRecordId.value = recordId
        _playerSearchQuery.value = ""
    }

    fun clearMessage() {
        _message.value = null
    }

    fun updatePlayerSearch(value: String) {
        _playerSearchQuery.value = value.take(80)
    }


    fun createRecord(rawName: String, mode: String = "BR", format: String = "SOLO", onCreated: (String) -> Unit) {
        if (_isCreatingRecord.value) return
        viewModelScope.launch {
            _isCreatingRecord.value = true
            try {
                val record = repository.createRecord(rawName, format, mode)
                _activeRecordId.value = record.id
                _message.value = when (record.tournamentMode to record.tournamentFormat) {
                    "BR" to "SOLO" -> "BR Solo tournament save ho gaya. 48 player slots ready hain."
                    "BR" to "DUO" -> "BR Duo tournament save ho gaya. 24 teams ke 2-2 player slots ready hain."
                    "BR" to "SQUAD" -> "BR Squad tournament save ho gaya. 12 teams ke 4-4 player slots ready hain."
                    "CS" to "1V1" -> "CS 1v1 tournament save ho gaya. Dono teams ke 1-1 slots ready hain."
                    "CS" to "2V2" -> "CS 2v2 tournament save ho gaya. Dono teams ke 2-2 slots ready hain."
                    "CS" to "3V3" -> "CS 3v3 tournament save ho gaya. Dono teams ke 3-3 slots ready hain."
                    "CS" to "4V4" -> "CS 4v4 tournament save ho gaya. Dono teams ke 4-4 slots ready hain."
                    "LONE_WOLF" to "1V1" -> "Lone Wolf 1v1 tournament save ho gaya. Dono teams ke 1-1 slots ready hain."
                    "LONE_WOLF" to "2V2" -> "Lone Wolf 2v2 tournament save ho gaya. Dono teams ke 2-2 slots ready hain."
                    else -> "Tournament save ho gaya. Slots ready hain."
                }
                onCreated(record.id)
            } catch (error: IllegalArgumentException) {
                _message.value = error.message ?: "Tournament details check karein."
            } catch (error: Exception) {
                _message.value = error.message ?: "Tournament save nahi ho saka. Dobara try karein."
            } finally {
                _isCreatingRecord.value = false
            }
        }
    }

    fun assignExistingPlayer(slotNumber: Int, player: PlayerEntity) {
        val recordId = _activeRecordId.value ?: return
        enqueueWrite(
            failureMessage = "Player slot update nahi hua.",
            successMessage = "${player.playerName} ko slot $slotNumber mein add kar diya."
        ) {
            repository.assignExistingPlayer(recordId, slotNumber, player.id)
            _playerSearchQuery.value = ""
        }
    }

    fun addNewPlayerToSlot(
        slotNumber: Int,
        rawName: String,
        rawPhone: String,
        rawUid: String
    ) {
        val recordId = _activeRecordId.value ?: return
        val input = try {
            PlayerInputValidator.validate(rawName, rawPhone, rawUid)
        } catch (error: IllegalArgumentException) {
            _message.value = error.message ?: "Player details check karein."
            return
        }

        enqueueWrite(
            failureMessage = "Naya player save nahi ho saka.",
            successMessage = "${input.name} register ho kar slot $slotNumber mein add ho gaya."
        ) {
            try {
                repository.createPlayerAndAssign(
                    recordId, slotNumber, input.name, input.phone, input.freeFireUid
                )
            } catch (_: SQLiteConstraintException) {
                throw IllegalStateException("Yeh Free Fire UID pehle se registered hai. Existing player select karein.")
            }
            _playerSearchQuery.value = ""
        }
    }

    fun updateKills(slotNumber: Int, value: Int?) {
        updateStatValue("Kills", slotNumber) { recordId -> repository.saveKills(recordId, slotNumber, value) }
    }

    fun updateEliminationNumber(slotNumber: Int, value: Int?) {
        updateStatValue("Elimination number", slotNumber) { recordId -> repository.saveEliminationNumber(recordId, slotNumber, value) }
    }

    fun updateBooyah(slotNumber: Int, value: Boolean) {
        updateStatValue("BOOYAH", slotNumber) { recordId -> repository.saveBooyah(recordId, slotNumber, value) }
    }

    fun updateTeamPlacement(teamNumber: Int, value: Int?) {
        val recordId = _activeRecordId.value ?: return
        enqueueWrite(failureMessage = "Team placement save nahi ho saka.", clearMessageOnSuccess = true) {
            repository.saveTeamPlacement(recordId, teamNumber, value)
        }
    }

    fun updateTeamBooyah(teamNumber: Int, value: Boolean) {
        val recordId = _activeRecordId.value ?: return
        enqueueWrite(failureMessage = "Team Booyah save nahi ho saka.", clearMessageOnSuccess = true) {
            repository.saveTeamBooyah(recordId, teamNumber, value)
        }
    }

    fun selectCsWinner(teamNumber: Int) {
        val recordId = _activeRecordId.value ?: return
        enqueueWrite(
            failureMessage = "CS winner save nahi ho saka.",
            successMessage = "CS Team $teamNumber ko Booyah winner save kar diya."
        ) {
            repository.saveCsWinner(recordId, teamNumber)
        }
    }

    fun selectLoneWolfWinner(teamNumber: Int) {
        val recordId = _activeRecordId.value ?: return
        enqueueWrite(
            failureMessage = "Lone Wolf winner save nahi ho saka.",
            successMessage = "Lone Wolf Team $teamNumber ko winning team save kar diya."
        ) {
            repository.saveLoneWolfWinner(recordId, teamNumber)
        }
    }

    fun clearBooyah(slotNumber: Int) {
        updateStatValue("BOOYAH", slotNumber) { recordId -> repository.saveBooyah(recordId, slotNumber, null) }
    }

    private fun updateStatValue(label: String, slotNumber: Int, save: suspend (String) -> Unit) {
        val recordId = _activeRecordId.value ?: return
        enqueueWrite(
            failureMessage = "$label save nahi ho saka.",
            clearMessageOnSuccess = true
        ) {
            save(recordId)
        }
    }

    fun finalizeRecord() {
        val recordId = _activeRecordId.value ?: return
        enqueueWrite(
            failureMessage = "Record finalize nahi ho saka.",
            successMessage = "Record finalize aur lock ho gaya. Ab normal editing band hai."
        ) { repository.finalizeRecord(recordId) }
    }

    fun reopenRecord(reason: String) {
        val recordId = _activeRecordId.value ?: return
        enqueueWrite(
            failureMessage = "Record reopen nahi ho saka.",
            successMessage = "Record reason ke saath reopen ho gaya. Changes audit history mein save hain."
        ) { repository.reopenRecord(recordId, reason) }
    }

    fun archiveRecord() {
        val recordId = _activeRecordId.value ?: return
        enqueueWrite(
            failureMessage = "Record archive nahi ho saka.",
            successMessage = "Record archive ho gaya. Records ke Archived filter se restore kar sakte hain."
        ) { repository.archiveRecord(recordId) }
    }

    fun restoreRecord() {
        val recordId = _activeRecordId.value ?: return
        enqueueWrite(
            failureMessage = "Record restore nahi ho saka.",
            successMessage = "Record restore ho gaya."
        ) { repository.restoreRecord(recordId) }
    }

    suspend fun previewCsvImport(csvText: String): CsvImportPreview {
        val recordId = _activeRecordId.value ?: error("Pehle record open karein.")
        return repository.previewStatisticsCsv(recordId, csvText)
    }

    fun confirmCsvImport(preview: CsvImportPreview, onComplete: (Result<Unit>) -> Unit) {
        val recordId = _activeRecordId.value
        if (recordId == null) {
            onComplete(Result.failure(IllegalStateException("Pehle record open karein.")))
            return
        }
        enqueueWrite(
            failureMessage = "CSV import fail ho gaya.",
            successMessage = "${preview.rows.size} player rows import aur save ho gayi.",
            completion = onComplete
        ) { repository.importStatisticsCsv(recordId, preview) }
    }

    fun saveBulkStatistics(rows: List<MatchStatisticsCsvRow>) {
        val recordId = _activeRecordId.value ?: return
        enqueueWrite(
            failureMessage = "Bulk data save nahi hua.",
            successMessage = "${rows.size} player rows ek transaction mein save ho gayi."
        ) { repository.saveBulkStatistics(recordId, rows) }
    }

    fun exportCurrentStatisticsCsv(): String = MatchStatisticsCsvCodec.encode(slots.value)

    fun clearSlot(slotNumber: Int) {
        val recordId = _activeRecordId.value ?: return
        enqueueWrite(
            failureMessage = "Slot clear nahi ho saka.",
            successMessage = "Slot $slotNumber khali kar diya. Purani assignment history save hai."
        ) {
            repository.clearSlot(recordId, slotNumber)
        }
    }

}

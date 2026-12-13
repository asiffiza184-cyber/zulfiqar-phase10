package com.zulfiqaresports.app.data

import androidx.room.withTransaction
import com.zulfiqaresports.app.data.local.PlayerDao
import com.zulfiqaresports.app.data.local.PlayerEntity
import com.zulfiqaresports.app.data.local.RecordDao
import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordListRow
import com.zulfiqaresports.app.data.local.RecordPlayerSlotEntity
import com.zulfiqaresports.app.data.local.RecordSlotHistoryEntity
import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.data.local.RecordTeamEntity
import com.zulfiqaresports.app.data.local.LifetimePlayerStatsRow
import com.zulfiqaresports.app.data.local.ScoringSettingsDao
import com.zulfiqaresports.app.data.local.ScoringSettingsEntity
import com.zulfiqaresports.app.data.local.ZulfiqarDatabase
import com.zulfiqaresports.app.domain.MatchStatValidator
import com.zulfiqaresports.app.domain.PlayerInputValidator
import com.zulfiqaresports.app.domain.SlotMutationPolicy
import com.zulfiqaresports.app.domain.RecordLifecycle
import com.zulfiqaresports.app.data.csv.MatchStatisticsCsvCodec
import com.zulfiqaresports.app.data.csv.MatchStatisticsCsvRow
import com.zulfiqaresports.app.data.csv.CsvImportPreview
import com.zulfiqaresports.app.data.csv.CsvImportIssue
import com.zulfiqaresports.app.domain.ScoreCalculator
import com.zulfiqaresports.app.domain.BrTeamLayout
import com.zulfiqaresports.app.domain.BrTeamScoring
import com.zulfiqaresports.app.domain.CsMatchLayout
import com.zulfiqaresports.app.domain.CsMatchOutcomeCalculator
import com.zulfiqaresports.app.domain.LoneWolfMatchLayout
import com.zulfiqaresports.app.domain.LoneWolfMatchOutcomeCalculator
import com.zulfiqaresports.app.domain.TournamentSlotLayout
import com.zulfiqaresports.app.security.audit.AdminAuditLogger
import com.zulfiqaresports.app.security.audit.AuditActor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class RecordRepository(
    private val database: ZulfiqarDatabase,
    private val recordDao: RecordDao,
    private val playerDao: PlayerDao,
    private val scoringSettingsDao: ScoringSettingsDao,
    private val journal: ChangeJournal,
    private val auditLogger: AdminAuditLogger,
    private val auditActor: () -> AuditActor
) {
    fun observeRecords(): Flow<List<RecordListRow>> = recordDao.observeRecords()

    fun observeRecord(recordId: String): Flow<RecordEntity?> = recordDao.observeRecord(recordId)

    fun observeSlots(recordId: String): Flow<List<RecordSlotRow>> = recordDao.observeSlots(recordId)

    fun observeTeams(recordId: String): Flow<List<RecordTeamEntity>> = recordDao.observeTeams(recordId)

    fun observeLifetimeLeaderboard(): Flow<List<LifetimePlayerStatsRow>> = recordDao.observeLifetimeLeaderboard()

    /** Keeps the legacy backup metadata row available on clean installs; current scoring never reads it. */
    suspend fun ensureScoringSettings() {
        if (scoringSettingsDao.getDefault() == null) {
            scoringSettingsDao.insertIfMissing(ScoringSettingsEntity(
                killsWeight = 100,
                damageWeight = 0,
                survivalWeight = 0
            ))
        }
    }

    fun searchAvailablePlayers(recordId: String, query: String): Flow<List<PlayerEntity>> {
        val digits = query.filter(Char::isDigit)
        return recordDao.searchAvailablePlayers(recordId, query.trim(), digits)
    }

    suspend fun createRecord(
        rawName: String,
        format: String = BrTeamLayout.SOLO,
        mode: String = "BR"
    ): RecordEntity {
        val name = rawName.trim().replace(Regex("\\s+"), " ")
        require(name.length in 2..48) { "Tournament name 2 se 48 characters ka hona chahiye." }
        val normalizedMode = mode.uppercase(Locale.US)
        val normalizedFormat = format.uppercase(Locale.US)
        require(TournamentSlotLayout.supports(normalizedMode, normalizedFormat)) {
            "Selected tournament mode aur format supported nahi hain."
        }

        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val datePart = SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date(now))
        val record = RecordEntity(
            id = id,
            displayId = "ZFQ-$datePart-${id.take(4).uppercase(Locale.US)}",
            recordName = name,
            createdAt = now,
            updatedAt = now,
            killsWeight = 100,
            damageWeight = 0,
            survivalWeight = 0,
            scoringVersion = 2,
            tournamentMode = normalizedMode,
            tournamentFormat = normalizedFormat
        )

        database.withTransaction {
            recordDao.insertRecord(record)
            recordDao.insertSlots(TournamentSlotLayout.createSlots(normalizedMode, normalizedFormat, id, now))
            val teams = TournamentSlotLayout.createTeams(normalizedMode, normalizedFormat, id, now)
            if (teams.isNotEmpty()) recordDao.upsertTeams(teams)
            journal.record(record)
            audit("record.created", "record", record.id, mapOf(
                "recordId" to record.id, "tournamentMode" to normalizedMode, "tournamentFormat" to normalizedFormat
            ))
        }
        return record
    }

    suspend fun assignExistingPlayer(recordId: String, slotNumber: Int, playerId: String) {
        require(slotNumber in 1..PLAYER_CAPACITY) { "Slot number 1 se 48 ke darmiyan hona chahiye." }
        database.withTransaction {
            requireEditableRecord(recordId)
            val player = recordDao.findPlayerById(playerId)
                ?: throw IllegalStateException("Selected player registry mein nahi mila.")
            check(!player.isArchived) { "Archived player ko record mein add nahi kar sakte." }
            val before = recordDao.findSlot(recordId, slotNumber)
                ?: throw IllegalStateException("Player slot nahi mila.")
            assignPlayerInternal(recordId, slotNumber, playerId)
            if (before.playerId != playerId) {
                val updated = recordDao.findSlot(recordId, slotNumber)
                    ?: error("Player slot disappeared after assignment")
                journal.matchStat(updated)
                audit("player.assigned", "record_slot", "$recordId:$slotNumber", mapOf(
                    "recordId" to recordId, "playerId" to playerId, "slotNumber" to slotNumber.toString(),
                    "field" to "playerId", "oldValue" to (before.playerId ?: "empty"), "newValue" to playerId
                ))
            }
        }
    }

    suspend fun createPlayerAndAssign(
        recordId: String,
        slotNumber: Int,
        name: String,
        phone: String,
        uid: String
    ): PlayerEntity {
        require(slotNumber in 1..PLAYER_CAPACITY) { "Slot number 1 se 48 ke darmiyan hona chahiye." }
        val input = PlayerInputValidator.validate(name, phone, uid)
        val now = System.currentTimeMillis()
        val player = PlayerEntity(
            id = UUID.randomUUID().toString(),
            playerName = input.name,
            phoneNumber = input.phone,
            freeFireUid = input.freeFireUid,
            createdAt = now,
            updatedAt = now
        )
        database.withTransaction {
            requireEditableRecord(recordId)
            val previousSlot = recordDao.findSlot(recordId, slotNumber)
                ?: throw IllegalStateException("Player slot nahi mila.")
            playerDao.insert(player)
            journal.player(player)
            assignPlayerInternal(recordId, slotNumber, player.id)
            recordDao.findSlot(recordId, slotNumber)?.let { journal.matchStat(it) }
            audit("player.created_and_assigned", "record_slot", "$recordId:$slotNumber", mapOf(
                "recordId" to recordId,
                "playerId" to player.id,
                "slotNumber" to slotNumber.toString(),
                "field" to "playerId",
                "oldValue" to (previousSlot.playerId ?: "empty"),
                "newValue" to player.id
            ))
        }
        return player
    }

    suspend fun saveKills(recordId: String, slotNumber: Int, value: Int?) {
        MatchStatValidator.requireKills(value)
        database.withTransaction {
            requireEditableRecord(recordId)
            val before = recordDao.findSlot(recordId, slotNumber)
                ?: throw IllegalStateException("Player slot nahi mila.")
            if (before.playerId == null) throw IllegalStateException("Pehle is slot mein player assign karein.")
            if (before.kills == value) return@withTransaction
            ensureStatsUpdated(recordDao.updateKills(recordId, slotNumber, value, System.currentTimeMillis()))
            recordDao.findSlot(recordId, slotNumber)?.let { slot ->
                journal.matchStat(slot)
                audit("match_stat.kills_updated", "record_slot", "$recordId:$slotNumber", mapOf(
                    "recordId" to recordId, "playerId" to (slot.playerId ?: "unknown"),
                    "slotNumber" to slotNumber.toString(), "field" to "kills",
                    "oldValue" to (before?.kills?.toString() ?: "empty"), "newValue" to (value?.toString() ?: "empty")
                ))
            }
        }
    }

    suspend fun saveEliminationNumber(recordId: String, slotNumber: Int, value: Int?) {
        MatchStatValidator.requireEliminationNumber(value)
        database.withTransaction {
            requireEditableRecord(recordId)
            val record = recordDao.getRecord(recordId) ?: error("Record nahi mila.")
            check(record.tournamentMode == "BR" && record.tournamentFormat == BrTeamLayout.SOLO) {
                "Individual elimination number sirf BR Solo mein available hai. Duo/Squad mein team placement use karein."
            }
            val before = recordDao.findSlot(recordId, slotNumber)
                ?: throw IllegalStateException("Player slot nahi mila.")
            if (before.playerId == null) throw IllegalStateException("Pehle is slot mein player assign karein.")
            if (value != null) {
                val duplicate = recordDao.findOtherSlotWithEliminationNumber(recordId, value, slotNumber)
                check(duplicate == null) { "Elimination number $value kisi doosre player ko assign hai." }
            }
            check(value == 1 || before.booyah != true) {
                "Booyah winner ka elimination number 1 hi rehna chahiye."
            }
            if (before.eliminationNumber == value) return@withTransaction
            ensureStatsUpdated(recordDao.updateEliminationNumber(recordId, slotNumber, value, System.currentTimeMillis()))
            recordDao.findSlot(recordId, slotNumber)?.let { slot ->
                journal.matchStat(slot)
                audit("match_stat.elimination_updated", "record_slot", "$recordId:$slotNumber", mapOf(
                    "recordId" to recordId, "playerId" to (slot.playerId ?: "unknown"),
                    "slotNumber" to slotNumber.toString(), "field" to "eliminationNumber",
                    "oldValue" to (before.eliminationNumber?.toString() ?: "empty"),
                    "newValue" to (value?.toString() ?: "empty")
                ))
            }
        }
    }

    suspend fun saveBooyah(recordId: String, slotNumber: Int, value: Boolean?) {
        database.withTransaction {
            requireEditableRecord(recordId)
            val record = recordDao.getRecord(recordId) ?: error("Record nahi mila.")
            check(record.tournamentMode == "BR" && record.tournamentFormat == BrTeamLayout.SOLO) {
                "Individual Booyah player sirf BR Solo mein set hota hai. Duo/Squad mein team Booyah use karein."
            }
            val before = recordDao.findSlot(recordId, slotNumber)
                ?: throw IllegalStateException("Player slot nahi mila.")
            if (before.playerId == null) throw IllegalStateException("Pehle is slot mein player assign karein.")
            if (value == true) {
                check(before.eliminationNumber == 1) {
                    "Booyah sirf elimination number 1 wale winner ko diya ja sakta hai."
                }
                val previousWinners = recordDao.getSlotRows(recordId).filter {
                    it.slot.slotNumber != slotNumber && it.slot.booyah == true
                }
                recordDao.clearOtherBooyah(recordId, slotNumber, System.currentTimeMillis())
                previousWinners.forEach { oldWinner ->
                    recordDao.findSlot(recordId, oldWinner.slot.slotNumber)?.let { journal.matchStat(it) }
                }
            }
            if (before.booyah == value) return@withTransaction
            ensureStatsUpdated(recordDao.updateBooyah(recordId, slotNumber, value, System.currentTimeMillis()))
            recordDao.findSlot(recordId, slotNumber)?.let { slot ->
                journal.matchStat(slot)
                audit("match_stat.booyah_updated", "record_slot", "$recordId:$slotNumber", mapOf(
                    "recordId" to recordId, "playerId" to (slot.playerId ?: "unknown"),
                    "slotNumber" to slotNumber.toString(), "field" to "booyah",
                    "oldValue" to (before.booyah?.toString() ?: "empty"), "newValue" to (value?.toString() ?: "empty")
                ))
            }
        }
    }

    suspend fun saveTeamPlacement(recordId: String, teamNumber: Int, placementNumber: Int?) {
        database.withTransaction {
            requireEditableRecord(recordId)
            val record = recordDao.getRecord(recordId) ?: error("Tournament nahi mila.")
            check(record.tournamentMode == "BR" && record.tournamentFormat in setOf(BrTeamLayout.DUO, BrTeamLayout.SQUAD)) {
                "Team placement sirf BR Duo/Squad ke liye available hai."
            }
            val teamCount = BrTeamLayout.teamCount(record.tournamentFormat)
            require(placementNumber == null || placementNumber in 1..teamCount) {
                "Team placement 1 se $teamCount ke darmiyan honi chahiye."
            }
            val current = recordDao.getTeams(recordId).firstOrNull { it.teamNumber == teamNumber }
                ?: error("Team $teamNumber nahi mili.")
            if (placementNumber != null) {
                check(recordDao.getTeams(recordId).none {
                    it.teamNumber != teamNumber && it.placementNumber == placementNumber
                }) { "Placement $placementNumber pehle kisi aur team ko assign hai." }
            }
            check(placementNumber == 1 || !current.booyah) {
                "Booyah team ka placement number 1 hi rehna chahiye."
            }
            if (current.placementNumber == placementNumber) return@withTransaction
            val now = System.currentTimeMillis()
            check(recordDao.updateTeamPlacement(recordId, teamNumber, placementNumber, now) == 1) {
                "Team placement save nahi ho saka."
            }
            audit("br_team.placement_updated", "record_team", "$recordId:$teamNumber", mapOf(
                "recordId" to recordId, "teamNumber" to teamNumber.toString(),
                "oldValue" to (current.placementNumber?.toString() ?: "empty"),
                "newValue" to (placementNumber?.toString() ?: "empty")
            ))
        }
    }

    suspend fun saveTeamBooyah(recordId: String, teamNumber: Int, value: Boolean) {
        database.withTransaction {
            requireEditableRecord(recordId)
            val record = recordDao.getRecord(recordId) ?: error("Tournament nahi mila.")
            check(record.tournamentMode == "BR" && record.tournamentFormat in setOf(BrTeamLayout.DUO, BrTeamLayout.SQUAD)) {
                "Team Booyah sirf BR Duo/Squad ke liye available hai."
            }
            val target = recordDao.getTeams(recordId).firstOrNull { it.teamNumber == teamNumber }
                ?: error("Team $teamNumber nahi mili.")
            if (value) check(target.placementNumber == 1) {
                "Booyah sirf placement number 1 wali team ko mil sakta hai."
            }
            val now = System.currentTimeMillis()
            if (value) recordDao.clearTeamBooyah(recordId, now)
            check(recordDao.updateTeamBooyah(recordId, teamNumber, value, now) == 1) {
                "Team Booyah save nahi ho saka."
            }
            audit("br_team.booyah_updated", "record_team", "$recordId:$teamNumber", mapOf(
                "recordId" to recordId, "teamNumber" to teamNumber.toString(),
                "oldValue" to target.booyah.toString(), "newValue" to value.toString()
            ))
        }
    }

    /** CS winner is selected only by Booyah; no BR points or placement calculator is used. */
    suspend fun saveCsWinner(recordId: String, winnerTeamNumber: Int) {
        require(winnerTeamNumber in 1..CsMatchLayout.TEAM_COUNT) { "CS winner Team 1 ya Team 2 ho sakti hai." }
        database.withTransaction {
            requireEditableRecord(recordId)
            val record = recordDao.getRecord(recordId) ?: error("Tournament nahi mila.")
            check(record.tournamentMode == "CS" && record.tournamentFormat in CsMatchLayout.supportedFormats()) {
                "CS tournament required hai."
            }
            val currentTeams = recordDao.getTeams(recordId)
            val roster = CsMatchOutcomeCalculator.calculate(record, recordDao.getSlotRows(recordId), currentTeams)
            check(roster.isRosterComplete) {
                "Winner choose karne se pehle dono CS teams ke tamam ${roster.teamSize} players aur unique UIDs assign karein."
            }
            check(currentTeams.map { it.teamNumber }.toSet() == setOf(1, 2)) { "Dono CS team slots missing hain." }
            val now = System.currentTimeMillis()
            recordDao.clearTeamBooyah(recordId, now)
            check(recordDao.updateTeamPlacement(recordId, winnerTeamNumber, 1, now) == 1) {
                "CS winner save nahi ho saka."
            }
            check(recordDao.updateTeamPlacement(recordId, if (winnerTeamNumber == 1) 2 else 1, 2, now) == 1) {
                "CS runner-up result save nahi ho saka."
            }
            check(recordDao.updateTeamBooyah(recordId, winnerTeamNumber, true, now) == 1) {
                "CS Booyah result save nahi ho saka."
            }
            audit("cs.winner_selected", "record", recordId, mapOf(
                "recordId" to recordId, "winnerTeamNumber" to winnerTeamNumber.toString(),
                "runnerUpTeamNumber" to (if (winnerTeamNumber == 1) 2 else 1).toString()
            ))
        }
    }

    /** Lone Wolf uses a manually selected winner; no CS Booyah or BR points are applied. */
    suspend fun saveLoneWolfWinner(recordId: String, winnerTeamNumber: Int) {
        require(winnerTeamNumber in 1..LoneWolfMatchLayout.TEAM_COUNT) { "Lone Wolf winner Team 1 ya Team 2 ho sakti hai." }
        database.withTransaction {
            requireEditableRecord(recordId)
            val record = recordDao.getRecord(recordId) ?: error("Tournament nahi mila.")
            check(record.tournamentMode == "LONE_WOLF" && record.tournamentFormat in LoneWolfMatchLayout.supportedFormats()) {
                "Lone Wolf tournament required hai."
            }
            val currentTeams = recordDao.getTeams(recordId)
            val outcome = LoneWolfMatchOutcomeCalculator.calculate(record, recordDao.getSlotRows(recordId), currentTeams)
            check(outcome.isRosterComplete) {
                "Winner select karne se pehle dono Lone Wolf teams ke tamam ${outcome.teamSize} players aur unique UIDs assign karein."
            }
            check(currentTeams.map { it.teamNumber }.toSet() == setOf(1, 2)) { "Dono Lone Wolf team slots missing hain." }
            val now = System.currentTimeMillis()
            recordDao.clearTeamBooyah(recordId, now)
            check(recordDao.updateTeamPlacement(recordId, winnerTeamNumber, 1, now) == 1) {
                "Lone Wolf winner save nahi ho saka."
            }
            check(recordDao.updateTeamPlacement(recordId, if (winnerTeamNumber == 1) 2 else 1, 2, now) == 1) {
                "Lone Wolf runner-up result save nahi ho saka."
            }
            audit("lone_wolf.winner_selected", "record", recordId, mapOf(
                "recordId" to recordId,
                "winnerTeamNumber" to winnerTeamNumber.toString(),
                "runnerUpTeamNumber" to (if (winnerTeamNumber == 1) 2 else 1).toString(),
                "selectionType" to "admin_manual"
            ))
        }
    }

    /** Finalization freezes data only after the selected mode's own result rules pass. */
    suspend fun finalizeRecord(recordId: String) {
        database.withTransaction {
            val record = recordDao.getRecord(recordId) ?: error("Record nahi mila.")
            check(record.lifecycleStatus == RecordLifecycle.ACTIVE) { "Sirf active record finalize ho sakta hai." }
            val slotRows = recordDao.getSlotRows(recordId)
            when {
                record.tournamentMode == "CS" -> {
                    val outcome = CsMatchOutcomeCalculator.calculate(record, slotRows, recordDao.getTeams(recordId))
                    check(outcome.isFinal) {
                        "CS result finalize karne se pehle dono teams ke players aur ek Booyah winner verify karein."
                    }
                }
                record.tournamentMode == "LONE_WOLF" -> {
                    val outcome = LoneWolfMatchOutcomeCalculator.calculate(record, slotRows, recordDao.getTeams(recordId))
                    check(outcome.isFinal) {
                        "Lone Wolf result finalize karne se pehle dono teams ke players aur manual winner verify karein."
                    }
                }
                record.tournamentMode == "BR" && record.tournamentFormat in setOf(BrTeamLayout.DUO, BrTeamLayout.SQUAD) -> {
                    val teamRanking = BrTeamScoring.calculate(record, slotRows, recordDao.getTeams(recordId))
                    check(teamRanking.isFinal) {
                        "Finalize se pehle tamam ${teamRanking.teamCount} team placements, 48 players ke kills aur ek Booyah winner verify karein."
                    }
                }
                record.tournamentMode == "BR" && record.tournamentFormat == BrTeamLayout.SOLO -> {
                    val ranking = ScoreCalculator.calculate(record, slotRows)
                    check(ranking.isFinal) { "Finalize karne se pehle 48 players aur tamam required statistics complete karein." }
                }
                else -> error("Unsupported tournament mode or format.")
            }
            val now = System.currentTimeMillis()
            check(recordDao.finalizeRecord(recordId, now) == 1) { "Record finalize nahi ho saka. Status dobara check karein." }
            recordDao.getRecord(recordId)?.let { journal.record(it) }
            audit("record.finalized", "record", recordId, mapOf(
                "recordId" to recordId, "reasonCode" to when {
                    record.tournamentMode == "LONE_WOLF" -> "lone_wolf_roster_and_manual_winner_validated"
                    record.tournamentMode == "CS" -> "cs_roster_and_booyah_winner_validated"
                    record.tournamentMode == "BR" && record.tournamentFormat in setOf(BrTeamLayout.DUO, BrTeamLayout.SQUAD) -> "br_team_roster_and_scoring_validated"
                    else -> "br_solo_roster_and_scoring_validated"
                }
            ))
        }
    }

    /** Reopening is explicit and requires a meaningful reason; the audit entry is retained. */
    suspend fun reopenRecord(recordId: String, rawReason: String) {
        val reason = rawReason.trim().replace(Regex("\\s+"), " ")
        require(reason.length in 5..240) { "Reopen reason 5 se 240 characters ka hona chahiye." }
        database.withTransaction {
            val record = recordDao.getRecord(recordId) ?: error("Record nahi mila.")
            check(record.lifecycleStatus == RecordLifecycle.FINALIZED) { "Sirf finalized record reopen ho sakta hai." }
            val now = System.currentTimeMillis()
            check(recordDao.reopenRecord(recordId, now, reason) == 1) { "Record reopen nahi ho saka." }
            recordDao.getRecord(recordId)?.let { journal.record(it) }
            audit("record.reopened", "record", recordId, mapOf(
                "recordId" to recordId, "reasonCode" to "authorized_manual_reopen", "reason" to reason
            ))
        }
    }

    suspend fun archiveRecord(recordId: String) {
        database.withTransaction {
            val record = recordDao.getRecord(recordId) ?: error("Record nahi mila.")
            check(record.lifecycleStatus != RecordLifecycle.ARCHIVED) { "Record pehle se archived hai." }
            val now = System.currentTimeMillis()
            check(recordDao.archiveRecord(recordId, now) == 1) { "Record archive nahi ho saka." }
            recordDao.getRecord(recordId)?.let { journal.record(it) }
            audit("record.archived", "record", recordId, mapOf(
                "recordId" to recordId, "previousStatus" to record.lifecycleStatus
            ))
        }
    }

    suspend fun restoreRecord(recordId: String) {
        database.withTransaction {
            val record = recordDao.getRecord(recordId) ?: error("Record nahi mila.")
            check(record.lifecycleStatus == RecordLifecycle.ARCHIVED) { "Record archived nahi hai." }
            val now = System.currentTimeMillis()
            check(recordDao.restoreRecord(recordId, now) == 1) { "Record restore nahi ho saka." }
            recordDao.getRecord(recordId)?.let { journal.record(it) }
            audit("record.restored", "record", recordId, mapOf(
                "recordId" to recordId, "restoredStatus" to (record.statusBeforeArchive ?: RecordLifecycle.ACTIVE)
            ))
        }
    }

    suspend fun previewStatisticsCsv(recordId: String, csvText: String): CsvImportPreview {
        val parsed = MatchStatisticsCsvCodec.parse(csvText)
        if (parsed.issues.isNotEmpty()) return parsed
        val record = recordDao.getRecord(recordId)
            ?: return parsed.copy(rows = emptyList(), issues = listOf(CsvImportIssue(1, "Record nahi mila.")))
        if (record.lifecycleStatus != RecordLifecycle.ACTIVE) {
            return parsed.copy(rows = emptyList(), issues = listOf(CsvImportIssue(1, "Locked ya archived record mein CSV import nahi ho sakta.")))
        }
        if (record.tournamentMode != "BR" || record.tournamentFormat != BrTeamLayout.SOLO) {
            return parsed.copy(rows = emptyList(), issues = listOf(CsvImportIssue(1, "Yeh CSV format sirf BR Solo ke liye hai. Duo/Squad ke liye team statistics screen use karein.")))
        }
        val slotsByNumber = recordDao.getSlotRows(recordId).associateBy { it.slot.slotNumber }
        val issues = mutableListOf<CsvImportIssue>()
        parsed.rows.forEachIndexed { index, row ->
            val slot = slotsByNumber[row.slotNumber]
            when {
                slot == null -> issues += CsvImportIssue(index + 2, "Slot ${row.slotNumber} record mein nahi mila.")
                slot.slot.playerId == null -> issues += CsvImportIssue(index + 2, "Slot ${row.slotNumber} mein koi player assigned nahi hai.")
                slot.freeFireUid != row.freeFireUid -> issues += CsvImportIssue(index + 2, "Slot ${row.slotNumber} ka UID database se match nahi karta.")
                row.playerName.isBlank() || !row.playerName.trim().equals(slot.playerName.orEmpty(), ignoreCase = true) ->
                    issues += CsvImportIssue(index + 2, "Slot ${row.slotNumber} ka player name database se match nahi karta.")
            }
        }
        return parsed.copy(issues = issues)
    }

    suspend fun importStatisticsCsv(recordId: String, preview: CsvImportPreview) {
        require(preview.canApply) { "CSV preview mein errors hain. Pehle unhein fix karein." }
        saveBulkStatistics(recordId, preview.rows, "csv_import")
    }

    suspend fun saveBulkStatistics(recordId: String, rows: List<MatchStatisticsCsvRow>, source: String = "bulk_editor") {
        require(rows.isNotEmpty()) { "Save karne ke liye kam az kam ek player row honi chahiye." }
        require(rows.map { it.slotNumber }.toSet().size == rows.size) { "Bulk data mein duplicate slot numbers hain." }
        require(rows.map { it.freeFireUid }.toSet().size == rows.size) { "Bulk data mein duplicate Free Fire UIDs hain." }
        val enteredEliminationNumbers = rows.mapNotNull { it.eliminationNumber }
        require(enteredEliminationNumbers.size == enteredEliminationNumbers.toSet().size) {
            "Bulk data mein duplicate elimination numbers hain. Har player ka elimination number alag hona chahiye."
        }
        require(rows.count { it.booyah == true } <= 1) { "Ek match mein sirf ek Booyah winner ho sakta hai." }
        database.withTransaction {
            requireEditableRecord(recordId)
            val record = recordDao.getRecord(recordId) ?: error("Record nahi mila.")
            check(record.tournamentMode == "BR" && record.tournamentFormat == BrTeamLayout.SOLO) {
                "Yeh CSV format sirf BR Solo ke liye hai. Duo/Squad ke liye team statistics screen use karein."
            }
            check(record.scoringVersion == 2) { "Purana historical record current scoring entry ke liye read-only hai. Naya record banayein." }
            val slots = recordDao.getSlotRows(recordId).associateBy { it.slot.slotNumber }
            val now = System.currentTimeMillis()
            var changedCount = 0
            rows.forEach { row ->
                MatchStatValidator.requireKills(row.kills)
                MatchStatValidator.requireEliminationNumber(row.eliminationNumber)
                require(row.slotNumber in 1..PLAYER_CAPACITY) { "Invalid slot number." }
                require(row.booyah != true || row.eliminationNumber == 1) { "Booyah sirf elimination number 1 wale winner ko mil sakta hai." }
                val current = slots[row.slotNumber] ?: error("Slot ${row.slotNumber} nahi mila.")
                check(current.slot.playerId != null && current.freeFireUid == row.freeFireUid) {
                    "Slot ${row.slotNumber} ka player/UID current record se match nahi karta. Import cancel kar diya gaya."
                }
                check(row.playerName.isNotBlank() && row.playerName.trim().equals(current.playerName.orEmpty(), ignoreCase = true)) {
                    "Slot ${row.slotNumber} ka player name current record se match nahi karta. Import cancel kar diya gaya."
                }
                val duplicate = row.eliminationNumber?.let {
                    recordDao.findOtherSlotWithEliminationNumber(recordId, it, row.slotNumber)
                }
                check(duplicate == null || duplicate.slotNumber in rows.map { it.slotNumber }) {
                    "Elimination number ${row.eliminationNumber} record ke kisi aur slot par assigned hai."
                }
                val sameStats = current.slot.kills == row.kills &&
                    current.slot.eliminationNumber == row.eliminationNumber && current.slot.booyah == row.booyah
                if (sameStats) return@forEach
                check(recordDao.updateStatistics(
                    recordId, row.slotNumber, row.kills, row.eliminationNumber, row.booyah, now
                ) == 1) { "Slot ${row.slotNumber} save nahi ho saka." }
                changedCount++
                recordDao.findSlot(recordId, row.slotNumber)?.let { journal.matchStat(it) }
            }
            if (changedCount > 0) {
                audit("match_stats.bulk_updated", "record", recordId, mapOf(
                    "recordId" to recordId, "rowCount" to changedCount.toString(), "source" to source
                ))
            }
        }
    }

    private suspend fun requireEditableRecord(recordId: String) {
        val record = recordDao.getRecord(recordId) ?: error("Record nahi mila.")
        check(record.scoringVersion == 2) {
            "Yeh historical record purane scoring format mein محفوظ hai aur read-only rahega. Naya record banayein."
        }
        check(record.lifecycleStatus == RecordLifecycle.ACTIVE) {
            when (record.lifecycleStatus) {
                RecordLifecycle.FINALIZED -> "Yeh record FINALIZED/LOCKED hai. Edit karne ke liye pehle reason ke saath reopen karein."
                RecordLifecycle.ARCHIVED -> "Yeh record archived hai. Edit karne ke liye pehle restore karein."
                else -> "Record edit nahi ho sakta."
            }
        }
    }

    private fun ensureStatsUpdated(updatedRows: Int) {
        check(updatedRows == 1) { "Player slot nahi mila. Pehle is slot mein player assign karein." }
    }

    suspend fun clearSlot(recordId: String, slotNumber: Int) {
        database.withTransaction {
            requireEditableRecord(recordId)
            val current = recordDao.findSlot(recordId, slotNumber)
                ?: throw IllegalStateException("Player slot nahi mila.")
            val oldPlayerId = current.playerId ?: return@withTransaction
            check(SlotMutationPolicy.canReplaceOrClear(current)) {
                "Is player ke match stats mojood hain. Slot clear karne se pehle Kills, Elimination Number aur BOOYAH fields clear karein."
            }
            val now = System.currentTimeMillis()
            val history = RecordSlotHistoryEntity(
                id = UUID.randomUUID().toString(),
                recordId = recordId,
                slotNumber = slotNumber,
                previousPlayerId = oldPlayerId,
                newPlayerId = null,
                changedAt = now
            )
            recordDao.insertHistory(history)
            journal.slotHistory(history)
            val cleared = current.copy(
                playerId = null,
                playerNameSnapshot = null,
                freeFireUidSnapshot = null,
                assignedAt = null,
                updatedAt = now,
                kills = null,
                damage = null,
                survivalSeconds = null,
                booyah = null,
                eliminationNumber = null,
                statsUpdatedAt = null
            )
            recordDao.updateSlot(cleared)
            journal.matchStat(cleared)
            audit("player.removed_from_record", "record_slot", "$recordId:$slotNumber", mapOf(
                "recordId" to recordId, "playerId" to oldPlayerId, "reasonCode" to "slot_cleared",
                "slotNumber" to slotNumber.toString(), "field" to "playerId",
                "oldValue" to oldPlayerId, "newValue" to "empty"
            ))
        }
    }

    private suspend fun assignPlayerInternal(recordId: String, slotNumber: Int, playerId: String) {
        requireEditableRecord(recordId)
        require(slotNumber in 1..PLAYER_CAPACITY) { "Slot number 1 se 48 ke darmiyan hona chahiye." }
        val slot = recordDao.findSlot(recordId, slotNumber)
            ?: throw IllegalStateException("Player slot nahi mila.")
        val player = recordDao.findPlayerById(playerId)
            ?: throw IllegalStateException("Selected player registry mein nahi mila.")
        val alreadyAssigned = recordDao.findSlotForPlayer(recordId, playerId)
        check(alreadyAssigned == null || alreadyAssigned.slotNumber == slotNumber) {
            "Yeh player isi record ke slot ${alreadyAssigned?.slotNumber} mein pehle se hai."
        }
        if (slot.playerId == playerId) return
        check(slot.kills == null && slot.damage == null && slot.survivalSeconds == null &&
            slot.eliminationNumber == null && slot.booyah == null) {
            "Is slot ke match stats mojood hain. Player replace karne se pehle Kills, Elimination Number aur Booyah fields clear karein."
        }

        val now = System.currentTimeMillis()
        val history = RecordSlotHistoryEntity(
            id = UUID.randomUUID().toString(),
            recordId = recordId,
            slotNumber = slotNumber,
            previousPlayerId = slot.playerId,
            newPlayerId = playerId,
            changedAt = now
        )
        recordDao.insertHistory(history)
        journal.slotHistory(history)
        recordDao.updateSlot(
            slot.copy(
                playerId = playerId,
                playerNameSnapshot = player.playerName,
                freeFireUidSnapshot = player.freeFireUid,
                assignedAt = now,
                updatedAt = now,
                kills = null,
                damage = null,
                survivalSeconds = null,
                booyah = null,
                eliminationNumber = null,
                statsUpdatedAt = null
            )
        )
    }

    private suspend fun audit(
        action: String, targetType: String, targetId: String, metadata: Map<String, String>
    ) {
        val actor = auditActor()
        auditLogger.log(actor.actorId, actor.role, action, targetType, targetId, metadata)
    }

    companion object {
        const val PLAYER_CAPACITY = 48
    }
}

package com.zulfiqaresports.app.sync.data

import androidx.room.withTransaction
import com.zulfiqaresports.app.data.local.PlayerEntity
import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordPlayerSlotEntity
import com.zulfiqaresports.app.domain.BrTeamLayout
import com.zulfiqaresports.app.data.local.ScoringSettingsEntity
import com.zulfiqaresports.app.data.local.ZulfiqarDatabase
import com.zulfiqaresports.app.sync.model.SyncChange
import com.zulfiqaresports.app.sync.model.SyncConflict
import org.json.JSONObject
import java.util.Locale

/** Real adapter for this app's Room entities and Phase 7 durable outbox. */
class RoomLocalSyncStore(
    private val database: ZulfiqarDatabase,
    private val deviceId: String
) : LocalSyncStore {
    private val journal = RoomChangeJournal(database, deviceId)

    override suspend fun pendingChanges(limit: Int): List<SyncChange> {
        database.withTransaction { seedUnversionedLocalRows() }
        val changes = mutableListOf<SyncChange>()
        for (row in database.syncQueueDao().loadPending(limit)) {
            if (!isSupportedByCurrentSyncContract(row)) continue
            changes += SyncChange(
                changeId = row.changeId,
                deviceId = row.deviceId,
                entityType = row.entityType,
                entityId = row.entityId,
                baseVersion = row.baseVersion,
                version = row.version,
                operation = row.operation,
                payloadJson = row.payloadJson,
                createdAtEpochMillis = row.createdAtEpochMillis
            )
        }
        return changes
    }

    override suspend fun markAccepted(changeIds: Set<String>) {
        if (changeIds.isNotEmpty()) database.syncQueueDao().markSynced(changeIds.toList())
    }

    override suspend fun markConflict(conflict: SyncConflict) {
        database.syncQueueDao().markConflict(conflict.changeId, "${conflict.reason} (server version ${conflict.serverVersion})")
    }

    override suspend fun applyRemoteChange(change: SyncChange) {
        database.withTransaction {
            val versions = database.syncStateDao()
            val localVersion = versions.getVersion(change.entityType, change.entityId) ?: 0L
            // Older/equal server journal entries are safe to skip even when a newer rebased
            // local outbox event exists for the same entity.
            if (localVersion >= change.version) return@withTransaction
            val queue = database.syncQueueDao()
            check(!queue.hasOpenChange(change.entityType, change.entityId)) {
                "Incoming ${change.entityType}/${change.entityId} is held because this device has an unresolved local edit. Resolve the conflict before continuing sync."
            }
            applyEntityChange(change, force = false)
        }
    }

    /** Use the authoritative server snapshot and discard every local queued version of this entity. */
    suspend fun resolveUsingServer(serverChange: SyncChange, serverVersion: Long) {
        require(serverChange.version == serverVersion) { "Server snapshot version does not match its entity head" }
        database.withTransaction {
            database.syncQueueDao().resolveOpenChanges(
                serverChange.entityType, serverChange.entityId, "Resolved: used server version $serverVersion"
            )
            applyEntityChange(serverChange, force = true)
            database.syncStateDao().saveVersion(
                SyncEntityVersionEntity(serverChange.entityType, serverChange.entityId, serverVersion)
            )
        }
    }

    /** Rebase the current local row on the latest server version and enqueue one fresh change. */
    suspend fun resolveKeepingLocal(entityType: String, entityId: String, serverVersion: Long) {
        database.withTransaction {
            database.syncQueueDao().resolveOpenChanges(
                entityType, entityId, "Resolved: rebased local value on server version $serverVersion"
            )
            database.syncStateDao().saveVersion(SyncEntityVersionEntity(entityType, entityId, serverVersion))
            when (entityType) {
                "player" -> {
                    val row = database.playerDao().findById(entityId) ?: error("Local player no longer exists")
                    journal.player(row)
                }
                "record" -> {
                    val row = database.recordDao().getRecord(entityId) ?: error("Local record no longer exists")
                    journal.record(row)
                }
                "match_stat" -> {
                    val split = entityId.lastIndexOf(':')
                    require(split > 0) { "Invalid match-stat entity ID" }
                    val recordId = entityId.substring(0, split)
                    val slotNumber = entityId.substring(split + 1).toIntOrNull()
                        ?: error("Invalid match-stat slot number")
                    val row = database.recordDao().findSlot(recordId, slotNumber)
                        ?: error("Local match-stat slot no longer exists")
                    journal.matchStat(row)
                }
                "slot_history" -> {
                    val row = database.recordDao().findHistoryById(entityId)
                        ?: error("Local slot history no longer exists")
                    journal.slotHistory(row)
                }
                "scoring_rule" -> {
                    val row = database.scoringSettingsDao().getDefault()
                        ?: error("Local scoring settings no longer exist")
                    journal.scoring(row)
                }
                else -> error("Unsupported conflict entity '$entityType'")
            }
        }
    }

    private suspend fun applyEntityChange(change: SyncChange, force: Boolean) {
        val versions = database.syncStateDao()
        val localVersion = versions.getVersion(change.entityType, change.entityId) ?: 0L
        if (!force && localVersion >= change.version) return
        require(change.operation == "UPSERT") { "Unsupported remote operation '${change.operation}'" }
        val payload = JSONObject(change.payloadJson)
        when (change.entityType) {
            "player" -> applyPlayer(change.entityId, payload)
            "record" -> applyRecord(change.entityId, payload)
            "match_stat" -> applyMatchStat(payload)
            "slot_history" -> applySlotHistory(change.entityId, payload)
            "scoring_rule" -> applyScoringRule(change.entityId, payload)
            else -> error("Unsupported synchronized entity '${change.entityType}'")
        }
        versions.saveVersion(SyncEntityVersionEntity(change.entityType, change.entityId, change.version))
    }

    override suspend fun currentCursor(): Long =
        database.syncStateDao().getMetadata(CURSOR_KEY) ?: 0L

    override suspend fun saveCursor(cursor: Long) {
        val current = currentCursor()
        if (cursor > current) database.syncStateDao().saveMetadata(SyncMetadataEntity(CURSOR_KEY, cursor))
    }

    private suspend fun seedUnversionedLocalRows() {
        val versions = database.syncStateDao()
        val players = database.playerDao().allPlayers()
        players.forEach { player ->
            if ((versions.getVersion("player", player.id) ?: 0L) == 0L) journal.player(player)
        }

        val records = database.recordDao().allRecords()
        val syncableRecordIds = records.filter { it.tournamentMode == "BR" && it.tournamentFormat == "SOLO" }
            .map { it.id }.toSet()
        records.filter { it.id in syncableRecordIds }.forEach { record ->
            if ((versions.getVersion("record", record.id) ?: 0L) == 0L) journal.record(record)
        }

        database.recordDao().allSlots()
            .filter { it.playerId != null && it.recordId in syncableRecordIds }
            .forEach { slot ->
                val key = "${slot.recordId}:${slot.slotNumber}"
                if ((versions.getVersion("match_stat", key) ?: 0L) == 0L) journal.matchStat(slot)
            }

        database.recordDao().allHistory().filter { it.recordId in syncableRecordIds }.forEach { history ->
            if ((versions.getVersion("slot_history", history.id) ?: 0L) == 0L) journal.slotHistory(history)
        }

        val scoring = database.scoringSettingsDao().getDefault() ?: ScoringSettingsEntity()
        if ((versions.getVersion("scoring_rule", scoring.id) ?: 0L) == 0L) journal.scoring(scoring)
    }

    private suspend fun isSupportedByCurrentSyncContract(row: SyncQueueEntity): Boolean {
        return when (row.entityType) {
            "player", "scoring_rule" -> true
            "record" -> runCatching {
                val payload = JSONObject(row.payloadJson)
                payload.optString("tournamentMode", "BR").equals("BR", ignoreCase = true) &&
                    payload.optString("tournamentFormat", "SOLO").equals("SOLO", ignoreCase = true)
            }.getOrDefault(false)
            "match_stat" -> runCatching {
                val recordId = JSONObject(row.payloadJson).optString("recordId")
                val parent = database.recordDao().getRecord(recordId)
                parent?.tournamentMode == "BR" && parent.tournamentFormat == "SOLO"
            }.getOrDefault(false)
            "slot_history" -> runCatching {
                val recordId = JSONObject(row.payloadJson).optString("recordId")
                val parent = database.recordDao().getRecord(recordId)
                parent?.tournamentMode == "BR" && parent.tournamentFormat == "SOLO"
            }.getOrDefault(false)
            else -> false
        }
    }

    private suspend fun applyPlayer(id: String, payload: JSONObject) {
        val now = System.currentTimeMillis()
        val existing = database.playerDao().findById(id)
        val uid = payload.optString("freeFireUid").trim()
        require(uid.matches(Regex("^[0-9]{5,20}$"))) { "Remote player UID is invalid" }
        val player = PlayerEntity(
            id = id,
            playerName = payload.optString("displayName").trim().ifBlank { existing?.playerName ?: "Unknown player" },
            phoneNumber = payload.optString("mobileNumber", existing?.phoneNumber.orEmpty()),
            freeFireUid = uid,
            createdAt = payload.optLong("createdAt", existing?.createdAt ?: now),
            updatedAt = payload.optLong("updatedAt", now),
            isArchived = payload.optBoolean("archived", existing?.isArchived ?: false),
            // Legacy v1 events did not carry archivedAt; preserve them using the event update time.
            archivedAt = payload.optNullableLong("archivedAt")
                ?: if (payload.optBoolean("archived", existing?.isArchived ?: false)) payload.optLong("updatedAt", now) else null
        )
        database.playerDao().upsert(player)
    }

    private suspend fun applyRecord(id: String, payload: JSONObject) {
        val now = System.currentTimeMillis()
        val existing = database.recordDao().getRecord(id)
        val displayId = payload.optString("displayId").ifBlank { existing?.displayId ?: "SYNC-${id.take(8).uppercase()}" }
        val record = RecordEntity(
            id = id,
            displayId = displayId,
            recordName = payload.optString("recordName").ifBlank { existing?.recordName ?: "Imported record" },
            createdAt = payload.optLong("createdAt", existing?.createdAt ?: now),
            updatedAt = payload.optLong("updatedAt", now),
            killsWeight = payload.optInt("killsWeight", existing?.killsWeight ?: 50),
            damageWeight = payload.optInt("damageWeight", existing?.damageWeight ?: 30),
            survivalWeight = payload.optInt("survivalWeight", existing?.survivalWeight ?: 20),
            // Legacy v1 mapper hard-coded lowercase "active". Normalize that wire value.
            lifecycleStatus = payload.optString("status", existing?.lifecycleStatus ?: "ACTIVE").uppercase(Locale.US),
            finalizedAt = payload.optNullableLong("finalizedAt"),
            archivedAt = payload.optNullableLong("archivedAt"),
            statusBeforeArchive = payload.optNullableString("statusBeforeArchive"),
            reopenedAt = payload.optNullableLong("reopenedAt"),
            reopenReason = payload.optNullableString("reopenReason"),
            scoringVersion = payload.optInt("scoringVersion", existing?.scoringVersion ?: 1),
            tournamentMode = payload.optString("tournamentMode", existing?.tournamentMode ?: "BR").uppercase(Locale.US),
            tournamentFormat = payload.optString("tournamentFormat", existing?.tournamentFormat ?: "SOLO").uppercase(Locale.US)
        )
        require(record.lifecycleStatus in setOf("ACTIVE", "FINALIZED", "ARCHIVED")) {
            "Remote record lifecycle status is invalid"
        }
        require(record.lifecycleStatus != "FINALIZED" || record.finalizedAt != null) {
            "Remote finalized record is missing finalizedAt"
        }
        require(record.lifecycleStatus != "ARCHIVED" ||
            (record.archivedAt != null && record.statusBeforeArchive in setOf("ACTIVE", "FINALIZED"))) {
            "Remote archived record lifecycle metadata is incomplete"
        }
        require(record.lifecycleStatus == "ARCHIVED" ||
            (record.archivedAt == null && record.statusBeforeArchive == null)) {
            "Remote non-archived record contains archive metadata"
        }
        require(record.tournamentMode == "BR" && record.tournamentFormat == "SOLO") {
            "This server contract currently syncs BR Solo only. BR team formats and CS remain local until team-result sync is supported."
        }
        require(record.killsWeight + record.damageWeight + record.survivalWeight == 100 && record.scoringVersion in 1..2) {
            "Remote record scoring version or legacy snapshot is invalid"
        }
        database.recordDao().upsertRecord(record)
        if (existing == null) {
            database.recordDao().insertSlotsIfMissing(BrTeamLayout.createSlots(id, record.tournamentFormat, now))
        }
    }

    private suspend fun applyMatchStat(payload: JSONObject) {
        val recordId = payload.getString("recordId")
        val slotNumber = payload.getInt("slotNumber")
        require(slotNumber in 1..48) { "Remote slot number is outside 1..48" }
        val current = database.recordDao().findSlot(recordId, slotNumber)
            ?: error("Remote match-stat arrived before its record; retry after the record is synced")
        val playerId = payload.optNullableString("playerId")
        if (playerId != null && database.playerDao().findById(playerId) == null) {
            error("Remote match-stat arrived before its player; retry after the player is synced")
        }
        val updatedAt = payload.optLong("updatedAt", System.currentTimeMillis())
        val booyah = payload.optNullableBoolean("booyah")
        val eliminationNumber = payload.optNullableInt("eliminationNumber")
        val ownerRecord = database.recordDao().getRecord(recordId) ?: error("Remote record does not exist")
        require(ownerRecord.tournamentMode == "BR" && ownerRecord.tournamentFormat == "SOLO") {
            "Team-mode match statistics cannot be applied until the server sync contract includes team outcomes."
        }
        val payloadScoringVersion = payload.getInt("scoringVersion")
        require(payloadScoringVersion == ownerRecord.scoringVersion) {
            "Remote match-stat scoring version does not match its parent record"
        }
        if (ownerRecord.scoringVersion == 2) {
            require(payload.isNull("damage") && payload.isNull("survivalSeconds")) {
                "Current scoring records cannot contain retired metric values"
            }
            require(eliminationNumber == null || eliminationNumber in 1..48) { "Remote elimination number is invalid" }
            require(booyah != true || eliminationNumber == 1) { "Remote Booyah must belong to elimination number 1" }
            if (eliminationNumber != null) {
                val duplicate = database.recordDao().findOtherSlotWithEliminationNumber(recordId, eliminationNumber, slotNumber)
                require(duplicate == null) { "Remote elimination number conflicts with another player slot" }
            }
        } else {
            require(eliminationNumber == null) { "Historical records cannot receive current elimination numbers" }
        }
        val player = playerId?.let { database.playerDao().findById(it) }
        val next = current.copy(
            playerId = playerId,
            assignedAt = payload.optNullableLong("assignedAt"),
            updatedAt = updatedAt,
            kills = payload.optNullableInt("kills"),
            eliminationNumber = eliminationNumber,
            damage = payload.optNullableInt("damage"),
            survivalSeconds = payload.optNullableInt("survivalSeconds"),
            booyah = booyah,
            statsUpdatedAt = payload.optNullableLong("statsUpdatedAt"),
            // Legacy v1 events lacked identity snapshots; fallback to the registry once.
            playerNameSnapshot = payload.optNullableString("playerNameSnapshot") ?: player?.playerName,
            freeFireUidSnapshot = payload.optNullableString("freeFireUidSnapshot") ?: player?.freeFireUid
        )
        database.recordDao().updateSlot(next)
    }

    private suspend fun applySlotHistory(id: String, payload: JSONObject) {
        val row = com.zulfiqaresports.app.data.local.RecordSlotHistoryEntity(
            id = id,
            recordId = payload.getString("recordId"),
            slotNumber = payload.getInt("slotNumber"),
            previousPlayerId = payload.optNullableString("previousPlayerId"),
            newPlayerId = payload.optNullableString("newPlayerId"),
            changedAt = payload.getLong("changedAt")
        )
        val parent = database.recordDao().getRecord(row.recordId)
            ?: error("Slot history arrived before its record")
        require(parent.tournamentMode == "BR" && parent.tournamentFormat == "SOLO") {
            "Team-mode slot history cannot be applied by the current server sync contract."
        }
        database.recordDao().upsertHistory(listOf(row))
    }

    private suspend fun applyScoringRule(id: String, payload: JSONObject) {
        val settings = ScoringSettingsEntity(
            id = id,
            killsWeight = payload.getInt("killsWeight"),
            damageWeight = payload.getInt("damageWeight"),
            survivalWeight = payload.getInt("survivalWeight"),
            updatedAt = payload.optLong("updatedAt", System.currentTimeMillis())
        )
        require(settings.killsWeight + settings.damageWeight + settings.survivalWeight == 100) {
            "Remote scoring weights must total 100"
        }
        database.scoringSettingsDao().save(settings)
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else getString(key)

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (!has(key) || isNull(key)) null else getInt(key)

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else getLong(key)

    private fun JSONObject.optNullableBoolean(key: String): Boolean? =
        if (!has(key) || isNull(key)) null else getBoolean(key)

    private companion object { const val CURSOR_KEY = "server_cursor" }
}

package com.zulfiqaresports.app.security.backup

import android.content.Context
import androidx.room.withTransaction
import com.zulfiqaresports.app.data.local.PlayerEntity
import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordPlayerSlotEntity
import com.zulfiqaresports.app.data.local.RecordTeamEntity
import com.zulfiqaresports.app.data.local.RecordSlotHistoryEntity
import com.zulfiqaresports.app.data.local.ScoringSettingsEntity
import com.zulfiqaresports.app.data.local.ZulfiqarDatabase
import com.zulfiqaresports.app.domain.PlayerInputValidator
import com.zulfiqaresports.app.domain.BrTeamLayout
import com.zulfiqaresports.app.domain.CsMatchLayout
import com.zulfiqaresports.app.domain.TournamentSlotLayout
import com.zulfiqaresports.app.security.audit.AdminAuditLogEntity
import com.zulfiqaresports.app.sync.data.SyncEntityVersionEntity
import com.zulfiqaresports.app.sync.data.SyncMetadataEntity
import com.zulfiqaresports.app.sync.data.SyncQueueEntity
import org.json.JSONArray
import org.json.JSONObject

/** Real JSON-table snapshot and transactional restore adapter for Room schema 12; reads legacy schemas 7–11. */
class RoomDatabaseBackupAdapter(
    private val context: Context,
    private val database: ZulfiqarDatabase
) : BackupSnapshotSource, BackupRestoreTarget {

    override suspend fun createSnapshot(): BackupPayload = database.withTransaction {
        verifyDatabaseIntegrity()
        // Ensure a valid default scoring row exists even if backup is opened very early after first launch.
        database.scoringSettingsDao().insertIfMissing(ScoringSettingsEntity())
        val entries = linkedMapOf(
            PLAYERS to playersToJson(database.playerDao().allPlayers()),
            RECORDS to recordsToJson(database.recordDao().allRecords()),
            SLOTS to slotsToJson(database.recordDao().allSlots()),
            TEAMS to teamsToJson(database.recordDao().allTeams()),
            HISTORY to historyToJson(database.recordDao().allHistory()),
            SCORING to scoringToJson(database.scoringSettingsDao().allSettings()),
            AUDIT to auditToJson(database.adminAuditLogDao().allEvents()),
            VERSIONS to versionsToJson(database.syncStateDao().allVersions()),
            METADATA to metadataToJson(database.syncStateDao().allMetadata()),
            QUEUE to queueToJson(database.syncQueueDao().allRows().filter { it.state != "SYNCED" })
        ).mapValues { it.value.toByteArray(Charsets.UTF_8) }
        val versionName = runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "unknown"
        BackupPayload(schemaVersion = DATABASE_SCHEMA_VERSION, appVersion = versionName, entries = entries)
    }

    override suspend fun validate(backup: DecodedBackup) {
        require(backup.schemaVersion in SUPPORTED_BACKUP_SCHEMAS) {
            "Backup database schema ${backup.schemaVersion} is not supported by this app (supported: ${SUPPORTED_BACKUP_SCHEMAS.joinToString()})."
        }
        val required = setOf(PLAYERS, RECORDS, SLOTS, HISTORY, SCORING, AUDIT, VERSIONS, METADATA, QUEUE)
        val expectedEntries = if (backup.schemaVersion >= 12) required + TEAMS else required
        require(backup.entries.keys == expectedEntries) { "Backup is missing required database tables or contains unsupported entries" }

        val players = readPlayers(backup)
        val records = readRecords(backup)
        val slots = readSlots(backup, players)
        val teams = readTeams(backup, records)
        val history = readHistory(backup)
        val scoring = readScoring(backup)
        val audit = readAudit(backup)
        val versions = readVersions(backup)
        val metadata = readMetadata(backup)
        val queue = readQueue(backup)
        require(queue.map { it.changeId }.toSet().size == queue.size) { "Backup contains duplicate sync change IDs" }
        require(queue.all {
            it.changeId.isNotBlank() && it.deviceId.isNotBlank() && it.entityId.isNotBlank() &&
                it.createdAtEpochMillis > 0 && it.payloadJson.length <= MAX_SYNC_PAYLOAD_CHARS &&
                it.entityType in SUPPORTED_SYNC_ENTITY_TYPES &&
                it.operation == "UPSERT" && it.baseVersion >= 0 && it.version >= 0 && it.version == it.baseVersion + 1 &&
                it.state in SUPPORTED_SYNC_QUEUE_STATES
        }) { "Backup contains invalid pending sync changes" }
        queue.forEach { require(runCatching { JSONObject(it.payloadJson) }.isSuccess) { "Backup contains invalid sync payload JSON" } }
        require(versions.map { it.entityType to it.entityId }.toSet().size == versions.size) { "Backup contains duplicate entity versions" }
        require(versions.all {
            it.entityType in SUPPORTED_SYNC_ENTITY_TYPES && it.entityId.isNotBlank() && it.version >= 0
        }) { "Backup contains invalid entity version metadata" }
        require(metadata.map { it.key }.toSet().size == metadata.size && metadata.all { it.key.isNotBlank() && it.key.length <= 120 && it.value >= 0 }) {
            "Backup contains invalid sync metadata"
        }
        require(audit.map { it.eventId }.toSet().size == audit.size) { "Backup contains duplicate audit event IDs" }
        require(audit.all { event ->
            event.eventId.isNotBlank() && event.eventId.length <= 100 &&
                event.actorId.isNotBlank() && event.actorId.length <= 100 &&
                event.actorRole.isNotBlank() && event.actorRole.length <= 40 &&
                event.action.matches(Regex("[a-zA-Z0-9_.-]{2,80}")) &&
                (event.targetType == null || event.targetType.length <= 60) &&
                (event.targetId == null || (event.targetId.length <= 120 &&
                    !event.targetId.matches(Regex("[0-9]{6,15}")))) &&
                event.createdAtEpochMillis > 0 && event.safeMetadataJson.length <= MAX_AUDIT_METADATA_CHARS &&
                runCatching { JSONObject(event.safeMetadataJson) }.isSuccess &&
                !PHONE_LIKE_VALUE.containsMatchIn(event.safeMetadataJson)
        }) { "Backup contains invalid or unsafe local activity history" }

        val playerIds = players.map { it.id }
        require(playerIds.size == playerIds.toSet().size) { "Backup contains duplicate player IDs" }
        val uids = players.map { it.freeFireUid }
        require(uids.size == uids.toSet().size) { "Backup contains duplicate Free Fire UIDs" }
        require(players.all { player ->
            val normalized = runCatching {
                PlayerInputValidator.validate(player.playerName, player.phoneNumber, player.freeFireUid)
            }.getOrNull()
            player.id.isNotBlank() && normalized != null &&
                normalized.name == player.playerName &&
                normalized.phone == player.phoneNumber &&
                normalized.freeFireUid == player.freeFireUid &&
                player.createdAt > 0 && player.updatedAt > 0 &&
                (player.archivedAt == null || (player.isArchived && player.archivedAt > 0)) &&
                (player.isArchived || player.archivedAt == null)
        }) { "Backup contains invalid or non-normalized player identity data" }
        val recordIds = records.map { it.id }
        require(recordIds.size == recordIds.toSet().size) { "Backup contains duplicate record IDs" }
        val displayIds = records.map { it.displayId }
        require(displayIds.size == displayIds.toSet().size) { "Backup contains duplicate record display IDs" }
        val slotKeys = slots.map { it.recordId to it.slotNumber }
        require(slotKeys.size == slotKeys.toSet().size) { "Backup contains duplicate record slots" }
        require(slots.all { it.recordId in recordIds && it.slotNumber in 1..48 }) { "Backup contains an invalid record slot" }
        require(slots.all { it.playerId == null || it.playerId in playerIds }) { "Backup contains a slot referencing a missing player" }
        val recordPlayerAssignments = slots.filter { it.playerId != null }.map { it.recordId to it.playerId }
        require(recordPlayerAssignments.size == recordPlayerAssignments.toSet().size) {
            "Backup assigns the same player more than once in a record"
        }
        val playersById = players.associateBy { it.id }
        require(slots.all { slot ->
            val snapshotValid = if (slot.playerId == null) {
                slot.playerNameSnapshot == null && slot.freeFireUidSnapshot == null
            } else {
                val snapshotName = slot.playerNameSnapshot
                val snapshotUid = slot.freeFireUidSnapshot
                snapshotName != null && snapshotName.length in 2..60 &&
                    snapshotName == snapshotName.trim().replace(Regex("\\s+"), " ") &&
                    snapshotUid?.matches(Regex("^[0-9]{5,20}$")) == true &&
                    slot.playerId in playersById
            }
            slot.updatedAt > 0 && snapshotValid &&
                (if (slot.playerId == null) slot.assignedAt == null
                 else slot.assignedAt != null && slot.assignedAt in 1..slot.updatedAt) &&
                (slot.statsUpdatedAt == null || slot.statsUpdatedAt in 1..slot.updatedAt) &&
                (slot.playerId != null || (slot.kills == null && slot.damage == null &&
                    slot.survivalSeconds == null && slot.booyah == null && slot.statsUpdatedAt == null && slot.eliminationNumber == null)) &&
                (slot.eliminationNumber == null || slot.eliminationNumber in 1..48) &&
                (!(slot.kills != null || slot.damage != null || slot.survivalSeconds != null || slot.booyah != null || slot.eliminationNumber != null) ||
                    (slot.statsUpdatedAt != null && slot.statsUpdatedAt > 0))
        }) { "Backup contains inconsistent player-slot assignment, identity snapshot or statistics data" }
        require(records.all { record ->
            record.id.isNotBlank() && record.displayId.isNotBlank() && record.displayId.length <= 64 &&
                record.recordName.length in 2..48 &&
                record.recordName == record.recordName.trim().replace(Regex("\\s+"), " ") &&
                record.createdAt > 0 && record.updatedAt > 0 &&
                record.killsWeight in 0..100 && record.damageWeight in 0..100 &&
                record.survivalWeight in 0..100 &&
                record.killsWeight + record.damageWeight + record.survivalWeight == 100 &&
                record.scoringVersion in 1..2 &&
                (record.scoringVersion != 2 || (record.killsWeight == 100 && record.damageWeight == 0 && record.survivalWeight == 0)) &&
                record.lifecycleStatus in setOf("ACTIVE", "FINALIZED", "ARCHIVED") &&
                (record.finalizedAt == null || record.finalizedAt > 0) &&
                (record.lifecycleStatus != "FINALIZED" || record.finalizedAt != null) &&
                (if (record.lifecycleStatus == "ARCHIVED") {
                    record.archivedAt != null && record.archivedAt > 0 &&
                        record.statusBeforeArchive in setOf("ACTIVE", "FINALIZED")
                } else record.archivedAt == null && record.statusBeforeArchive == null) &&
                (record.statusBeforeArchive != "FINALIZED" || record.finalizedAt != null) &&
                (record.reopenedAt == null || record.reopenedAt > 0) &&
                ((record.reopenedAt == null && record.reopenReason == null) ||
                    (record.reopenedAt != null && record.reopenReason != null &&
                        record.reopenReason.length in 5..240 &&
                        record.reopenReason == record.reopenReason.trim().replace(Regex("\\s+"), " ")))
        }) { "Backup contains invalid record scoring or lifecycle state" }
        require(records.all { TournamentSlotLayout.supports(it.tournamentMode, it.tournamentFormat) }) {
            "Backup contains an unsupported tournament mode or format"
        }
        records.forEach { record ->
            val recordSlots = slots.filter { it.recordId == record.id }
            require(TournamentSlotLayout.hasValidLayout(record.tournamentMode, record.tournamentFormat, recordSlots)) {
                "Backup contains an invalid ${record.tournamentMode} ${record.tournamentFormat} team-slot layout"
            }
        }
        val teamKeys = teams.map { it.recordId to it.teamNumber }
        require(teamKeys.size == teamKeys.toSet().size) { "Backup contains duplicate record team rows" }
        require(teams.all { team -> team.recordId in recordIds && team.teamNumber >= 1 && team.updatedAt > 0 }) {
            "Backup contains an invalid record team row"
        }
        records.forEach { record ->
            val grouped = TournamentSlotLayout.isGrouped(record.tournamentMode, record.tournamentFormat)
            val expectedCount = if (grouped) TournamentSlotLayout.teamCount(record.tournamentMode, record.tournamentFormat) else 0
            val recordTeams = teams.filter { it.recordId == record.id }
            val expectedTeamNumbers = if (expectedCount == 0) emptySet() else (1..expectedCount).toSet()
            require(recordTeams.size == expectedCount && recordTeams.map { it.teamNumber }.toSet() == expectedTeamNumbers) {
                "Backup contains an incomplete ${record.tournamentMode} ${record.tournamentFormat} team result layout"
            }
            require(recordTeams.all { team ->
                (team.placementNumber == null || team.placementNumber in 1..expectedCount) &&
                    (!team.booyah || team.placementNumber == 1)
            }) { "Backup contains an invalid team placement or Booyah assignment" }
            val placements = recordTeams.mapNotNull { it.placementNumber }
            require(placements.size == placements.toSet().size) { "Backup contains duplicate team placements" }
            require(recordTeams.count { it.booyah } <= 1) { "Backup contains more than one Booyah team" }
            if (record.tournamentMode == "CS") {
                val winner = recordTeams.singleOrNull { it.booyah }
                require(winner == null || (winner.placementNumber == 1 && recordTeams.single { it.teamNumber != winner.teamNumber }.placementNumber == 2)) {
                    "CS backup must map the Booyah team to winner and the other team to runner-up."
                }
                require(winner != null || recordTeams.all { it.placementNumber == null }) {
                    "CS placement values cannot be set before a Booyah winner is selected."
                }
            }
            if (record.tournamentMode == "LONE_WOLF") {
                require(recordTeams.none { it.booyah }) {
                    "Lone Wolf backup cannot contain a CS Booyah flag."
                }
                val placements = recordTeams.mapNotNull { it.placementNumber }
                require(placements.isEmpty() || (placements.size == 2 && placements.toSet() == setOf(1, 2))) {
                    "Lone Wolf backup must have either no winner or one winner and one runner-up."
                }
            }
        }
        require(slots.all {
            (it.kills == null || it.kills in 0..999) &&
                (it.damage == null || it.damage in 0..999_999) &&
                (it.survivalSeconds == null || it.survivalSeconds in 0..86_400) &&
                (it.eliminationNumber == null || it.eliminationNumber in 1..48)
        }) { "Backup contains negative or out-of-range match statistics" }
        records.filter { it.scoringVersion == 2 }.forEach { record ->
            val assignedSlots = slots.filter { it.recordId == record.id && it.playerId != null }
            require(assignedSlots.all { it.damage == null && it.survivalSeconds == null }) {
                "Current-scoring backups cannot contain retired metric values"
            }
            val eliminationNumbers = assignedSlots.mapNotNull { it.eliminationNumber }
            require(eliminationNumbers.size == eliminationNumbers.toSet().size) { "Backup contains duplicate elimination numbers in a current-scoring record" }
            require(assignedSlots.count { it.booyah == true } <= 1 && assignedSlots.filter { it.booyah == true }.all { it.eliminationNumber == 1 }) {
                "Backup contains an invalid Booyah assignment"
            }
        }
        require(records.all { record ->
            slots.count { it.recordId == record.id } == TournamentSlotLayout.playerCapacity(record.tournamentMode, record.tournamentFormat)
        }) {
            "Each record must contain the exact player-slot count for its selected mode and format"
        }
        require(history.map { it.id }.toSet().size == history.size) { "Backup contains duplicate replacement history IDs" }
        require(history.all {
            it.id.isNotBlank() && it.recordId in recordIds && it.slotNumber in 1..48 && it.changedAt > 0 &&
                (it.previousPlayerId != null || it.newPlayerId != null) && it.previousPlayerId != it.newPlayerId
        }) {
            "Backup contains invalid replacement history"
        }
        require(history.all { it.previousPlayerId == null || it.previousPlayerId in playerIds }) { "Backup history references a missing previous player" }
        require(history.all { it.newPlayerId == null || it.newPlayerId in playerIds }) { "Backup history references a missing new player" }
        require(scoring.all {
            it.killsWeight in 0..100 && it.damageWeight in 0..100 && it.survivalWeight in 0..100 &&
                it.killsWeight + it.damageWeight + it.survivalWeight == 100
        }) {
            "Backup contains scoring weights that do not total 100"
        }
        require(scoring.map { it.id }.toSet().size == scoring.size) { "Backup contains duplicate scoring settings" }
        require(scoring.count { it.id == ScoringSettingsEntity.DEFAULT_ID } == 1) {
            "Backup must contain exactly one default scoring configuration"
        }
    }

    override suspend fun restore(backup: DecodedBackup) {
        validate(backup)
        val players = readPlayers(backup)
        val records = readRecords(backup)
        val slots = readSlots(backup, players)
        val teams = readTeams(backup, records)
        val history = readHistory(backup)
        val scoring = readScoring(backup)
        val audit = readAudit(backup)
        val versions = readVersions(backup)
        val metadata = readMetadata(backup)
        // Preserve journal identity and state exactly. In particular, an ERROR row must not
        // silently become eligible for a future push merely because a backup was restored.
        val queue = readQueue(backup)

        // One Room/SQLite transaction ensures a failed restore rolls back to the old database state.
        database.withTransaction {
            database.recordDao().clearHistory()
            database.recordDao().clearTeams()
            database.recordDao().clearSlots()
            database.recordDao().clearRecords()
            database.playerDao().clearAll()
            database.scoringSettingsDao().clearAll()
            database.adminAuditLogDao().clearAll()
            database.syncQueueDao().clearAll()
            database.syncStateDao().clearVersions()
            database.syncStateDao().clearMetadata()

            database.playerDao().upsertAll(players)
            database.recordDao().upsertRecordList(records)
            database.recordDao().upsertSlots(slots)
            if (teams.isNotEmpty()) database.recordDao().upsertTeams(teams)
            database.recordDao().upsertHistory(history)
            database.scoringSettingsDao().saveAll(scoring)
            if (audit.isNotEmpty()) database.adminAuditLogDao().restoreAll(audit)
            if (versions.isNotEmpty()) database.syncStateDao().saveVersions(versions)
            if (metadata.isNotEmpty()) database.syncStateDao().saveMetadataRows(metadata)
            if (queue.isNotEmpty()) database.syncQueueDao().restoreRows(queue)
            verifyDatabaseIntegrity()
        }
    }

    /** Run while Room holds the transaction so corruption or FK violations abort the restore. */
    private fun verifyDatabaseIntegrity() {
        val sqlite = database.openHelper.writableDatabase
        val quickCheckPassed = sqlite.query("PRAGMA quick_check").use { cursor ->
            cursor.moveToFirst() && cursor.getString(0) == "ok" && !cursor.moveToNext()
        }
        check(quickCheckPassed) { "SQLite quick_check failed; transaction will be rolled back" }
        val hasForeignKeyViolations = sqlite.query("PRAGMA foreign_key_check").use { cursor -> cursor.moveToFirst() }
        check(!hasForeignKeyViolations) { "SQLite foreign_key_check failed; transaction will be rolled back" }
    }

    private fun readPlayers(backup: DecodedBackup) = JSONArray(String(backup.entries.getValue(PLAYERS), Charsets.UTF_8)).let { a ->
        buildList { for (i in 0 until a.length()) { val o = a.getJSONObject(i); add(PlayerEntity(
            id = o.getString("id"), playerName = o.getString("playerName"), phoneNumber = o.getString("phoneNumber"),
            freeFireUid = o.getString("freeFireUid"), createdAt = o.getLong("createdAt"), updatedAt = o.getLong("updatedAt"),
            isArchived = o.optBoolean("isArchived"), archivedAt = o.nullableLong("archivedAt")
        )) } }
    }

    private fun readRecords(backup: DecodedBackup) = JSONArray(String(backup.entries.getValue(RECORDS), Charsets.UTF_8)).let { a ->
        buildList { for (i in 0 until a.length()) { val o = a.getJSONObject(i); add(RecordEntity(
            id = o.getString("id"), displayId = o.getString("displayId"), recordName = o.getString("recordName"),
            createdAt = o.getLong("createdAt"), updatedAt = o.getLong("updatedAt"),
            killsWeight = o.getInt("killsWeight"), damageWeight = o.getInt("damageWeight"), survivalWeight = o.getInt("survivalWeight"),
            lifecycleStatus = o.optString("lifecycleStatus", "ACTIVE"),
            finalizedAt = o.nullableLong("finalizedAt"),
            archivedAt = o.nullableLong("archivedAt"),
            statusBeforeArchive = o.nullableString("statusBeforeArchive"),
            reopenedAt = o.nullableLong("reopenedAt"),
            reopenReason = o.nullableString("reopenReason"),
            scoringVersion = o.optInt("scoringVersion", 1),
            tournamentMode = o.optString("tournamentMode", "BR"),
            tournamentFormat = o.optString("tournamentFormat", "SOLO")
        )) } }
    }

    private fun readSlots(backup: DecodedBackup, players: List<PlayerEntity>) = JSONArray(String(backup.entries.getValue(SLOTS), Charsets.UTF_8)).let { a ->
        val playersById = players.associateBy { it.id }
        buildList {
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val playerId = o.nullableString("playerId")
                val registryPlayer = playerId?.let(playersById::get)
                // Schema 7 backups did not contain immutable per-record identity fields.
                // Safely seed them from the registry at restore time; schema 8 keeps the historical values.
                val legacySnapshotFallback = BackupSchemaCompatibility.shouldBackfillHistoricalIdentitySnapshots(backup.schemaVersion)
                val playerNameSnapshot = o.nullableString("playerNameSnapshot")
                    ?: if (legacySnapshotFallback) registryPlayer?.playerName else null
                val freeFireUidSnapshot = o.nullableString("freeFireUidSnapshot")
                    ?: if (legacySnapshotFallback) registryPlayer?.freeFireUid else null
                add(RecordPlayerSlotEntity(
                    recordId = o.getString("recordId"), slotNumber = o.getInt("slotNumber"), playerId = playerId,
                    playerNameSnapshot = playerNameSnapshot,
                    freeFireUidSnapshot = freeFireUidSnapshot,
                    assignedAt = o.nullableLong("assignedAt"), updatedAt = o.getLong("updatedAt"),
                    kills = o.nullableInt("kills"), damage = o.nullableInt("damage"), survivalSeconds = o.nullableInt("survivalSeconds"),
                    booyah = o.nullableBoolean("booyah"), statsUpdatedAt = o.nullableLong("statsUpdatedAt"),
                    eliminationNumber = o.nullableInt("eliminationNumber"),
                    teamNumber = o.nullableInt("teamNumber"),
                    teamMemberPosition = o.nullableInt("teamMemberPosition")
                ))
            }
        }
    }

    private fun readTeams(backup: DecodedBackup, records: List<RecordEntity>): List<RecordTeamEntity> {
        if (backup.schemaVersion < 12) {
            return records.flatMap { record -> BrTeamLayout.createTeams(record.id, record.tournamentFormat, record.updatedAt) }
        }
        return JSONArray(String(backup.entries.getValue(TEAMS), Charsets.UTF_8)).let { array ->
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    add(RecordTeamEntity(
                        recordId = item.getString("recordId"),
                        teamNumber = item.getInt("teamNumber"),
                        placementNumber = item.nullableInt("placementNumber"),
                        booyah = item.optBoolean("booyah", false),
                        updatedAt = item.getLong("updatedAt")
                    ))
                }
            }
        }
    }

    private fun readHistory(backup: DecodedBackup) = JSONArray(String(backup.entries.getValue(HISTORY), Charsets.UTF_8)).let { a ->
        buildList { for (i in 0 until a.length()) { val o = a.getJSONObject(i); add(RecordSlotHistoryEntity(
            id = o.getString("id"), recordId = o.getString("recordId"), slotNumber = o.getInt("slotNumber"),
            previousPlayerId = o.nullableString("previousPlayerId"), newPlayerId = o.nullableString("newPlayerId"), changedAt = o.getLong("changedAt")
        )) } }
    }

    private fun readScoring(backup: DecodedBackup) = JSONArray(String(backup.entries.getValue(SCORING), Charsets.UTF_8)).let { a ->
        buildList { for (i in 0 until a.length()) { val o = a.getJSONObject(i); add(ScoringSettingsEntity(
            id = o.getString("id"), killsWeight = o.getInt("killsWeight"), damageWeight = o.getInt("damageWeight"),
            survivalWeight = o.getInt("survivalWeight"), updatedAt = o.getLong("updatedAt")
        )) } }
    }

    private fun readAudit(backup: DecodedBackup) = JSONArray(String(backup.entries.getValue(AUDIT), Charsets.UTF_8)).let { a ->
        buildList { for (i in 0 until a.length()) { val o = a.getJSONObject(i); add(AdminAuditLogEntity(
            eventId = o.getString("eventId"), actorId = o.getString("actorId"), actorRole = o.getString("actorRole"),
            action = o.getString("action"), targetType = o.nullableString("targetType"), targetId = o.nullableString("targetId"),
            safeMetadataJson = o.getString("safeMetadataJson"), createdAtEpochMillis = o.getLong("createdAtEpochMillis")
        )) } }
    }

    private fun readVersions(backup: DecodedBackup) = JSONArray(String(backup.entries.getValue(VERSIONS), Charsets.UTF_8)).let { a ->
        buildList { for (i in 0 until a.length()) { val o = a.getJSONObject(i); add(SyncEntityVersionEntity(
            entityType = o.getString("entityType"), entityId = o.getString("entityId"), version = o.getLong("version")
        )) } }
    }


    private fun readQueue(backup: DecodedBackup) = JSONArray(String(backup.entries.getValue(QUEUE), Charsets.UTF_8)).let { a ->
        buildList { for (i in 0 until a.length()) { val o = a.getJSONObject(i); add(SyncQueueEntity(
            changeId = o.getString("changeId"), deviceId = o.getString("deviceId"), entityType = o.getString("entityType"),
            entityId = o.getString("entityId"), baseVersion = o.getLong("baseVersion"), version = o.getLong("version"),
            operation = o.getString("operation"), payloadJson = o.getString("payloadJson"),
            createdAtEpochMillis = o.getLong("createdAtEpochMillis"), state = o.getString("state"),
            lastError = o.nullableString("lastError")
        )) } }
    }

    private fun readMetadata(backup: DecodedBackup) = JSONArray(String(backup.entries.getValue(METADATA), Charsets.UTF_8)).let { a ->
        buildList { for (i in 0 until a.length()) { val o = a.getJSONObject(i); add(SyncMetadataEntity(o.getString("key"), o.getLong("value"))) } }
    }

    private fun playersToJson(rows: List<PlayerEntity>) = JSONArray().apply { rows.forEach { put(JSONObject()
        .put("id", it.id).put("playerName", it.playerName).put("phoneNumber", it.phoneNumber).put("freeFireUid", it.freeFireUid)
        .put("createdAt", it.createdAt).put("updatedAt", it.updatedAt).put("isArchived", it.isArchived).put("archivedAt", it.archivedAt ?: JSONObject.NULL)) } }.toString()

    private fun recordsToJson(rows: List<RecordEntity>) = JSONArray().apply { rows.forEach { put(JSONObject()
        .put("id", it.id).put("displayId", it.displayId).put("recordName", it.recordName).put("createdAt", it.createdAt)
        .put("updatedAt", it.updatedAt).put("killsWeight", it.killsWeight).put("damageWeight", it.damageWeight).put("survivalWeight", it.survivalWeight)
        .put("lifecycleStatus", it.lifecycleStatus).put("finalizedAt", it.finalizedAt ?: JSONObject.NULL)
        .put("archivedAt", it.archivedAt ?: JSONObject.NULL).put("statusBeforeArchive", it.statusBeforeArchive ?: JSONObject.NULL)
        .put("reopenedAt", it.reopenedAt ?: JSONObject.NULL).put("reopenReason", it.reopenReason ?: JSONObject.NULL)
        .put("scoringVersion", it.scoringVersion).put("tournamentMode", it.tournamentMode)
        .put("tournamentFormat", it.tournamentFormat)) } }.toString()

    private fun slotsToJson(rows: List<RecordPlayerSlotEntity>) = JSONArray().apply { rows.forEach { put(JSONObject()
        .put("recordId", it.recordId).put("slotNumber", it.slotNumber).put("playerId", it.playerId ?: JSONObject.NULL)
        .put("playerNameSnapshot", it.playerNameSnapshot ?: JSONObject.NULL)
        .put("freeFireUidSnapshot", it.freeFireUidSnapshot ?: JSONObject.NULL)
        .put("assignedAt", it.assignedAt ?: JSONObject.NULL).put("updatedAt", it.updatedAt).put("kills", it.kills ?: JSONObject.NULL)
        .put("damage", it.damage ?: JSONObject.NULL).put("survivalSeconds", it.survivalSeconds ?: JSONObject.NULL)
        .put("booyah", it.booyah ?: JSONObject.NULL).put("statsUpdatedAt", it.statsUpdatedAt ?: JSONObject.NULL)
        .put("eliminationNumber", it.eliminationNumber ?: JSONObject.NULL)
        .put("teamNumber", it.teamNumber ?: JSONObject.NULL)
        .put("teamMemberPosition", it.teamMemberPosition ?: JSONObject.NULL)) } }.toString()

    private fun teamsToJson(rows: List<RecordTeamEntity>) = JSONArray().apply { rows.forEach { put(JSONObject()
        .put("recordId", it.recordId).put("teamNumber", it.teamNumber)
        .put("placementNumber", it.placementNumber ?: JSONObject.NULL)
        .put("booyah", it.booyah).put("updatedAt", it.updatedAt)) } }.toString()

    private fun historyToJson(rows: List<RecordSlotHistoryEntity>) = JSONArray().apply { rows.forEach { put(JSONObject()
        .put("id", it.id).put("recordId", it.recordId).put("slotNumber", it.slotNumber)
        .put("previousPlayerId", it.previousPlayerId ?: JSONObject.NULL).put("newPlayerId", it.newPlayerId ?: JSONObject.NULL)
        .put("changedAt", it.changedAt)) } }.toString()

    private fun scoringToJson(rows: List<ScoringSettingsEntity>) = JSONArray().apply { rows.forEach { put(JSONObject()
        .put("id", it.id).put("killsWeight", it.killsWeight).put("damageWeight", it.damageWeight)
        .put("survivalWeight", it.survivalWeight).put("updatedAt", it.updatedAt)) } }.toString()

    private fun auditToJson(rows: List<AdminAuditLogEntity>) = JSONArray().apply { rows.forEach { put(JSONObject()
        .put("eventId", it.eventId).put("actorId", it.actorId).put("actorRole", it.actorRole).put("action", it.action)
        .put("targetType", it.targetType ?: JSONObject.NULL).put("targetId", it.targetId ?: JSONObject.NULL)
        .put("safeMetadataJson", it.safeMetadataJson).put("createdAtEpochMillis", it.createdAtEpochMillis)) } }.toString()

    private fun versionsToJson(rows: List<SyncEntityVersionEntity>) = JSONArray().apply { rows.forEach { put(JSONObject()
        .put("entityType", it.entityType).put("entityId", it.entityId).put("version", it.version)) } }.toString()


    private fun queueToJson(rows: List<SyncQueueEntity>) = JSONArray().apply { rows.forEach { put(JSONObject()
        .put("changeId", it.changeId).put("deviceId", it.deviceId).put("entityType", it.entityType).put("entityId", it.entityId)
        .put("baseVersion", it.baseVersion).put("version", it.version).put("operation", it.operation)
        .put("payloadJson", it.payloadJson).put("createdAtEpochMillis", it.createdAtEpochMillis).put("state", it.state)
        .put("lastError", it.lastError ?: JSONObject.NULL)) } }.toString()

    private fun metadataToJson(rows: List<SyncMetadataEntity>) = JSONArray().apply { rows.forEach { put(JSONObject()
        .put("key", it.key).put("value", it.value)) } }.toString()

    private fun JSONObject.nullableString(key: String): String? = if (isNull(key)) null else getString(key)
    private fun JSONObject.nullableLong(key: String): Long? = if (isNull(key)) null else getLong(key)
    private fun JSONObject.nullableInt(key: String): Int? = if (isNull(key)) null else getInt(key)
    private fun JSONObject.nullableBoolean(key: String): Boolean? = if (isNull(key)) null else getBoolean(key)

    private companion object {
        const val DATABASE_SCHEMA_VERSION = BackupSchemaCompatibility.CURRENT_DATABASE_SCHEMA
        private val SUPPORTED_BACKUP_SCHEMAS = BackupSchemaCompatibility.supportedDatabaseSchemas
        val SUPPORTED_SYNC_ENTITY_TYPES = setOf("player", "record", "match_stat", "slot_history", "scoring_rule")
        val SUPPORTED_SYNC_QUEUE_STATES = setOf("PENDING", "CONFLICT", "ERROR", "RESOLVED")
        const val MAX_SYNC_PAYLOAD_CHARS = 1_000_000
        const val MAX_AUDIT_METADATA_CHARS = 4_096
        val PHONE_LIKE_VALUE = Regex("(?<![0-9])\\+?[0-9]{7,15}(?![0-9])")
        const val PLAYERS = "database/players.json"
        const val RECORDS = "database/records.json"
        const val SLOTS = "database/record_player_slots.json"
        const val TEAMS = "database/record_teams.json"
        const val HISTORY = "database/record_slot_history.json"
        const val SCORING = "database/scoring_settings.json"
        const val AUDIT = "database/admin_audit_log.json"
        const val VERSIONS = "database/sync_entity_versions.json"
        const val METADATA = "database/sync_metadata.json"
        const val QUEUE = "database/sync_queue.json"
    }
}

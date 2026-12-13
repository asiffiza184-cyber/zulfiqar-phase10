package com.zulfiqaresports.app.data

import androidx.room.withTransaction
import com.zulfiqaresports.app.data.local.PlayerDao
import com.zulfiqaresports.app.data.local.PlayerEntity
import com.zulfiqaresports.app.data.local.ZulfiqarDatabase
import com.zulfiqaresports.app.domain.PlayerInputValidator
import com.zulfiqaresports.app.security.audit.AdminAuditLogger
import com.zulfiqaresports.app.security.audit.AuditActor
import kotlinx.coroutines.flow.Flow

class PlayerRepository(
    private val database: ZulfiqarDatabase,
    private val playerDao: PlayerDao,
    private val journal: ChangeJournal,
    private val auditLogger: AdminAuditLogger,
    private val auditActor: () -> AuditActor
) {
    fun observePlayers(includeArchived: Boolean): Flow<List<PlayerEntity>> =
        playerDao.observePlayers(includeArchived)

    fun searchPlayers(
        query: String,
        digitsQuery: String,
        includeArchived: Boolean
    ): Flow<List<PlayerEntity>> = playerDao.searchPlayers(query, digitsQuery, includeArchived)

    suspend fun findByUid(uid: String): PlayerEntity? = playerDao.findByUid(uid)

    suspend fun insert(player: PlayerEntity) {
        require(player.id.isNotBlank()) { "Player ID khali nahi ho sakti." }
        val validated = PlayerInputValidator.validate(
            player.playerName, player.phoneNumber, player.freeFireUid
        )
        val normalized = player.copy(
            playerName = validated.name,
            phoneNumber = validated.phone,
            freeFireUid = validated.freeFireUid
        )
        database.withTransaction {
            playerDao.insert(normalized)
            journal.player(normalized)
            audit("player.created", "player", normalized.id, mapOf("playerId" to normalized.id))
        }
    }

    suspend fun update(player: PlayerEntity): Int = database.withTransaction {
        require(player.id.isNotBlank()) { "Player ID khali nahi ho sakti." }
        val validated = PlayerInputValidator.validate(
            player.playerName, player.phoneNumber, player.freeFireUid
        )
        val normalized = player.copy(
            playerName = validated.name,
            phoneNumber = validated.phone,
            freeFireUid = validated.freeFireUid
        )
        val before = playerDao.findById(normalized.id) ?: return@withTransaction 0
        val changedFields = buildList {
            if (before.playerName != normalized.playerName) add("playerName")
            if (before.phoneNumber != normalized.phoneNumber) add("phoneNumber")
            if (before.freeFireUid != normalized.freeFireUid) add("freeFireUid")
            if (before.isArchived != normalized.isArchived) add("archiveStatus")
        }
        val changed = playerDao.update(normalized)
        if (changed > 0) {
            journal.player(normalized)
            // Record which identity fields changed, but never store phone numbers or UIDs in audit values.
            if (changedFields.isNotEmpty()) {
                audit("player.updated", "player", normalized.id, mapOf(
                    "playerId" to normalized.id,
                    "field" to changedFields.joinToString(",")
                ))
            }
        }
        changed
    }

    suspend fun setArchived(
        playerId: String,
        archived: Boolean,
        archivedAt: Long?,
        updatedAt: Long
    ): Int = database.withTransaction {
        val changed = playerDao.setArchived(playerId, archived, archivedAt, updatedAt)
        if (changed > 0) {
            val updated = playerDao.findById(playerId)
                ?: error("Player disappeared while updating archive state")
            journal.player(updated)
            audit(
                if (archived) "player.archived" else "player.restored",
                "player", playerId, mapOf(
                    "playerId" to playerId, "field" to "archived",
                    "oldValue" to (!archived).toString(), "newValue" to archived.toString()
                )
            )
        }
        changed
    }

    private suspend fun audit(
        action: String, targetType: String, targetId: String, metadata: Map<String, String>
    ) {
        val actor = auditActor()
        auditLogger.log(actor.actorId, actor.role, action, targetType, targetId, metadata)
    }
}

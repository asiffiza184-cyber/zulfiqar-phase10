package com.zulfiqaresports.app.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.ColumnInfo
import kotlinx.coroutines.flow.Flow

data class RecordListRow(
    @Embedded val record: RecordEntity,
    @ColumnInfo(name = "filled_count") val filledCount: Int,
    @ColumnInfo(name = "stats_complete_count") val statsCompleteCount: Int,
    @ColumnInfo(name = "player_capacity") val playerCapacity: Int,
    @ColumnInfo(name = "result_complete") val resultComplete: Boolean
)

data class RecordSlotRow(
    @Embedded val slot: RecordPlayerSlotEntity,
    @ColumnInfo(name = "player_name") val playerName: String?,
    @ColumnInfo(name = "free_fire_uid") val freeFireUid: String?
)

data class LifetimePlayerStatsRow(
    @ColumnInfo(name = "player_id") val playerId: String,
    @ColumnInfo(name = "player_name") val playerName: String,
    @ColumnInfo(name = "free_fire_uid") val freeFireUid: String,
    @ColumnInfo(name = "record_count") val recordCount: Int,
    @ColumnInfo(name = "completed_record_count") val completedRecordCount: Int,
    @ColumnInfo(name = "total_kills") val totalKills: Long,
    @ColumnInfo(name = "total_points") val totalPoints: Long,
    @ColumnInfo(name = "total_booyah") val totalBooyah: Long,
    @ColumnInfo(name = "total_elimination_points") val totalEliminationPoints: Long
)

data class PlayerRecordHistoryRow(
    @ColumnInfo(name = "record_id") val recordId: String,
    @ColumnInfo(name = "display_id") val displayId: String,
    @ColumnInfo(name = "record_name") val recordName: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "slot_number") val slotNumber: Int,
    @ColumnInfo(name = "player_name_at_record") val playerNameAtRecord: String?,
    @ColumnInfo(name = "free_fire_uid_at_record") val freeFireUidAtRecord: String?,
    @ColumnInfo(name = "kills") val kills: Int?,
    @ColumnInfo(name = "booyah") val booyah: Boolean?,
    @ColumnInfo(name = "elimination_number") val eliminationNumber: Int?
)

@Dao
interface RecordDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRecord(record: RecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: RecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecordList(records: List<RecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlots(slots: List<RecordPlayerSlotEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSlotsIfMissing(slots: List<RecordPlayerSlotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(rows: List<RecordSlotHistoryEntity>)

    @Query("SELECT * FROM records ORDER BY id")
    suspend fun allRecords(): List<RecordEntity>

    @Query("SELECT * FROM record_player_slots ORDER BY record_id, slot_number")
    suspend fun allSlots(): List<RecordPlayerSlotEntity>

    @Query("SELECT * FROM record_slot_history ORDER BY changed_at, id")
    suspend fun allHistory(): List<RecordSlotHistoryEntity>

    @Query("SELECT * FROM record_slot_history WHERE id = :historyId LIMIT 1")
    suspend fun findHistoryById(historyId: String): RecordSlotHistoryEntity?

    @Query("DELETE FROM record_slot_history")
    suspend fun clearHistory()

    @Query("DELETE FROM record_player_slots")
    suspend fun clearSlots()

    @Query("DELETE FROM records")
    suspend fun clearRecords()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSlots(slots: List<RecordPlayerSlotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTeams(teams: List<RecordTeamEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTeamsIfMissing(teams: List<RecordTeamEntity>)

    @Query("SELECT * FROM record_teams WHERE record_id = :recordId ORDER BY team_number ASC")
    fun observeTeams(recordId: String): Flow<List<RecordTeamEntity>>

    @Query("SELECT * FROM record_teams WHERE record_id = :recordId ORDER BY team_number ASC")
    suspend fun getTeams(recordId: String): List<RecordTeamEntity>

    @Query("SELECT * FROM record_teams ORDER BY record_id, team_number")
    suspend fun allTeams(): List<RecordTeamEntity>

    @Query("UPDATE record_teams SET placement_number = :placementNumber, updated_at = :now WHERE record_id = :recordId AND team_number = :teamNumber")
    suspend fun updateTeamPlacement(recordId: String, teamNumber: Int, placementNumber: Int?, now: Long): Int

    @Query("UPDATE record_teams SET booyah = 0, updated_at = :now WHERE record_id = :recordId AND booyah = 1")
    suspend fun clearTeamBooyah(recordId: String, now: Long): Int

    @Query("UPDATE record_teams SET booyah = :booyah, updated_at = :now WHERE record_id = :recordId AND team_number = :teamNumber")
    suspend fun updateTeamBooyah(recordId: String, teamNumber: Int, booyah: Boolean, now: Long): Int

    @Query("DELETE FROM record_teams")
    suspend fun clearTeams()


    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertHistory(history: RecordSlotHistoryEntity)

    @Query(
        """
        SELECT records.*,
               COUNT(CASE WHEN record_player_slots.player_id IS NOT NULL THEN 1 END) AS filled_count,
               COUNT(CASE WHEN record_player_slots.player_id IS NOT NULL
                               AND (records.tournament_mode IN ('CS', 'LONE_WOLF')
                                    OR (records.scoring_version = 2
                                        AND record_player_slots.kills IS NOT NULL
                                        AND record_player_slots.elimination_number BETWEEN 1 AND 48)
                                    OR (records.scoring_version = 1
                                        AND record_player_slots.kills IS NOT NULL
                                        AND record_player_slots.damage IS NOT NULL
                                        AND record_player_slots.survival_seconds IS NOT NULL)
                                    OR (records.tournament_mode = 'BR'
                                        AND records.tournament_format IN ('DUO', 'SQUAD')
                                        AND record_player_slots.kills BETWEEN 0 AND 999))
                          THEN 1 END) AS stats_complete_count,
               CASE
                   WHEN records.tournament_mode = 'CS' AND records.tournament_format = '1V1' THEN 2
                   WHEN records.tournament_mode = 'CS' AND records.tournament_format = '2V2' THEN 4
                   WHEN records.tournament_mode = 'CS' AND records.tournament_format = '3V3' THEN 6
                   WHEN records.tournament_mode = 'CS' AND records.tournament_format = '4V4' THEN 8
                   WHEN records.tournament_mode = 'LONE_WOLF' AND records.tournament_format = '1V1' THEN 2
                   WHEN records.tournament_mode = 'LONE_WOLF' AND records.tournament_format = '2V2' THEN 4
                   ELSE 48
               END AS player_capacity,
               CASE
                   WHEN records.tournament_mode = 'CS' THEN
                       CASE WHEN COUNT(CASE WHEN record_player_slots.player_id IS NOT NULL THEN 1 END) =
                                           CASE records.tournament_format
                                               WHEN '1V1' THEN 2 WHEN '2V2' THEN 4
                                               WHEN '3V3' THEN 6 WHEN '4V4' THEN 8 ELSE -1 END
                                  AND (SELECT COUNT(*) FROM record_teams rt
                                       WHERE rt.record_id = records.id AND rt.booyah = 1) = 1
                            THEN 1 ELSE 0 END
                   WHEN records.tournament_mode = 'LONE_WOLF' THEN
                       CASE WHEN COUNT(CASE WHEN record_player_slots.player_id IS NOT NULL THEN 1 END) =
                                           CASE records.tournament_format WHEN '1V1' THEN 2 WHEN '2V2' THEN 4 ELSE -1 END
                                  AND (SELECT COUNT(*) FROM record_teams rt
                                       WHERE rt.record_id = records.id) = 2
                                  AND (SELECT COUNT(*) FROM record_teams rt
                                       WHERE rt.record_id = records.id AND rt.placement_number IS NOT NULL) = 2
                                  AND (SELECT COUNT(DISTINCT rt.placement_number) FROM record_teams rt
                                       WHERE rt.record_id = records.id AND rt.placement_number IS NOT NULL) = 2
                                  AND (SELECT MIN(rt.placement_number) FROM record_teams rt
                                       WHERE rt.record_id = records.id) = 1
                                  AND (SELECT MAX(rt.placement_number) FROM record_teams rt
                                       WHERE rt.record_id = records.id) = 2
                                  AND (SELECT COUNT(*) FROM record_teams rt
                                       WHERE rt.record_id = records.id AND rt.booyah = 1) = 0
                            THEN 1 ELSE 0 END
                   WHEN records.tournament_mode = 'BR' AND records.tournament_format IN ('DUO', 'SQUAD') THEN
                       CASE WHEN COUNT(CASE WHEN record_player_slots.player_id IS NOT NULL
                                            AND record_player_slots.kills BETWEEN 0 AND 999 THEN 1 END) = 48
                                  AND (SELECT COUNT(*) FROM record_teams rt
                                       WHERE rt.record_id = records.id AND rt.placement_number IS NOT NULL) =
                                      CASE records.tournament_format WHEN 'DUO' THEN 24 ELSE 12 END
                                  AND (SELECT COUNT(DISTINCT rt.placement_number) FROM record_teams rt
                                       WHERE rt.record_id = records.id AND rt.placement_number IS NOT NULL) =
                                      CASE records.tournament_format WHEN 'DUO' THEN 24 ELSE 12 END
                                  AND (SELECT COUNT(*) FROM record_teams rt
                                       WHERE rt.record_id = records.id AND rt.booyah = 1) = 1
                            THEN 1 ELSE 0 END
                   WHEN records.scoring_version = 2 THEN
                       CASE WHEN COUNT(CASE WHEN record_player_slots.player_id IS NOT NULL
                                            AND record_player_slots.kills IS NOT NULL
                                            AND record_player_slots.elimination_number BETWEEN 1 AND 48
                                            THEN 1 END) = 48
                                  AND (SELECT COUNT(DISTINCT rs.elimination_number) FROM record_player_slots rs
                                       WHERE rs.record_id = records.id AND rs.player_id IS NOT NULL) = 48
                                  AND (SELECT COUNT(*) FROM record_player_slots rs
                                       WHERE rs.record_id = records.id AND rs.booyah = 1) = 1
                            THEN 1 ELSE 0 END
                   WHEN COUNT(CASE WHEN record_player_slots.player_id IS NOT NULL
                                    AND record_player_slots.kills IS NOT NULL
                                    AND record_player_slots.damage IS NOT NULL
                                    AND record_player_slots.survival_seconds IS NOT NULL
                               THEN 1 END) = 48 THEN 1
                   ELSE 0
               END AS result_complete
        FROM records
        LEFT JOIN record_player_slots ON record_player_slots.record_id = records.id
        GROUP BY records.id
        ORDER BY records.created_at DESC
        """
    )
    fun observeRecords(): Flow<List<RecordListRow>>

    @Query("SELECT COUNT(*) FROM records")
    fun observeRecordCount(): Flow<Int>

    @Query("SELECT * FROM records WHERE id = :recordId LIMIT 1")
    fun observeRecord(recordId: String): Flow<RecordEntity?>

    @Query("SELECT * FROM records WHERE id = :recordId LIMIT 1")
    suspend fun getRecord(recordId: String): RecordEntity?

    @Query("""
        SELECT record_player_slots.*,
               COALESCE(record_player_slots.player_name_snapshot, players.player_name) AS player_name,
               COALESCE(record_player_slots.free_fire_uid_snapshot, players.free_fire_uid) AS free_fire_uid
        FROM record_player_slots
        LEFT JOIN players ON players.id = record_player_slots.player_id
        WHERE record_player_slots.record_id = :recordId
        ORDER BY record_player_slots.slot_number ASC
    """)
    suspend fun getSlotRows(recordId: String): List<RecordSlotRow>

    @Query("UPDATE records SET lifecycle_status = 'FINALIZED', finalized_at = :now, updated_at = :now WHERE id = :recordId AND lifecycle_status = 'ACTIVE'")
    suspend fun finalizeRecord(recordId: String, now: Long): Int

    @Query("UPDATE records SET lifecycle_status = 'ACTIVE', reopened_at = :now, reopen_reason = :reason, updated_at = :now WHERE id = :recordId AND lifecycle_status = 'FINALIZED'")
    suspend fun reopenRecord(recordId: String, now: Long, reason: String): Int

    @Query("UPDATE records SET status_before_archive = lifecycle_status, lifecycle_status = 'ARCHIVED', archived_at = :now, updated_at = :now WHERE id = :recordId AND lifecycle_status != 'ARCHIVED'")
    suspend fun archiveRecord(recordId: String, now: Long): Int

    @Query("UPDATE records SET lifecycle_status = COALESCE(status_before_archive, 'ACTIVE'), status_before_archive = NULL, archived_at = NULL, updated_at = :now WHERE id = :recordId AND lifecycle_status = 'ARCHIVED'")
    suspend fun restoreRecord(recordId: String, now: Long): Int

    @Query("UPDATE record_player_slots SET kills = :kills, elimination_number = :eliminationNumber, booyah = :booyah, stats_updated_at = :now, updated_at = :now WHERE record_id = :recordId AND slot_number = :slotNumber AND player_id IS NOT NULL")
    suspend fun updateStatistics(recordId: String, slotNumber: Int, kills: Int?, eliminationNumber: Int?, booyah: Boolean?, now: Long): Int

    @Query(
        """
        SELECT players.id AS player_id,
               players.player_name AS player_name,
               players.free_fire_uid AS free_fire_uid,
               COUNT(DISTINCT record_player_slots.record_id) AS record_count,
               COUNT(DISTINCT CASE
                   WHEN records.scoring_version = 2
                    AND record_player_slots.kills IS NOT NULL
                    AND record_player_slots.elimination_number BETWEEN 1 AND 48
                   THEN record_player_slots.record_id END) AS completed_record_count,
               COALESCE(SUM(CASE WHEN records.scoring_version = 2 THEN record_player_slots.kills ELSE 0 END), 0) AS total_kills,
               COALESCE(SUM(CASE WHEN records.scoring_version = 2 AND record_player_slots.kills IS NOT NULL
                    AND record_player_slots.elimination_number BETWEEN 1 AND 48
                    THEN (49 - record_player_slots.elimination_number) + record_player_slots.kills +
                         CASE WHEN record_player_slots.booyah = 1 THEN 2 ELSE 0 END ELSE 0 END), 0) AS total_points,
               COALESCE(SUM(CASE WHEN records.scoring_version = 2 AND record_player_slots.booyah = 1 THEN 1 ELSE 0 END), 0) AS total_booyah,
               COALESCE(SUM(CASE WHEN records.scoring_version = 2 AND record_player_slots.elimination_number BETWEEN 1 AND 48
                    THEN 49 - record_player_slots.elimination_number ELSE 0 END), 0) AS total_elimination_points
        FROM players
        INNER JOIN record_player_slots ON record_player_slots.player_id = players.id
        INNER JOIN records ON records.id = record_player_slots.record_id
        WHERE records.tournament_mode = 'BR' AND records.tournament_format = 'SOLO'
        GROUP BY players.id
        ORDER BY total_points DESC, total_kills DESC, players.player_name COLLATE NOCASE ASC
        """
    )
    fun observeLifetimeLeaderboard(): Flow<List<LifetimePlayerStatsRow>>

    @Query(
        """
        SELECT records.id AS record_id,
               records.display_id AS display_id,
               records.record_name AS record_name,
               records.created_at AS created_at,
               record_player_slots.slot_number AS slot_number,
               COALESCE(record_player_slots.player_name_snapshot, players.player_name) AS player_name_at_record,
               COALESCE(record_player_slots.free_fire_uid_snapshot, players.free_fire_uid) AS free_fire_uid_at_record,
               record_player_slots.kills AS kills,
               record_player_slots.booyah AS booyah,
               record_player_slots.elimination_number AS elimination_number
        FROM record_player_slots
        INNER JOIN records ON records.id = record_player_slots.record_id
        INNER JOIN players ON players.id = record_player_slots.player_id
        WHERE record_player_slots.player_id = :playerId
        ORDER BY records.created_at DESC, record_player_slots.slot_number ASC
        """
    )
    fun observePlayerRecordHistory(playerId: String): Flow<List<PlayerRecordHistoryRow>>

    @Query(
        """
        SELECT record_player_slots.*,
               COALESCE(record_player_slots.player_name_snapshot, players.player_name) AS player_name,
               COALESCE(record_player_slots.free_fire_uid_snapshot, players.free_fire_uid) AS free_fire_uid
        FROM record_player_slots
        LEFT JOIN players ON players.id = record_player_slots.player_id
        WHERE record_player_slots.record_id = :recordId
        ORDER BY record_player_slots.slot_number ASC
        """
    )
    fun observeSlots(recordId: String): Flow<List<RecordSlotRow>>

    @Query("SELECT * FROM record_player_slots WHERE record_id = :recordId AND slot_number = :slotNumber LIMIT 1")
    suspend fun findSlot(recordId: String, slotNumber: Int): RecordPlayerSlotEntity?

    @Query("SELECT * FROM record_player_slots WHERE record_id = :recordId AND player_id = :playerId LIMIT 1")
    suspend fun findSlotForPlayer(recordId: String, playerId: String): RecordPlayerSlotEntity?

    @Update
    suspend fun updateSlot(slot: RecordPlayerSlotEntity): Int

    @Query("UPDATE record_player_slots SET kills = :value, stats_updated_at = :now, updated_at = :now WHERE record_id = :recordId AND slot_number = :slotNumber AND player_id IS NOT NULL")
    suspend fun updateKills(recordId: String, slotNumber: Int, value: Int?, now: Long): Int

    @Query("UPDATE record_player_slots SET booyah = :value, stats_updated_at = :now, updated_at = :now WHERE record_id = :recordId AND slot_number = :slotNumber AND player_id IS NOT NULL")
    suspend fun updateBooyah(recordId: String, slotNumber: Int, value: Boolean?, now: Long): Int

    @Query("UPDATE record_player_slots SET elimination_number = :value, stats_updated_at = :now, updated_at = :now WHERE record_id = :recordId AND slot_number = :slotNumber AND player_id IS NOT NULL")
    suspend fun updateEliminationNumber(recordId: String, slotNumber: Int, value: Int?, now: Long): Int

    @Query("SELECT * FROM record_player_slots WHERE record_id = :recordId AND elimination_number = :number AND slot_number != :exceptSlot LIMIT 1")
    suspend fun findOtherSlotWithEliminationNumber(recordId: String, number: Int, exceptSlot: Int): RecordPlayerSlotEntity?

    @Query("UPDATE record_player_slots SET booyah = 0, stats_updated_at = :now, updated_at = :now WHERE record_id = :recordId AND booyah = 1 AND slot_number != :slotNumber")
    suspend fun clearOtherBooyah(recordId: String, slotNumber: Int, now: Long): Int

    @Query("SELECT * FROM players WHERE id = :playerId LIMIT 1")
    suspend fun findPlayerById(playerId: String): PlayerEntity?

    @Query(
        """
        SELECT players.* FROM players
        WHERE players.is_archived = 0
          AND (
            :query = ''
            OR players.player_name LIKE '%' || :query || '%' COLLATE NOCASE
            OR (:digitsQuery != '' AND players.phone_number LIKE '%' || :digitsQuery || '%')
            OR (:digitsQuery != '' AND players.free_fire_uid LIKE '%' || :digitsQuery || '%')
          )
          AND NOT EXISTS (
            SELECT 1 FROM record_player_slots
            WHERE record_player_slots.record_id = :recordId
              AND record_player_slots.player_id = players.id
          )
        ORDER BY players.player_name COLLATE NOCASE ASC
        """
    )
    fun searchAvailablePlayers(
        recordId: String,
        query: String,
        digitsQuery: String
    ): Flow<List<PlayerEntity>>
}

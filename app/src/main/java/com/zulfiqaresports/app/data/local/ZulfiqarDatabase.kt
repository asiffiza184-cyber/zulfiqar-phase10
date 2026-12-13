package com.zulfiqaresports.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

const val ZFQ_DATABASE_SCHEMA_VERSION = 12

@Database(
    entities = [
        PlayerEntity::class,
        RecordEntity::class,
        RecordPlayerSlotEntity::class,
        RecordTeamEntity::class,
        RecordSlotHistoryEntity::class,
        ScoringSettingsEntity::class,
        com.zulfiqaresports.app.sync.data.SyncQueueEntity::class,
        com.zulfiqaresports.app.security.audit.AdminAuditLogEntity::class,
        com.zulfiqaresports.app.sync.data.SyncEntityVersionEntity::class,
        com.zulfiqaresports.app.sync.data.SyncMetadataEntity::class
    ],
    version = ZFQ_DATABASE_SCHEMA_VERSION,
    exportSchema = true
)
abstract class ZulfiqarDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
    abstract fun recordDao(): RecordDao
    abstract fun scoringSettingsDao(): ScoringSettingsDao
    abstract fun syncQueueDao(): com.zulfiqaresports.app.sync.data.SyncQueueDao
    abstract fun adminAuditLogDao(): com.zulfiqaresports.app.security.audit.AdminAuditLogDao
    abstract fun syncStateDao(): com.zulfiqaresports.app.sync.data.SyncStateDao

    companion object {
        @Volatile
        private var INSTANCE: ZulfiqarDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `records` (
                        `id` TEXT NOT NULL,
                        `display_id` TEXT NOT NULL,
                        `record_name` TEXT NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_records_display_id` ON `records` (`display_id`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `record_player_slots` (
                        `record_id` TEXT NOT NULL,
                        `slot_number` INTEGER NOT NULL,
                        `player_id` TEXT,
                        `assigned_at` INTEGER,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`record_id`, `slot_number`),
                        FOREIGN KEY(`record_id`) REFERENCES `records`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`player_id`) REFERENCES `players`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_record_player_slots_record_id_player_id` ON `record_player_slots` (`record_id`, `player_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_record_player_slots_player_id` ON `record_player_slots` (`player_id`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `record_slot_history` (
                        `id` TEXT NOT NULL,
                        `record_id` TEXT NOT NULL,
                        `slot_number` INTEGER NOT NULL,
                        `previous_player_id` TEXT,
                        `new_player_id` TEXT,
                        `changed_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`record_id`) REFERENCES `records`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`previous_player_id`) REFERENCES `players`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                        FOREIGN KEY(`new_player_id`) REFERENCES `players`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_record_slot_history_record_id_slot_number_changed_at` ON `record_slot_history` (`record_id`, `slot_number`, `changed_at`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_record_slot_history_previous_player_id` ON `record_slot_history` (`previous_player_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_record_slot_history_new_player_id` ON `record_slot_history` (`new_player_id`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `record_player_slots` ADD COLUMN `kills` INTEGER")
                db.execSQL("ALTER TABLE `record_player_slots` ADD COLUMN `damage` INTEGER")
                db.execSQL("ALTER TABLE `record_player_slots` ADD COLUMN `survival_seconds` INTEGER")
                db.execSQL("ALTER TABLE `record_player_slots` ADD COLUMN `booyah` INTEGER")
                db.execSQL("ALTER TABLE `record_player_slots` ADD COLUMN `stats_updated_at` INTEGER")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `records` ADD COLUMN `kills_weight` INTEGER NOT NULL DEFAULT 50")
                db.execSQL("ALTER TABLE `records` ADD COLUMN `damage_weight` INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE `records` ADD COLUMN `survival_weight` INTEGER NOT NULL DEFAULT 20")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scoring_settings` (
                        `id` TEXT NOT NULL,
                        `kills_weight` INTEGER NOT NULL,
                        `damage_weight` INTEGER NOT NULL,
                        `survival_weight` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT OR IGNORE INTO `scoring_settings` (`id`, `kills_weight`, `damage_weight`, `survival_weight`, `updated_at`) VALUES ('default', 50, 30, 20, CAST(strftime('%s','now') AS INTEGER) * 1000)"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `sync_queue` (
                        `changeId` TEXT NOT NULL,
                        `deviceId` TEXT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `baseVersion` INTEGER NOT NULL,
                        `version` INTEGER NOT NULL,
                        `operation` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `createdAtEpochMillis` INTEGER NOT NULL,
                        `state` TEXT NOT NULL,
                        `lastError` TEXT,
                        PRIMARY KEY(`changeId`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_queue_state_createdAtEpochMillis` ON `sync_queue` (`state`, `createdAtEpochMillis`)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `admin_audit_log` (
                        `eventId` TEXT NOT NULL,
                        `actorId` TEXT NOT NULL,
                        `actorRole` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `targetType` TEXT,
                        `targetId` TEXT,
                        `safeMetadataJson` TEXT NOT NULL,
                        `createdAtEpochMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`eventId`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_admin_audit_log_createdAtEpochMillis` ON `admin_audit_log` (`createdAtEpochMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_admin_audit_log_actorId` ON `admin_audit_log` (`actorId`)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `sync_entity_versions` (
                        `entityType` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `version` INTEGER NOT NULL,
                        PRIMARY KEY(`entityType`, `entityId`)
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `sync_metadata` (
                        `key` TEXT NOT NULL,
                        `value` INTEGER NOT NULL,
                        PRIMARY KEY(`key`)
                    )
                """.trimIndent())
            }
        }


        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `record_player_slots` ADD COLUMN `player_name_snapshot` TEXT")
                db.execSQL("ALTER TABLE `record_player_slots` ADD COLUMN `free_fire_uid_snapshot` TEXT")
                // Preserve the identity currently attached to every historical assignment.
                db.execSQL(
                    """
                    UPDATE `record_player_slots`
                    SET `player_name_snapshot` = (SELECT `player_name` FROM `players` WHERE `players`.`id` = `record_player_slots`.`player_id`),
                        `free_fire_uid_snapshot` = (SELECT `free_fire_uid` FROM `players` WHERE `players`.`id` = `record_player_slots`.`player_id`)
                    WHERE `player_id` IS NOT NULL
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `records` ADD COLUMN `lifecycle_status` TEXT NOT NULL DEFAULT 'ACTIVE'")
                db.execSQL("ALTER TABLE `records` ADD COLUMN `finalized_at` INTEGER")
                db.execSQL("ALTER TABLE `records` ADD COLUMN `archived_at` INTEGER")
                db.execSQL("ALTER TABLE `records` ADD COLUMN `status_before_archive` TEXT")
                db.execSQL("ALTER TABLE `records` ADD COLUMN `reopened_at` INTEGER")
                db.execSQL("ALTER TABLE `records` ADD COLUMN `reopen_reason` TEXT")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Keep the historical columns and rows intact. New records use scoring_version=2.
                db.execSQL("ALTER TABLE `records` ADD COLUMN `scoring_version` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `record_player_slots` ADD COLUMN `elimination_number` INTEGER")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Existing records remain BR/SOLO. Their historic 48 player slots are untouched.
                db.execSQL("ALTER TABLE `records` ADD COLUMN `tournament_mode` TEXT NOT NULL DEFAULT 'BR'")
                db.execSQL("ALTER TABLE `records` ADD COLUMN `tournament_format` TEXT NOT NULL DEFAULT 'SOLO'")
                db.execSQL("ALTER TABLE `record_player_slots` ADD COLUMN `team_number` INTEGER")
                db.execSQL("ALTER TABLE `record_player_slots` ADD COLUMN `team_member_position` INTEGER")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `record_teams` (
                        `record_id` TEXT NOT NULL,
                        `team_number` INTEGER NOT NULL,
                        `placement_number` INTEGER,
                        `booyah` INTEGER NOT NULL DEFAULT 0,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`record_id`, `team_number`),
                        FOREIGN KEY(`record_id`) REFERENCES `records`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_record_teams_record_id_placement_number` ON `record_teams` (`record_id`, `placement_number`)")
                db.execSQL("""
                    WITH RECURSIVE team_numbers(value) AS (
                        SELECT 1
                        UNION ALL
                        SELECT value + 1 FROM team_numbers WHERE value < 24
                    )
                    INSERT OR IGNORE INTO `record_teams` (`record_id`, `team_number`, `placement_number`, `booyah`, `updated_at`)
                    SELECT r.`id`, n.`value`, NULL, 0, r.`updated_at`
                    FROM `records` r
                    CROSS JOIN team_numbers n
                    WHERE r.`tournament_mode` = 'BR'
                      AND ((r.`tournament_format` = 'DUO' AND n.`value` <= 24)
                        OR (r.`tournament_format` = 'SQUAD' AND n.`value` <= 12))
                """.trimIndent())
            }
        }

        fun getInstance(context: Context): ZulfiqarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZulfiqarDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private const val DATABASE_NAME = "zfq_local_database.db"
    }
}

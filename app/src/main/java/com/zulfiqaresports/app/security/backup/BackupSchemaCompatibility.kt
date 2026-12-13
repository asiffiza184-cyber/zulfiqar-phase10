package com.zulfiqaresports.app.security.backup

/** Explicit compatibility rules for portable database snapshots. */
object BackupSchemaCompatibility {
    const val LEGACY_SCHEMA_WITHOUT_IDENTITY_SNAPSHOTS = 7
    const val CURRENT_DATABASE_SCHEMA = 12

    val supportedDatabaseSchemas: Set<Int> = setOf(
        LEGACY_SCHEMA_WITHOUT_IDENTITY_SNAPSHOTS,
        8,
        9,
        10,
        11,
        CURRENT_DATABASE_SCHEMA
    )

    /**
     * Schema 7 predates immutable player-name/UID snapshots on record slots.
     * Schema 8 and later must preserve the values stored in the backup, including nulls.
     */
    fun shouldBackfillHistoricalIdentitySnapshots(schemaVersion: Int): Boolean =
        schemaVersion == LEGACY_SCHEMA_WITHOUT_IDENTITY_SNAPSHOTS
}

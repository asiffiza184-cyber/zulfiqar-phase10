package com.zulfiqaresports.app.security.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSchemaCompatibilityTest {
    @Test
    fun onlySchemaSevenUsesRegistryIdentityFallback() {
        assertTrue(BackupSchemaCompatibility.shouldBackfillHistoricalIdentitySnapshots(7))
        assertFalse(BackupSchemaCompatibility.shouldBackfillHistoricalIdentitySnapshots(8))
        assertFalse(BackupSchemaCompatibility.shouldBackfillHistoricalIdentitySnapshots(9))
    }

    @Test
    fun supportedPortableBackupSchemasRemainExplicit() {
        assertEquals(setOf(7, 8, 9), BackupSchemaCompatibility.supportedDatabaseSchemas)
        assertFalse(BackupSchemaCompatibility.supportedDatabaseSchemas.contains(6))
        assertFalse(BackupSchemaCompatibility.supportedDatabaseSchemas.contains(10))
    }
}

package com.zulfiqaresports.app.security.backup

import androidx.test.platform.app.InstrumentationRegistry
import com.zulfiqaresports.app.security.backup.auto.AutoBackupFileStore
import com.zulfiqaresports.app.security.backup.auto.AutoBackupKeyStore
import java.io.File
import java.security.KeyStore
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class BackupRecoveryInstrumentedTest {
    private val context by lazy { InstrumentationRegistry.getInstrumentation().context }
    private val backupDirectory by lazy { File(context.noBackupFilesDir, "automatic-backups") }

    @Before
    fun preparePrivateTestStorage() {
        backupDirectory.deleteRecursively()
    }

    @After
    fun cleanPrivateTestStorage() {
        backupDirectory.deleteRecursively()
        val preferences = context.getSharedPreferences(KEY_PREFERENCES, 0)
        preferences.edit().clear().commit()
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
    }

    @Test
    fun portableBackupRoundTripsWithAuthenticatedEncryption() {
        val originalPlayers = "[{\"id\":\"p-1\",\"name\":\"Alpha\"}]".toByteArray()
        val report = "ZFQ report fixture".toByteArray()
        val passphrase = "Zfq-Backup#2026!".toCharArray()
        val encoded = EncryptedBackupCodec.encode(
            BackupPayload(
                schemaVersion = 9,
                appVersion = "0.31.0-major-scoring",
                entries = mapOf(
                    "database/players.json" to originalPlayers,
                    "reports/summary.txt" to report
                )
            ),
            passphrase
        )

        try {
            assertTrue("Encoder must clear the caller's passphrase", passphrase.all { it == '\u0000' })
            val decodePassphrase = "Zfq-Backup#2026!".toCharArray()
            val decoded = EncryptedBackupCodec.decode(encoded, decodePassphrase)
            try {
                assertTrue("Decoder must clear the caller's passphrase", decodePassphrase.all { it == '\u0000' })
                assertEquals(9, decoded.schemaVersion)
                assertEquals("0.31.0-major-scoring", decoded.appVersion)
                assertArrayEquals(originalPlayers, decoded.entries.getValue("database/players.json"))
                assertArrayEquals(report, decoded.entries.getValue("reports/summary.txt"))
            } finally {
                decoded.entries.values.forEach { it.fill(0) }
            }
        } finally {
            encoded.fill(0)
            originalPlayers.fill(0)
            report.fill(0)
            passphrase.fill('\u0000')
        }
    }

    @Test
    fun wrongPassphraseIsRejectedAndCleared() {
        val encoded = EncryptedBackupCodec.encode(
            BackupPayload(9, "0.31.0-major-scoring", mapOf("database/players.json" to byteArrayOf(1, 2, 3))),
            "Correct-Phrase-2026".toCharArray()
        )
        val wrong = "Incorrect-Phrase-26".toCharArray()
        try {
            val error = runCatching { EncryptedBackupCodec.decode(encoded, wrong) }.exceptionOrNull()
            assertTrue(error is BackupFormatException)
            assertTrue("Failed decode must clear the supplied passphrase", wrong.all { it == '\u0000' })
        } finally {
            encoded.fill(0)
            wrong.fill('\u0000')
        }
    }

    @Test
    fun modifiedCiphertextIsRejected() {
        val encoded = EncryptedBackupCodec.encode(
            BackupPayload(9, "0.31.0-major-scoring", mapOf("database/players.json" to byteArrayOf(9, 8, 7, 6))),
            "Tamper-Test-Phrase-26".toCharArray()
        )
        val tampered = encoded.copyOf()
        tampered[tampered.lastIndex] = (tampered.last().toInt() xor 0x01).toByte()
        try {
            val passphrase = "Tamper-Test-Phrase-26".toCharArray()
            val error = runCatching { EncryptedBackupCodec.decode(tampered, passphrase) }.exceptionOrNull()
            assertTrue(error is BackupFormatException)
            assertTrue(passphrase.all { it == '\u0000' })
        } finally {
            encoded.fill(0)
            tampered.fill(0)
        }
    }

    @Test
    fun unsafeArchivePathsAreRejectedBeforeBackupCreation() {
        val passphrase = "Unsafe-Path-Test-26".toCharArray()
        val error = runCatching {
            EncryptedBackupCodec.encode(
                BackupPayload(9, "0.31.0-major-scoring", mapOf("database/../private.json" to byteArrayOf(1))),
                passphrase
            )
        }.exceptionOrNull()
        assertTrue(error is BackupFormatException)
        assertTrue(passphrase.all { it == '\u0000' })
    }

    @Test
    fun automaticSnapshotIsInvisibleUntilVerifiedCommit() {
        val store = AutoBackupFileStore(context)
        val content = ByteArray(256) { (it % 251).toByte() }
        val pending = store.writePending(content)
        try {
            assertTrue(pending.isFile)
            assertTrue("Pending snapshots must not appear in restore choices", store.listBackups().isEmpty())
            val committed = store.commitVerified(pending)
            assertTrue(committed.isFile)
            assertFalse(pending.exists())
            assertEquals(1, store.listBackups().size)
            assertArrayEquals(content, committed.readBytes())
        } finally {
            content.fill(0)
            backupDirectory.deleteRecursively()
        }
    }

    @Test
    fun automaticSnapshotRetentionKeepsSevenNewestAndRemovesPendingFiles() {
        val store = AutoBackupFileStore(context)
        val baseTime = 1_800_000_000_000L
        repeat(9) { index ->
            val pending = store.writePending(byteArrayOf(index.toByte(), 0x5A))
            val committed = store.commitVerified(pending)
            assertTrue(committed.setLastModified(baseTime + index * 1_000L))
        }
        val unfinished = store.writePending(byteArrayOf(0x7F))
        try {
            store.prune(7)
            val backups = store.listBackups()
            assertEquals(7, backups.size)
            assertTrue(backups.zipWithNext().all { (newer, older) -> newer.lastModified() >= older.lastModified() })
            assertEquals(baseTime + 8_000L, backups.first().lastModified())
            assertFalse("Unfinished temporary snapshots must be removed", unfinished.exists())
            assertTrue(backupDirectory.listFiles().orEmpty().none { it.name.endsWith(".pending") })
        } finally {
            backupDirectory.deleteRecursively()
        }
    }

    @Test
    fun automaticBackupPassphraseIsStableButOnlyStoredAsKeystoreEnvelope() {
        val preferences = context.getSharedPreferences(KEY_PREFERENCES, 0)
        preferences.edit().clear().commit()
        val store = AutoBackupKeyStore(context)
        val first = store.getOrCreatePassphrase()
        val second = store.getOrCreatePassphrase()
        try {
            assertTrue(first.size >= 32)
            assertArrayEquals(first, second)
            val wrapped = preferences.getString(WRAPPED_PASSPHRASE, null)
            assertNotNull(wrapped)
            assertNotEquals(String(first), wrapped)
            val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
            assertTrue(keyStore.containsAlias(KEY_ALIAS))
        } finally {
            first.fill('\u0000')
            second.fill('\u0000')
        }
    }

    companion object {
        private const val KEY_PREFERENCES = "zfq_auto_backup_key_v1"
        private const val WRAPPED_PASSPHRASE = "wrapped_passphrase"
        private const val KEY_ALIAS = "com.zulfiqaresports.auto_backup_key.v1"
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
    }
}

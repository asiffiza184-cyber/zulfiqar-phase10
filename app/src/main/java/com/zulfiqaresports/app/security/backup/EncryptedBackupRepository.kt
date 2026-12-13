package com.zulfiqaresports.app.security.backup

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** SAF-agnostic repository; the host app chooses the source/destination via CreateDocument/OpenDocument. */
class EncryptedBackupRepository(
    private val contentResolver: ContentResolver,
    private val snapshotSource: BackupSnapshotSource,
    private val restoreTarget: BackupRestoreTarget,
    /** Must create and verify a rollback snapshot before any live database replacement. */
    private val createVerifiedSafetySnapshot: suspend () -> Unit
) {
    suspend fun writeBackup(destination: Uri, passphrase: CharArray): BackupSummary = withContext(Dispatchers.IO) {
        val verificationPassphrase = passphrase.copyOf()
        var encoded: ByteArray? = null
        var readBack: ByteArray? = null
        var snapshot: BackupPayload? = null
        try {
            val createdSnapshot = snapshotSource.createSnapshot()
            snapshot = createdSnapshot
            val encodedBytes = EncryptedBackupCodec.encode(createdSnapshot, passphrase)
            encoded = encodedBytes
            val output = contentResolver.openOutputStream(destination, "w")
                ?: error("Could not open backup destination")
            output.use { it.write(encodedBytes); it.flush() }

            // Reopen the saved document and verify decryption, manifest integrity and all database rows.
            val savedBytes = readBounded(destination)
            readBack = savedBytes
            val decoded = EncryptedBackupCodec.decode(savedBytes, verificationPassphrase)
            try {
                restoreTarget.validate(decoded)
                require(decoded.schemaVersion == createdSnapshot.schemaVersion && decoded.entries.keys == createdSnapshot.entries.keys) {
                    "Saved backup verification did not match the source snapshot"
                }
                BackupSummary(
                    fileCount = decoded.entries.size,
                    totalBytes = decoded.entries.values.sumOf { it.size.toLong() },
                    schemaVersion = decoded.schemaVersion,
                    appVersion = decoded.appVersion
                )
            } finally {
                decoded.entries.values.forEach { it.fill(0) }
            }
        } finally {
            passphrase.fill('\u0000')
            verificationPassphrase.fill('\u0000')
            encoded?.fill(0)
            readBack?.fill(0)
            snapshot?.entries?.values?.forEach { it.fill(0) }
        }
    }

    /** Decrypts and validates without changing current application data. Show its summary before restore. */
    suspend fun inspectBackup(source: Uri, passphrase: CharArray): DecodedBackup = withContext(Dispatchers.IO) {
        var encoded: ByteArray? = null
        var decoded: DecodedBackup? = null
        try {
            encoded = readBounded(source)
            val inspected = EncryptedBackupCodec.decode(encoded, passphrase)
            decoded = inspected
            restoreTarget.validate(inspected)
            inspected
        } catch (error: Exception) {
            decoded?.entries?.values?.forEach { it.fill(0) }
            throw error
        } finally {
            passphrase.fill('\u0000')
            encoded?.fill(0)
        }
    }

    /**
     * Requires explicit confirmation. The safety snapshot is enforced at this repository boundary,
     * not left to a particular UI screen, so every caller receives the same rollback protection.
     */
    suspend fun applyRestore(backup: DecodedBackup, confirmed: Boolean) = withContext(Dispatchers.IO) {
        require(confirmed) { "Restore requires explicit confirmation" }
        restoreTarget.validate(backup)
        createVerifiedSafetySnapshot()
        restoreTarget.restore(backup)
    }

    private fun readBounded(source: Uri): ByteArray {
        val input = contentResolver.openInputStream(source) ?: error("Could not open backup file")
        return input.use { stream ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                require(total <= 128 * 1024 * 1024 + 1024) { "Backup file exceeds the size limit" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
    }
}

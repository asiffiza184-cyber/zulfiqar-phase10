package com.zulfiqaresports.app.security.backup.auto

import android.content.Context
import com.zulfiqaresports.app.AppRuntime
import com.zulfiqaresports.app.data.local.ZulfiqarDatabase
import com.zulfiqaresports.app.security.backup.EncryptedBackupCodec
import com.zulfiqaresports.app.security.backup.RoomDatabaseBackupAdapter
import java.security.MessageDigest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Creates, reads back, decrypts, validates and only then marks an automatic snapshot as good. */
class AutomaticBackupService(private val context: Context) {
    suspend fun createVerifiedBackup(): AutoBackupResult = processMutex.withLock {
        val database: ZulfiqarDatabase = AppRuntime.database(context)
        val adapter = RoomDatabaseBackupAdapter(context, database)
        val snapshot = adapter.createSnapshot()
        var encryptedBytes: ByteArray? = null
        var pending: java.io.File? = null
        try {
            val codecPassphrase = AutoBackupKeyStore(context).getOrCreatePassphrase()
            val encodedSnapshot = EncryptedBackupCodec.encode(snapshot, codecPassphrase)
            encryptedBytes = encodedSnapshot

            val store = AutoBackupFileStore(context)
            val pendingFile = store.writePending(encodedSnapshot)
            pending = pendingFile
            val readBack = pendingFile.readBytes()
            try {
                check(MessageDigest.isEqual(encodedSnapshot, readBack)) { "Automatic backup read-back checksum mismatch" }
                val decoded = EncryptedBackupCodec.decode(readBack, AutoBackupKeyStore(context).getOrCreatePassphrase())
                try {
                    adapter.validate(decoded)
                    check(decoded.schemaVersion == snapshot.schemaVersion) { "Automatic backup schema verification failed" }
                    // The file becomes visible to Restore only after read-back, decryption and data validation.
                    val file = store.commitVerified(pendingFile)
                    pending = null
                    store.prune(DEFAULT_AUTO_BACKUP_RETENTION)
                    AutoBackupResult(file.name, file.length(), decoded.schemaVersion, decoded.entries.size)
                } finally {
                    decoded.entries.values.forEach { it.fill(0) }
                }
            } finally {
                readBack.fill(0)
            }
        } catch (error: Exception) {
            pending?.let { AutoBackupFileStore(context).discardPending(it) }
            throw error
        } finally {
            encryptedBytes?.fill(0)
            snapshot.entries.values.forEach { it.fill(0) }
        }
    }

    suspend fun inspectLatestBackup(): com.zulfiqaresports.app.security.backup.DecodedBackup = processMutex.withLock {
        val store = AutoBackupFileStore(context)
        val files = store.listBackups()
        if (files.isEmpty()) throw IllegalStateException("No automatic backup is available on this installation")
        val adapter = RoomDatabaseBackupAdapter(context, AppRuntime.database(context))
        var lastFailure: Exception? = null
        var verified: com.zulfiqaresports.app.security.backup.DecodedBackup? = null
        // If the newest file is damaged, fall back to the newest older file that fully verifies.
        for (file in files) {
            var decoded: com.zulfiqaresports.app.security.backup.DecodedBackup? = null
            var encodedBytes: ByteArray? = null
            try {
                require(file.length() in 1..(128L * 1024 * 1024 + 1024)) { "Automatic backup file size is invalid" }
                encodedBytes = file.readBytes()
                decoded = EncryptedBackupCodec.decode(encodedBytes, AutoBackupKeyStore(context).getOrCreatePassphrase())
                adapter.validate(decoded)
                verified = decoded
                break
            } catch (error: Exception) {
                decoded?.entries?.values?.forEach { it.fill(0) }
                lastFailure = error
            } finally {
                encodedBytes?.fill(0)
            }
        }
        verified ?: throw IllegalStateException("No valid automatic backup could be verified", lastFailure)
    }

    companion object {
        // A worker and a user-triggered safety snapshot must not write/prune concurrently.
        private val processMutex = Mutex()
    }
}

data class AutoBackupResult(
    val fileName: String,
    val fileBytes: Long,
    val schemaVersion: Int,
    val fileCount: Int
)

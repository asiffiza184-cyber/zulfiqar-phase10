package com.zulfiqaresports.app.security.backup.auto

import android.content.Context
import java.io.File

const val DEFAULT_AUTO_BACKUP_RETENTION = 7

data class AutomaticBackupStatus(
    val enabled: Boolean,
    val intervalHours: Int,
    val lastRunEpochMillis: Long?,
    val lastResult: String,
    val lastErrorCode: String?,
    val backupCount: Int,
    val latestFileName: String?,
    val latestFileBytes: Long
) {
    val frequencyLabel: String get() = if (intervalHours >= 168) "Weekly" else "Daily"
}

class AutomaticBackupPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun isEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, false)
    fun intervalHours(): Int = prefs.getInt(KEY_INTERVAL_HOURS, 24).coerceIn(24, 168)

    fun configure(enabled: Boolean, intervalHours: Int) {
        require(intervalHours in setOf(24, 168))
        check(prefs.edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putInt(KEY_INTERVAL_HOURS, intervalHours)
            .commit()) { "Could not save automatic backup settings" }
    }

    fun markQueued() {
        prefs.edit().putString(KEY_RESULT, "QUEUED").remove(KEY_ERROR).apply()
    }

    fun markSuccess(fileName: String, fileBytes: Long) {
        prefs.edit()
            .putLong(KEY_LAST_RUN, System.currentTimeMillis())
            .putString(KEY_RESULT, "SUCCESS")
            .putString(KEY_LAST_FILE, fileName.take(120))
            .putLong(KEY_LAST_FILE_BYTES, fileBytes.coerceAtLeast(0))
            .remove(KEY_ERROR)
            .apply()
    }

    fun markFailure(errorCode: String) {
        prefs.edit()
            .putLong(KEY_LAST_RUN, System.currentTimeMillis())
            .putString(KEY_RESULT, "FAILED")
            .putString(KEY_ERROR, errorCode.take(48))
            .apply()
    }

    fun snapshot(context: Context): AutomaticBackupStatus {
        val backups = AutoBackupFileStore(context).listBackups()
        val latest = backups.firstOrNull()
        return AutomaticBackupStatus(
            enabled = isEnabled(),
            intervalHours = intervalHours(),
            lastRunEpochMillis = prefs.getLong(KEY_LAST_RUN, 0L).takeIf { it > 0L },
            lastResult = prefs.getString(KEY_RESULT, "NEVER") ?: "NEVER",
            lastErrorCode = prefs.getString(KEY_ERROR, null),
            backupCount = backups.size,
            latestFileName = latest?.name,
            latestFileBytes = latest?.length() ?: 0L
        )
    }

    companion object {
        private const val PREFERENCES = "zfq_auto_backup_status_v1"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_INTERVAL_HOURS = "interval_hours"
        private const val KEY_LAST_RUN = "last_run"
        private const val KEY_RESULT = "last_result"
        private const val KEY_ERROR = "last_error_code"
        private const val KEY_LAST_FILE = "last_file"
        private const val KEY_LAST_FILE_BYTES = "last_file_bytes"
    }
}

class AutoBackupFileStore(context: Context) {
    private val directory = File(context.noBackupFilesDir, "automatic-backups")

    /** Write to a hidden pending file. It is not visible to the retention/restore list yet. */
    fun writePending(bytes: ByteArray): File {
        require(bytes.isNotEmpty() && bytes.size <= MAX_BACKUP_BYTES) { "Automatic backup file size is invalid" }
        if (!directory.exists() && !directory.mkdirs()) error("Could not create automatic backup storage")
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss-SSS", java.util.Locale.US)
            .format(java.util.Date())
        val suffix = java.util.UUID.randomUUID().toString().take(8)
        val pending = File(directory, ".zfq-auto-$stamp-$suffix.zfqbackup.pending")
        try {
            java.io.FileOutputStream(pending).use { output ->
                output.write(bytes)
                output.flush()
                output.fd.sync()
            }
            check(pending.isFile && pending.length() == bytes.size.toLong()) { "Automatic backup pending-file verification failed" }
            return pending
        } catch (error: Exception) {
            runCatching { pending.delete() }
            throw error
        }
    }

    /** Promote only a file that the caller has already read back, decrypted and data-validated. */
    fun commitVerified(pending: File): File {
        require(pending.parentFile?.canonicalFile == directory.canonicalFile)
        require(pending.name.startsWith(".zfq-auto-") && pending.name.endsWith(".zfqbackup.pending"))
        val targetName = pending.name.removePrefix(".").removeSuffix(".pending")
        val target = File(directory, targetName)
        check(pending.renameTo(target)) { "Could not finalize verified automatic backup" }
        check(target.isFile && target.length() > 0L) { "Final automatic backup is missing" }
        return target
    }

    fun discardPending(pending: File) {
        if (pending.parentFile?.canonicalFile == directory.canonicalFile && pending.name.endsWith(".pending")) {
            runCatching { pending.delete() }
        }
    }

    fun listBackups(): List<File> = directory.listFiles()
        ?.filter { it.isFile && it.name.startsWith("zfq-auto-") && it.name.endsWith(".zfqbackup") }
        ?.sortedByDescending { it.lastModified() }
        .orEmpty()

    fun latestBackup(): File? = listBackups().firstOrNull()

    fun prune(keep: Int = DEFAULT_AUTO_BACKUP_RETENTION) {
        require(keep in 1..30)
        listBackups().drop(keep).forEach { old -> runCatching { old.delete() } }
        directory.listFiles()?.filter { it.isFile && it.name.endsWith(".pending") }?.forEach { runCatching { it.delete() } }
    }

    companion object {
        private const val MAX_BACKUP_BYTES = 128 * 1024 * 1024 + 1024
    }
}

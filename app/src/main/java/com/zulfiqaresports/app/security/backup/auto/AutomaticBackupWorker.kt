package com.zulfiqaresports.app.security.backup.auto

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.zulfiqaresports.app.AppRuntime
import com.zulfiqaresports.app.security.audit.AuditActorStore
import kotlinx.coroutines.CancellationException

class AutomaticBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val preferences = AutomaticBackupPreferences(applicationContext)
        val forceRun = inputData.getBoolean(KEY_FORCE_RUN, false)
        if (!forceRun && !preferences.isEnabled()) return Result.success()

        return try {
            val created = AutomaticBackupService(applicationContext).createVerifiedBackup()
            preferences.markSuccess(created.fileName, created.fileBytes)
            logAuditSafely(
                action = "backup.automatic_created",
                metadata = mapOf("fileCount" to created.fileCount.toString(), "schemaVersion" to created.schemaVersion.toString())
            )
            Result.success()
        } catch (cancelled: CancellationException) {
            // Respect WorkManager/app cancellation; never turn cancellation into a retry.
            throw cancelled
        } catch (error: Exception) {
            preferences.markFailure(error.javaClass.simpleName.ifBlank { "BackupError" })
            logAuditSafely(
                action = "backup.automatic_failed",
                metadata = mapOf("reasonCode" to error.javaClass.simpleName.take(48))
            )
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private suspend fun logAuditSafely(action: String, metadata: Map<String, String>) {
        try {
            val actor = AuditActorStore.current(applicationContext)
            AppRuntime.auditLogger(applicationContext).log(
                actor.actorId, actor.role, action, "backup", null, metadata
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A local audit-storage failure must not corrupt or falsely retry a completed backup.
        }
    }

    companion object {
        const val KEY_FORCE_RUN = "force_run"
        const val PERIODIC_WORK_NAME = "zfq_offline_automatic_backup"
        const val ONE_TIME_WORK_NAME = "zfq_offline_automatic_backup_now"
    }
}

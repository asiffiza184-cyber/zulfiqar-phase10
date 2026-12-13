package com.zulfiqaresports.app.security.backup.auto

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

object AutomaticBackupScheduler {
    fun enable(context: Context, intervalHours: Int) {
        require(intervalHours == 24 || intervalHours == 168) { "Choose daily or weekly automatic backup" }
        val appContext = context.applicationContext
        AutomaticBackupPreferences(appContext).configure(enabled = true, intervalHours = intervalHours)
        val request = PeriodicWorkRequestBuilder<AutomaticBackupWorker>(intervalHours.toLong(), TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
            AutomaticBackupWorker.PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
        runNow(appContext)
    }

    fun disable(context: Context) {
        val appContext = context.applicationContext
        AutomaticBackupPreferences(appContext).configure(
            enabled = false,
            intervalHours = AutomaticBackupPreferences(appContext).intervalHours()
        )
        WorkManager.getInstance(appContext).cancelUniqueWork(AutomaticBackupWorker.PERIODIC_WORK_NAME)
        WorkManager.getInstance(appContext).cancelUniqueWork(AutomaticBackupWorker.ONE_TIME_WORK_NAME)
    }

    fun updateFrequency(context: Context, intervalHours: Int) {
        val appContext = context.applicationContext
        val prefs = AutomaticBackupPreferences(appContext)
        if (prefs.isEnabled()) enable(appContext, intervalHours)
        else prefs.configure(enabled = false, intervalHours = intervalHours)
    }

    fun runNow(context: Context) {
        // Mark before enqueue: a fast worker must not have its SUCCESS overwritten by QUEUED.
        AutomaticBackupPreferences(context).markQueued()
        val request = OneTimeWorkRequestBuilder<AutomaticBackupWorker>()
            .setInputData(workDataOf(AutomaticBackupWorker.KEY_FORCE_RUN to true))
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            AutomaticBackupWorker.ONE_TIME_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }
}

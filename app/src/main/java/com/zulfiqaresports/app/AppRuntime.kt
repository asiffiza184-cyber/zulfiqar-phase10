package com.zulfiqaresports.app

import android.content.Context
import com.zulfiqaresports.app.data.local.ZulfiqarDatabase
import com.zulfiqaresports.app.security.audit.AdminAuditLogger
import com.zulfiqaresports.app.security.backup.EncryptedBackupRepository
import com.zulfiqaresports.app.security.backup.RoomDatabaseBackupAdapter
import com.zulfiqaresports.app.security.backup.auto.AutomaticBackupService

/** Runtime services for the offline edition. No endpoint, token or network client is initialized. */
object AppRuntime {
    fun database(context: Context): ZulfiqarDatabase =
        ZulfiqarDatabase.getInstance(context.applicationContext)

    fun auditLogger(context: Context): AdminAuditLogger =
        AdminAuditLogger(database(context).adminAuditLogDao())

    fun backupRepository(context: Context): EncryptedBackupRepository {
        val appContext = context.applicationContext
        val db = database(appContext)
        val adapter = RoomDatabaseBackupAdapter(appContext, db)
        return EncryptedBackupRepository(appContext.contentResolver, adapter, adapter) {
            // All restore callers must first create a verified rollback snapshot.
            AutomaticBackupService(appContext).createVerifiedBackup()
            Unit
        }
    }
}

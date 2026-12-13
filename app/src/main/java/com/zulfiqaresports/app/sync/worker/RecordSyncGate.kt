package com.zulfiqaresports.app.sync.worker

/**
 * Release gate for record push/pull.
 *
 * Personal Server health checks and administrator sign-in are separate, explicitly
 * initiated Settings actions. Record synchronization must remain unavailable until
 * device authorization, reconciliation, and end-to-end recovery tests are complete.
 */
object RecordSyncGate {
    const val ENABLED: Boolean = false
    const val DISABLED_REASON: String =
        "Record synchronization is disabled in this release. Local Room data remains authoritative."

    fun requireEnabled() {
        check(ENABLED) { DISABLED_REASON }
    }
}

package com.zulfiqaresports.app.security.audit

import android.content.Context

/** Single-device offline app actor. This is an attribution label, not a remote authentication claim. */
data class AuditActor(val actorId: String, val role: String)

object AuditActorStore {
    fun current(context: Context): AuditActor = AuditActor(
        actorId = "local-device-owner",
        role = "local_admin"
    )
}

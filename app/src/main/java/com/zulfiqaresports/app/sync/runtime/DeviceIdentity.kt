package com.zulfiqaresports.app.sync.runtime

import android.content.Context
import java.util.UUID

/** A random per-installation identifier. It is metadata, never an authentication secret. */
object DeviceIdentity {
    fun get(context: Context): String {
        val prefs = context.getSharedPreferences("zfq_device_identity", Context.MODE_PRIVATE)
        val current = prefs.getString("device_id", null)
        if (!current.isNullOrBlank() && current.startsWith("install-") && current.length <= 60) {
            return current
        }
        val created = "install-${UUID.randomUUID()}"
        check(prefs.edit().putString("device_id", created).commit()) {
            "Could not persist this installation's device identity"
        }
        return created
    }
}

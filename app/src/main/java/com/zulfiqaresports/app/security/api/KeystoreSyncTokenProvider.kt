package com.zulfiqaresports.app.security.api

import com.zulfiqaresports.app.security.crypto.AndroidKeystoreSecretStore
import com.zulfiqaresports.app.sync.api.SyncTokenProvider
import com.zulfiqaresports.app.sync.api.SyncDeviceTokenProvider

/** Adapter so the Phase 7 sync client uses the same Keystore-protected Phase 8 admin session. */
class KeystoreSyncTokenProvider(
    private val secretStore: AndroidKeystoreSecretStore
) : SyncTokenProvider {
    override fun getToken(): String =
        secretStore.get("admin_access_token") ?: throw SecurityException("Admin session is missing; sign in again")
}


/** Separate per-installation secret; it is never derived from Android ID or the admin password. */
class KeystoreSyncDeviceTokenProvider(
    private val secretStore: AndroidKeystoreSecretStore
) : SyncDeviceTokenProvider {
    override fun getDeviceToken(): String =
        secretStore.get("server_device_authorization_token")
            ?: throw SecurityException("This installation has not saved a device authorization token")
}

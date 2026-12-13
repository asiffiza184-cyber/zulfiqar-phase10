package com.zulfiqaresports.app.security.api

import com.zulfiqaresports.app.security.access.AdminRole
import com.zulfiqaresports.app.security.crypto.AndroidKeystoreSecretStore
import android.util.Base64
import java.security.SecureRandom
import com.zulfiqaresports.app.sync.runtime.ServerEndpointPolicy
import com.zulfiqaresports.app.sync.api.HttpJsonResponseReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class SecurityApiException(val statusCode: Int, message: String) : Exception(message)

data class AdminSession(
    val adminId: String,
    val username: String,
    val role: AdminRole,
    val expiresAtEpochSeconds: Long
)

data class AdminAccount(
    val adminId: String,
    val username: String,
    val role: AdminRole,
    val active: Boolean,
    val createdAtEpochSeconds: Long
)


data class DeviceAuthorizationInfo(
    val deviceId: String,
    val displayName: String,
    val appVersion: String,
    val status: String,
    val requestedBy: String,
    val requestedAtEpochSeconds: Long,
    val approvedBy: String?,
    val approvedAtEpochSeconds: Long?,
    val revokedBy: String?,
    val revokedAtEpochSeconds: Long?,
    val lastSeenAtEpochSeconds: Long?
)

data class AuditEvent(
    val eventId: String,
    val actorUsername: String,
    val actorRole: String,
    val eventType: String,
    val targetId: String?,
    val createdAtEpochSeconds: Long
)

data class ServerRuntimeStatus(
    val status: String,
    val apiVersion: String,
    val dataContractVersion: Int,
    val uptimeSeconds: Long,
    val latestCursor: Long,
    val syncDatabaseHealthy: Boolean,
    val syncDatabaseSizeBytes: Long,
    val securityDatabaseHealthy: Boolean,
    val securityDatabaseSizeBytes: Long,
    val configuredProviders: Int,
    val enabledProviders: Int,
    val pendingDeliveries: Int,
    val failedDeliveries: Int,
    val recordSyncEnabledByAndroidRelease: Boolean,
    val recordSyncEnabledByServerRelease: Boolean
)

/** Uses the Phase 8 role-based endpoints. Access tokens are stored only through Android Keystore encryption. */
class AdminSecurityApiClient(
    baseUrl: String,
    private val secretStore: AndroidKeystoreSecretStore
) {
    private val baseUrl = ServerEndpointPolicy.normalize(baseUrl)

    suspend fun bootstrapOwner(setupToken: CharArray, username: String, password: CharArray): JSONObject = withContext(Dispatchers.IO) {
        try {
            require(username.trim().length in 3..40) { "Username 3–40 characters ka hona chahiye." }
            require(password.size >= 12) { "Owner password kam az kam 12 characters ka hona chahiye." }
            require(setupToken.isNotEmpty()) { "One-time setup token required hai." }
            request(
                method = "POST",
                path = "/v1/security/bootstrap",
                body = JSONObject().put("username", username.trim()).put("password", String(password)),
                authenticated = false,
                extraHeaders = mapOf("X-Setup-Token" to String(setupToken))
            )
        } finally {
            setupToken.fill('\u0000')
            password.fill('\u0000')
        }
    }

    suspend fun login(username: String, password: CharArray): AdminSession = withContext(Dispatchers.IO) {
        try {
            val body = JSONObject().put("username", username).put("password", String(password))
            val response = request("POST", "/v1/security/login", body, authenticated = false)
            val admin = response.getJSONObject("admin")
            val role = AdminRole.fromWire(admin.getString("role")) ?: error("Server returned an unknown admin role")
            storeSessionTokens(response)
            AdminSession(
                adminId = admin.getString("adminId"),
                username = admin.getString("username"),
                role = role,
                expiresAtEpochSeconds = response.getLong("expiresAtEpochSeconds")
            )
        } finally {
            password.fill('\u0000')
        }
    }

    /** Validates the stored server session and silently rotates its access token when needed. */
    suspend fun currentAdmin(): AdminSession = withContext(Dispatchers.IO) {
        ensureFreshAccessToken()
        val response = try {
            request("GET", "/v1/security/me", null)
        } catch (error: SecurityApiException) {
            if (error.statusCode != 401) throw error
            refreshStoredSession()
            request("GET", "/v1/security/me", null)
        }
        AdminSession(
            adminId = response.getString("adminId"),
            username = response.getString("username"),
            role = AdminRole.fromWire(response.getString("role")) ?: error("Unknown admin role"),
            expiresAtEpochSeconds = secretStore.get(EXPIRY_KEY)?.toLongOrNull() ?: 0L
        )
    }

    fun hasStoredSession(): Boolean =
        !secretStore.get(TOKEN_KEY).isNullOrBlank() || !secretStore.get(REFRESH_TOKEN_KEY).isNullOrBlank()

    fun clearLocalSession() = clearStoredSession(secretStore)

    private suspend fun ensureFreshAccessToken() {
        val expiry = secretStore.get(EXPIRY_KEY)?.toLongOrNull() ?: 0L
        if (secretStore.get(TOKEN_KEY).isNullOrBlank() || expiry <= System.currentTimeMillis() / 1000L + REFRESH_EARLY_SECONDS) {
            refreshStoredSession()
        }
    }

    private suspend fun refreshStoredSession() {
        val refresh = secretStore.get(REFRESH_TOKEN_KEY)
            ?: throw SecurityApiException(401, "Server session expired. Settings mein ek martaba sign in karein.")
        try {
            val response = request(
                "POST", "/v1/security/refresh", JSONObject().put("refreshToken", refresh), authenticated = false
            )
            storeSessionTokens(response)
        } catch (error: SecurityApiException) {
            if (error.statusCode == 401 || error.statusCode == 403) clearLocalSession()
            throw error
        }
    }

    private fun storeSessionTokens(response: JSONObject) {
        secretStore.put(TOKEN_KEY, response.getString("accessToken"))
        secretStore.put(REFRESH_TOKEN_KEY, response.getString("refreshToken"))
        secretStore.put(EXPIRY_KEY, response.getLong("expiresAtEpochSeconds").toString())
    }


    /** Generates an installation-only random token and keeps it encrypted with Android Keystore. */
    fun getOrCreateDeviceAuthorizationToken(forceNew: Boolean = false): String {
        if (forceNew) secretStore.remove(DEVICE_TOKEN_KEY)
        secretStore.get(DEVICE_TOKEN_KEY)?.let { return it }
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        val token = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        bytes.fill(0)
        secretStore.put(DEVICE_TOKEN_KEY, token)
        return token
    }

    suspend fun requestDeviceAuthorization(
        deviceId: String, displayName: String, appVersion: String, deviceToken: String
    ): DeviceAuthorizationInfo = withContext(Dispatchers.IO) {
        ensureFreshAccessToken()
        val response = request("POST", "/v1/devices/request", JSONObject()
            .put("deviceId", deviceId)
            .put("displayName", displayName)
            .put("appVersion", appVersion)
            .put("deviceToken", deviceToken))
        response.toDeviceAuthorizationInfo()
    }

    suspend fun deviceAuthorizationStatus(deviceId: String): DeviceAuthorizationInfo = withContext(Dispatchers.IO) {
        ensureFreshAccessToken()
        request("GET", "/v1/devices/${encodePath(deviceId)}/status", null).toDeviceAuthorizationInfo()
    }

    suspend fun listAuthorizedDevices(): List<DeviceAuthorizationInfo> = withContext(Dispatchers.IO) {
        ensureFreshAccessToken()
        val rows = request("GET", "/v1/devices", null).optJSONArray("devices") ?: JSONArray()
        buildList { for (index in 0 until rows.length()) add(rows.getJSONObject(index).toDeviceAuthorizationInfo()) }
    }

    suspend fun approveDevice(deviceId: String): DeviceAuthorizationInfo = withContext(Dispatchers.IO) {
        ensureFreshAccessToken()
        request("POST", "/v1/devices/${encodePath(deviceId)}/approve", null)
            .toDeviceAuthorizationInfo()
    }

    suspend fun revokeDevice(deviceId: String): DeviceAuthorizationInfo = withContext(Dispatchers.IO) {
        ensureFreshAccessToken()
        request("POST", "/v1/devices/${encodePath(deviceId)}/revoke", null)
            .toDeviceAuthorizationInfo()
    }

    fun clearLocalDeviceAuthorizationToken() { secretStore.remove(DEVICE_TOKEN_KEY) }

    suspend fun changeOwnPassword(currentPassword: CharArray, newPassword: CharArray) = withContext(Dispatchers.IO) {
        try {
            val response = request("POST", "/v1/security/me/password", JSONObject()
                .put("currentPassword", String(currentPassword))
                .put("newPassword", String(newPassword)))
            if (response.optBoolean("passwordChanged")) {
                // The server revokes the current session and its refresh token.
                clearLocalSession()
            }
        } finally {
            currentPassword.fill('\u0000')
            newPassword.fill('\u0000')
        }
    }

    suspend fun listAdmins(): List<AdminAccount> = withContext(Dispatchers.IO) {
        val array = request("GET", "/v1/security/admins", null).optJSONArray("admins") ?: JSONArray()
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(AdminAccount(
                    adminId = item.getString("admin_id"),
                    username = item.getString("username"),
                    role = AdminRole.fromWire(item.getString("role")) ?: AdminRole.READ_ONLY,
                    active = item.optInt("active", 0) == 1,
                    createdAtEpochSeconds = item.optLong("created_at")
                ))
            }
        }
    }

    suspend fun createAdmin(username: String, password: CharArray, role: AdminRole): JSONObject = withContext(Dispatchers.IO) {
        require(role != AdminRole.OWNER) { "A second owner cannot be created here" }
        try {
            request("POST", "/v1/security/admins", JSONObject()
                .put("username", username)
                .put("password", String(password))
                .put("role", role.toWire()), authenticated = true)
        } finally {
            password.fill('\u0000')
        }
    }

    suspend fun updateAdmin(adminId: String, role: AdminRole? = null, active: Boolean? = null): JSONObject = withContext(Dispatchers.IO) {
        require(role != AdminRole.OWNER) { "Owner role cannot be assigned from this screen" }
        val body = JSONObject()
        role?.let { body.put("role", it.toWire()) }
        active?.let { body.put("active", it) }
        request("PATCH", "/v1/security/admins/${encodePath(adminId)}", body)
    }

    suspend fun resetAdminPassword(adminId: String, password: CharArray): JSONObject = withContext(Dispatchers.IO) {
        try {
            request("POST", "/v1/security/admins/${encodePath(adminId)}/reset-password",
                JSONObject().put("password", String(password)))
        } finally {
            password.fill('\u0000')
        }
    }

    suspend fun auditEvents(limit: Int = 100): List<AuditEvent> = withContext(Dispatchers.IO) {
        val array = request("GET", "/v1/security/audit?limit=${limit.coerceIn(1, 500)}", null)
            .optJSONArray("events") ?: JSONArray()
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(AuditEvent(
                    eventId = item.getString("event_id"),
                    actorUsername = item.getString("actor_username"),
                    actorRole = item.getString("actor_role"),
                    eventType = item.getString("event_type"),
                    targetId = item.optString("target_id").takeIf { it.isNotBlank() && it != "null" },
                    createdAtEpochSeconds = item.optLong("created_at")
                ))
            }
        }
    }

    suspend fun serverRuntimeStatus(): ServerRuntimeStatus = withContext(Dispatchers.IO) {
        ensureFreshAccessToken()
        val response = try {
            request("GET", "/v1/server/status", null)
        } catch (error: SecurityApiException) {
            if (error.statusCode != 401) throw error
            refreshStoredSession()
            request("GET", "/v1/server/status", null)
        }
        val databases = response.getJSONObject("databases")
        val syncDb = databases.getJSONObject("syncLedger")
        val securityDb = databases.getJSONObject("adminSecurity")
        val providers = response.getJSONObject("providers")
        ServerRuntimeStatus(
            status = response.optString("status", "unknown"),
            apiVersion = response.optString("apiVersion", "unknown"),
            dataContractVersion = response.optInt("dataContractVersion", -1),
            uptimeSeconds = response.optLong("uptimeSeconds", 0L).coerceAtLeast(0L),
            latestCursor = response.optLong("latestCursor", 0L).coerceAtLeast(0L),
            syncDatabaseHealthy = syncDb.optBoolean("healthy"),
            syncDatabaseSizeBytes = syncDb.optLong("sizeBytes", 0L).coerceAtLeast(0L),
            securityDatabaseHealthy = securityDb.optBoolean("healthy"),
            securityDatabaseSizeBytes = securityDb.optLong("sizeBytes", 0L).coerceAtLeast(0L),
            configuredProviders = providers.optInt("configured", 0).coerceAtLeast(0),
            enabledProviders = providers.optInt("enabled", 0).coerceAtLeast(0),
            pendingDeliveries = providers.optInt("pending", 0).coerceAtLeast(0),
            failedDeliveries = providers.optInt("failed", 0).coerceAtLeast(0),
            recordSyncEnabledByAndroidRelease = response.optBoolean("recordSyncEnabledByAppRelease", false),
            recordSyncEnabledByServerRelease = response.optBoolean("recordSyncEnabledByServerRelease", false)
        )
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        try {
            if (hasStoredSession()) {
                ensureFreshAccessToken()
                request("POST", "/v1/security/logout", JSONObject())
            }
        } finally {
            clearLocalSession()
        }
    }


    private fun JSONObject.toDeviceAuthorizationInfo() = DeviceAuthorizationInfo(
        deviceId = getString("deviceId"),
        displayName = getString("displayName"),
        appVersion = getString("appVersion"),
        status = getString("status"),
        requestedBy = getString("requestedBy"),
        requestedAtEpochSeconds = getLong("requestedAtEpochSeconds"),
        approvedBy = if (isNull("approvedBy")) null else optString("approvedBy"),
        approvedAtEpochSeconds = if (isNull("approvedAtEpochSeconds")) null else optLong("approvedAtEpochSeconds"),
        revokedBy = if (isNull("revokedBy")) null else optString("revokedBy"),
        revokedAtEpochSeconds = if (isNull("revokedAtEpochSeconds")) null else optLong("revokedAtEpochSeconds"),
        lastSeenAtEpochSeconds = if (isNull("lastSeenAtEpochSeconds")) null else optLong("lastSeenAtEpochSeconds")
    )

    private fun encodePath(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun request(
        method: String,
        path: String,
        body: JSONObject?,
        authenticated: Boolean = true,
        extraHeaders: Map<String, String> = emptyMap()
    ): JSONObject {
        val connection = (URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("Accept", "application/json")
            extraHeaders.forEach { (name, value) -> setRequestProperty(name, value) }
            if (authenticated) {
                val token = secretStore.get(TOKEN_KEY) ?: throw SecurityApiException(401, "Please sign in again")
                setRequestProperty("Authorization", "Bearer $token")
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val successful = status in 200..299
            val stream = if (successful) connection.inputStream else connection.errorStream
            val text = HttpJsonResponseReader.readUtf8(
                stream,
                connection.getHeaderField("Content-Length"),
                if (successful) MAX_ADMIN_RESPONSE_BYTES else MAX_ERROR_RESPONSE_BYTES
            )
            if (!successful) {
                val message = try { JSONObject(text).optString("detail") } catch (_: Exception) { "Admin request failed" }
                throw SecurityApiException(status, message.ifBlank { "Admin request failed ($status)" })
            }
            if (text.isBlank()) return JSONObject()
            HttpJsonResponseReader.requireJsonContentType(connection.contentType)
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private fun AdminRole.toWire(): String = when (this) {
        AdminRole.OWNER -> "owner"
        AdminRole.ADMINISTRATOR -> "administrator"
        AdminRole.RESULTS_EDITOR -> "results_editor"
        AdminRole.READ_ONLY -> "read_only"
    }

    companion object {
        /** Remove locally stored credentials when the configured server origin changes. */
        fun clearStoredSession(secretStore: AndroidKeystoreSecretStore) {
            secretStore.remove(TOKEN_KEY)
            secretStore.remove(REFRESH_TOKEN_KEY)
            secretStore.remove(EXPIRY_KEY)
        }

        private const val DEVICE_TOKEN_KEY = "server_device_authorization_token"
        private const val TOKEN_KEY = "admin_access_token"
        private const val REFRESH_TOKEN_KEY = "admin_refresh_token"
        private const val EXPIRY_KEY = "admin_access_expires_at"
        private const val REFRESH_EARLY_SECONDS = 120L
        private const val MAX_ADMIN_RESPONSE_BYTES = 2 * 1024 * 1024
        private const val MAX_ERROR_RESPONSE_BYTES = 64 * 1024
    }
}

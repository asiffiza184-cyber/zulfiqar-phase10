package com.zulfiqaresports.app.sync.api

import com.zulfiqaresports.app.sync.model.ProviderStatus
import com.zulfiqaresports.app.sync.model.SyncChange
import com.zulfiqaresports.app.sync.model.SyncConflict
import com.zulfiqaresports.app.sync.model.SyncEntitySnapshot
import com.zulfiqaresports.app.sync.model.SyncPullPage
import com.zulfiqaresports.app.sync.model.SyncPushResult
import com.zulfiqaresports.app.sync.runtime.ServerEndpointPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

fun interface SyncTokenProvider {
    /** Return the currently authenticated admin token; never hard-code it in source. */
    fun getToken(): String
}

interface SyncDeviceTokenProvider {
    /** Return the owner-approved installation token held by Android Keystore. */
    fun getDeviceToken(): String
}

class SyncHttpException(val statusCode: Int, message: String) : Exception(message)

/** Must match backend/app/schemas.py DATA_CONTRACT_VERSION. */
const val ZFQ_DATA_CONTRACT_VERSION = 3

/** Small platform-native HTTP client; uses HTTPS in production and bounded timeouts. */
class SyncApiClient(
    baseUrl: String,
    private val tokenProvider: SyncTokenProvider,
    private val deviceId: String,
    private val deviceTokenProvider: SyncDeviceTokenProvider
) {
    private val baseUrl = ServerEndpointPolicy.normalize(baseUrl)

    suspend fun push(deviceId: String, changes: List<SyncChange>): SyncPushResult = withContext(Dispatchers.IO) {
        SyncContractPolicy.validatePush(deviceId, changes)
        require(deviceId == this@SyncApiClient.deviceId) { "Sync push device ID does not match this installation" }
        val body = JSONObject()
            .put("contractVersion", ZFQ_DATA_CONTRACT_VERSION)
            .put("deviceId", deviceId).put("changes", JSONArray().apply {
            changes.forEach { put(it.toJson()) }
        })
        val json = request("POST", "/v1/sync/push", body)
        requireContractVersion(json)
        val accepted = json.getJSONArray("acceptedChangeIds")
        val acceptedIds = buildSet { for (i in 0 until accepted.length()) add(accepted.getString(i)) }
        val conflictsJson = json.getJSONArray("conflicts")
        val conflicts = buildList {
            for (i in 0 until conflictsJson.length()) {
                val item = conflictsJson.getJSONObject(i)
                add(SyncConflict(
                    changeId = item.getString("changeId"),
                    entityType = item.getString("entityType"),
                    entityId = item.getString("entityId"),
                    serverVersion = item.optLong("serverVersion", 0),
                    reason = item.optString("reason", "Version conflict")
                ))
            }
        }
        val conflictIds = conflicts.map { it.changeId }
        val sentIds = changes.map { it.changeId }.toSet()
        require(acceptedIds.intersect(conflictIds.toSet()).isEmpty()) {
            "Server marked the same change as both accepted and conflicted"
        }
        require((acceptedIds + conflictIds).all { it in sentIds }) {
            "Server returned a result for an unknown change ID"
        }
        SyncPushResult(acceptedIds, conflicts)
    }

    suspend fun pull(cursor: Long, limit: Int = 200): SyncPullPage = withContext(Dispatchers.IO) {
        SyncContractPolicy.validatePullRequest(cursor, limit)
        val json = request(
            "GET",
            "/v1/sync/pull?cursor=$cursor&limit=$limit&contractVersion=$ZFQ_DATA_CONTRACT_VERSION&deviceId=${URLEncoder.encode(deviceId, "UTF-8")}",
            null
        )
        requireContractVersion(json)
        val rows = json.getJSONArray("changes")
        val changes = buildList {
            for (i in 0 until rows.length()) add(rows.getJSONObject(i).toSyncChange())
        }
        val cursorNext = json.getLong("cursorNext")
        val hasMore = json.getBoolean("hasMore")
        SyncContractPolicy.validatePullPage(cursor, limit, changes, cursorNext, hasMore)
        SyncPullPage(changes, cursorNext, hasMore)
    }

    suspend fun currentEntity(entityType: String, entityId: String): SyncEntitySnapshot = withContext(Dispatchers.IO) {
        require(entityType in setOf("player", "record", "match_stat", "slot_history", "scoring_rule")) {
            "Unsupported synchronized entity"
        }
        require(entityId.isNotBlank() && entityId.length <= 120) { "Invalid synchronized entity ID" }
        val path = "/v1/sync/entity/${URLEncoder.encode(entityType, "UTF-8")}/${URLEncoder.encode(entityId, "UTF-8")}?deviceId=${URLEncoder.encode(deviceId, "UTF-8")}"
        val json = request("GET", path, null)
        requireContractVersion(json)
        val changeJson = json.optJSONObject("change")
        SyncEntitySnapshot(
            version = json.getLong("version"),
            change = changeJson?.toSyncChange()
        )
    }

    suspend fun contractInfo(): JSONObject = withContext(Dispatchers.IO) {
        val json = request("GET", "/v1/contract", null, includeAuth = false)
        requireContractVersion(json, field = "dataContractVersion")
        json
    }

    suspend fun providerStatuses(): List<ProviderStatus> = withContext(Dispatchers.IO) {
        val rows = request("GET", "/v1/providers", null).optJSONArray("providers") ?: JSONArray()
        buildList {
            for (i in 0 until rows.length()) {
                val item = rows.getJSONObject(i)
                add(ProviderStatus(
                    provider = item.getString("provider"),
                    configured = item.optBoolean("configured"),
                    enabled = item.optBoolean("enabled"),
                    reachable = if (item.isNull("reachable")) null else item.optBoolean("reachable"),
                    pending = item.optLong("pending"),
                    failed = item.optLong("failed"),
                    lastSuccessEpochMillis = if (item.isNull("lastSuccessEpochMillis")) null else item.optLong("lastSuccessEpochMillis"),
                    message = item.optString("message").takeIf { it.isNotBlank() && it != "null" }
                ))
            }
        }
    }

    suspend fun testProvider(provider: String): JSONObject = withContext(Dispatchers.IO) {
        request("POST", "/v1/providers/${safeProvider(provider)}/test", JSONObject())
    }

    suspend fun setProviderEnabled(provider: String, enabled: Boolean): JSONObject = withContext(Dispatchers.IO) {
        val action = if (enabled) "enable" else "disable"
        request("POST", "/v1/providers/${safeProvider(provider)}/$action", JSONObject())
    }

    suspend fun retryPending(): JSONObject = withContext(Dispatchers.IO) {
        request("POST", "/v1/sync/retry", JSONObject())
    }

    private fun requireContractVersion(json: JSONObject, field: String = "contractVersion") {
        val raw = json.opt(field)
        val received = when (raw) {
            is Int -> raw
            is Long -> if (raw in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) raw.toInt() else -1
            else -> -1
        }
        check(received == ZFQ_DATA_CONTRACT_VERSION) {
            "Server data contract mismatch. App=$ZFQ_DATA_CONTRACT_VERSION, server=$received"
        }
    }

    private fun safeProvider(value: String): String {
        require(value in setOf("firebase", "mongodb", "postgresql")) { "Unsupported provider" }
        return URLEncoder.encode(value, "UTF-8")
    }

    private fun request(
        method: String,
        path: String,
        body: JSONObject?,
        includeAuth: Boolean = true
    ): JSONObject {
        val connection = (URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Accept", "application/json")
            useCaches = false
            if (includeAuth) {
                tokenProvider.getToken().takeIf { it.isNotBlank() }?.let {
                    setRequestProperty("Authorization", "Bearer $it")
                }
                val requiresDeviceAuthorization = path == "/v1/sync/push" ||
                    path.startsWith("/v1/sync/pull?") || path.startsWith("/v1/sync/entity/")
                if (requiresDeviceAuthorization) {
                    val deviceToken = deviceTokenProvider.getDeviceToken()
                    require(deviceToken.isNotBlank()) { "This installation has no device authorization token" }
                    setRequestProperty("X-ZFQ-Device-Token", deviceToken)
                }
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val isSuccess = code in 200..299
            if (isSuccess) HttpJsonResponseReader.requireJsonContentType(connection.contentType)
            val stream = if (isSuccess) connection.inputStream else connection.errorStream
            val text = HttpJsonResponseReader.readUtf8(
                stream,
                connection.getHeaderField("Content-Length"),
                MAX_SYNC_RESPONSE_BYTES
            )
            if (!isSuccess) {
                // Do not surface FastAPI validation bodies: they can echo private player fields.
                throw SyncHttpException(code, "Sync request failed (HTTP $code)")
            }
            require(text.isNotBlank()) { "Server returned an empty JSON response" }
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val MAX_SYNC_RESPONSE_BYTES = 1_048_576
    }
}

private fun SyncChange.toJson(): JSONObject {
    SyncContractPolicy.validateChangeEnvelope(this)
    val payload = JSONObject(payloadJson)
    validateMatchStatIdentity(this, payload)
    return JSONObject()
        .put("changeId", changeId).put("deviceId", deviceId)
        .put("entityType", entityType).put("entityId", entityId)
        .put("baseVersion", baseVersion).put("version", version)
        .put("operation", operation).put("payload", payload)
        .put("createdAtEpochMillis", createdAtEpochMillis)
}

private fun JSONObject.toSyncChange(): SyncChange {
    val payload = getJSONObject("payload")
    val change = SyncChange(
        changeId = getString("changeId"),
        deviceId = getString("deviceId"),
        entityType = getString("entityType"),
        entityId = getString("entityId"),
        baseVersion = getLong("baseVersion"),
        version = getLong("version"),
        operation = getString("operation"),
        payloadJson = payload.toString(),
        createdAtEpochMillis = getLong("createdAtEpochMillis")
    )
    SyncContractPolicy.validateChangeEnvelope(change)
    validateMatchStatIdentity(change, payload)
    return change
}

private fun validateMatchStatIdentity(change: SyncChange, payload: JSONObject) {
    if (change.entityType != "match_stat") return
    val recordId = payload.getString("recordId")
    val slotNumber = payload.getInt("slotNumber")
    require(slotNumber in 1..48) { "Match-stat slot number must be between 1 and 48" }
    require(change.entityId == "$recordId:$slotNumber") {
        "Match-stat entity ID must equal '<recordId>:<slotNumber>'"
    }
}

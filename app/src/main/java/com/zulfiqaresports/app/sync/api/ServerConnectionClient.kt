package com.zulfiqaresports.app.sync.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.os.SystemClock
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import com.zulfiqaresports.app.sync.runtime.ServerEndpointPolicy

/** Public compatibility handshake. It never uploads local player or match data. */
data class ServerHealthInfo(
    val service: String,
    val apiVersion: String,
    val contractVersion: Int,
    val playerCapacity: Int,
    val supportedEntities: List<String>,
    val responseTimeMillis: Long
)

class ServerConnectionException(message: String, cause: Throwable? = null) : Exception(message, cause)

class ServerConnectionClient(baseUrl: String) {
    private val baseUrl = ServerEndpointPolicy.normalize(baseUrl)

    suspend fun check(): ServerHealthInfo = withContext(Dispatchers.IO) {
        val startedAt = SystemClock.elapsedRealtime()
        try {
            val health = getJson("/health")
            if (health.optString("status") != "ok") throw ServerConnectionException("Server health status is not OK")
            val apiVersion = health.optString("apiVersion", "unknown")
            if (!supportsDeviceAuthorizationApi(apiVersion)) {
                throw ServerConnectionException("Server API 1.3.0 or newer is required for this app data contract. Upgrade the bundled server package and redeploy it.")
            }
            val contract = getJson("/v1/contract")
            val contractVersion = contract.optInt("dataContractVersion", -1)
            if (contractVersion != EXPECTED_CONTRACT_VERSION) {
                throw ServerConnectionException("Data contract mismatch. App=$EXPECTED_CONTRACT_VERSION, Server=$contractVersion")
            }
            val capacity = contract.optInt("playerCapacityPerRecord", -1)
            if (capacity != EXPECTED_PLAYER_CAPACITY) {
                throw ServerConnectionException("Player capacity mismatch. App=$EXPECTED_PLAYER_CAPACITY, Server=$capacity")
            }
            val entitiesArray = contract.optJSONArray("supportedEntities")
                ?: throw ServerConnectionException("Server contract is missing supported entities")
            val entities = buildList { for (i in 0 until entitiesArray.length()) add(entitiesArray.getString(i)) }
            val required = setOf("player", "record", "match_stat", "slot_history", "scoring_rule")
            if (!entities.containsAll(required)) {
                throw ServerConnectionException("Server is missing one or more required ZFQ data entities")
            }
            ServerHealthInfo(
                service = health.optString("service", "ZULFIQAR E SPORTS Server"),
                apiVersion = apiVersion,
                contractVersion = contractVersion,
                playerCapacity = capacity,
                supportedEntities = entities,
                responseTimeMillis = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(0L)
            )
        } catch (error: ServerConnectionException) {
            throw error
        } catch (error: Exception) {
            throw ServerConnectionException(
                error.message?.take(180)?.ifBlank { "Server reachable nahi hua" } ?: "Server reachable nahi hua",
                error
            )
        }
    }

    private fun supportsDeviceAuthorizationApi(version: String): Boolean {
        val parts = version.split(".")
        if (parts.size != 3) return false
        val major = parts[0].toIntOrNull() ?: return false
        val minor = parts[1].toIntOrNull() ?: return false
        val patch = parts[2].toIntOrNull() ?: return false
        return major == 1 && (minor > 2 || (minor == 2 && patch >= 0))
    }

    private fun getJson(path: String): JSONObject {
        val connection = (URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = 8_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            useCaches = false
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw ServerConnectionException("Server returned HTTP $status")
            HttpJsonResponseReader.requireJsonContentType(connection.contentType)
            val text = HttpJsonResponseReader.readUtf8(
                connection.inputStream,
                connection.getHeaderField("Content-Length"),
                MAX_HEALTH_RESPONSE_BYTES
            )
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val EXPECTED_CONTRACT_VERSION = 3
        const val EXPECTED_PLAYER_CAPACITY = 48
        private const val MAX_HEALTH_RESPONSE_BYTES = 64 * 1024
    }
}

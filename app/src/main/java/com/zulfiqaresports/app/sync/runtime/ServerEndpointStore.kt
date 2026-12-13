package com.zulfiqaresports.app.sync.runtime

import android.content.Context

/** Stores only a validated endpoint. Credentials and tokens are stored separately in Android Keystore. */
class ServerEndpointStore(context: Context) {
    private val preferences = context.getSharedPreferences("zfq_server_config", Context.MODE_PRIVATE)

    fun get(): String = preferences.getString(KEY_BASE_URL, DEFAULT_LOCAL).orEmpty().ifBlank { DEFAULT_LOCAL }

    fun save(raw: String): String {
        val normalized = ServerEndpointPolicy.normalize(raw)
        check(preferences.edit().putString(KEY_BASE_URL, normalized).commit()) { "Server URL could not be saved" }
        return normalized
    }

    private companion object {
        const val KEY_BASE_URL = "base_url"
        const val DEFAULT_LOCAL = "http://127.0.0.1:8080"
    }
}

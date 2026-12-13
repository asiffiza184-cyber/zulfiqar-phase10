package com.zulfiqaresports.app.sync.runtime

import java.net.URI

/** Only same-device loopback may use cleartext HTTP. All remote endpoints require HTTPS. */
object ServerEndpointPolicy {
    fun normalize(raw: String): String {
        val normalized = raw.trim().trimEnd('/')
        require(normalized.isNotBlank()) { "Server URL required hai" }
        val uri = runCatching { URI(normalized) }.getOrElse { throw IllegalArgumentException("Server URL invalid hai") }
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase()
        val localHttp = scheme == "http" && host in setOf("127.0.0.1", "localhost")
        require(scheme == "https" || localHttp) {
            "Remote server ke liye HTTPS zaroori hai. HTTP sirf same-phone Termux loopback ke liye allowed hai."
        }
        require(!host.isNullOrBlank()) { "Server host missing hai" }
        require(uri.userInfo == null && uri.query == null && uri.fragment == null) {
            "Server URL mein username/password, query ya fragment include na karein"
        }
        require(uri.path.isNullOrBlank() || uri.path == "/") { "Server URL mein API subpath include na karein" }
        require(uri.port == -1 || uri.port in 1..65535) { "Server port invalid hai" }
        return normalized
    }
}

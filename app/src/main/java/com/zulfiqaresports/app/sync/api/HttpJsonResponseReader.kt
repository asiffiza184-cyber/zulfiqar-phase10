package com.zulfiqaresports.app.sync.api

import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Bounded UTF-8 response reader shared by the optional server clients. */
object HttpJsonResponseReader {
    fun readUtf8(input: InputStream?, declaredLength: String?, maxBytes: Int): String {
        require(maxBytes > 0) { "Response size limit must be positive" }
        val declared = declaredLength?.toLongOrNull()
        require(declared == null || declared <= maxBytes.toLong()) {
            "Server response exceeds the allowed size"
        }
        if (input == null) return ""

        val output = ByteArrayOutputStream(minOf(maxBytes, 8 * 1024))
        input.use { stream ->
            val buffer = ByteArray(4 * 1024)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                require(total <= maxBytes) { "Server response exceeds the allowed size" }
                output.write(buffer, 0, count)
            }
        }
        return output.toString(Charsets.UTF_8.name())
    }

    fun requireJsonContentType(contentType: String?) {
        val mediaType = contentType.orEmpty().substringBefore(';').trim().lowercase()
        require(mediaType == "application/json" || mediaType.endsWith("+json")) {
            "Server returned a non-JSON response"
        }
    }
}

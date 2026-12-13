package com.zulfiqaresports.app.sync.runtime

import com.zulfiqaresports.app.sync.api.HttpJsonResponseReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream

class HttpJsonResponseReaderTest {
    @Test fun readsSmallUtf8JsonBody() {
        val result = HttpJsonResponseReader.readUtf8(
            ByteArrayInputStream("{\"status\":\"ok\"}".toByteArray()), "14", 64
        )
        assertEquals("{\"status\":\"ok\"}", result)
    }

    @Test fun rejectsOversizedDeclaredLength() {
        assertThrows(IllegalArgumentException::class.java) {
            HttpJsonResponseReader.readUtf8(ByteArrayInputStream(byteArrayOf(1)), "1024", 32)
        }
    }

    @Test fun rejectsOversizedStreamingBody() {
        assertThrows(IllegalArgumentException::class.java) {
            HttpJsonResponseReader.readUtf8(ByteArrayInputStream(ByteArray(33)), null, 32)
        }
    }

    @Test fun validatesJsonMediaType() {
        HttpJsonResponseReader.requireJsonContentType("application/json; charset=utf-8")
        HttpJsonResponseReader.requireJsonContentType("application/problem+json")
        assertThrows(IllegalArgumentException::class.java) {
            HttpJsonResponseReader.requireJsonContentType("text/html")
        }
    }
}

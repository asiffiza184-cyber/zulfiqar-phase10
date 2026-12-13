package com.zulfiqaresports.app.sync.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ServerEndpointPolicyTest {
    @Test fun allowsSamePhoneLoopbackHttp() {
        assertEquals("http://127.0.0.1:8080", ServerEndpointPolicy.normalize(" http://127.0.0.1:8080/ "))
        assertEquals("http://localhost:8080", ServerEndpointPolicy.normalize("http://localhost:8080"))
    }

    @Test fun requiresHttpsForRemoteServers() {
        assertEquals("https://zfq.example.test", ServerEndpointPolicy.normalize("https://zfq.example.test/"))
        assertThrows(IllegalArgumentException::class.java) { ServerEndpointPolicy.normalize("http://192.168.1.20:8080") }
    }

    @Test fun rejectsMalformedAndOutOfRangePorts() {
        listOf(
            "",
            "not-a-url",
            "http://127.0.0.1:0",
            "http://127.0.0.1:65536",
            "http:///missing-host"
        ).forEach { raw ->
            assertThrows(IllegalArgumentException::class.java) { ServerEndpointPolicy.normalize(raw) }
        }
    }

    @Test fun rejectsCredentialsQueriesFragmentsAndApiSubpaths() {
        listOf(
            "https://user:pass@zfq.example.test",
            "https://zfq.example.test?token=secret",
            "https://zfq.example.test#fragment",
            "https://zfq.example.test/api"
        ).forEach { raw ->
            assertThrows(IllegalArgumentException::class.java) { ServerEndpointPolicy.normalize(raw) }
        }
    }
}

package org.enterprisecams.app.cloud

import org.junit.Assert.*
import org.junit.Test

class GwellLoginTransportTest {
    private fun transport() = GwellLoginTransport(
        GwellLoginTransport.Registration("test-access", "test-app", "1.0", "test-area", "test-secret"),
        epochSeconds = { 1700000000L },
        nonce = { 123456 },
    )

    @Test fun matchesIndependentHmacSha1Vector() {
        val body = """{"userId":"123456","loginMode":"userId"}""".toByteArray()
        val request = transport().request(body)
        assertEquals("openapi-iot.cloudlinks.cn", request.host)
        assertEquals("/openapi/app/user/login/account", request.path)
        assertEquals("anonymous", request.headers["x-iotvideo-anonymous"])
        assertEquals("iCe15tIa3hMCBMQBFhwmL44fkQ8=", request.headers["x-iotvideo-signature"])
        assertArrayEquals(body, request.body)
        assertFalse(request.toString().contains("test-access"))
    }

    @Test fun bodyChangesSignatureAndOriginalBufferCannotChangeSignedRequest() {
        val body = """{"userId":"123456","loginMode":"userId"}""".toByteArray()
        val transport = transport()
        val request = transport.request(body)
        body[0] = 32
        assertEquals('{'.code.toByte(), request.body[0])
        assertNotEquals(request.headers["x-iotvideo-signature"],
            transport.request(body).headers["x-iotvideo-signature"])
    }
}

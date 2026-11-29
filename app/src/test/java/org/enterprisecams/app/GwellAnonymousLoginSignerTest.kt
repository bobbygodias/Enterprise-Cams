package org.enterprisecams.app

import org.enterprisecams.app.cloud.GwellAnonymousLoginSigner
import org.enterprisecams.app.cloud.GwellHttpContract
import org.enterprisecams.app.cloud.GwellSession
import org.enterprisecams.app.cloud.GwellSigning
import org.junit.Assert.*
import org.junit.Test

class GwellAnonymousLoginSignerTest {
    private val signer = GwellAnonymousLoginSigner(
        "authorized-test-app", "10000", "test-access-id", "test-key", "BR", "installation",
        clock = { 123456789L }, nonce = { 42 }
    )

    @Test fun anonymousLoginSignsExactBodyAndPublicHeaders() {
        val request = GwellHttpContract.login(GwellHttpContract.LoginMode.EMAIL,
            "test@example.invalid", "synthetic", "installation", "BR")
        val body = checkNotNull(request.body).toString().toByteArray(Charsets.UTF_8)
        val headers = signer.headers(request, body, null)
        val expectedFields = mapOf(
            "host" to GwellHttpContract.HOST,
            "x-iotvideo-accessid" to "test-access-id",
            "x-iotvideo-nonce" to "42",
            "x-iotvideo-timestamp" to "123456789",
            "x-iotvideo-appid" to "authorized-test-app",
            "x-iotvideo-appver" to "10000",
            "payload" to GwellSigning.payloadHash(body)
        )
        assertEquals(GwellSigning.anonymousSignature(expectedFields, "test-key"),
            headers["x-iotvideo-signature"])
        assertEquals("BR", headers["x-iotvideo-area"])
        assertEquals("installation", headers["x-iotvideo-uniqueid"])
        assertFalse(headers.containsKey("x-iotvideo-anonymous"))
        assertFalse(headers.containsKey("payload"))
        assertFalse(signer.toString().contains("test-key"))
    }

    @Test(expected = IllegalStateException::class)
    fun rejectsUnknownSessionTokenFormat() {
        signer.headers(GwellHttpContract.inventory(), ByteArray(0), GwellSession("123", "test-token"))
    }
    @Test fun authenticatedInventorySignsDecodedCursorWithSessionKey() {
        val token = (0..63).joinToString("") { "%02x".format(it) }
        val headers = signer.headers(GwellHttpContract.inventory("a&b"), ByteArray(0),
            GwellSession("123", token))
        assertEquals("123", headers["x-iotvideo-accessid"])
        val fields = mapOf("host" to GwellHttpContract.HOST,
            "x-iotvideo-accessid" to "123", "x-iotvideo-nonce" to "42",
            "x-iotvideo-timestamp" to "123456789", "lastDeviceId" to "a&b")
        assertEquals(GwellSigning.authenticatedSignature(fields, token), headers["x-iotvideo-signature"])
        assertFalse(headers.values.contains(token))
    }

    @Test fun independentSyntheticHmacVector() {
        val token = (0..63).joinToString("") { "%02x".format(it) }
        assertEquals("dJwjCvNaO7UYiQ59KPow6qCYp64%3D",
            GwellSigning.authenticatedSignature(mapOf("a" to "one", "b" to "two"), token))
    }
}

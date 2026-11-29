package org.enterprisecams.app

import kotlinx.serialization.json.*
import org.enterprisecams.app.cloud.HilevelLoginRequest
import org.junit.Assert.*
import org.junit.Test

class HilevelLoginRequestTest {
    @Test fun signaturePrecedesOptionalChallenge() {
        var signed = ""
        val body = HilevelLoginRequest.encode("test-client", "test-device", "test-name",
            "test@example.invalid", "synthetic", 1, 55, "test-code") {
            signed = it
            "synthetic-signature"
        }
        val unsigned = Json.parseToJsonElement(signed).jsonObject
        assertEquals(listOf("client_id", "device_id", "device_name", "email", "password", "login_type", "countryCode"), unsigned.keys.toList())
        assertEquals(55, unsigned.getValue("countryCode").jsonPrimitive.int)
        assertFalse(unsigned.containsKey("sig"))
        assertFalse(unsigned.containsKey("check_code"))
        assertEquals("synthetic-signature", body.getValue("sig").jsonPrimitive.content)
        assertEquals("test-code", body.getValue("check_code").jsonPrimitive.content)
    }
    @Test fun optionalChallengeIsAbsentWhenNotProvided() {
        val body = HilevelLoginRequest.encode("test-client", "test-device", "test-name",
            "test@example.invalid", "synthetic", 1, 55) { "synthetic-signature" }
        assertFalse(body.containsKey("check_code"))
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsMissingSignature() {
        HilevelLoginRequest.encode("test-client", "test-device", "test-name",
            "test@example.invalid", "synthetic", 1, 55) { "" }
    }
}

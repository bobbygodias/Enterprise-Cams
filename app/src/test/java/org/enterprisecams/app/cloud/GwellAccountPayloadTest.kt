package org.enterprisecams.app.cloud

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.*
import org.junit.Test

class GwellAccountPayloadTest {
    private val payload = GwellAccountPayload(
        "Test", "test-app", "test-token", "1.0", "example.test",
        1, "test-channel", "BR", "pt", "test-install", 0, ""
    )

    @Test fun numericAccountPreservesLeadingZeroAndMode() {
        val json = Json.parseToJsonElement(payload.encode(GwellAccountPayload.Mode.USER_ID,
            "00123456", "test-password-field").decodeToString()).jsonObject
        assertEquals("00123456", json.getValue("userId").jsonPrimitive.content)
        assertEquals("userId", json.getValue("loginMode").jsonPrimitive.content)
        assertEquals("test-password-field", json.getValue("pwd").jsonPrimitive.content)
        assertEquals("test-app", json.getValue("appId").jsonPrimitive.content)
        assertEquals("2", json.getValue("apiVersion").jsonPrimitive.content)
        assertFalse(json.containsKey("email"))
        assertFalse(payload.toString().contains("test-token"))
    }

    @Test fun emailAndMobileUseDistinctFields() {
        val email = Json.parseToJsonElement(payload.encode(GwellAccountPayload.Mode.EMAIL,
            "a@example.test", "test-field").decodeToString()).jsonObject
        assertEquals("email", email.getValue("loginMode").jsonPrimitive.content)
        val mobile = Json.parseToJsonElement(payload.encode(GwellAccountPayload.Mode.MOBILE,
            "12345678", "test-field", "55").decodeToString()).jsonObject
        assertEquals("55", mobile.getValue("mobileArea").jsonPrimitive.content)
        assertEquals("mobile", mobile.getValue("loginMode").jsonPrimitive.content)
        assertThrows(IllegalArgumentException::class.java) {
            payload.encode(GwellAccountPayload.Mode.MOBILE, "12345678", "test-field")
        }
    }
}

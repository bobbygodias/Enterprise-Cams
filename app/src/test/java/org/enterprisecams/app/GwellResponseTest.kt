package org.enterprisecams.app

import kotlinx.serialization.json.*
import org.enterprisecams.app.cloud.GwellResponse
import org.junit.Assert.*
import org.junit.Test

class GwellResponseTest {
    private fun json(s: String) = Json.parseToJsonElement(s).jsonObject
    @Test fun readsManufacturerIssuedSession() {
        val s = GwellResponse.session(json("""{"code":0,"data":{"accessId":"123","accessToken":"test-token"}}"""))
        assertEquals("123", s.accessId)
        assertEquals("test-token", s.token)
        assertFalse(s.toString().contains("test-token"))
    }
    @Test fun rejectedLoginCannotBecomeSession() {
        assertThrows(IllegalArgumentException::class.java) {
            GwellResponse.session(json("""{"code":401,"data":{"accessId":"123","accessToken":"test-token"}}"""))
        }
    }
    @Test fun inventoryPreservesExactDeviceIds() {
        val cameras = GwellResponse.cameras(json("""{"code":0,"data":{"deviceList":[{"devId":"00000123","remarkName":"Portão"}]}}"""))
        assertEquals("00000123", cameras.single().id)
        assertEquals("Portão", cameras.single().name)
    }
    @Test fun missingInventoryIsNotEmptySuccess() {
        assertThrows(IllegalStateException::class.java) { GwellResponse.cameras(json("""{"code":0,"data":{}}""")) }
    }
}

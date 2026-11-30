package org.enterprisecams.app

import org.enterprisecams.app.cloud.GwellHttpContract as Contract
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class GwellHttpContractTest {
    @Test fun emailUsesObservedJsonContract() {
        val request = Contract.login(Contract.LoginMode.EMAIL, "test@example.invalid",
            "synthetic", "local-installation", "BR")
        assertEquals("POST", request.method)
        assertEquals("/openapi/app/user/login/account", request.path)
        assertEquals("anonymous", request.headers["x-iotvideo-anonymous"])
        val body = checkNotNull(request.body)
        assertEquals(setOf("email", "loginMode", "pwd", "uniqueId", "loginRegion"), body.keys)
        assertEquals("email", body["loginMode"]?.jsonPrimitive?.content)
        assertFalse(request.toString().contains("synthetic"))
    }
    @Test fun mobileIncludesAreaAndUserIdUsesDistinctMode() {
        val mobile = Contract.login(Contract.LoginMode.MOBILE, "123", "dummy", "local", "BR", "55")
        val body = checkNotNull(mobile.body)
        assertEquals("mobile", body["loginMode"]?.jsonPrimitive?.content)
        assertEquals("55", body["mobileArea"]?.jsonPrimitive?.content)
        val user = Contract.login(Contract.LoginMode.USER_ID, "123", "dummy", "local", "BR")
        assertEquals("userId", user.body?.get("loginMode")?.jsonPrimitive?.content)
    }
    @Test fun initialInventoryUsesOriginalZeroCursor() {
        assertEquals("/openapi/app/user/device/listDevice?lastDeviceId=0", Contract.inventory().path)
    }

    @Test fun inventoryCursorIsEscapedAndNoAnonymousHeaderIsSent() {
        val request = Contract.inventory("a&b")
        assertEquals("GET", request.method)
        assertEquals("/openapi/app/user/device/listDevice?lastDeviceId=a%26b", request.path)
        assertNull(request.body)
        assertFalse(request.headers.containsKey("x-iotvideo-anonymous"))
    }
}

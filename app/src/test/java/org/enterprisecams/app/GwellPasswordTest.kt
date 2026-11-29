package org.enterprisecams.app

import org.enterprisecams.app.cloud.GwellPassword
import org.junit.Assert.*
import org.junit.Test

class GwellPasswordTest {
    @Test fun legacyAsciiEncoding() {
        assertEquals("5F4DCC3B5AA765D61D8327DEB882CF99", GwellPassword.encode("password"))
    }
    @Test fun legacyMultibyteBehavior() {
        assertEquals("E2391ED89F08D0578AEA0D5213F637DC", GwellPassword.encode("ação"))
        assertEquals("2B9F26D651D6D272F4E500A42A79A43C", GwellPassword.encode("a😀"))
    }
    @Test(expected = IllegalArgumentException::class)
    fun emptyPasswordIsRejected() { GwellPassword.encode("") }
}

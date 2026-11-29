package org.enterprisecams.app

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.enterprisecams.app.cloud.GwellPlatformArguments
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class GwellPlatformArgumentsTest {
    @Test fun platformArgumentsFollowVendorConstructorOrder() {
        val config = Json.parseToJsonElement("""{"appId":"test-id","appToken":"test-token","appName":"test-name"}""").jsonObject
        assertArrayEquals(arrayOf("test-name", "test-id", "test-token"), GwellPlatformArguments.from(config))
    }

    @Test(expected = IllegalStateException::class)
    fun missingClientTokenIsRejected() {
        GwellPlatformArguments.from(Json.parseToJsonElement("""{"appName":"test-name","appId":"test-id"}""").jsonObject)
    }

    @Test(expected = IllegalStateException::class)
    fun blankClientIdIsRejected() {
        GwellPlatformArguments.from(Json.parseToJsonElement("""{"appName":"test-name","appId":" ","appToken":"test-token"}""").jsonObject)
    }
}

package org.enterprisecams.app

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.enterprisecams.app.cloud.GwellHttpClient
import org.enterprisecams.app.cloud.GwellHttpContract
import org.enterprisecams.app.cloud.GwellSigning
import org.junit.Assert.*
import org.junit.Test

class GwellHttpClientTest {
    @Test fun loginAndInventoryHaveDistinctSigningContexts() = runBlocking {
        val calls = mutableListOf<String>()
        val client = GwellHttpClient(
            signer = GwellHttpClient.Signer { _, bytes, session ->
                mapOf("x-test-signature" to GwellSigning.payloadHash(bytes),
                    "x-test-context" to (session?.token ?: "anonymous"))
            },
            transport = GwellHttpClient.Transport { request, bytes, headers ->
                calls += request.path
                assertEquals(GwellSigning.payloadHash(bytes), headers["x-test-signature"])
                if (request.method == "POST") {
                    assertEquals("anonymous", headers["x-test-context"])
                    assertEquals("test@example.invalid", Json.parseToJsonElement(bytes.toString(Charsets.UTF_8)).jsonObject["email"]?.jsonPrimitive?.content)
                    Json.parseToJsonElement("""{"code":0,"data":{"accessId":"123","accessToken":"synthetic"}}""").jsonObject
                } else {
                    assertEquals("synthetic", headers["x-test-context"])
                    assertEquals(0, bytes.size)
                    Json.parseToJsonElement("""{"code":0,"data":{"deviceList":[{"devId":"cam","remarkName":"Entrada"}]}}""").jsonObject
                }
            })
        val session = client.login(GwellHttpContract.LoginMode.EMAIL, "test@example.invalid", "encoded", "installation", "BR")
        assertEquals("Entrada", client.inventoryPage(session).single().name)
        assertEquals(listOf("/openapi/app/user/login/account", "/openapi/app/user/device/listDevice"), calls)
    }
    @Test fun missingSignaturePreventsNetworkRequest() = runBlocking {
        var sent = false
        val client = GwellHttpClient(GwellHttpClient.Signer { _, _, _ -> emptyMap() },
            GwellHttpClient.Transport { _, _, _ -> sent = true; error("Unexpected") })
        assertTrue(runCatching { client.login(GwellHttpContract.LoginMode.EMAIL, "test@example.invalid", "encoded", "id", "BR") }.isFailure)
        assertFalse(sent)
    }
}

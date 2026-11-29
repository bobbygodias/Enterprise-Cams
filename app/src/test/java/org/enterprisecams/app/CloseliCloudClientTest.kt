package org.enterprisecams.app

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.enterprisecams.app.cloud.CloseliCloudClient
import org.junit.Assert.*
import org.junit.Test

class CloseliCloudClientTest {
    private val config = CloseliCloudClient.Config("api.example.org", "esd.example.org", "test-client", "synthetic-secret", "12345678".toByteArray())

    @Test fun authenticatesAndReturnsOnlyCloudInventory() = runBlocking {
        val paths = mutableListOf<String>()
        val client = CloseliCloudClient(config) { host, path, fields ->
            paths += path
            when (path) {
                "/core/v1/auth/login" -> {
                    assertEquals("api.example.org", host)
                    assertEquals("test@example.org", fields["email"])
                    assertEquals("synthetic-password", fields["password"])
                    assertTrue(fields["sig"]!!.matches(Regex("[0-9a-f]{32}")))
                    Json.parseToJsonElement("""{"token":"synthetic-session","uid":123,"unifiedId":"user"}""").jsonObject
                }
                "/lecam/service/device/deviceList" -> {
                    assertEquals("esd.example.org", host)
                    assertEquals(CloseliCloudClient.encryptInventory("""{"token":"synthetic-session"}""", config.inventoryKey), fields["jsonObject"])
                    Json.parseToJsonElement("""{"failflag":"0","devicelist":[{"deviceid":"camera-1","devicename":"Portão","onlineStatus":1}]}""").jsonObject
                }
                "/lookup/v6/getRelayIPList" -> Json.parseToJsonElement("""{"data":{"camera-1":[{"public_ip":"relay.example.org","download_port":50321}]}}""").jsonObject
                else -> error(path)
            }
        }
        val session = client.login("test@example.org", "synthetic-password", "installation")
        val cameras = client.cameras(session)
        assertEquals("Portão", cameras.single().name)
        assertEquals("relay.example.org", client.relay(session, cameras.single()).host)
        assertEquals(listOf("/core/v1/auth/login", "/lecam/service/device/deviceList", "/lecam/service/device/deviceList", "/lookup/v6/getRelayIPList"), paths)
    }

    @Test fun failedAuthenticationCannotCreateSession() = runBlocking {
        val client = CloseliCloudClient(config) { _, _, _ -> buildJsonObject { put("error", "rejected") } }
        val result = runCatching { client.login("test@example.org", "invalid", "installation") }
        assertTrue(result.isFailure)
    }

    @Test fun signatureIgnoresExistingSignatureAndSortsFields() {
        assertEquals(CloseliCloudClient.signature(mapOf("a" to "1", "b" to "2"), "synthetic"),
            CloseliCloudClient.signature(linkedMapOf("b" to "2", "sig" to "ignored", "a" to "1"), "synthetic"))
    }
}

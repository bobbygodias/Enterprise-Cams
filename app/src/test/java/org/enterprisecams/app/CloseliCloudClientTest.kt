package org.enterprisecams.app

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.enterprisecams.app.cloud.CloseliCloudClient
import org.junit.Assert.*
import org.junit.Test

class CloseliCloudClientTest {
    private val config = CloseliCloudClient.Config("api.example.org", "esd.example.org", "test-client", "synthetic-secret", "12345678".toByteArray(), purchaseHost = "purchase.example.org", countryCode = 55)

    @Test fun authenticatesAndReturnsOnlyCloudInventory() = runBlocking {
        val paths = mutableListOf<String>()
        val client = CloseliCloudClient(config) { host, path, fields ->
            paths += path
            when (path) {
                "/core/v1/auth/login" -> {
                    assertEquals("api.example.org", host)
                    assertEquals("test@example.org", fields["email"])
                    assertEquals("synthetic-password", fields["password"])
                    assertEquals("55", fields["countryCode"])
                    assertTrue(fields["sig"]!!.matches(Regex("[0-9a-f]{32}")))
                    Json.parseToJsonElement("""{"token":"synthetic-session","uid":123,"unifiedId":"user"}""").jsonObject
                }
                "/lecam/service/device/deviceListApp" -> {
                    assertEquals("purchase.example.org", host)
                    val encrypted = checkNotNull(fields["jsonObject"])
                    assertTrue(encrypted.matches(Regex("[0-9A-F]+")))
                    val raw = encrypted.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
                    val cipher = javax.crypto.Cipher.getInstance("DES/ECB/PKCS5Padding")
                    cipher.init(javax.crypto.Cipher.DECRYPT_MODE, javax.crypto.spec.SecretKeySpec(config.inventoryKey, "DES"))
                    val payload = Json.parseToJsonElement(cipher.doFinal(raw).toString(Charsets.UTF_8)).jsonObject
                    assertEquals("synthetic-session", payload["token"]?.jsonPrimitive?.content)
                    assertEquals("test-client", payload["clientId"]?.jsonPrimitive?.content)
                    assertEquals("test-client", payload["oemcode"]?.jsonPrimitive?.content)
                    assertEquals("test@example.org", payload["useremail"]?.jsonPrimitive?.content)
                    assertEquals("", payload["did"]?.jsonPrimitive?.content)
                    assertTrue(payload["timestamp"]?.jsonPrimitive?.content?.toLongOrNull() != null)
                    assertEquals(0, payload["settingCodes"]?.jsonArray?.size)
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
        assertEquals(listOf("/core/v1/auth/login", "/lecam/service/device/deviceListApp", "/lookup/v6/getRelayIPList"), paths)
    }

    @Test fun videoRelayRejectsUnlistedDeviceWithoutNetworkRequest() = runBlocking {
        val requests = mutableListOf<String>()
        val client = CloseliCloudClient(config) { _, path, _ ->
            requests += path
            when (path) {
                "/core/v1/auth/login" -> Json.parseToJsonElement(
                    """{"token":"session","uid":"1","unifiedId":"1"}"""
                ).jsonObject
                "/lecam/service/device/deviceListApp" -> Json.parseToJsonElement(
                    """{"failflag":"0","devicelist":[{"deviceid":"listed","devicename":"Entrada"}]}"""
                ).jsonObject
                else -> error("Unexpected network access to $path")
            }
        }
        val session = client.login("test@example.org", "password", "installation")
        assertEquals("listed", client.cameras(session).single().id)
        assertTrue(runCatching {
            client.relay(session, CloseliCloudClient.Camera("unknown", "Desconhecida", null))
        }.isFailure)
        assertEquals(listOf("/core/v1/auth/login", "/lecam/service/device/deviceListApp"), requests)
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

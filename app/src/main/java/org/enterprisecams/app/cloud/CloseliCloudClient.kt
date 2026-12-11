package org.enterprisecams.app.cloud

import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*

/** Independent HTTPS client for the Closeli cloud contract.
 * Client configuration must be authorized for this distribution; it is not
 * the user's password or the session token returned by the server.
 */
internal class CloseliCloudClient(
    private val config: Config,
    private val transport: Transport = HttpsTransport,
) {
    internal class Config(
        val apiHost: String, val discoveryHost: String,
        val productKey: String, val productSecret: String, val inventoryKey: ByteArray,
        val relayRegistrationId: String = "",
        val purchaseHost: String = discoveryHost,
        val countryCode: Int? = null,
    ) {
        init {
            require(listOf(apiHost, discoveryHost, purchaseHost).all { it.matches(Regex("[A-Za-z0-9][A-Za-z0-9.-]*")) })
            require(productKey.isNotBlank() && productSecret.isNotBlank())
            require(inventoryKey.size == 8)
        }
    }

    internal fun interface Transport {
        fun post(host: String, path: String, fields: Map<String, String>): JsonObject
    }

    internal class Session(val token: String, val uid: String, val unifiedId: String, val email: String, val installationId: String) {
        // Authorizations are scoped to the authenticated account and never persisted.
        private var inventoryIds: Set<String> = emptySet()
        internal fun rememberInventory(items: List<Camera>) {
            inventoryIds = items.mapTo(mutableSetOf()) { it.id }
        }
        internal fun hasCamera(id: String): Boolean = id in inventoryIds
    }
    internal data class Camera(val id: String, val name: String, val online: String?)
    internal data class Relay(val host: String, val port: Int)

    suspend fun login(email: String, password: String, installationId: String): Session = withContext(Dispatchers.IO) {
        require(email.isNotBlank() && password.isNotEmpty() && installationId.isNotBlank())
        val fields = linkedMapOf(
            "client_id" to config.productKey, "device_id" to installationId,
            "device_name" to installationId, "email" to email.trim(),
            "login_type" to "0", "password" to password
        )
        config.countryCode?.let { fields["countryCode"] = it.toString() }
        fields["sig"] = signature(fields, config.productSecret)
        val result = transport.post(config.apiHost, "/core/v1/auth/login", fields)
        val token = result.string("token")?.takeIf { it.isNotBlank() }
            ?: error("Closeli não retornou uma sessão autenticada.")
        Session(token, result.string("uid").orEmpty(), result.string("unifiedId").orEmpty(), email.trim(), installationId)
    }

    suspend fun cameras(session: Session): List<Camera> = withContext(Dispatchers.IO) {
        val payload = inventoryPayload(session, config.productKey, System.currentTimeMillis())
        val result = transport.post(config.purchaseHost, "/lecam/service/device/deviceListApp",
            mapOf("jsonObject" to encryptInventory(payload.toString(), config.inventoryKey)))
        check(result.string("failflag") == "0") { "Closeli recusou o inventário." }
        val devices = result["devicelist"] as? JsonArray ?: error("Inventário Closeli inválido.")
        devices.mapNotNull { row ->
            val obj = row as? JsonObject ?: return@mapNotNull null
            val id = obj.string("deviceid")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Camera(id, obj.string("devicename")?.takeIf { it.isNotBlank() } ?: id, obj.string("onlineStatus"))
        }.distinctBy { it.id }.also { session.rememberInventory(it) }
    }

    suspend fun relay(session: Session, camera: Camera): Relay = withContext(Dispatchers.IO) {
        // Restrict lookup to a camera returned by the authenticated account.
        check(session.hasCamera(camera.id)) { "Câmera não pertence ao inventário da sessão." }
        val list = buildJsonArray { add(buildJsonObject { put("device_id", camera.id) }) }
        val fields = linkedMapOf("device_list" to list.toString(), "productKey" to config.productKey)
        fields["sig"] = signature(fields, config.productSecret)
        val result = transport.post(config.discoveryHost, "/lookup/v6/getRelayIPList", fields)
        val rows = (result["data"] as? JsonObject)?.get(camera.id) as? JsonArray
        val entry = rows?.firstOrNull() as? JsonObject ?: error("Câmera sem relay disponível.")
        val host = entry.string("public_ip")?.takeIf { it.isNotBlank() } ?: error("Relay inválido.")
        val port = (entry.string("download_port") ?: entry.string("port"))?.toIntOrNull()
            ?: error("Porta de relay ausente.")
        require(port in 1..65535)
        Relay(host, port)
    }

    fun liveFrames(session: Session, camera: Camera): kotlinx.coroutines.flow.Flow<ByteArray> =
        CloseliLiveSession(config, session, camera) { relay(session, camera) }.frames()

    companion object {
        private fun JsonObject.string(key: String): String? =
            (this[key] as? JsonPrimitive)?.contentOrNull

        private fun ByteArray.hex(): String = joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 255) }

        internal fun signature(fields: Map<String, String>, secret: String): String {
            val canonical = buildString {
                append(secret)
                fields.entries.sortedBy { it.key.lowercase(Locale.ROOT) }.forEach { (key, value) ->
                    if (!key.equals("sig", true) && value.isNotEmpty()) append("&").append(key).append("=").append(value)
                }
            }
            return MessageDigest.getInstance("MD5").digest(canonical.toByteArray(StandardCharsets.UTF_8)).hex()
        }

        internal fun inventoryPayload(session: Session, productKey: String, timestamp: Long): JsonObject =
            buildJsonObject {
                put("token", session.token)
                put("clientId", productKey)
                put("timestamp", timestamp.toString())
                put("useremail", session.email)
                put("oemcode", productKey)
                put("did", "")
                put("settingCodes", buildJsonArray {})
            }

        internal fun encryptInventory(payload: String, key: ByteArray): String =
            Cipher.getInstance("DES/ECB/PKCS5Padding").run {
                init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "DES"))
                doFinal(payload.toByteArray(StandardCharsets.UTF_8)).hex().uppercase(Locale.ROOT)
            }
    }

    private object HttpsTransport : Transport {
        override fun post(host: String, path: String, fields: Map<String, String>): JsonObject {
            val connection = URL("https", host, path).openConnection() as HttpsURLConnection
            try {
                connection.requestMethod = "POST"
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8")
                val form = fields.entries.joinToString("&") { (k, v) ->
                    URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v, "UTF-8")
                }.toByteArray(StandardCharsets.UTF_8)
                connection.setFixedLengthStreamingMode(form.size)
                connection.outputStream.use { it.write(form) }
                check(connection.responseCode in 200..299) { "Serviço Closeli retornou HTTP ${connection.responseCode}." }
                val body = connection.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                return Json.parseToJsonElement(body).jsonObject
            } finally { connection.disconnect() }
        }
    }
}

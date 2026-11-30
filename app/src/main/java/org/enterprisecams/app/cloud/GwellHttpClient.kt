package org.enterprisecams.app.cloud

import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*

/** Independent account transport. The signer is intentionally an explicit
 * dependency: requests must use an application identity accepted by Gwell.
 * No unsigned fallback, hardcoded third-party credentials or arbitrary hosts. */
internal class GwellHttpClient(
    private val signer: Signer,
    private val transport: Transport = HttpsTransport,
) {
    internal fun interface Signer {
        fun headers(request: GwellHttpContract.Request, body: ByteArray, session: GwellSession?): Map<String, String>
    }
    internal fun interface Transport {
        fun execute(request: GwellHttpContract.Request, body: ByteArray, headers: Map<String, String>): JsonObject
    }

    private suspend fun execute(request: GwellHttpContract.Request, session: GwellSession?): JsonObject =
        withContext(Dispatchers.IO) {
            val body = request.body?.toString()?.toByteArray(Charsets.UTF_8) ?: ByteArray(0)
            val signed = signer.headers(request, body.copyOf(), session)
            require(signed.isNotEmpty()) { "Assinatura Gwell indisponível." }
            require(signed.keys.none { k -> request.headers.keys.any { it.equals(k, ignoreCase = true) } }) {
                "Cabeçalho assinado conflitante."
            }
            transport.execute(request, body, request.headers + signed)
        }

    suspend fun login(mode: GwellHttpContract.LoginMode, account: String, password: String,
                      installationId: String, region: String, mobileArea: String? = null): GwellSession =
        GwellResponse.session(execute(GwellHttpContract.login(mode, account, GwellPassword.encode(password), installationId, region, mobileArea), null))

    suspend fun inventoryPage(session: GwellSession, cursor: String? = null): List<GwellCamera> =
        GwellResponse.cameras(execute(GwellHttpContract.inventory(cursor), session))

    suspend fun logout(session: GwellSession, installationId: String) {
        val response = execute(GwellHttpContract.logout(installationId), session)
        check(response["code"]?.jsonPrimitive?.contentOrNull == "0") { "Saída remota Gwell não confirmada." }
    }

    companion object {
        /** The build's authorized registration supplies application parameters.
         * The end user is never asked for these or for an API URL. */
        fun fromRegistration(config: JsonObject, installationId: String, region: String): GwellHttpClient {
            fun required(key: String): String = (config[key] as? JsonPrimitive)?.contentOrNull
                ?.takeIf { it.isNotBlank() } ?: error("Registro HTTP Gwell incompleto.")
            return GwellHttpClient(GwellAnonymousLoginSigner(
                applicationId = required("appId"),
                protocolAppVersion = required("appVersion"),
                anonymousAccessId = required("anonymousAccessId"),
                anonymousKey = required("anonymousKey"),
                area = region,
                installationId = installationId
            ))
        }
    }

    private object HttpsTransport : Transport {
        override fun execute(request: GwellHttpContract.Request, body: ByteArray, headers: Map<String, String>): JsonObject {
            require(request.method in setOf("GET", "POST") && request.path.startsWith("/openapi/"))
            val connection = URL("https", GwellHttpContract.HOST, request.path).openConnection() as HttpsURLConnection
            try {
                connection.requestMethod = request.method
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                connection.useCaches = false
                headers.forEach { (key, value) ->
                    require(key.matches(Regex("[A-Za-z0-9-]+")) && '\r' !in value && '\n' !in value)
                    connection.setRequestProperty(key, value)
                }
                if (request.method == "POST") {
                    connection.doOutput = true
                    connection.setFixedLengthStreamingMode(body.size)
                    connection.outputStream.use { it.write(body) }
                }
                val status = connection.responseCode
                check(status in 200..299) { "Gwell retornou HTTP $status." }
                val bytes = connection.inputStream.use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        check(output.size() + count <= 4 * 1024 * 1024) { "Resposta Gwell excedeu o limite." }
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                }
                return Json.parseToJsonElement(bytes.toString(Charsets.UTF_8)).jsonObject
            } finally { connection.disconnect() }
        }
    }
}

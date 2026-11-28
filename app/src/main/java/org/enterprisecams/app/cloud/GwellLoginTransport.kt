package org.enterprisecams.app.cloud

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Gwell account-login request signing. The anonymous login signature is HMAC-SHA1
 * over sorted header names plus SHA-256 of the exact UTF-8 request body.
 * This is distinct from the authenticated session's native sha1WithBase256.
 * Only use credentials issued for our authorized client; never embed them in source.
 */
internal class GwellLoginTransport(
    private val registration: Registration,
    private val http: OfficialCloudHttp = OfficialCloudHttp(setOf(HOST)),
    private val epochSeconds: () -> Long = { System.currentTimeMillis() / 1000 },
    private val nonce: () -> Int = { SecureRandom().nextInt(Int.MAX_VALUE) },
) {
    class Registration(
        val anonymousAccessId: String,
        val appId: String,
        val appVersion: String,
        val area: String,
        private val signingSecret: String,
    ) {
        init {
            require(listOf(anonymousAccessId, appId, appVersion, area).all { value ->
                value.isNotBlank() && value.length <= 256 &&
                    value.none { it == '\r' || it == '\n' || it == '\u0000' }
            })
            require(signingSecret.isNotBlank())
        }
        internal fun sign(canonical: String): String {
            val mac = Mac.getInstance("HmacSHA1")
            mac.init(SecretKeySpec(signingSecret.toByteArray(Charsets.UTF_8), "HmacSHA1"))
            return Base64.getEncoder().encodeToString(mac.doFinal(canonical.toByteArray(Charsets.UTF_8)))
        }
        override fun toString() = "GwellRegistration(<redacted>)"
    }

    internal fun request(jsonBody: ByteArray): OfficialCloudHttp.Request {
        require(jsonBody.isNotEmpty() && jsonBody.size <= 262144)
        val body = jsonBody.copyOf()
        val timestamp = epochSeconds()
        val random = nonce()
        require(timestamp > 0 && random >= 0)
        val headers = linkedMapOf(
            "x-iotvideo-anonymous" to "anonymous",
            "x-iotvideo-accessid" to registration.anonymousAccessId,
            "x-iotvideo-appid" to registration.appId,
            "x-iotvideo-appver" to registration.appVersion,
            "x-iotvideo-area" to registration.area,
            "x-iotvideo-nonce" to random.toString(),
            "x-iotvideo-timestamp" to timestamp.toString(),
        )
        val signed = sortedMapOf(
            "host" to HOST,
            "payload" to sha256(body),
            "x-iotvideo-accessid" to registration.anonymousAccessId,
            "x-iotvideo-appid" to registration.appId,
            "x-iotvideo-appver" to registration.appVersion,
            "x-iotvideo-nonce" to random.toString(),
            "x-iotvideo-timestamp" to timestamp.toString(),
        )
        headers["x-iotvideo-signature"] = registration.sign(
            signed.entries.joinToString("\n") { "${it.key}:${it.value}" }
        )
        return OfficialCloudHttp.Request(HOST, LOGIN_PATH, body, headers)
    }

    /** The caller supplies the exact account JSON for the registered client/version.
     * Do not interpret HTTP 200 alone as successful authentication.
     */
    suspend fun login(jsonBody: ByteArray): OfficialCloudHttp.Response =
        http.post(request(jsonBody))

    /** Construct and send the account body; the password encoding and registration
     * must be supplied by the authorized SDK/client configuration. */
    suspend fun loginAccount(
        payload: GwellAccountPayload,
        mode: GwellAccountPayload.Mode,
        account: String,
        passwordField: String,
        mobileArea: String? = null,
    ): OfficialCloudHttp.Response {
        val body = payload.encode(mode, account, passwordField, mobileArea)
        try {
            return login(body)
        } finally {
            body.fill(0)
        }
    }

    companion object {
        const val HOST = "openapi-iot.cloudlinks.cn"
        const val LOGIN_PATH = "/openapi/app/user/login/account"
        private fun sha256(body: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(body).joinToString("") {
                (it.toInt() and 255).toString(16).padStart(2, '0')
            }
    }
}

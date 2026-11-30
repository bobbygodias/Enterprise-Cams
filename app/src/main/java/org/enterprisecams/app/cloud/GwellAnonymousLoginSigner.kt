package org.enterprisecams.app.cloud

import java.security.SecureRandom
import java.net.URLDecoder

/**
 * Concrete signer for the anonymous account-login branch in the Gwell 6.48
 * HTTP contract. Takes an application identity provisioned for Enterprise Cams,
 * never the identity or embedded credentials of another distributed app.
 *
 * The authenticated inventory branch derives its HMAC key from the issued
 * user session, not the application key.
 */
internal class GwellAnonymousLoginSigner(
    private val applicationId: String,
    private val protocolAppVersion: String,
    private val anonymousAccessId: String,
    private val anonymousKey: String,
    private val area: String,
    private val installationId: String,
    private val clock: () -> Long = System::currentTimeMillis,
    private val nonce: () -> Int = { SecureRandom().nextInt(Int.MAX_VALUE) },
) : GwellHttpClient.Signer {
    init {
        require(listOf(applicationId, protocolAppVersion, anonymousAccessId,
            anonymousKey, area, installationId).all { it.isNotBlank() })
    }

    override fun headers(
        request: GwellHttpContract.Request,
        body: ByteArray,
        session: GwellSession?,
    ): Map<String, String> {
        val anonymous = session == null
        check(if (anonymous) request.method == "POST" &&
            request.path == "/openapi/app/user/login/account" &&
            request.headers["x-iotvideo-anonymous"] == "anonymous"
        else (request.method == "GET" && request.path.substringBefore('?') == "/openapi/app/user/device/listDevice") ||
            (request.method == "POST" && request.path == "/openapi/app/user/logout")) {
            "Operação Gwell não suportada."
        }
        val timestamp = clock()
        val nonceValue = nonce()
        require(timestamp > 0 && nonceValue >= 0)
        val accessId = session?.accessId ?: anonymousAccessId
        val signedFields = linkedMapOf(
            "host" to GwellHttpContract.HOST,
            "x-iotvideo-accessid" to accessId,
            "x-iotvideo-nonce" to nonceValue.toString(),
            "x-iotvideo-timestamp" to timestamp.toString(),
        )
        if (anonymous) {
            signedFields["x-iotvideo-appid"] = applicationId
            signedFields["x-iotvideo-appver"] = protocolAppVersion
        }
        if (request.method == "POST") signedFields["payload"] = GwellSigning.payloadHash(body)
        else {
            val query = request.path.substringAfter('?', "")
            if (query.isNotEmpty()) query.split('&').forEach { pair ->
                val name = URLDecoder.decode(pair.substringBefore('='), "UTF-8")
                val value = URLDecoder.decode(pair.substringAfter('=', ""), "UTF-8")
                if (name.isNotEmpty()) {
                    check(name !in signedFields) { "Parâmetro Gwell conflitante." }
                    signedFields[name] = value
                }
            }
        }
        val signature = if (session == null) GwellSigning.anonymousSignature(signedFields, anonymousKey)
            else GwellSigning.authenticatedSignature(signedFields, session.token)
        return linkedMapOf(
            "x-iotvideo-accessid" to accessId,
            "x-iotvideo-nonce" to nonceValue.toString(),
            "x-iotvideo-timestamp" to timestamp.toString(),
            "x-iotvideo-appid" to applicationId,
            "x-iotvideo-appver" to protocolAppVersion,
            "x-iotvideo-area" to area,
            "x-iotvideo-uniqueid" to installationId,
            "x-iotvideo-signature" to signature,
        )
    }

    override fun toString() = "GwellAnonymousLoginSigner(redacted)"
}

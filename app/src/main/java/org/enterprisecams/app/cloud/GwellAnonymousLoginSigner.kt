package org.enterprisecams.app.cloud

import java.security.SecureRandom

/**
 * Concrete signer for the anonymous account-login branch in the Gwell 6.48
 * HTTP contract. Takes an application identity provisioned for Enterprise Cams,
 * never the identity or embedded credentials of another distributed app.
 *
 * The authenticated branch uses a different native signing function; refuse
 * it rather than sending an incorrectly signed request.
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
        check(session == null && request.method == "POST" &&
            request.path == "/openapi/app/user/login/account" &&
            request.headers["x-iotvideo-anonymous"] == "anonymous") {
            "A assinatura da sessão autenticada Gwell ainda não está disponível."
        }
        val timestamp = clock()
        val nonceValue = nonce()
        require(timestamp > 0 && nonceValue >= 0)
        val signedFields = linkedMapOf(
            "host" to GwellHttpContract.HOST,
            "x-iotvideo-accessid" to anonymousAccessId,
            "x-iotvideo-nonce" to nonceValue.toString(),
            "x-iotvideo-timestamp" to timestamp.toString(),
            "x-iotvideo-appid" to applicationId,
            "x-iotvideo-appver" to protocolAppVersion,
            "payload" to GwellSigning.payloadHash(body),
        )
        return linkedMapOf(
            "x-iotvideo-accessid" to anonymousAccessId,
            "x-iotvideo-nonce" to nonceValue.toString(),
            "x-iotvideo-timestamp" to timestamp.toString(),
            "x-iotvideo-appid" to applicationId,
            "x-iotvideo-appver" to protocolAppVersion,
            "x-iotvideo-area" to area,
            "x-iotvideo-uniqueid" to installationId,
            "x-iotvideo-signature" to GwellSigning.anonymousSignature(signedFields, anonymousKey),
        )
    }

    override fun toString() = "GwellAnonymousLoginSigner(redacted)"
}

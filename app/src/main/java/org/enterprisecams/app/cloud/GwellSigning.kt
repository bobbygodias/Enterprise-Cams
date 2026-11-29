package org.enterprisecams.app.cloud

import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** Pure protocol primitives observed in Gwell 6.48 HttpUtils.
 * Anonymous signing requires a legitimately provisioned application key.
 * The authenticated native sha1WithBase256 branch is NOT assumed equivalent.
 */
internal object GwellSigning {
    fun canonical(fields: Map<String, String>): String {
        require(fields.isNotEmpty())
        require(fields.keys.all { it.isNotEmpty() && '\n' !in it && '\r' !in it && ':' !in it })
        require(fields.values.none { '\n' in it || '\r' in it })
        return fields.toSortedMap().entries.joinToString("\n") { (key, value) -> "$key:$value" }
    }

    fun payloadHash(payload: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(payload).joinToString("") { "%02x".format(it.toInt() and 255) }

    fun anonymousSignature(fields: Map<String, String>, authorizedKey: String): String {
        require(authorizedKey.isNotBlank())
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(authorizedKey.toByteArray(Charsets.UTF_8), "HmacSHA1"))
        val result = mac.doFinal(canonical(fields).toByteArray(Charsets.UTF_8))
        return URLEncoder.encode(Base64.getEncoder().encodeToString(result), "UTF-8")
    }
}

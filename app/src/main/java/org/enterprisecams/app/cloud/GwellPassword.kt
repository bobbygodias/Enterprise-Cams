package org.enterprisecams.app.cloud

import java.security.MessageDigest

/** Compatibility with the original Yoosee 6.48 HttpUtils.md5 method.
 * The legacy MD5 implementation consumes the UTF-8 bytes up to the UTF-16
 * code-unit count of the input and formats the result in uppercase hex.
 * This is a protocol encoding, not a password-storage recommendation.
 */
internal object GwellPassword {
    fun encode(password: String): String {
        require(password.isNotEmpty())
        val bytes = password.toByteArray(Charsets.UTF_8)
        return try {
            val digest = MessageDigest.getInstance("MD5")
            digest.update(bytes, 0, password.length)
            digest.digest().joinToString("") { "%02X".format(it.toInt() and 255) }
        } finally { bytes.fill(0) }
    }
}

package org.enterprisecams.app.cloud

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Account request body of the Gwell 6.32.3 account adapter. The caller supplies
 * the registered application's metadata and password representation required
 * by its SDK contract. Account identifiers remain strings, including leading zeros.
 */
internal class GwellAccountPayload(
    private val appName: String,
    private val appId: String,
    private val appToken: String,
    private val appVersion: String,
    private val packageName: String,
    private val platform: Int,
    private val channel: String,
    private val region: String,
    private val language: String,
    private val uniqueId: String,
    private val initialAccessId: Long,
    private val initialAccessToken: String,
) {
    init {
        require(listOf(appName, appId, appToken, appVersion, packageName, channel,
            region, language, uniqueId).all { it.isNotBlank() })
    }

    enum class Mode(val field: String) {
        USER_ID("userId"), EMAIL("email"), MOBILE("mobile")
    }

    /** [passwordField] is the vendor-prescribed pwd representation, not a guessed hash. */
    fun encode(mode: Mode, account: String, passwordField: String, mobileArea: String? = null): ByteArray {
        require(account.isNotBlank() && account.length <= 256)
        require(passwordField.isNotEmpty() && passwordField.length <= 4096)
        require(mode != Mode.USER_ID || account.all { it in '0'..'9' })
        require(mode != Mode.EMAIL || '@' in account)
        require(mode != Mode.MOBILE || !mobileArea.isNullOrBlank())
        require(mode == Mode.MOBILE || mobileArea == null)
        return buildJsonObject {
            put(mode.field, account)
            put("loginMode", mode.field)
            put("pwd", passwordField)
            put("uniqueId", uniqueId)
            if (mode == Mode.MOBILE) put("mobileArea", checkNotNull(mobileArea))
            put("language", language)
            put("terminalOS", 3)
            put("accessToken", initialAccessToken)
            put("pkgName", packageName)
            put("appVersion", appVersion)
            put("appName", appName)
            put("appId", appId)
            put("appToken", appToken)
            put("apiVersion", 2)
            put("platform", platform)
            put("channel", channel)
            put("region", region)
            put("accessId", initialAccessId)
        }.toString().toByteArray(Charsets.UTF_8)
    }

    override fun toString() = "GwellAccountPayload(<redacted>)"
}

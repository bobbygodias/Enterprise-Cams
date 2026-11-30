package org.enterprisecams.app.cloud

import java.net.URLEncoder
import kotlinx.serialization.json.*

/** SDK-independent representation of the account contract observed in Yoosee 6.48.
 * The transport must implement an authorized application identity and session
 * signing. A user's password alone does not establish that identity.
 */
internal object GwellHttpContract {
    const val HOST = "openapi-iot.cloudlinks.cn"
    enum class LoginMode(val field: String) { EMAIL("email"), USER_ID("userId"), MOBILE("mobile") }

    class Request(
        val method: String, val path: String, val headers: Map<String, String>,
        val body: JsonObject? = null,
    ) {
        override fun toString() = "GwellRequest(method=$method, redacted)"
    }

    fun login(mode: LoginMode, account: String, encodedPassword: String, installationId: String,
              region: String, mobileArea: String? = null): Request {
        require(account.isNotBlank() && encodedPassword.isNotEmpty() && installationId.isNotBlank())
        require(region.isNotBlank())
        require((mode == LoginMode.MOBILE) == !mobileArea.isNullOrBlank())
        val body = buildJsonObject {
            put(mode.field, account.trim())
            put("loginMode", mode.field)
            if (mode == LoginMode.MOBILE) put("mobileArea", checkNotNull(mobileArea))
            put("pwd", encodedPassword)
            put("uniqueId", installationId)
            put("loginRegion", region)
        }
        return Request("POST", "/openapi/app/user/login/account", mapOf(
            "Content-Type" to "application/json",
            "Accept" to "application/json",
            "x-iotvideo-anonymous" to "anonymous"
        ), body)
    }

    fun logout(installationId: String): Request {
        require(installationId.isNotBlank())
        return Request("POST", "/openapi/app/user/logout", mapOf(
            "Content-Type" to "application/json", "Accept" to "application/json"
        ), buildJsonObject { put("terminalId", installationId) })
    }

    /** Yoosee 6.48 initializes HttpServiceFlowAdapter.lastDeviceId to "0".
     * Subsequent cursor semantics have not been established; do not invent them. */
    fun inventory(lastDeviceId: String? = null): Request {
        val query = "?lastDeviceId=" + URLEncoder.encode(lastDeviceId ?: "0", "UTF-8")
        return Request("GET", "/openapi/app/user/device/listDevice$query",
            mapOf("Content-Type" to "application/x-www-form-urlencoded"))
    }
}

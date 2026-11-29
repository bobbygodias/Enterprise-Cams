package org.enterprisecams.app.cloud

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Login JSON as observed in Hilevel's Session.login bytecode (1.20261113.459).
 * The password representation, client registration and signer must be supplied
 * by the authorized vendor implementation; no extracted client secrets.
 */
internal object HilevelLoginRequest {
    const val LOGIN_PATH = "/core/v1/auth/login"
    const val TOKEN_PATH = "/oauth/accessToken"
    const val INVENTORY_PATH = "/lecam/service/device/deviceListApp"
    const val INVENTORY_V2_PATH = "/lecam/sigV2/device/deviceListApp/V2"

    fun encode(
        clientId: String,
        deviceId: String,
        deviceName: String,
        email: String,
        passwordField: String,
        loginType: Int,
        countryCode: Int,
        checkCode: String? = null,
        sign: (String) -> String,
    ): JsonObject {
        require(listOf(clientId, deviceId, deviceName, email, passwordField).all { it.isNotBlank() })
        val unsigned = buildJsonObject {
            put("client_id", clientId)
            put("device_id", deviceId)
            put("device_name", deviceName)
            put("email", email)
            put("password", passwordField)
            put("login_type", loginType)
            put("countryCode", countryCode)
        }
        val signature = sign(unsigned.toString())
        require(signature.isNotBlank()) { "Assinatura Hilevel ausente." }
        return buildJsonObject {
            unsigned.forEach { (key, value) -> put(key, value) }
            put("sig", signature)
            if (!checkCode.isNullOrEmpty()) put("check_code", checkCode)
        }
    }
}

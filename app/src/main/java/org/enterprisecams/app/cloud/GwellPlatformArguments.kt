package org.enterprisecams.app.cloud

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** AccountMgr.setPlatformInfo delegates to PlatformData(appName, appID, appToken).
 * Verified against the supplied 6.32.3 code. All three values must belong to
 * the authorized client registration, never the end user's session token.
 */
internal object GwellPlatformArguments {
    fun from(config: JsonObject): Array<String> = arrayOf("appName", "appId", "appToken").map { key ->
        (config[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: error("Configuração Gwell incompleta: $key.")
    }.toTypedArray()
}

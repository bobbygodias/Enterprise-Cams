package org.enterprisecams.app.cloud

import android.content.Context
import kotlinx.serialization.json.*

internal object CloseliClientConfig {
    fun load(context: Context): CloseliCloudClient? = runCatching {
        val json = context.assets.open("enterprise-vendor/closeli.json").bufferedReader().use {
            Json.parseToJsonElement(it.readText()).jsonObject
        }
        fun value(key: String) = json[key]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: error("Configuração Closeli incompleta.")
        CloseliCloudClient(CloseliCloudClient.Config(
            value("apiHost"), value("discoveryHost"), value("productKey"),
            value("productSecret"), value("inventoryKey").toByteArray(Charsets.UTF_8),
            value("relayRegistrationId"),
            purchaseHost = value("purchaseHost"),
            countryCode = value("countryCode").toInt()
        ))
    }.getOrNull()
}

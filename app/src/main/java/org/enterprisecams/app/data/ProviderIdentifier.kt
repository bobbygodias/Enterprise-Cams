package org.enterprisecams.app.data

import java.net.URI
import java.util.Locale

/** Offline recognition: never follows a QR URL or infers a vendor from a serial number. */
object ProviderIdentifier {
    const val MAX_INPUT = 2048

    fun identify(raw: String): CameraProvider? {
        if (raw.length > MAX_INPUT || raw.any(Char::isISOControl)) return null
        val value = raw.trim()
        val normalized = value.lowercase(Locale.ROOT).replace(Regex(" +"), " ")
        Providers.all.firstOrNull {
            normalized == it.name.lowercase(Locale.ROOT) || normalized == it.packageName ||
                (it.id == "v380pro" && normalized == "v380pro")
        }?.let { return it }
        return try {
            val uri = URI(value)
            if (uri.rawUserInfo != null || uri.port != -1 || uri.rawFragment != null) return null
            when {
                uri.scheme.equals("yoosee", ignoreCase = true) && uri.host.equals("share", ignoreCase = true) -> Providers.find("yoosee")
                uri.scheme.equals("hilevelen", ignoreCase = true) -> Providers.find("hilevel")
                else -> null
            }
        } catch (_: Exception) { null }
    }
}

package org.enterprisecams.app.cloud

import java.util.Locale

/** Use the configured country, not GPS, IP location or the telephone prefix.
 * An explicit, documented vendor override supports accounts in other countries.
 */
internal object GwellLoginRegion {
    private val countries = Locale.getISOCountries().toSet()
    fun resolve(override: String?, deviceCountry: String?, fallback: String?): String {
        if (!override.isNullOrBlank()) return override.trim()
        return sequenceOf(deviceCountry, fallback)
            .mapNotNull { it?.trim()?.uppercase(Locale.ROOT) }
            .firstOrNull { it in countries }
            ?: error("Não foi possível determinar o país da conta Yoosee.")
    }
}

package org.enterprisecams.app

import org.enterprisecams.app.data.ProviderIdentifier
import org.enterprisecams.app.data.Providers
import org.junit.Assert.*
import org.junit.Test

class ProviderIdentifierTest {
    @Test fun exactNamesAndPackagesAreRecognizedWithoutMixingVariants() {
        Providers.all.forEach { provider ->
            assertEquals(provider, ProviderIdentifier.identify(provider.name))
            assertEquals(provider, ProviderIdentifier.identify(provider.packageName))
        }
        assertEquals("v380pro", ProviderIdentifier.identify("  v380   PRO  ")?.id)
        assertEquals("v380", ProviderIdentifier.identify("V380")?.id)
    }

    @Test fun onlyInspectedManufacturerSchemesAreRecognized() {
        assertEquals("yoosee", ProviderIdentifier.identify("yoosee://share?page=web&webPath=example")?.id)
        assertEquals("hilevel", ProviderIdentifier.identify("hilevelen://camera")?.id)
        assertNull(ProviderIdentifier.identify("icsee://unknown-camera"))
    }

    @Test fun unknownSerialAndExternalLinksAreNotGuessedOrOpened() {
        listOf(
            "123456789", "TowerCam", "WiFi Smart Camera", "ICSee compatible maybe",
            "https://example.org/camera", "https://play.google.com/store/apps/details?id=com.yoosee",
            "market://details?id=com.yoosee", "intent://camera#Intent;package=com.yoosee;end",
        ).forEach { assertNull("Unexpected provider for $it", ProviderIdentifier.identify(it)) }
    }

    @Test fun malformedAndOversizedPayloadsAreRejected() {
        listOf("yoosee\n", "x".repeat(ProviderIdentifier.MAX_INPUT + 1)).forEach {
            assertNull(ProviderIdentifier.identify(it))
        }
    }
}

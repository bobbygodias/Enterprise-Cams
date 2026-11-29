package org.enterprisecams.app

import org.enterprisecams.app.cloud.GwellRegistration
import org.junit.Assert.*
import org.junit.Test

class GwellRegistrationTest {
    enum class DevIdType { TID, THIRD_ID, DID }

    class CurrentSdk {
        var observed: Triple<Long, String, DevIdType>? = null
        fun register(id: Long, token: String, type: DevIdType) { observed = Triple(id, token, type) }
    }
    class LegacySdk {
        var observed: Pair<Long, String>? = null
        fun register(id: Long, token: String) { observed = id to token }
    }
    @Test fun currentSignatureSelectsDidByNameNotOrdinal() {
        val sdk = CurrentSdk()
        GwellRegistration.resolve(CurrentSdk::class.java).invoke(sdk, 123L, "synthetic-token")
        assertEquals(Triple(123L, "synthetic-token", DevIdType.DID), sdk.observed)
    }
    @Test fun legacySignatureRemainsSupported() {
        val sdk = LegacySdk()
        GwellRegistration.resolve(LegacySdk::class.java).invoke(sdk, 123L, "synthetic-token")
        assertEquals(123L to "synthetic-token", sdk.observed)
    }
}

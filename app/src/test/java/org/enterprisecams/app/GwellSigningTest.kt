package org.enterprisecams.app

import org.enterprisecams.app.cloud.GwellSigning
import org.junit.Assert.*
import org.junit.Test

class GwellSigningTest {
    @Test fun canonicalUsesSortedKeysAndNoTrailingNewline() {
        assertEquals("a:one\nb:two", GwellSigning.canonical(linkedMapOf("b" to "two", "a" to "one")))
    }
    @Test fun payloadUsesExactTransmittedBytes() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            GwellSigning.payloadHash("abc".toByteArray()))
    }
    @Test fun signingIsDeterministicForSyntheticKey() {
        val a = GwellSigning.anonymousSignature(linkedMapOf("b" to "two", "a" to "one"), "synthetic-key")
        val b = GwellSigning.anonymousSignature(linkedMapOf("a" to "one", "b" to "two"), "synthetic-key")
        assertEquals(a, b)
        assertNotEquals(a, GwellSigning.anonymousSignature(mapOf("a" to "changed"), "synthetic-key"))
        assertFalse(a.contains("\n"))
    }
}

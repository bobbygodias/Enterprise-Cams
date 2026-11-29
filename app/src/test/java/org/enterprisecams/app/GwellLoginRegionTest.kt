package org.enterprisecams.app

import org.enterprisecams.app.cloud.GwellLoginRegion
import org.junit.Assert.assertEquals
import org.junit.Test

class GwellLoginRegionTest {
    @Test fun brazilianDeviceDoesNotRequireManualRegion() {
        assertEquals("BR", GwellLoginRegion.resolve(null, "br", null))
    }
    @Test fun existingAccountRegionMayOverrideDeviceCountry() {
        assertEquals("US", GwellLoginRegion.resolve("US", "BR", null))
    }
    @Test fun fallbackMustBeACountryNotAnInfrastructureRegion() {
        assertEquals("PT", GwellLoginRegion.resolve(null, "", "PT"))
    }
    @Test(expected = IllegalStateException::class)
    fun unknownRegionIsNotGuessed() {
        GwellLoginRegion.resolve(null, "", "global")
    }
}

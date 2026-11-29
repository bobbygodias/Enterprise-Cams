package org.enterprisecams.app

import org.enterprisecams.app.cloud.AnnexBVideo as Video
import org.junit.Assert.*
import org.junit.Test

class AnnexBVideoTest {
    @Test fun avcParameterSetsAndIdr() {
        val units = Video.split(byteArrayOf(0,0,0,1,0x67,0x42,0,0,1,0x68,1,0,0,1,0x65,1))
        assertEquals(3, units.size)
        assertEquals(Video.AVC, Video.detect(units))
        assertEquals(listOf(7,8,null), units.map { Video.parameterType(Video.AVC,it) })
        assertTrue(Video.keyFrame(Video.AVC,units.last()))
    }
    @Test fun hevcParameterSetsAndIrap() {
        val units = Video.split(byteArrayOf(0,0,1,0x40,1,2,0,0,1,0x42,1,2,0,0,0,1,0x44,1,2,0,0,1,0x26,1,2))
        assertEquals(Video.HEVC, Video.detect(units))
        assertEquals(listOf(32,33,34,null), units.map { Video.parameterType(Video.HEVC,it) })
        assertTrue(Video.keyFrame(Video.HEVC,units.last()))
    }
    @Test fun incompleteStartCodeNotAUnit() {
        assertTrue(Video.split(byteArrayOf(0,0,1)).isEmpty())
    }
}

package org.enterprisecams.app

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import org.enterprisecams.app.cloud.CloseliRelayWire as Wire
import org.junit.Assert.*
import org.junit.Test

class CloseliRelayWireTest {
    @Test fun framingRoundTrip() {
        val output = ByteArrayOutputStream()
        val packet = Wire.envelope(2, 3, Wire.encode { number(1, 0) })
        Wire.write(output, packet)
        assertTrue(Wire.acknowledged(Wire.read(ByteArrayInputStream(output.toByteArray()))))
    }

    @Test fun realVideoPayloadIsSeparatedFromControlAndAudio() {
        val jpeg = byteArrayOf(-1, -40, 1, 2, -1, -39)
        val media = Wire.encode { number(1, 2); bytes(8, byteArrayOf(9) + jpeg + byteArrayOf(8)) }
        assertArrayEquals(jpeg, Wire.jpeg(Wire.parse(Wire.envelope(4, 5, media))))
        val audio = Wire.encode { number(1, 1); bytes(8, jpeg) }
        assertNull(Wire.jpeg(Wire.parse(Wire.envelope(4, 5, audio))))
        assertNull(Wire.jpeg(Wire.parse(Wire.keepalive(false))))
    }

    @Test fun incompleteJpegIsNotPresentedAsFrame() {
        val media = Wire.encode { number(1, 2); bytes(8, byteArrayOf(-1, -40, 1, 2)) }
        assertNull(Wire.jpeg(Wire.parse(Wire.envelope(4, 5, media))))
    }

    @Test(expected = IllegalArgumentException::class)
    fun oversizedFrameRejectedBeforeAllocation() {
        Wire.read(ByteArrayInputStream(byteArrayOf(0x7f, -1, -1, -1)))
    }

    @Test(expected = EOFException::class)
    fun truncatedFrameRejected() {
        Wire.read(ByteArrayInputStream(byteArrayOf(0, 0, 0, 5, 8)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun truncatedProtobufRejected() {
        Wire.parse(byteArrayOf(0x2a, 0x7f, 0x01))
    }
}

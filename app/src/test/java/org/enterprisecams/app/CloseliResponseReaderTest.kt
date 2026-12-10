package org.enterprisecams.app

import java.io.ByteArrayInputStream
import org.enterprisecams.app.cloud.CloseliResponseReader
import org.junit.Assert.*
import org.junit.Test

class CloseliResponseReaderTest {
    @Test fun parsesSmallValidResponse() {
        val input = """{"failflag":"0","devicelist":[]}"""
        val json = CloseliResponseReader.parse(ByteArrayInputStream(input.toByteArray(Charsets.UTF_8)))
        assertEquals("0", json["failflag"].toString().trim('"'))
    }

    @Test fun acceptsResponseExactlyAtLimit() {
        val body = """{"ok":true}"""
        val limit = 4 * 1024 * 1024
        val padding = " ".repeat(limit - body.toByteArray(Charsets.UTF_8).size)
        val json = CloseliResponseReader.parse(ByteArrayInputStream((body + padding).toByteArray(Charsets.UTF_8)))
        assertEquals("true", json["ok"].toString())
    }

    @Test(expected = IllegalStateException::class)
    fun rejectsOversizedResponseBeforeParsing() {
        CloseliResponseReader.parse(ByteArrayInputStream(ByteArray(4 * 1024 * 1024 + 1) { ' '.code.toByte() }))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMalformedResponse() {
        CloseliResponseReader.parse(ByteArrayInputStream("not-json".toByteArray(Charsets.UTF_8)))
    }
}

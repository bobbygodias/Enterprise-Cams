package org.enterprisecams.app.cloud

import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** Vendor responses are untrusted. Cap memory use before decoding or parsing JSON.
 * Do not close the stream here: callers own their connection and its lifetime. */
internal object CloseliResponseReader {
    private const val MAX_RESPONSE_BYTES = 4 * 1024 * 1024

    fun parse(input: InputStream): JsonObject {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            check(count <= MAX_RESPONSE_BYTES - bytes.size()) {
                "Resposta Hilevel excedeu o limite permitido."
            }
            bytes.write(buffer, 0, count)
        }
        return Json.parseToJsonElement(bytes.toString("UTF-8")).jsonObject
    }
}

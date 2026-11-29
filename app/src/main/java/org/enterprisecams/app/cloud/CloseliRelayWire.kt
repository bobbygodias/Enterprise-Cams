package org.enterprisecams.app.cloud

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.*

/** Length-delimited RelayMessage protocol, independently implemented from the
 * published protocol description. All reads are bounded before allocation. */
internal object CloseliRelayWire {
    private const val MAX_PACKET = 2 * 1024 * 1024

    internal class Fields {
        private val out = ByteArrayOutputStream()
        private fun varint(number: Long) {
            require(number >= 0)
            var n = number
            while (n >= 128) { out.write((n.toInt() and 127) or 128); n = n ushr 7 }
            out.write(n.toInt())
        }
        fun number(field: Int, value: Long) { varint(field.toLong() * 8); varint(value) }
        fun bytes(field: Int, value: ByteArray) {
            varint(field.toLong() * 8 + 2); varint(value.size.toLong()); out.write(value)
        }
        fun text(field: Int, value: String) = bytes(field, value.toByteArray(Charsets.UTF_8))
        fun build(): ByteArray = out.toByteArray()
    }
    internal class Message(private val numbers: Map<Int, Long>, private val blobs: Map<Int, ByteArray>) {
        fun number(field: Int): Long? = numbers[field]
        fun bytes(field: Int): ByteArray? = blobs[field]
    }

    fun encode(block: Fields.() -> Unit): ByteArray = Fields().apply(block).build()
    fun parse(packet: ByteArray): Message {
        require(packet.size <= MAX_PACKET)
        var offset = 0
        val numbers = mutableMapOf<Int, Long>()
        val blobs = mutableMapOf<Int, ByteArray>()
        fun readVarint(): Long {
            var result = 0L
            repeat(10) { i ->
                require(offset < packet.size) { "Mensagem relay truncada." }
                val byte = packet[offset++].toInt() and 255
                require(i < 9 || byte <= 1) { "Varint inválido." }
                result = result or ((byte and 127).toLong() shl (7 * i))
                if (byte and 128 == 0) return result
            }
            error("Varint inválido.")
        }
        while (offset < packet.size) {
            val tag = readVarint()
            val field = (tag ushr 3).toInt()
            require(field in 1..536870911)
            when ((tag and 7).toInt()) {
                0 -> numbers[field] = readVarint()
                2 -> {
                    val length = readVarint()
                    require(length in 0..(packet.size - offset).toLong()) { "Campo relay truncado." }
                    val end = offset + length.toInt()
                    blobs[field] = packet.copyOfRange(offset, end)
                    offset = end
                }
                1, 5 -> {
                    val count = if ((tag and 7) == 1L) 8 else 4
                    require(count <= packet.size - offset)
                    offset += count
                }
                else -> error("Tipo de campo relay inválido.")
            }
        }
        return Message(numbers, blobs)
    }

    fun read(input: InputStream): Message {
        val stream = DataInputStream(input)
        val length = stream.readInt()
        require(length in 1..MAX_PACKET) { "Pacote relay fora do limite." }
        val buffer = ByteArray(length)
        stream.readFully(buffer)
        return parse(buffer)
    }
    fun write(output: OutputStream, packet: ByteArray) {
        require(packet.size in 1..MAX_PACKET)
        val stream = DataOutputStream(output)
        stream.writeInt(packet.size)
        stream.write(packet)
        stream.flush()
    }

    fun envelope(type: Long, field: Int, inner: ByteArray): ByteArray = encode {
        number(1, type); bytes(field, inner)
    }

    fun acknowledged(message: Message): Boolean =
        message.number(1) == 2L && message.bytes(3)?.let { parse(it).number(1) } == 0L

    fun keepalive(pong: Boolean): ByteArray = envelope(if (pong) 6 else 5, 6, encode { number(1, 0) })

    fun videoPayload(message: Message): ByteArray? {
        if (message.number(1) != 4L) return null
        val media = message.bytes(5)?.let(::parse) ?: return null
        if (media.number(1) != 2L) return null
        return media.bytes(8)?.takeIf { it.isNotEmpty() }
    }

    fun jpeg(message: Message): ByteArray? = videoPayload(message)?.let(::jpegBytes)

    fun jpegBytes(data: ByteArray): ByteArray? {
        var start = -1
        for (i in 0 until data.size - 1) {
            if (data[i] == 0xff.toByte() && data[i + 1] == 0xd8.toByte()) { start = i; break }
        }
        if (start < 0) return null
        for (i in data.size - 2 downTo start + 2) {
            if (data[i] == 0xff.toByte() && data[i + 1] == 0xd9.toByte())
                return data.copyOfRange(start, i + 2)
        }
        // Do not manufacture missing bytes or present non-JPEG data as video.
        return null
    }
}

package org.enterprisecams.app.cloud

import android.media.MediaCodec
import android.media.MediaFormat
import android.view.Surface
import java.io.Closeable
import java.nio.ByteBuffer

/** A decoder bound to a real Android rendering surface.
 * Expects the relay to deliver complete Annex B access units in media packets.
 * Parameter sets are retained and decoding starts at a keyframe. */
internal class CloseliVideoDecoder(private val surface: Surface) : Closeable {
    private var mime: String? = null
    private var codec: MediaCodec? = null
    private val parameters = mutableMapOf<Int, ByteArray>()
    private var lastPts = 0L
    private var waitingForKey = true

    fun decode(payload: ByteArray): Boolean {
        val units = AnnexBVideo.split(payload)
        if (units.isEmpty()) return false
        val detected = AnnexBVideo.detect(units)
        if (mime == null) mime = detected
        val formatName = mime ?: return false
        var changed = false
        for (unit in units) {
            val type = AnnexBVideo.parameterType(formatName, unit) ?: continue
            val old = parameters.put(type, unit.bytes)
            if (old != null && !old.contentEquals(unit.bytes)) changed = true
        }
        if (changed) { releaseCodec(); waitingForKey = true }
        if (!units.any { AnnexBVideo.hasPicture(formatName, it) }) return drain()
        val key = units.any { AnnexBVideo.keyFrame(formatName, it) }
        if (waitingForKey && !key) return false
        if (codec == null) {
            val required = if (formatName == AnnexBVideo.HEVC) listOf(32, 33, 34) else listOf(7, 8)
            if (!required.all { parameters.containsKey(it) }) return false
            val format = MediaFormat.createVideoFormat(formatName, 960, 540)
            if (formatName == AnnexBVideo.HEVC) {
                format.setByteBuffer("csd-0", ByteBuffer.wrap(required.fold(ByteArray(0)) { a, n -> a + parameters.getValue(n) }))
            } else {
                format.setByteBuffer("csd-0", ByteBuffer.wrap(parameters.getValue(7)))
                format.setByteBuffer("csd-1", ByteBuffer.wrap(parameters.getValue(8)))
            }
            format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 2 * 1024 * 1024)
            val created = MediaCodec.createDecoderByType(formatName)
            try {
                created.configure(format, surface, null, 0)
                created.start()
                codec = created
            } catch (e: Exception) { runCatching { created.release() }; throw e }
        }
        val active = checkNotNull(codec)
        val rendered = drain()
        val index = active.dequeueInputBuffer(50_000)
        if (index < 0) {
            // Never keep decoding dependent frames after dropping an input.
            releaseCodec(); waitingForKey = true
            return rendered
        }
        val input = checkNotNull(active.getInputBuffer(index))
        input.clear()
        val bytes = units.fold(ByteArray(0)) { a, n -> a + n.bytes }
        require(bytes.size <= input.remaining()) { "Quadro maior que o buffer de vídeo." }
        input.put(bytes)
        lastPts = maxOf(lastPts + 1, System.nanoTime() / 1000)
        active.queueInputBuffer(index, 0, bytes.size, lastPts, 0)
        waitingForKey = false
        return drain(20_000) || rendered
    }

    private fun drain(wait: Long = 0): Boolean {
        val active = codec ?: return false
        val info = MediaCodec.BufferInfo()
        var rendered = false
        var timeout = wait
        while (true) {
            val output = active.dequeueOutputBuffer(info, timeout)
            timeout = 0
            if (output >= 0) {
                active.releaseOutputBuffer(output, true)
                rendered = true
            } else if (output == MediaCodec.INFO_TRY_AGAIN_LATER) return rendered
            else if (output != MediaCodec.INFO_OUTPUT_FORMAT_CHANGED && output != MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED) return rendered
        }
    }

    private fun releaseCodec() {
        val old = codec
        codec = null
        if (old != null) {
            runCatching { old.stop() }
            runCatching { old.release() }
        }
    }
    override fun close() = releaseCodec()
}

package org.enterprisecams.app.cloud

/** Inspects elementary Annex B NAL units without assuming that every
 * media payload is JPEG or that all cameras use the same codec. */
internal object AnnexBVideo {
    const val AVC = "video/avc"
    const val HEVC = "video/hevc"
    data class Nal(val bytes: ByteArray, val header: Int, val second: Int?) {
        val avcType get() = header and 31
        val hevcType get() = (header shr 1) and 63
        val hevcHeaderValid get() = header and 128 == 0 && second != null && (second and 7) != 0
    }

    fun split(data: ByteArray): List<Nal> {
        val starts = mutableListOf<Pair<Int, Int>>()
        var i = 0
        while (i + 2 < data.size) {
            val length = when {
                i + 3 < data.size && data[i] == 0.toByte() && data[i + 1] == 0.toByte() &&
                    data[i + 2] == 0.toByte() && data[i + 3] == 1.toByte() -> 4
                data[i] == 0.toByte() && data[i + 1] == 0.toByte() && data[i + 2] == 1.toByte() -> 3
                else -> 0
            }
            if (length > 0) { starts += i to i + length; i += length } else i++
        }
        return starts.mapIndexedNotNull { index, (start, header) ->
            val end = starts.getOrNull(index + 1)?.first ?: data.size
            if (header >= end) null else Nal(
                byteArrayOf(0, 0, 0, 1) + data.copyOfRange(header, end),
                data[header].toInt() and 255,
                if (header + 1 < end) data[header + 1].toInt() and 255 else null
            )
        }
    }

    fun detect(units: List<Nal>): String? {
        if (units.any { it.hevcHeaderValid && it.hevcType in 32..34 && it.avcType !in 7..8 }) return HEVC
        if (units.any { it.header and 128 == 0 && it.avcType in 7..8 }) return AVC
        return null
    }

    fun parameterType(mime: String, nal: Nal): Int? =
        if (mime == HEVC) nal.hevcType.takeIf { it in 32..34 && nal.hevcHeaderValid }
        else nal.avcType.takeIf { it in 7..8 && nal.header and 128 == 0 }

    fun keyFrame(mime: String, nal: Nal): Boolean =
        if (mime == HEVC) nal.hevcHeaderValid && nal.hevcType in 16..23 else nal.avcType == 5

    fun hasPicture(mime: String, nal: Nal): Boolean =
        if (mime == HEVC) nal.hevcHeaderValid && nal.hevcType in 0..31 else nal.avcType in 1..5
}

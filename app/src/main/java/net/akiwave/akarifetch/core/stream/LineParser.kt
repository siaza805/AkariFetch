package net.akiwave.akarifetch.core.stream

/**
 * Finds progress and ETA in one line of yt-dlp / aria2c / ffmpeg output.
 *
 * The result is packed into a Long so it can cross JNI without allocating:
 *  bits 0..31  percent * 1000, or -1 when the line carries no progress
 *  bits 32..61 ETA in seconds
 *  bit 62      the line carries an ETA
 *  bit 63      transient progress line (safe to drop from the stored output once it is large)
 *
 * [KotlinLineParser] is the reference. native/akari/core.blood must behave identically.
 */
internal fun interface LineParser {
    fun parse(line: ByteArray, length: Int): Long

    companion object {
        const val HAS_ETA = 1L shl 62
        const val TRANSIENT = 1L shl 63
        private const val ETA_MASK = 0x3FFFFFFFL

        fun percentMilli(result: Long): Int = result.toInt()
        fun eta(result: Long): Long = (result ushr 32) and ETA_MASK
        fun hasEta(result: Long): Boolean = result and HAS_ETA != 0L
        fun isTransient(result: Long): Boolean = result and TRANSIENT != 0L
    }
}

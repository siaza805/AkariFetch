package net.akiwave.akarifetch.core.stream

import android.os.Build
import android.util.Log
import androidx.annotation.Keep

/** The parser in native/akari, shipped for arm64-v8a only and needing Android 9 (API 28). */
@Keep
internal object BloodLineParser : LineParser {
    /** null when the library cannot be used here, [LineParsers] then keeps to Kotlin. */
    fun loadOrNull(): LineParser? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return try {
            System.loadLibrary("akari")
            System.loadLibrary("akarijni")
            this
        } catch (e: UnsatisfiedLinkError) {
            Log.i("BloodLineParser", "Blood core not available, using Kotlin: ${e.message}")
            null
        }
    }

    override fun parse(line: ByteArray, length: Int): Long {
        val result = nativeParse(line, length)
        return if (result == FAILED) KotlinLineParser.parse(line, length) else result
    }

    // all bits set cannot be a real result, percent and ETA are both capped below that
    private const val FAILED = -1L

    @JvmStatic
    private external fun nativeParse(line: ByteArray, length: Int): Long
}

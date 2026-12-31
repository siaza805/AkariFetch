package net.akiwave.akarifetch.core.stream

import android.util.Log
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/** Collects stderr. Only the tail is kept, errors are at the end and the output can be unbounded. */
internal class StreamGobbler(
    private val buffer: StringBuffer,
    private val stream: InputStream,
    private val onLine: ((String) -> Unit)? = null,
    private val keepChars: Int = 500_000
) : Thread() {
    init {
        start()
    }

    override fun run() {
        try {
            val reader = InputStreamReader(stream, StandardCharsets.UTF_8)
            val chunk = CharArray(4096)
            val line = StringBuilder()
            while (true) {
                val count = reader.read(chunk)
                if (count == -1) break
                buffer.append(chunk, 0, count)
                if (buffer.length > keepChars * 2) buffer.delete(0, buffer.length - keepChars)
                if (onLine == null) continue
                for (i in 0 until count) {
                    val c = chunk[i]
                    if (c == '\n' || c == '\r') {
                        if (line.isNotBlank()) onLine.invoke(line.toString())
                        line.clear()
                    } else {
                        line.append(c)
                    }
                }
            }
            if (line.isNotBlank()) onLine?.invoke(line.toString())
        } catch (e: IOException) {
            Log.e(TAG, "failed to read stream", e)
        }
    }

    companion object {
        private val TAG = StreamGobbler::class.java.simpleName
    }
}

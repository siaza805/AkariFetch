package net.akiwave.akarifetch.core.stream

import android.util.Log
import java.io.IOException
import java.io.InputStream

internal class StreamProcessExtractor(
    private val buffer: StringBuffer,
    private val stream: InputStream,
    private val callback: ((Float, Long, String) -> Unit)?
) : Thread() {
    init {
        start()
    }

    override fun run() {
        try {
            ProgressLineReader(buffer, callback, LineParsers.default).read(stream)
        } catch (e: IOException) {
            Log.e(TAG, "failed to read stream", e)
        }
    }

    companion object {
        private val TAG = StreamProcessExtractor::class.java.simpleName
    }
}

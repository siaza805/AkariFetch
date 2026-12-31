package net.akiwave.akarifetch.core.stream

import java.io.InputStream

/**
 * Splits process output on '\n' and '\r', reports every line to [callback] and collects the lines
 * that make up the command's result. Lines that are only progress updates are no longer collected once
 * the result passes [transientLimit]; everything else is always kept, so JSON output is never cut.
 */
internal class ProgressLineReader(
    private val output: StringBuffer,
    private val callback: ((Float, Long, String) -> Unit)?,
    private val parser: LineParser,
    private val transientLimit: Int = 500_000
) {
    private var line = ByteArray(1024)
    private var length = 0
    private var progress = -1.0f
    private var eta = -1L

    // a '\r' terminated line, kept until we know whether it was a "\r\n" ending
    private var pendingCr: String? = null
    private var pendingTransient = false

    fun read(stream: InputStream) {
        val chunk = ByteArray(8192)
        while (true) {
            val count = stream.read(chunk)
            if (count == -1) break
            feed(chunk, count)
        }
        finish()
    }

    fun feed(chunk: ByteArray, count: Int) {
        var start = 0
        for (i in 0 until count) {
            val b = chunk[i]
            if (b != LF && b != CR) continue
            append(chunk, start, i)
            start = i + 1
            terminate(b)
        }
        append(chunk, start, count)
    }

    fun finish() {
        if (length > 0) terminate(LF)
        pendingCr = null
    }

    private fun append(chunk: ByteArray, from: Int, to: Int) {
        val add = to - from
        if (add <= 0) return
        pendingCr = null
        if (length + add > line.size) line = line.copyOf(maxOf(line.size * 2, length + add))
        System.arraycopy(chunk, from, line, length, add)
        length += add
    }

    private fun terminate(terminator: Byte) {
        if (length == 0) {
            if (terminator == LF) pendingCr?.let { store(it, pendingTransient) }
            pendingCr = null
            return
        }
        val text = String(line, 0, length, Charsets.UTF_8)
        val result = if (callback != null || output.length >= transientLimit) parser.parse(line, length) else 0L
        val transient = LineParser.isTransient(result)
        length = 0

        callback?.let {
            val milli = LineParser.percentMilli(result)
            if (milli >= 0) progress = milli / 1000f
            if (LineParser.hasEta(result)) eta = LineParser.eta(result)
            it(progress, eta, text)
        }

        if (terminator == LF) {
            store(text, transient)
        } else {
            pendingCr = text
            pendingTransient = transient
        }
    }

    private fun store(text: String, transient: Boolean) {
        if (transient && output.length >= transientLimit) return
        output.append(text).append('\n')
    }

    private companion object {
        const val LF = '\n'.code.toByte()
        const val CR = '\r'.code.toByte()
    }
}

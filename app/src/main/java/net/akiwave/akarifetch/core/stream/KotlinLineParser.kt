package net.akiwave.akarifetch.core.stream

/** Single pass, allocation free replacement for the three regexes the app used to run twice per line. */
internal object KotlinLineParser : LineParser {
    private val DOWNLOAD = "[download]".toByteArray()
    private val ARIA = "[#".toByteArray()
    private val SIZE = "size=".toByteArray()
    private val FRAME = "frame=".toByteArray()
    private val ETA = " ETA ".toByteArray()

    private const val MAX_NUMBER = 1_000_000L
    private const val MAX_ETA = 0x3FFFFFFFL

    override fun parse(line: ByteArray, length: Int): Long {
        var from = indexOf(line, length, DOWNLOAD, 0)
        while (from >= 0) {
            val result = download(line, length, from + DOWNLOAD.size)
            if (result != NONE) return if (from == 0) result or LineParser.TRANSIENT else result
            from = indexOf(line, length, DOWNLOAD, from + 1)
        }

        from = indexOf(line, length, ARIA, 0)
        while (from >= 0) {
            val result = aria(line, length, from + ARIA.size)
            if (result != NONE) return if (from == 0) result or LineParser.TRANSIENT else result
            from = indexOf(line, length, ARIA, from + 1)
        }

        val size = indexOf(line, length, SIZE, 0)
        if (size >= 0) {
            val result = 99_000L
            return if (size == 0 || indexOf(line, length, FRAME, 0) == 0) result or LineParser.TRANSIENT else result
        }
        return NONE
    }

    /** `\s+ digits.digit% .* ETA [[h:]m]m:ss` */
    private fun download(s: ByteArray, n: Int, start: Int): Long {
        var i = start
        while (i < n && isSpace(s[i])) i++
        if (i == start) return NONE

        val intStart = i
        i = skipDigits(s, n, i)
        if (i == intStart || i + 3 >= n) return NONE
        if (s[i] != '.'.code.toByte() || !isDigit(s[i + 1])) return NONE
        if (s[i + 2] != '%'.code.toByte() || s[i + 3] != ' '.code.toByte()) return NONE
        val milli = number(s, intStart, i) * 1000 + (s[i + 1] - '0'.code) * 100

        // last " ETA d:d" after "% "
        var at = n - ETA.size
        while (at >= i + 4) {
            if (matches(s, n, ETA, at)) {
                val eta = clock(s, n, at + ETA.size)
                if (eta >= 0) return pack(milli, eta)
            }
            at--
        }
        return NONE
    }

    private fun clock(s: ByteArray, n: Int, start: Int): Long {
        var i = skipDigits(s, n, start)
        if (i == start || i >= n || s[i] != ':'.code.toByte()) return -1
        var total = number(s, start, i)
        var second = i + 1
        i = skipDigits(s, n, second)
        if (i == second) return -1
        total = total * 60 + number(s, second, i)
        if (i < n && s[i] == ':'.code.toByte()) {
            second = i + 1
            i = skipDigits(s, n, second)
            if (i > second) total = total * 60 + number(s, second, i)
        }
        return total
    }

    /** `\w{6} ... (percent%) ... [<h>h][<m>m][<s>s]]` */
    private fun aria(s: ByteArray, n: Int, start: Int): Long {
        if (start + 6 > n) return NONE
        for (i in start until start + 6) if (!isWord(s[i])) return NONE

        // the last "(number%)" that has a ']' after it
        var close = n - 1
        while (close >= 0 && s[close] != ']'.code.toByte()) close--
        var i = close - 2
        while (i >= start + 6) {
            if (s[i] == '%'.code.toByte() && s[i + 1] == ')'.code.toByte()) {
                var open = i - 1
                while (open >= start + 6 && (isDigit(s[open]) || s[open] == '.'.code.toByte())) open--
                if (open >= start + 6 && s[open] == '('.code.toByte() && open + 1 < i && isDigit(s[i - 1])) {
                    val milli = decimal(s, open + 1, i)
                    if (milli >= 0) return pack(milli, ariaEta(s, n, i + 2))
                }
            }
            i--
        }
        return NONE
    }

    /** reads backwards from the first ']' at or after [from] */
    private fun ariaEta(s: ByteArray, n: Int, from: Int): Long {
        var end = from
        while (end < n && s[end] != ']'.code.toByte()) end++
        var total = 0L
        for ((unit, factor) in UNITS) {
            if (end - 1 < from || s[end - 1] != unit) continue
            var start = end - 1
            while (start > from && isDigit(s[start - 1])) start--
            if (start == end - 1) continue
            total += number(s, start, end - 1) * factor
            end = start
        }
        return total
    }

    private val UNITS = arrayOf('s'.code.toByte() to 1L, 'm'.code.toByte() to 60L, 'h'.code.toByte() to 3600L)

    /** "12", "12.5", ".5" as thousandths, -1 when malformed */
    private fun decimal(s: ByteArray, start: Int, end: Int): Long {
        var dot = start
        while (dot < end && s[dot] != '.'.code.toByte()) dot++
        val whole = number(s, start, dot)
        var fraction = 0L
        var scale = 100L
        var i = dot
        while (i < end && s[i] == '.'.code.toByte()) i++
        while (i < end) {
            if (!isDigit(s[i])) return -1
            fraction += (s[i] - '0'.code) * scale
            scale /= 10
            i++
        }
        return whole * 1000 + fraction
    }

    private fun number(s: ByteArray, start: Int, end: Int): Long {
        var value = 0L
        for (i in start until end) value = minOf(value * 10 + (s[i] - '0'.code), MAX_NUMBER)
        return value
    }

    private fun pack(milli: Long, eta: Long): Long =
        minOf(milli, MAX_NUMBER * 1000) or (minOf(eta, MAX_ETA) shl 32) or LineParser.HAS_ETA

    private fun skipDigits(s: ByteArray, n: Int, start: Int): Int {
        var i = start
        while (i < n && isDigit(s[i])) i++
        return i
    }

    private fun isDigit(b: Byte) = b >= '0'.code && b <= '9'.code
    private fun isSpace(b: Byte) = b == ' '.code.toByte() || b in 9..13
    private fun isWord(b: Byte) =
        isDigit(b) || b >= 'a'.code && b <= 'z'.code || b >= 'A'.code && b <= 'Z'.code || b == '_'.code.toByte()

    private fun matches(s: ByteArray, n: Int, needle: ByteArray, at: Int): Boolean {
        if (at + needle.size > n) return false
        for (j in needle.indices) if (s[at + j] != needle[j]) return false
        return true
    }

    private fun indexOf(s: ByteArray, n: Int, needle: ByteArray, from: Int): Int {
        for (i in from..n - needle.size) if (matches(s, n, needle, i)) return i
        return -1
    }

    private const val NONE = 0xFFFFFFFFL
}

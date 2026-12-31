package net.akiwave.akarifetch

import net.akiwave.akarifetch.core.stream.KotlinLineParser
import net.akiwave.akarifetch.core.stream.LineParser
import net.akiwave.akarifetch.core.stream.ProgressLineReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.util.regex.Pattern
import kotlin.random.Random

class OutputStreamTest {
    private fun read(input: String, limit: Int = 500_000, seen: MutableList<Triple<Float, Long, String>>? = null): String {
        val out = StringBuffer()
        val callback: ((Float, Long, String) -> Unit)? = seen?.let { list -> { p, e, l -> list.add(Triple(p, e, l)) } }
        ProgressLineReader(out, callback, KotlinLineParser, limit).read(ByteArrayInputStream(input.toByteArray()))
        return out.toString()
    }

    private fun parse(line: String) = line.toByteArray().let { KotlinLineParser.parse(it, it.size) }

    private fun assertProgress(line: String, percent: Float, eta: Long) {
        val r = parse(line)
        assertEquals(line, percent, LineParser.percentMilli(r) / 1000f, 0f)
        assertEquals(line, eta, LineParser.eta(r))
    }

    @Test
    fun parsesDownloaderFormats() {
        assertProgress("[download]  45.3% of 10.00MiB at 1.00MiB/s ETA 00:05", 45.3f, 5)
        assertProgress("[download]   1.0% of ~ 1.20GiB at 2.00MiB/s ETA 01:02:03 (frag 1/90)", 1.0f, 3723)
        assertProgress("[#2089b0 400.0KiB/33.2MiB(1%) CN:1 DL:115.7KiB ETA:4m51s]", 1f, 291)
        assertProgress("[#2089b0 1.0GiB/33.2GiB(3%) CN:1 DL:115.7KiB ETA:1h2m3s]", 3f, 3723)
        assertProgress("[#2089b0 33.2MiB/33.2MiB(100%) CN:1 DL:0B]", 100f, 0)
        assertEquals(99_000, LineParser.percentMilli(parse("size=    256kB time=00:00:01.00 bitrate= 128.0kbits/s")))
        assertEquals(-1, LineParser.percentMilli(parse("[youtube] abc: Downloading webpage")))
    }

    @Test
    fun keepsJsonBeyondTheOldLimit() {
        val json = (0 until 2000).joinToString("") { "{\"id\":$it,\"url\":\"https://x/?size=1\",\"t\":\"${"a".repeat(400)}\"}\n" }
        assertTrue(json.length > 500_000)
        assertEquals(json, read(json))
    }

    @Test
    fun dropsOnlyProgressPastTheLimit() {
        val progress = "[download]  45.3% of 10.00MiB at 1.00MiB/s ETA 00:05\n"
        val out = read(progress.repeat(100) + "[MoveFiles] Moving file \"a\" to \"b\"\n", limit = 500)
        assertTrue(out.length < 700)
        assertTrue(out.endsWith("[MoveFiles] Moving file \"a\" to \"b\"\n"))
    }

    @Test
    fun keepsCrLfAndUnterminatedLines() {
        assertEquals("a\nb\nlast\n", read("a\r\nb\r\n\n\nlast"))
        assertEquals("done\n", read("10%\r20%\rdone\n"))
    }

    @Test
    fun reportsEveryLineWithStickyValues() {
        val seen = mutableListOf<Triple<Float, Long, String>>()
        read("start\r\n[download]  45.3% of 1MiB at 1MiB/s ETA 00:05\rsize=1kB\nnote สวัสดี", seen = seen)
        assertEquals(
            listOf(
                Triple(-1f, -1L, "start"),
                Triple(45.3f, 5L, "[download]  45.3% of 1MiB at 1MiB/s ETA 00:05"),
                Triple(99f, 5L, "size=1kB"),
                Triple(99f, 5L, "note สวัสดี")
            ), seen
        )
    }

    @Test
    fun resultDoesNotDependOnChunkBoundaries() {
        val input = "a\r\nbb\rccc\nสวัสดี\r\n\nlast".toByteArray()
        val expected = read(String(input))
        for (size in 1..input.size) {
            val out = StringBuffer()
            val reader = ProgressLineReader(out, null, KotlinLineParser)
            input.toList().chunked(size).forEach { reader.feed(it.toByteArray(), it.size) }
            reader.finish()
            assertEquals("chunk $size", expected, out.toString())
        }
    }

    /** The parser must agree with the upstream regexes on every line that has no hour component. */
    @Test
    fun agreesWithUpstreamRegexes() {
        val download = Pattern.compile("\\[download\\]\\s+(\\d+\\.\\d)% .* ETA (\\d+):(\\d+)")
        val aria = Pattern.compile("\\[#\\w{6}.*\\((\\d*\\.*\\d+)%\\).*?((\\d+)m)*((\\d+)s)*]")
        for (line in corpus().filterNot { Regex("\\d:\\d+:|\\dh|\\d{7}|\\ds\\d+[ms]|\\dm\\d+m").containsMatchIn(it) }) {
            val d = download.matcher(line)
            val a = aria.matcher(line)
            var percent: Float? = null
            var eta: Long? = null
            if (d.find()) {
                percent = d.group(1)!!.toFloat()
                eta = d.group(2)!!.toLong() * 60 + d.group(3)!!.toLong()
            } else if (a.find()) {
                percent = a.group(1)!!.toFloat()
                val s = a.group(5)
                eta = if (s == null) 0 else (a.group(3)?.toLong() ?: 0) * 60 + s.toLong()
                // upstream reported 0 for a minutes-only ETA such as "4m"
                if (s == null && a.group(3) != null) eta = a.group(3)!!.toLong() * 60
            } else if (line.contains("size=")) {
                percent = 99f
            }
            val r = parse(line)
            val milli = LineParser.percentMilli(r)
            assertEquals(line, percent, if (milli < 0) null else milli / 1000f)
            assertEquals(line, eta, if (LineParser.hasEta(r)) LineParser.eta(r) else null)
        }
    }

    /** Writes inputs and expected results for the Blood parity harness (native/parity.sh). */
    @Test
    fun writeParityVectors() {
        val file = File("build/parity/vectors.txt").apply { parentFile!!.mkdirs() }
        file.bufferedWriter().use { w ->
            for (line in corpus()) {
                val hex = line.toByteArray().joinToString("") { "%02x".format(it) }
                w.write("$hex ${java.lang.Long.toHexString(parse(line))}\n")
            }
        }
    }

    private fun corpus(): List<String> {
        val seeds = listOf(
            "[download]  45.3% of 10.00MiB at 1.00MiB/s ETA 00:05",
            "[download] 100.0% of 10.00MiB at 1.00MiB/s ETA 00:00",
            "[download]   1.0% of ~ 1.20GiB at 2.00MiB/s ETA 01:02:03 (frag 1/90)",
            "[download]  12.0% of 1MiB at Unknown B/s ETA Unknown",
            "[#2089b0 400.0KiB/33.2MiB(1%) CN:1 DL:115.7KiB ETA:4m51s]",
            "[#2089b0 400.0KiB/33.2MiB(12.5%) CN:1 DL:115.7KiB ETA:1h2m3s]",
            "[#2089b0 33.2MiB/33.2MiB(100%) CN:1 DL:0B]",
            "frame=  10 fps=0.0 q=-1.0 size=     256kB time=00:00:01.00",
            "{\"title\":\"size=1 [download]  1.5% x ETA 1:2\"}",
            "[youtube] abc: Downloading webpage",
            ""
        )
        val pieces = listOf(
            "[download]", "[#", "abc123", "(", "%)", "% ", " ETA ", ":", ".", "]", "[", "size=", "frame=",
            " ", "  ", "\t", "1", "23", "0", "h", "m", "s", "x", "ไ", "99999999999999999999"
        )
        val random = Random(42)
        val fuzz = List(20_000) { i ->
            if (i % 2 == 0) {
                List(random.nextInt(1, 14)) { pieces[random.nextInt(pieces.size)] }.joinToString("")
            } else {
                val sb = StringBuilder(seeds[random.nextInt(seeds.size - 1)])
                repeat(random.nextInt(1, 4)) {
                    val at = random.nextInt(sb.length + 1)
                    if (random.nextBoolean() && at < sb.length) sb.deleteCharAt(at)
                    else sb.insert(at, pieces[random.nextInt(pieces.size)])
                }
                sb.toString()
            }
        }
        return seeds + fuzz
    }
}

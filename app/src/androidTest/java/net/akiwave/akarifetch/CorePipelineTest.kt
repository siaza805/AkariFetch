package net.akiwave.akarifetch

import android.os.Build
import android.os.Process
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import net.akiwave.akarifetch.core.RuntimeManager
import net.akiwave.akarifetch.core.models.YTDLRequest
import net.akiwave.akarifetch.core.stream.BloodLineParser
import net.akiwave.akarifetch.core.stream.KotlinLineParser
import net.akiwave.akarifetch.core.stream.LineParsers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
class CorePipelineTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val isArm64 = Build.VERSION.SDK_INT >= 28 && Process.is64Bit() &&
        System.getProperty("os.arch") == "aarch64"

    @Test
    fun bloodIsUsedOnArm64AndKotlinElsewhere() {
        Log.i(TAG, "os.arch=${System.getProperty("os.arch")} sdk=${Build.VERSION.SDK_INT}")
        if (isArm64) {
            assertNotNull(BloodLineParser.loadOrNull())
            assertEquals(BloodLineParser, LineParsers.default)
        } else {
            assertNull(BloodLineParser.loadOrNull())
            assertEquals(KotlinLineParser, LineParsers.default)
        }
    }

    @Test
    fun bloodMatchesKotlinThroughJni() {
        val blood = BloodLineParser.loadOrNull()
        assumeNotNull(blood)
        val pieces = listOf(
            "[download]", "[#", "abc123", "(", "%)", "% ", " ETA ", ":", ".", "]", "size=", "frame=",
            " ", "1", "23", "h", "m", "s", "ไ", "99999999999999999999"
        )
        val random = Random(7)
        val lines = List(20_000) { i ->
            val line = when (i % 4) {
                0 -> "[download]  ${i % 100}.${i % 10}% of 10.00MiB at 1.00MiB/s ETA 00:${i % 60}"
                1 -> "[#2089b0 400.0KiB/33.2MiB(${i % 100}%) CN:1 DL:115.7KiB ETA:4m${i % 60}s]"
                2 -> List(random.nextInt(1, 14)) { pieces[random.nextInt(pieces.size)] }.joinToString("")
                else -> "x".repeat(i % 3000) + " size=1"
            }
            line.toByteArray()
        }
        for (line in lines) {
            assertEquals(String(line), KotlinLineParser.parse(line, line.size), blood!!.parse(line, line.size))
        }
        // timing is only logged: on a translating emulator it says nothing about real hardware
        for (parser in listOf(KotlinLineParser, blood!!, KotlinLineParser, blood)) {
            val start = System.nanoTime()
            var sink = 0L
            repeat(10) { for (line in lines) sink = sink xor parser.parse(line, line.size) }
            Log.i(TAG, "${parser.javaClass.simpleName}: ${(System.nanoTime() - start) / (10 * lines.size)} ns/line ($sink)")
        }
    }

    /** Needs a web server on the host: python3 -m http.server 8765, with sample.bin (6 MiB) in it. */
    @Test
    fun ytdlpDownloadReportsProgress() {
        val url = InstrumentationRegistry.getArguments().getString("sampleUrl") ?: "http://10.0.2.2:8765/sample.bin"
        RuntimeManager.getInstance().init(context)
        val target = File(context.cacheDir, "pipeline-test.bin").apply { delete() }
        val progress = mutableListOf<Float>()
        val request = YTDLRequest(url)
            .addOption("-o", target.absolutePath)
            .addOption("--limit-rate", "2M")

        val response = RuntimeManager.getInstance().execute(request, callback = { percent, _, _ -> progress.add(percent) })

        assertEquals(0, response.exitCode)
        assertEquals(6L * 1024 * 1024, target.length())
        val reported = progress.filter { it >= 0 }
        Log.i(TAG, "progress updates=${reported.size} last=${reported.lastOrNull()}")
        assertTrue("expected several updates, got $reported", reported.distinct().size > 3)
        assertEquals(reported.sorted(), reported)
        assertTrue(response.out.contains("[download] Destination:"))
        target.delete()
    }

    private companion object {
        const val TAG = "CorePipelineTest"
    }
}

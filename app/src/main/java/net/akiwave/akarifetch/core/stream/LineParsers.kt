package net.akiwave.akarifetch.core.stream

import android.util.Log

internal object LineParsers {
    /** Blood core where it can be loaded, Kotlin everywhere else. */
    val default: LineParser by lazy {
        val parser = BloodLineParser.loadOrNull() ?: KotlinLineParser
        Log.i("LineParsers", "output parser: ${parser.javaClass.simpleName}")
        parser
    }
}

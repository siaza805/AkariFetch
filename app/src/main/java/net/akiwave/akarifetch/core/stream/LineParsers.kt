package net.akiwave.akarifetch.core.stream

internal object LineParsers {
    /** Blood core where it can be loaded, Kotlin everywhere else. */
    val default: LineParser by lazy { KotlinLineParser }
}

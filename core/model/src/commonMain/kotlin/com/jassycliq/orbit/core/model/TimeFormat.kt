package com.jassycliq.orbit.core.model

/** Compact relative age like Apollo's headers: "now", "5m", "3h", "2d", "4mo", "1y". */
fun relativeAge(createdUtcSeconds: Long, nowUtcSeconds: Long): String {
    val s = (nowUtcSeconds - createdUtcSeconds).coerceAtLeast(0)
    return when {
        s < 60 -> "now"
        s < 3_600 -> "${s / 60}m"
        s < 86_400 -> "${s / 3_600}h"
        s < 2_592_000 -> "${s / 86_400}d"
        s < 31_536_000 -> "${s / 2_592_000}mo"
        else -> "${s / 31_536_000}y"
    }
}

/** 950 -> "950", 1234 -> "1.2k", 25_600 -> "25.6k", 1_200_000 -> "1.2m". */
fun compactCount(value: Int): String {
    val abs = kotlin.math.abs(value)
    val sign = if (value < 0) "-" else ""
    fun fmt(v: Double, suffix: String): String {
        val tenths = kotlin.math.round(v * 10).toLong()
        val text = if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
        return "$sign$text$suffix"
    }
    return when {
        abs < 1_000 -> value.toString()
        abs < 1_000_000 -> fmt(abs / 1_000.0, "k")
        else -> fmt(abs / 1_000_000.0, "m")
    }
}

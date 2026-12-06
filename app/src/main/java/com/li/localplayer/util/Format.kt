package com.li.localplayer.util

import java.util.Locale

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "--:--"
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.CHINA, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.CHINA, "%d:%02d", minutes, seconds)
    }
}

fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    return if (kb < 1024.0) {
        String.format(Locale.CHINA, "%.0f KB", kb)
    } else {
        String.format(Locale.CHINA, "%.1f MB", kb / 1024.0)
    }
}

fun formatSpeed(speed: Float): String =
    if (speed % 1f == 0f) String.format(Locale.CHINA, "%.1fx", speed)
    else String.format(Locale.CHINA, "%sx", speed)

/**
 * 从文件名/标题里提取一个适合放在封面块上的关键字符。
 * 跳过开头的括号、标点、空白等装饰符号，避免出现只有「【」这类无意义结果。
 */
fun coverLabel(title: String): String {
    val decorations = "【】[]（）()《》<>「」『』“”\"'‘’·•-—–_.,，。、:：;；!！?？|/\\#*@~+=&%^$ \u00A0"
    for (ch in title) {
        if (ch in decorations) continue
        if (ch.isLetterOrDigit()) return ch.uppercaseChar().toString()
    }
    return "♪"
}

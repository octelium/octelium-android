package com.octelium.client.core.domain

import com.google.protobuf.Timestamp
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter

fun toInstant(arg: Timestamp?): Instant? {
    if (arg == null || (arg.seconds == 0L && arg.nanos == 0)) {
        return null
    }

    return Instant.ofEpochSecond(arg.seconds, arg.nanos.toLong())
}

fun toTimestamp(arg: Instant): Timestamp = Timestamp.newBuilder()
    .setSeconds(arg.epochSecond)
    .setNanos(arg.nano)
    .build()

fun toRFC3339(arg: Timestamp?): String? = toInstant(arg)?.let { DateTimeFormatter.ISO_INSTANT.format(it) }

fun printDuration(from: Timestamp?, now: Instant = Instant.now()): String {
    val start = toInstant(from) ?: return ""
    val seconds = Duration.between(start, now).seconds.coerceAtLeast(0)

    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val minutes = (seconds % 3600) / 60

    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m ${seconds % 60}s"
        else -> "${seconds}s"
    }
}

fun printTimeAgo(arg: Timestamp?, now: Instant = Instant.now()): String {
    val at = toInstant(arg) ?: return "—"
    val seconds = Duration.between(at, now).seconds

    if (seconds < 0) {
        return "in the future"
    }

    return "${printTimeSpan(seconds)} ago"
}

fun printTimeUntil(arg: Timestamp?, now: Instant = Instant.now()): String {
    val at = toInstant(arg) ?: return "—"
    val seconds = Duration.between(now, at).seconds

    if (seconds < 0) {
        return printTimeAgo(arg, now)
    }

    return "in ${printTimeSpan(seconds)}"
}

private fun printTimeSpan(seconds: Long): String = when {
    seconds < 45 -> "a few seconds"
    seconds < 90 -> "a minute"
    seconds < 45 * 60 -> "${(seconds + 30) / 60} minutes"
    seconds < 90 * 60 -> "an hour"
    seconds < 22 * 3600 -> "${(seconds + 1800) / 3600} hours"
    seconds < 36 * 3600 -> "a day"
    seconds < 26 * 86400 -> "${(seconds + 43200) / 86400} days"
    seconds < 46 * 86400 -> "a month"
    seconds < 320 * 86400 -> "${(seconds + 15 * 86400) / (30 * 86400)} months"
    seconds < 548 * 86400 -> "a year"
    else -> "${(seconds + 182 * 86400) / (365 * 86400)} years"
}

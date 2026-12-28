package com.example.deepfocus.timer

import java.time.Instant
import java.time.ZoneId

/** type: 1 app opened, 2 app left, 16 screen off (UsageEvents constants). */
data class Event(val pkg: String, val type: Int, val time: Long)

data class Usage(val apps: Map<String, Long>, val hours: List<Long>)

fun usage(events: List<Event>, now: Long, zone: ZoneId): Usage {
    val apps = mutableMapOf<String, Long>()
    val hours = MutableList(24) { 0L }
    var open: Event? = null
    fun close(end: Long) {
        val o = open ?: return
        apps.merge(o.pkg, end - o.time, Long::plus)
        var t = o.time
        while (t < end) { // split across clock hours
            val local = Instant.ofEpochMilli(t).atZone(zone)
            val next = minOf(end, t + 3_600_000 - (local.minute * 60_000L + local.second * 1000 + local.nano / 1_000_000))
            hours[local.hour] += next - t
            t = next
        }
        open = null
    }
    events.forEach {
        if (it.type == 1) { close(it.time); open = it }
        else if (it.type == 16 || (it.type == 2 && it.pkg == open?.pkg)) close(it.time)
    }
    close(now)
    return Usage(apps, hours)
}

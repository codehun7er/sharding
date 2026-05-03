package com.codehun7er.benchmark

import java.util.Collections

class LatencyRecorder {
    private val latencies = Collections.synchronizedList(mutableListOf<Long>())

    fun recordNanos(nanos: Long) {
        latencies.add(nanos)
    }

    fun count(): Int = latencies.size

    fun averageMs(): Double {
        if (latencies.isEmpty()) return 0.0
        return latencies.average() / 1_000_000.0
    }

    fun percentileMs(p: Double): Double {
        if (latencies.isEmpty()) return 0.0
        val sorted = latencies.sorted()
        val index = ((p / 100.0) * (sorted.size - 1)).toInt().coerceIn(0, sorted.size - 1)
        return sorted[index] / 1_000_000.0
    }
}

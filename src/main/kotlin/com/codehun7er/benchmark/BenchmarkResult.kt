package com.codehun7er.benchmark

data class BenchmarkResult(
    val label: String,
    val strategy: String,
    val nodeCount: Int,
    val threads: Int,
    val putRatio: Double,
    val totalOps: Int,
    val throughputOpsPerSec: Double,
    val avgMs: Double,
    val p50Ms: Double,
    val p95Ms: Double,
    val p99Ms: Double,
    val vnodes: Int = 0,
    val migrated: Int = 0,
    val total: Int = 0,
    val migrationTimeMs: Long = 0,
    val stddevMean: Double = 0.0,
    val maxOverAvg: Double = 0.0
) {
    companion object {
        fun csvHeader(): String =
            "label,strategy,nodeCount,threads,putRatio,totalOps,throughput,avgMs,p50Ms,p95Ms,p99Ms,vnodes,migrated,total,migrationTimeMs,stddevMean,maxOverAvg"
    }

    fun toCsvLine(): String =
        "$label,$strategy,$nodeCount,$threads,$putRatio,$totalOps," +
                "${"%.2f".format(throughputOpsPerSec)},${"%.3f".format(avgMs)}," +
                "${"%.3f".format(p50Ms)},${"%.3f".format(p95Ms)},${"%.3f".format(p99Ms)}," +
                "$vnodes,$migrated,$total,$migrationTimeMs," +
                "${"%.4f".format(stddevMean)},${"%.4f".format(maxOverAvg)}"
}

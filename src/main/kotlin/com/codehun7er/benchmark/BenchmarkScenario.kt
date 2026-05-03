package com.codehun7er.benchmark

data class BenchmarkScenario(
    val label: String,
    val strategy: String,
    val nodeCount: Int,
    val keyCount: Int,
    val threads: Int,
    val totalOperations: Int,
    val putRatio: Double,
    val vnodes: Int = 150
)

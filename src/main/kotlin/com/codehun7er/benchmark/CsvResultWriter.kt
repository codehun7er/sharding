package com.codehun7er.benchmark

import java.io.File

object CsvResultWriter {
    fun write(results: List<BenchmarkResult>, filePath: String) {
        val file = File(filePath)
        file.parentFile?.mkdirs()
        file.writeText(BenchmarkResult.csvHeader() + "\n")
        for (result in results) {
            file.appendText(result.toCsvLine() + "\n")
        }
    }
}

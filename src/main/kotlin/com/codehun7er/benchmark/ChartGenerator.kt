package com.codehun7er.benchmark

import org.knowm.xchart.BitmapEncoder
import org.knowm.xchart.CategoryChart
import org.knowm.xchart.CategoryChartBuilder
import org.knowm.xchart.XYChartBuilder
import java.io.File

object ChartGenerator {

    fun generateAll(results: List<BenchmarkResult>, outputDir: String) {
        File(outputDir).mkdirs()
        generateThroughputChart(results, outputDir)
        generateMigrationChart(results, outputDir)
        generateVnodesUniformityChart(results, outputDir)
        generateLatencyChart(results, outputDir)
    }

    private fun generateThroughputChart(results: List<BenchmarkResult>, dir: String) {
        val partA = results.filter { it.label.startsWith("A-") }
        if (partA.isEmpty()) return

        val chart: CategoryChart = CategoryChartBuilder()
            .width(800).height(600)
            .title("Throughput by Strategy")
            .xAxisTitle("Strategy")
            .yAxisTitle("ops/sec")
            .build()

        val writeHeavy = partA.filter { it.putRatio >= 0.5 }
        val readHeavy = partA.filter { it.putRatio < 0.5 }

        if (writeHeavy.isNotEmpty()) {
            chart.addSeries("write-heavy (0.8)",
                writeHeavy.map { it.strategy },
                writeHeavy.map { it.throughputOpsPerSec })
        }
        if (readHeavy.isNotEmpty()) {
            chart.addSeries("read-heavy (0.2)",
                readHeavy.map { it.strategy },
                readHeavy.map { it.throughputOpsPerSec })
        }

        BitmapEncoder.saveBitmap(chart, "$dir/throughput_by_strategy", BitmapEncoder.BitmapFormat.PNG)
    }

    private fun generateMigrationChart(results: List<BenchmarkResult>, dir: String) {
        val partB = results.filter { it.label.startsWith("B-") && it.total > 0 }
        if (partB.isEmpty()) return

        val addResults = partB.filter { it.label.startsWith("B-add-") }
        val removeResults = partB.filter { it.label.startsWith("B-remove-") }

        val chart: CategoryChart = CategoryChartBuilder()
            .width(800).height(600)
            .title("Migration: % Keys Moved")
            .xAxisTitle("Strategy")
            .yAxisTitle("% migrated")
            .build()

        if (addResults.isNotEmpty()) {
            chart.addSeries("add node",
                addResults.map { it.strategy },
                addResults.map { it.migrated * 100.0 / it.total })
        }
        if (removeResults.isNotEmpty()) {
            chart.addSeries("remove node",
                removeResults.map { it.strategy },
                removeResults.map { it.migrated * 100.0 / it.total })
        }

        BitmapEncoder.saveBitmap(chart, "$dir/migration_percentage", BitmapEncoder.BitmapFormat.PNG)
    }

    private fun generateVnodesUniformityChart(results: List<BenchmarkResult>, dir: String) {
        val partC = results.filter { it.label.startsWith("C-") }
        if (partC.isEmpty()) return

        val sorted = partC.sortedBy { it.vnodes }
        val chart = XYChartBuilder()
            .width(800).height(600)
            .title("Uniformity vs vnodes (max/avg)")
            .xAxisTitle("vnodes")
            .yAxisTitle("max/avg")
            .build()

        chart.addSeries("max/avg",
            sorted.map { it.vnodes },
            sorted.map { it.maxOverAvg })

        BitmapEncoder.saveBitmap(chart, "$dir/vnodes_uniformity", BitmapEncoder.BitmapFormat.PNG)
    }

    private fun generateLatencyChart(results: List<BenchmarkResult>, dir: String) {
        val partA = results.filter { it.label.startsWith("A-") }
        if (partA.isEmpty()) return

        val chart: CategoryChart = CategoryChartBuilder()
            .width(800).height(600)
            .title("Latency p95 by Strategy")
            .xAxisTitle("Strategy")
            .yAxisTitle("p95 (ms)")
            .build()

        val writeHeavy = partA.filter { it.putRatio >= 0.5 }
        val readHeavy = partA.filter { it.putRatio < 0.5 }

        if (writeHeavy.isNotEmpty()) {
            chart.addSeries("write-heavy",
                writeHeavy.map { it.strategy },
                writeHeavy.map { it.p95Ms })
        }
        if (readHeavy.isNotEmpty()) {
            chart.addSeries("read-heavy",
                readHeavy.map { it.strategy },
                readHeavy.map { it.p95Ms })
        }

        BitmapEncoder.saveBitmap(chart, "$dir/latency_p95", BitmapEncoder.BitmapFormat.PNG)
    }
}

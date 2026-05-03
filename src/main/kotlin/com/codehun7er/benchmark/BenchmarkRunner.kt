package com.codehun7er.benchmark

import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.protocol.*
import com.codehun7er.node.ShardNodeApplication
import com.codehun7er.router.RouterApplication
import java.util.UUID

private const val ROUTER_PORT = 18080
private const val BASE_NODE_PORT = 19001
private const val KEY_COUNT = 10000
private const val TOTAL_OPS = 50000
private const val THREADS = 16

fun main() {
    val runner = BenchmarkRunner()
    runner.runAll()
}

class BenchmarkRunner {
    private val tcpClient = TcpRequestClient(5000)
    private val routerEndpoint = NodeEndpoint("router", "127.0.0.1", ROUTER_PORT)
    private val workloadGenerator = WorkloadGenerator(routerEndpoint, tcpClient)

    fun runAll() {
        val results = mutableListOf<BenchmarkResult>()

        println("=== Part A: Throughput comparison (6 runs) ===")
        results.addAll(runPartA())

        println("=== Part B: Rebalance cost (3 runs) ===")
        results.addAll(runPartB())

        println("=== Part C: Vnodes uniformity (4 runs) ===")
        results.addAll(runPartC())

        CsvResultWriter.write(results, "benchmarks/results.csv")
        ChartGenerator.generateAll(results, "benchmarks")
        println("Done. Results: benchmarks/results.csv")
    }

    private fun runPartA(): List<BenchmarkResult> {
        val results = mutableListOf<BenchmarkResult>()
        val strategies = listOf("range", "hash_mod_n", "consistent_hashing")
        val putRatios = listOf(0.8, 0.2)

        for (strategy in strategies) {
            for (putRatio in putRatios) {
                val label = "A-${strategy}-put${(putRatio * 100).toInt()}"
                println("Running $label...")

                withCluster(5) { router ->
                    sendToRouter(Envelope(requestId = newId(), type = MessageType.SET_STRATEGY, strategy = strategy, force = true))
                    if (strategy == "range") {
                        sendToRouter(Envelope(requestId = newId(), type = MessageType.SET_RANGES, boundaries = listOf("key:02000", "key:04000", "key:06000", "key:08000")))
                    }
                    if (strategy == "consistent_hashing") {
                        sendToRouter(Envelope(requestId = newId(), type = MessageType.SET_VNODES, count = 150))
                    }

                    loadKeys(KEY_COUNT)

                    val scenario = BenchmarkScenario(
                        label = label, strategy = strategy, nodeCount = 5,
                        keyCount = KEY_COUNT, threads = THREADS,
                        totalOperations = TOTAL_OPS, putRatio = putRatio, vnodes = 150
                    )
                    val result = workloadGenerator.run(scenario)
                    results.add(result)
                    println("  throughput=${result.throughputOpsPerSec.toInt()} ops/s, p95=${result.p95Ms}ms")
                }
            }
        }
        return results
    }

    private fun runPartB(): List<BenchmarkResult> {
        val results = mutableListOf<BenchmarkResult>()
        val strategies = listOf("range", "hash_mod_n", "consistent_hashing")

        for (strategy in strategies) {
            val label = "B-add-$strategy"
            println("Running $label...")

            withCluster(4) { _ ->
                sendToRouter(Envelope(requestId = newId(), type = MessageType.SET_STRATEGY, strategy = strategy, force = true))
                if (strategy == "range") {
                    sendToRouter(Envelope(requestId = newId(), type = MessageType.SET_RANGES, boundaries = listOf("key:02500", "key:05000", "key:07500")))
                }
                if (strategy == "consistent_hashing") {
                    sendToRouter(Envelope(requestId = newId(), type = MessageType.SET_VNODES, count = 150))
                }

                loadKeys(KEY_COUNT)

                val extraNode = ShardNodeApplication("node-5", BASE_NODE_PORT + 4)
                try {
                    extraNode.start()
                    Thread.sleep(200)

                    if (strategy == "range") {
                        sendToRouter(Envelope(requestId = newId(), type = MessageType.ADD_NODE, nodeId = "node-5", host = "127.0.0.1", port = BASE_NODE_PORT + 4))
                        sendToRouter(Envelope(requestId = newId(), type = MessageType.SET_RANGES, boundaries = listOf("key:02000", "key:04000", "key:06000", "key:08000")))
                        val resp = sendToRouter(Envelope(requestId = newId(), type = MessageType.MIGRATE_DATA))
                        results.add(migrationResult(label, strategy, resp))
                    } else {
                        val addResp = sendToRouter(Envelope(requestId = newId(), type = MessageType.ADD_NODE, nodeId = "node-5", host = "127.0.0.1", port = BASE_NODE_PORT + 4))
                        if (strategy == "hash_mod_n") {
                            val resp = sendToRouter(Envelope(requestId = newId(), type = MessageType.MIGRATE_DATA))
                            results.add(migrationResult(label, strategy, resp))
                        } else {
                            results.add(migrationResult(label, strategy, addResp))
                        }
                    }
                } finally {
                    extraNode.stop()
                }
            }
        }

        for (strategy in listOf("hash_mod_n", "consistent_hashing")) {
            val label = "B-remove-$strategy"
            println("Running $label...")

            withCluster(5) { _ ->
                sendToRouter(Envelope(requestId = newId(), type = MessageType.SET_STRATEGY, strategy = strategy, force = true))
                if (strategy == "consistent_hashing") {
                    sendToRouter(Envelope(requestId = newId(), type = MessageType.SET_VNODES, count = 150))
                }

                loadKeys(KEY_COUNT)

                val removeResp = sendToRouter(Envelope(requestId = newId(), type = MessageType.REMOVE_NODE, nodeId = "node-5"))
                results.add(migrationResult(label, strategy, removeResp))
            }
        }

        return results
    }

    private fun migrationResult(label: String, strategy: String, resp: Envelope?): BenchmarkResult {
        val migrated = resp?.migrated ?: 0
        val total = resp?.total ?: 0
        val timeMs = resp?.migrationTimeMs ?: 0
        println("  migrated=$migrated/$total in ${timeMs}ms")
        return BenchmarkResult(
            label = label, strategy = strategy, nodeCount = 5, threads = 0,
            putRatio = 0.0, totalOps = 0, throughputOpsPerSec = 0.0,
            avgMs = 0.0, p50Ms = 0.0, p95Ms = 0.0, p99Ms = 0.0,
            migrated = migrated, total = total, migrationTimeMs = timeMs
        )
    }

    private fun runPartC(): List<BenchmarkResult> {
        val results = mutableListOf<BenchmarkResult>()
        val vnodeValues = listOf(1, 3, 50, 150)

        for (v in vnodeValues) {
            val label = "C-vnodes-$v"
            println("Running $label...")

            withCluster(5) { router ->
                sendToRouter(Envelope(requestId = newId(), type = MessageType.SET_STRATEGY, strategy = "consistent_hashing", force = true))
                sendToRouter(Envelope(requestId = newId(), type = MessageType.SET_VNODES, count = v))

                loadKeys(KEY_COUNT)

                val statsResp = sendToRouter(Envelope(requestId = newId(), type = MessageType.STATS))
                val stddevMean = statsResp?.stddevMean ?: 0.0
                val maxOverAvg = statsResp?.maxOverAvg ?: 0.0

                results.add(BenchmarkResult(
                    label = label, strategy = "consistent_hashing", nodeCount = 5,
                    threads = 0, putRatio = 0.0, totalOps = KEY_COUNT,
                    throughputOpsPerSec = 0.0, avgMs = 0.0, p50Ms = 0.0, p95Ms = 0.0, p99Ms = 0.0,
                    vnodes = v, stddevMean = stddevMean, maxOverAvg = maxOverAvg
                ))
                println("  V=$v stddev/mean=${"%.4f".format(stddevMean)} max/avg=${"%.4f".format(maxOverAvg)}")
            }
        }
        return results
    }

    private fun withCluster(nodeCount: Int, block: (RouterApplication) -> Unit) {
        val nodes = mutableListOf<ShardNodeApplication>()
        var router: RouterApplication? = null

        try {
            for (i in 1..nodeCount) {
                val node = ShardNodeApplication("node-$i", BASE_NODE_PORT + i - 1)
                node.start()
                nodes.add(node)
            }
            Thread.sleep(300)

            router = RouterApplication(ROUTER_PORT)
            router.start()
            Thread.sleep(300)

            for (i in 1..nodeCount) {
                sendToRouter(Envelope(
                    requestId = newId(),
                    type = MessageType.ADD_NODE,
                    nodeId = "node-$i",
                    host = "127.0.0.1",
                    port = BASE_NODE_PORT + i - 1
                ))
            }
            Thread.sleep(200)

            block(router)
        } finally {
            router?.stop()
            nodes.forEach { it.stop() }
            Thread.sleep(300)
        }
    }

    private fun loadKeys(count: Int) {
        for (i in 0 until count) {
            val key = "key:%05d".format(i)
            sendToRouter(Envelope(
                requestId = newId(),
                type = MessageType.CLIENT_PUT,
                key = key,
                value = "value-$i"
            ))
            if (i % 500 == 499) {
                Thread.sleep(500)
            }
        }
    }

    private fun sendToRouter(request: Envelope): Envelope? =
        tcpClient.sendRequest(routerEndpoint, request)

    private fun newId(): String = UUID.randomUUID().toString()
}

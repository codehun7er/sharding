package com.codehun7er.benchmark

import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.MessageType
import com.codehun7er.common.protocol.NodeEndpoint
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

class WorkloadGenerator(
    private val routerEndpoint: NodeEndpoint,
    private val tcpClient: TcpRequestClient
) {
    fun run(scenario: BenchmarkScenario): BenchmarkResult {
        val recorder = LatencyRecorder()
        val opsCounter = AtomicInteger(0)
        val executor = Executors.newFixedThreadPool(scenario.threads)

        val startTime = System.nanoTime()

        val futures = (1..scenario.threads).map {
            executor.submit {
                val localRandom = Random(Thread.currentThread().threadId())
                while (opsCounter.getAndIncrement() < scenario.totalOperations) {
                    val isPut = localRandom.nextDouble() < scenario.putRatio
                    val key = "key:%05d".format(localRandom.nextInt(scenario.keyCount))

                    val request = if (isPut) {
                        Envelope(
                            requestId = UUID.randomUUID().toString(),
                            type = MessageType.CLIENT_PUT,
                            key = key,
                            value = "val-${UUID.randomUUID().toString().take(8)}"
                        )
                    } else {
                        Envelope(
                            requestId = UUID.randomUUID().toString(),
                            type = MessageType.CLIENT_GET,
                            key = key
                        )
                    }

                    val opStart = System.nanoTime()
                    try {
                        tcpClient.sendRequest(routerEndpoint, request)
                    } catch (_: Exception) {}
                    recorder.recordNanos(System.nanoTime() - opStart)
                }
            }
        }

        futures.forEach { it.get() }
        executor.shutdown()
        executor.awaitTermination(1, TimeUnit.MINUTES)

        val elapsedSec = (System.nanoTime() - startTime) / 1_000_000_000.0
        val throughput = recorder.count() / elapsedSec

        return BenchmarkResult(
            label = scenario.label,
            strategy = scenario.strategy,
            nodeCount = scenario.nodeCount,
            threads = scenario.threads,
            putRatio = scenario.putRatio,
            totalOps = recorder.count(),
            throughputOpsPerSec = throughput,
            avgMs = recorder.averageMs(),
            p50Ms = recorder.percentileMs(50.0),
            p95Ms = recorder.percentileMs(95.0),
            p99Ms = recorder.percentileMs(99.0),
            vnodes = scenario.vnodes
        )
    }
}

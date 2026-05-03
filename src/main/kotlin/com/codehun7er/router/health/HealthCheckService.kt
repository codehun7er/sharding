package com.codehun7er.router.health

import com.codehun7er.router.state.ClusterState
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.logging.Level
import java.util.logging.Logger

class HealthCheckService(
    private val clusterState: ClusterState,
    private val intervalSeconds: Long = 5
) {
    private val logger = Logger.getLogger(HealthCheckService::class.java.name)
    private val scheduler = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "health-check").apply { isDaemon = true }
    }

    fun start() {
        scheduler.scheduleAtFixedRate(::checkAll, intervalSeconds, intervalSeconds, TimeUnit.SECONDS)
    }

    private fun checkAll() {
        for ((nodeId, endpoint) in clusterState.getAllNodeEndpoints()) {
            val reachable = try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(endpoint.host, endpoint.port), 2000)
                    true
                }
            } catch (e: Exception) {
                false
            }

            if (reachable) {
                if (!clusterState.isNodeAlive(nodeId)) {
                    logger.info("Node $nodeId is back online")
                }
                clusterState.markNodeAlive(nodeId)
            } else {
                if (clusterState.isNodeAlive(nodeId)) {
                    logger.warning("Node $nodeId is unreachable")
                }
                clusterState.markNodeDead(nodeId)
            }
        }
    }

    fun stop() {
        scheduler.shutdownNow()
    }
}

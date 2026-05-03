package com.codehun7er.router.handlers

import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.common.protocol.MessageType
import com.codehun7er.common.protocol.StatusCode
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.router.state.ClusterState
import java.util.UUID

class SetStrategyHandler(
    private val clusterState: ClusterState,
    private val tcpClient: TcpRequestClient
) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val strategyName = request.strategy
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing strategy")

        if (strategyName !in listOf("range", "hash_mod_n", "consistent_hashing")) {
            return Envelope.errorResponse(request.requestId, ErrorCode.INVALID_CONFIG, "Unknown strategy: $strategyName")
        }

        val force = request.force == true
        if (!force && hasData()) {
            return Envelope.errorResponse(
                request.requestId, ErrorCode.INVALID_CONFIG,
                "Cluster has data. Use --force to switch strategy (data will be lost)"
            )
        }

        if (force) {
            clearAllNodes()
        }

        clusterState.setStrategy(strategyName)
        return Envelope.okResponse(request.requestId)
    }

    private fun hasData(): Boolean {
        for ((nodeId, endpoint) in clusterState.getAllNodeEndpoints()) {
            if (!clusterState.isNodeAlive(nodeId)) continue

            try {
                val req = Envelope(requestId = UUID.randomUUID().toString(), type = MessageType.SHARD_GET_KEYS)
                val resp = tcpClient.sendRequest(endpoint, req)
                if (resp?.status == StatusCode.OK && !resp.keys.isNullOrEmpty()) {
                    return true
                }
            } catch (_: Exception) {}
        }

        return false
    }

    private fun clearAllNodes() {
        for ((nodeId, endpoint) in clusterState.getAllNodeEndpoints()) {
            if (!clusterState.isNodeAlive(nodeId)) continue
            try {
                val keys = getNodeKeys(endpoint) ?: continue
                for (key in keys) {
                    val req = Envelope(requestId = UUID.randomUUID().toString(), type = MessageType.SHARD_DELETE, key = key)
                    tcpClient.sendRequest(endpoint, req)
                }
            } catch (_: Exception) {}
        }
    }

    private fun getNodeKeys(endpoint: com.codehun7er.common.protocol.NodeEndpoint): List<String>? {
        val req = Envelope(requestId = UUID.randomUUID().toString(), type = MessageType.SHARD_GET_KEYS)
        val resp = tcpClient.sendRequest(endpoint, req)
        return if (resp?.status == StatusCode.OK) resp.keys else null
    }
}

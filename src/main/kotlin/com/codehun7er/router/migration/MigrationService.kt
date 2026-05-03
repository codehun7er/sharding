package com.codehun7er.router.migration

import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.MessageType
import com.codehun7er.common.protocol.NodeEndpoint
import com.codehun7er.common.protocol.StatusCode
import com.codehun7er.router.state.ClusterState
import java.util.UUID
import java.util.logging.Logger

data class MigrationResult(val migrated: Int, val total: Int, val timeMs: Long)

class MigrationService(
    private val clusterState: ClusterState,
    private val tcpClient: TcpRequestClient
) {
    private val logger = Logger.getLogger(MigrationService::class.java.name)

    fun fullRebalance(): MigrationResult {
        val start = System.currentTimeMillis()
        val keysPerNode = getAllKeysPerNode()
        val total = keysPerNode.values.sumOf { it.size }
        var migrated = 0

        for ((sourceNodeId, keys) in keysPerNode) {
            for (key in keys) {
                val targetNodeId = clusterState.strategy.getNodeForKey(key) ?: continue
                if (targetNodeId != sourceNodeId) {
                    if (moveKey(key, sourceNodeId, targetNodeId)) {
                        migrated++
                    }
                }
            }
        }

        val timeMs = System.currentTimeMillis() - start
        logger.info("Rebalance: migrated $migrated/$total keys in ${timeMs}ms")
        return MigrationResult(migrated, total, timeMs)
    }

    fun migrateForAddNode(addedNodeId: String): MigrationResult {
        val start = System.currentTimeMillis()
        val keysPerNode = getAllKeysPerNode()
        val total = keysPerNode.values.sumOf { it.size }
        var migrated = 0

        for ((sourceNodeId, keys) in keysPerNode) {
            if (sourceNodeId == addedNodeId) continue
            for (key in keys) {
                val targetNodeId = clusterState.strategy.getNodeForKey(key) ?: continue
                if (targetNodeId == addedNodeId) {
                    if (moveKey(key, sourceNodeId, targetNodeId)) {
                        migrated++
                    }
                }
            }
        }

        val timeMs = System.currentTimeMillis() - start
        logger.info("Add-node migration: migrated $migrated/$total keys in ${timeMs}ms")
        return MigrationResult(migrated, total, timeMs)
    }

    private fun getAllKeysPerNode(): Map<String, List<String>> {
        val result = mutableMapOf<String, List<String>>()

        for ((nodeId, endpoint) in clusterState.getAllNodeEndpoints()) {
            if (!clusterState.isNodeAlive(nodeId)) continue

            try {
                val request = Envelope(requestId = UUID.randomUUID().toString(), type = MessageType.SHARD_GET_KEYS)
                val response = tcpClient.sendRequest(endpoint, request)
                if (response?.status == StatusCode.OK && response.keys != null) {
                    result[nodeId] = response.keys!!
                }
            } catch (e: Exception) {
                logger.warning("Failed to get keys from $nodeId: ${e.message}")
            }
        }

        return result
    }

    fun getKeysFromNode(nodeId: String): List<String> = getKeysForNode(nodeId)

    fun migrateKeysFromEndpoint(sourceEndpoint: NodeEndpoint, keys: List<String>): MigrationResult {
        val start = System.currentTimeMillis()
        val total = keys.size
        var migrated = 0

        for (key in keys) {
            val targetNodeId = clusterState.strategy.getNodeForKey(key) ?: continue
            val targetEndpoint = clusterState.getNodeEndpoint(targetNodeId) ?: continue
            if (moveKeyBetweenEndpoints(key, sourceEndpoint, targetEndpoint)) {
                migrated++
            }
        }

        val timeMs = System.currentTimeMillis() - start
        logger.info("Endpoint migration: migrated $migrated/$total keys in ${timeMs}ms")
        return MigrationResult(migrated, total, timeMs)
    }

    private fun moveKeyBetweenEndpoints(key: String, from: NodeEndpoint, to: NodeEndpoint): Boolean {
        try {
            val getResp = tcpClient.sendRequest(from, Envelope(
                requestId = UUID.randomUUID().toString(), type = MessageType.SHARD_GET, key = key
            ))
            if (getResp?.status != StatusCode.OK || getResp.value == null) return false

            val putResp = tcpClient.sendRequest(to, Envelope(
                requestId = UUID.randomUUID().toString(), type = MessageType.SHARD_PUT, key = key, value = getResp.value
            ))
            if (putResp?.status != StatusCode.OK) return false

            tcpClient.sendRequest(from, Envelope(
                requestId = UUID.randomUUID().toString(), type = MessageType.SHARD_DELETE, key = key
            ))
            return true
        } catch (e: Exception) {
            logger.warning("Failed to move key '$key': ${e.message}")
            return false
        }
    }

    private fun getKeysForNode(nodeId: String): List<String> {
        val endpoint = clusterState.getNodeEndpoint(nodeId) ?: return emptyList()
        return try {
            val request = Envelope(requestId = UUID.randomUUID().toString(), type = MessageType.SHARD_GET_KEYS)
            val response = tcpClient.sendRequest(endpoint, request)
            if (response?.status == StatusCode.OK) response.keys ?: emptyList() else emptyList()
        } catch (e: Exception) {
            logger.warning("Failed to get keys from $nodeId: ${e.message}")
            emptyList()
        }
    }

    private fun moveKey(key: String, fromNodeId: String, toNodeId: String): Boolean {
        val fromEndpoint = clusterState.getNodeEndpoint(fromNodeId) ?: return false
        val toEndpoint = clusterState.getNodeEndpoint(toNodeId) ?: return false
        return moveKeyBetweenEndpoints(key, fromEndpoint, toEndpoint)
    }
}

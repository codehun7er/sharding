package com.codehun7er.router.handlers

import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.router.migration.MigrationService
import com.codehun7er.router.state.ClusterState
import com.codehun7er.router.strategy.ConsistentHashingStrategy
import com.codehun7er.router.strategy.HashModNStrategy

class RemoveNodeHandler(
    private val clusterState: ClusterState,
    private val migrationService: MigrationService
) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val nodeId = request.nodeId
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing nodeId")

        val endpoint = clusterState.getNodeEndpoint(nodeId)
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Unknown node: $nodeId")

        val strategy = clusterState.strategy

        when (strategy) {
            is ConsistentHashingStrategy -> {
                val keys = migrationService.getKeysFromNode(nodeId)
                clusterState.removeNode(nodeId)

                val result = migrationService.migrateKeysFromEndpoint(endpoint, keys)

                return Envelope.okResponse(request.requestId).copy(
                    migrated = result.migrated,
                    total = result.total,
                    migrationTimeMs = result.timeMs
                )
            }
            is HashModNStrategy -> {
                val keys = migrationService.getKeysFromNode(nodeId)
                clusterState.removeNode(nodeId)

                val rebalanceResult = migrationService.fullRebalance()
                val removeResult = migrationService.migrateKeysFromEndpoint(endpoint, keys)
                val totalMigrated = rebalanceResult.migrated + removeResult.migrated
                val totalKeys = rebalanceResult.total + removeResult.total
                val totalTime = rebalanceResult.timeMs + removeResult.timeMs

                return Envelope.okResponse(request.requestId).copy(
                    migrated = totalMigrated,
                    total = totalKeys,
                    migrationTimeMs = totalTime
                )
            }
            else -> {
                clusterState.removeNode(nodeId)
                return Envelope.okResponse(request.requestId)
            }
        }
    }
}

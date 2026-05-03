package com.codehun7er.router.handlers

import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.router.migration.MigrationService
import com.codehun7er.router.state.ClusterState
import com.codehun7er.router.strategy.ConsistentHashingStrategy

class AddNodeHandler(
    private val clusterState: ClusterState,
    private val migrationService: MigrationService
) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val nodeId = request.nodeId
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing nodeId")

        val host = request.host
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing host")

        val port = request.port
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing port")

        val strategy = clusterState.strategy

        if (strategy is ConsistentHashingStrategy) {
            clusterState.addNode(nodeId, host, port)
            val result = migrationService.migrateForAddNode(nodeId)
            return Envelope.okResponse(request.requestId).copy(
                migrated = result.migrated,
                total = result.total,
                migrationTimeMs = result.timeMs
            )
        }

        clusterState.addNode(nodeId, host, port)
        return Envelope.okResponse(request.requestId)
    }
}

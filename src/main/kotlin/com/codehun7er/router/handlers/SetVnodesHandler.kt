package com.codehun7er.router.handlers

import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.router.migration.MigrationService
import com.codehun7er.router.state.ClusterState
import com.codehun7er.router.strategy.ConsistentHashingStrategy

class SetVnodesHandler(
    private val clusterState: ClusterState,
    private val migrationService: MigrationService
) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val strategy = clusterState.strategy
        if (strategy !is ConsistentHashingStrategy) {
            return Envelope.errorResponse(request.requestId, ErrorCode.INVALID_CONFIG, "Current strategy is not consistent_hashing")
        }

        val count = request.count
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing count")

        if (count < 1) {
            return Envelope.errorResponse(request.requestId, ErrorCode.INVALID_CONFIG, "vnodes must be >= 1")
        }

        strategy.setVnodes(count)
        val result = migrationService.fullRebalance()
        return Envelope.okResponse(request.requestId).copy(
            migrated = result.migrated,
            total = result.total,
            migrationTimeMs = result.timeMs
        )
    }
}

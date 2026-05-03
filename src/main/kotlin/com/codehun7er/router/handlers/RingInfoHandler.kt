package com.codehun7er.router.handlers

import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.router.state.ClusterState
import com.codehun7er.router.strategy.ConsistentHashingStrategy

class RingInfoHandler(private val clusterState: ClusterState) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val strategy = clusterState.strategy

        if (strategy !is ConsistentHashingStrategy) {
            return Envelope.errorResponse(
                request.requestId, ErrorCode.INVALID_CONFIG,
                "ringInfo is only available for consistent_hashing"
            )
        }

        return Envelope.okResponse(request.requestId).copy(
            ringPositions = strategy.getRingPositions()
        )
    }
}

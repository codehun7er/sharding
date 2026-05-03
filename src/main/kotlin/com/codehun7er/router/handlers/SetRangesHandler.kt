package com.codehun7er.router.handlers

import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.router.state.ClusterState
import com.codehun7er.router.strategy.RangeBasedStrategy

class SetRangesHandler(private val clusterState: ClusterState) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val strategy = clusterState.strategy
        if (strategy !is RangeBasedStrategy) {
            return Envelope.errorResponse(request.requestId, ErrorCode.INVALID_CONFIG, "Current strategy is not range-based")
        }

        val boundaries = request.boundaries
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing boundaries")

        return try {
            strategy.setRanges(boundaries)
            Envelope.okResponse(request.requestId)
        } catch (e: IllegalArgumentException) {
            Envelope.errorResponse(request.requestId, ErrorCode.INVALID_CONFIG, e.message ?: "Invalid config")
        }
    }
}

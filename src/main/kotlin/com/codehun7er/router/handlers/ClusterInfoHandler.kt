package com.codehun7er.router.handlers

import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.router.state.ClusterState
import com.codehun7er.router.strategy.ConsistentHashingStrategy

class ClusterInfoHandler(private val clusterState: ClusterState) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val nodes = clusterState.getAllNodeEndpoints().values.toList()
        val strategy = clusterState.strategy
        val response = Envelope.okResponse(request.requestId).copy(
            nodes = nodes,
            currentStrategy = strategy.strategyName,
            vnodeCount = if (strategy is ConsistentHashingStrategy) strategy.vnodes else null
        )

        return response
    }
}

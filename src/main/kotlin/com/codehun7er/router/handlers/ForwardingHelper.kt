package com.codehun7er.router.handlers

import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.router.state.ClusterState
import java.util.UUID

fun forwardToShard(
    key: String,
    requestId: String?,
    shardRequest: Envelope,
    clusterState: ClusterState,
    tcpClient: TcpRequestClient
): Envelope {
    val nodeId = clusterState.strategy.getNodeForKey(key)
        ?: return Envelope.errorResponse(requestId, ErrorCode.NO_AVAILABLE_NODES, "No node for key")

    if (!clusterState.isNodeAlive(nodeId)) {
        return Envelope.errorResponse(requestId, ErrorCode.NODE_UNAVAILABLE, "Node $nodeId is unavailable")
    }

    val endpoint = clusterState.getNodeEndpoint(nodeId)
        ?: return Envelope.errorResponse(requestId, ErrorCode.NODE_UNAVAILABLE, "Node $nodeId not found")

    return try {
        val response = tcpClient.sendRequest(endpoint, shardRequest)
        response?.copy(requestId = requestId)
            ?: Envelope.errorResponse(requestId, ErrorCode.NODE_UNAVAILABLE, "No response from $nodeId")
    } catch (e: Exception) {
        clusterState.markNodeDead(nodeId)
        Envelope.errorResponse(requestId, ErrorCode.NODE_UNAVAILABLE, "Node $nodeId: ${e.message}")
    }
}

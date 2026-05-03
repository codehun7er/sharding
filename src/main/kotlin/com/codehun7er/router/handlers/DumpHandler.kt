package com.codehun7er.router.handlers

import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.common.protocol.MessageType
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.router.state.ClusterState
import java.util.UUID

class DumpHandler(
    private val clusterState: ClusterState,
    private val tcpClient: TcpRequestClient
) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val nodeId = request.nodeId
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing nodeId")

        val endpoint = clusterState.getNodeEndpoint(nodeId)
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Unknown node: $nodeId")

        if (!clusterState.isNodeAlive(nodeId)) {
            return Envelope.errorResponse(request.requestId, ErrorCode.NODE_UNAVAILABLE, "Node $nodeId is unavailable")
        }

        return try {
            val shardRequest = Envelope(requestId = UUID.randomUUID().toString(), type = MessageType.SHARD_DUMP)
            val response = tcpClient.sendRequest(endpoint, shardRequest)
            response?.copy(requestId = request.requestId)
                ?: Envelope.errorResponse(request.requestId, ErrorCode.NODE_UNAVAILABLE, "No response from $nodeId")
        } catch (e: Exception) {
            Envelope.errorResponse(request.requestId, ErrorCode.NODE_UNAVAILABLE, "Node $nodeId: ${e.message}")
        }
    }
}

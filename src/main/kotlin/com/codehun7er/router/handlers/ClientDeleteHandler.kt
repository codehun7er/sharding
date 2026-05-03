package com.codehun7er.router.handlers

import com.codehun7er.common.net.MessageHandler
import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.common.protocol.MessageType
import com.codehun7er.router.state.ClusterState
import java.util.UUID

class ClientDeleteHandler(
    private val clusterState: ClusterState,
    private val tcpClient: TcpRequestClient
) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val key = request.key
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing key")

        val shardRequest = Envelope(
            requestId = UUID.randomUUID().toString(),
            type = MessageType.SHARD_DELETE,
            key = key
        )

        return forwardToShard(key, request.requestId, shardRequest, clusterState, tcpClient)
    }
}

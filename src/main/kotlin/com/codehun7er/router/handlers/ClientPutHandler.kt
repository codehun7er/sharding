package com.codehun7er.router.handlers

import com.codehun7er.common.net.MessageHandler
import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.common.protocol.MessageType
import com.codehun7er.router.state.ClusterState
import java.util.UUID

class ClientPutHandler(
    private val clusterState: ClusterState,
    private val tcpClient: TcpRequestClient
) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val key = request.key
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing key")

        val value = request.value
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing value")

        val shardRequest = Envelope(
            requestId = UUID.randomUUID().toString(),
            type = MessageType.SHARD_PUT,
            key = key,
            value = value
        )

        return forwardToShard(key, request.requestId, shardRequest, clusterState, tcpClient)
    }
}

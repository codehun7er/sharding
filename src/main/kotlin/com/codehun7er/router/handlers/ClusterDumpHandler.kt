package com.codehun7er.router.handlers

import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.MessageType
import com.codehun7er.common.protocol.StatusCode
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.router.state.ClusterState
import java.util.UUID

class ClusterDumpHandler(
    private val clusterState: ClusterState,
    private val tcpClient: TcpRequestClient
) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val nodeDumps = LinkedHashMap<String, Map<String, String>>()

        for ((nodeId, endpoint) in clusterState.getAllNodeEndpoints()) {
            if (!clusterState.isNodeAlive(nodeId)) {
                nodeDumps[nodeId] = mapOf("__status" to "UNREACHABLE")
                continue
            }

            try {
                val shardRequest = Envelope(requestId = UUID.randomUUID().toString(), type = MessageType.SHARD_DUMP)
                val response = tcpClient.sendRequest(endpoint, shardRequest)

                if (response?.status == StatusCode.OK && response.dumpData != null) {
                    nodeDumps[nodeId] = response.dumpData!!
                } else {
                    nodeDumps[nodeId] = mapOf("__status" to "ERROR")
                }
            } catch (e: Exception) {
                nodeDumps[nodeId] = mapOf("__status" to "UNREACHABLE")
            }
        }

        return Envelope.okResponse(request.requestId).copy(nodeDumps = nodeDumps)
    }
}

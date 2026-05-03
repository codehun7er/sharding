package com.codehun7er.router.handlers

import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.MessageType
import com.codehun7er.common.protocol.StatusCode
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.router.state.ClusterState
import java.util.UUID
import kotlin.math.sqrt

class StatsHandler(
    private val clusterState: ClusterState,
    private val tcpClient: TcpRequestClient
) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val keyCountByNode = LinkedHashMap<String, Int>()

        for ((nodeId, endpoint) in clusterState.getAllNodeEndpoints()) {
            if (!clusterState.isNodeAlive(nodeId)) {
                keyCountByNode[nodeId] = 0
                continue
            }

            try {
                val req = Envelope(requestId = UUID.randomUUID().toString(), type = MessageType.SHARD_GET_KEYS)
                val resp = tcpClient.sendRequest(endpoint, req)
                keyCountByNode[nodeId] = if (resp?.status == StatusCode.OK) resp.keys?.size ?: 0 else 0
            } catch (e: Exception) {
                keyCountByNode[nodeId] = 0
            }
        }

        val counts = keyCountByNode.values.map { it.toDouble() }
        val mean = if (counts.isNotEmpty()) counts.average() else 0.0
        val stddev = if (counts.size > 1) {
            sqrt(counts.map { (it - mean) * (it - mean) }.average())
        } else 0.0
        val maxOverAvg = if (mean > 0) (counts.maxOrNull() ?: 0.0) / mean else 0.0
        val stddevMean = if (mean > 0) stddev / mean else 0.0

        return Envelope.okResponse(request.requestId).copy(
            nodeKeyCount = keyCountByNode,
            stddevMean = stddevMean,
            maxOverAvg = maxOverAvg
        )
    }
}

package com.codehun7er.common.net

import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.NodeEndpoint
import java.net.InetSocketAddress
import java.net.Socket

class TcpRequestClient(private val socketTimeoutMs: Int = 5000) {

    fun sendRequest(target: NodeEndpoint, request: Envelope): Envelope? {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(target.host, target.port), socketTimeoutMs)
            socket.soTimeout = socketTimeoutMs
            val connection = JsonLineConnection(socket)
            connection.writeEnvelope(request)
            return connection.readEnvelope()
        }
    }
}

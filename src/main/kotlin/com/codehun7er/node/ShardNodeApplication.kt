package com.codehun7er.node

import com.codehun7er.common.net.MessageDispatcher
import com.codehun7er.common.net.TcpServer
import com.codehun7er.common.protocol.MessageType
import com.codehun7er.node.handlers.*
import com.codehun7er.node.storage.KeyValueStore

class ShardNodeApplication(private val nodeId: String, port: Int) {
    private val store = KeyValueStore()
    private val server: TcpServer

    init {
        val dispatcher = MessageDispatcher()
        dispatcher.registerHandler(MessageType.SHARD_PUT, ShardPutHandler(store))
        dispatcher.registerHandler(MessageType.SHARD_GET, ShardGetHandler(store))
        dispatcher.registerHandler(MessageType.SHARD_DELETE, ShardDeleteHandler(store))
        dispatcher.registerHandler(MessageType.SHARD_GET_KEYS, ShardGetKeysHandler(store))
        dispatcher.registerHandler(MessageType.SHARD_DUMP, ShardDumpHandler(store))

        server = TcpServer(port, dispatcher, "ShardNode-$nodeId")
    }

    fun start() {
        server.start()
    }

    fun stop() {
        server.stop()
    }
}

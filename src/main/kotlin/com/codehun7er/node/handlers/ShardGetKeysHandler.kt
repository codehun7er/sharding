package com.codehun7er.node.handlers

import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.node.storage.KeyValueStore

class ShardGetKeysHandler(private val store: KeyValueStore) : MessageHandler {
    override fun handle(request: Envelope): Envelope =
        Envelope.keysResponse(request.requestId, store.getKeys().toList())
}

package com.codehun7er.node.handlers

import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.node.storage.KeyValueStore

class ShardPutHandler(private val store: KeyValueStore) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val key = request.key
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing key")

        val value = request.value
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing value")

        store.put(key, value)
        return Envelope.okResponse(request.requestId)
    }
}

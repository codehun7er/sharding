package com.codehun7er.node.handlers

import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.node.storage.KeyValueStore

class ShardGetHandler(private val store: KeyValueStore) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val key = request.key
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing key")

        val value = store.get(key)
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.KEY_NOT_FOUND, "Key not found: $key")

        return Envelope.valueResponse(request.requestId, value)
    }
}

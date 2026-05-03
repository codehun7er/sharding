package com.codehun7er.common.net

import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.protocol.ErrorCode
import com.codehun7er.common.protocol.MessageType
import java.util.EnumMap

class MessageDispatcher {
    private val handlers = EnumMap<MessageType, MessageHandler>(MessageType::class.java)

    fun registerHandler(type: MessageType, handler: MessageHandler) {
        handlers[type] = handler
    }

    fun dispatch(request: Envelope?): Envelope {
        if (request == null) {
            return Envelope.errorResponse(null, ErrorCode.BAD_REQUEST, "Empty request")
        }

        if (request.type == null) {
            return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Missing request type")
        }

        val handler = handlers[request.type]
            ?: return Envelope.errorResponse(request.requestId, ErrorCode.BAD_REQUEST, "Unsupported type: ${request.type}")

        return handler.handle(request)
    }
}

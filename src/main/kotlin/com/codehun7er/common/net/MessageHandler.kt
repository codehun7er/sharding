package com.codehun7er.common.net

import com.codehun7er.common.protocol.Envelope

fun interface MessageHandler {
    fun handle(request: Envelope): Envelope
}

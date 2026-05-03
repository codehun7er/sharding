package com.codehun7er.common.net

import com.codehun7er.common.json.ObjectMapperFactory
import com.codehun7er.common.protocol.Envelope
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Socket
import java.nio.charset.StandardCharsets

class JsonLineConnection(private val socket: Socket) {
    private val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
    private val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))
    private val mapper = ObjectMapperFactory.objectMapper

    fun readEnvelope(): Envelope? {
        val line = reader.readLine() ?: return null
        if (line.isBlank()) return null
        return mapper.readValue(line, Envelope::class.java)
    }

    fun writeEnvelope(envelope: Envelope) {
        writer.write(mapper.writeValueAsString(envelope))
        writer.write("\n")
        writer.flush()
    }

    fun close() {
        runCatching { socket.close() }
    }
}

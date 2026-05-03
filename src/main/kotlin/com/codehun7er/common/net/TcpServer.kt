package com.codehun7er.common.net

import java.io.IOException
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.logging.Level
import java.util.logging.Logger

class TcpServer(
    private val port: Int,
    private val dispatcher: MessageDispatcher,
    private val name: String = "TcpServer"
) {
    private val logger = Logger.getLogger(name)
    private val executor = Executors.newCachedThreadPool()
    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null

    fun start() {
        serverSocket = ServerSocket(port)
        running.set(true)
        executor.submit { acceptLoop() }
        logger.info("$name started on port $port")
    }

    private fun acceptLoop() {
        while (running.get()) {
            try {
                val socket = serverSocket!!.accept()
                executor.submit { handleSocket(socket) }
            } catch (e: IOException) {
                if (running.get()) {
                    logger.log(Level.WARNING, "Accept failed", e)
                }
            }
        }
    }

    private fun handleSocket(socket: Socket) {
        try {
            socket.use {
                val connection = JsonLineConnection(it)
                val request = connection.readEnvelope()
                val response = dispatcher.dispatch(request)
                connection.writeEnvelope(response)
            }
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Connection handling failed", e)
        }
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        executor.shutdownNow()
    }
}

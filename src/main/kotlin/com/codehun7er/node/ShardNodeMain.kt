package com.codehun7er.node

import com.codehun7er.common.parseArgs

fun main(args: Array<String>) {
    val argsMap = parseArgs(args)
    val nodeId = argsMap["nodeId"] ?: error("--nodeId is required")
    val host = argsMap["host"] ?: error("--host is required")
    val port = argsMap["port"]?.toInt() ?: error("--port is required")

    val app = ShardNodeApplication(nodeId, port)

    Runtime.getRuntime().addShutdownHook(Thread { app.stop() })
    app.start()

    println("ShardNode $nodeId started on $host:$port")
    
    Thread.currentThread().join()
}

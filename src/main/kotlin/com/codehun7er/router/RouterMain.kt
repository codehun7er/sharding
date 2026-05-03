package com.codehun7er.router

import com.codehun7er.common.parseArgs

fun main(args: Array<String>) {
    val argsMap = parseArgs(args)
    val port = argsMap["port"]?.toInt() ?: error("--port is required")

    val app = RouterApplication(port)

    Runtime.getRuntime().addShutdownHook(Thread { app.stop() })
    app.start()

    println("Router started on port $port")

    Thread.currentThread().join()
}

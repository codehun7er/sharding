package com.codehun7er.cli

import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.parseArgs
import com.codehun7er.common.protocol.NodeEndpoint
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

fun main(args: Array<String>) {
    val argsMap = parseArgs(args)
    val routerHost = argsMap["host"] ?: "127.0.0.1"
    val routerPort = argsMap["port"]?.toInt() ?: 8080

    val tcpClient = TcpRequestClient(5000)
    val routerEndpoint = NodeEndpoint("router", routerHost, routerPort)
    val parser = CommandParser()
    val executor = CommandExecutor(tcpClient, routerEndpoint)

    val reader = BufferedReader(InputStreamReader(System.`in`, StandardCharsets.UTF_8))
    print("> ")
    System.out.flush()

    while (true) {
        val line = reader.readLine() ?: break
        val command = parser.parseLine(line)
        val output = executor.execute(command)
        if (output == "exit") break
        if (output.isNotBlank()) println(output)
        print("> ")
        System.out.flush()
    }
}

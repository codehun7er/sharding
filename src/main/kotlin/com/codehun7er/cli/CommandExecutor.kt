package com.codehun7er.cli

import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.protocol.*
import java.util.UUID

class CommandExecutor(
    private val tcpClient: TcpRequestClient,
    private val routerEndpoint: NodeEndpoint
) {
    fun execute(command: ParsedCommand): String {
        if (command.isEmpty) return ""

        return try {
            when (command.commandName) {
                "help" -> helpMessage()
                "addNode" -> handleAddNode(command)
                "removeNode" -> handleRemoveNode(command)
                "listNodes" -> handleListNodes()
                "setStrategy" -> handleSetStrategy(command)
                "setRanges" -> handleSetRanges(command)
                "setVnodes" -> handleSetVnodes(command)
                "migrateData" -> handleMigrateData()
                "put" -> handlePut(command)
                "get" -> handleGet(command)
                "delete" -> handleDelete(command)
                "dump" -> handleDump(command)
                "clusterDump" -> handleClusterDump()
                "stats" -> handleStats()
                "ringInfo" -> handleRingInfo()
                "loadKeys" -> handleLoadKeys(command)
                "exit", "quit" -> "exit"
                else -> "Unknown command. Type 'help' for available commands."
            }
        } catch (e: Exception) {
            "ERROR: ${e.message}"
        }
    }

    private fun helpMessage(): String = listOf(
        "Commands:",
        "  addNode <nodeId> <host> <port>",
        "  removeNode <nodeId>",
        "  listNodes",
        "  setStrategy range|hash_mod_n|consistent_hashing [--force]",
        "  setRanges <boundary1> <boundary2> ...",
        "  setVnodes <count>",
        "  migrateData",
        "  put <key> <value>",
        "  get <key>",
        "  delete <key>",
        "  dump --target <nodeId>",
        "  clusterDump",
        "  stats",
        "  ringInfo",
        "  loadKeys <count> [prefix]",
        "  exit"
    ).joinToString(System.lineSeparator())

    private fun handleAddNode(cmd: ParsedCommand): String {
        requireArgs(cmd, 3)
        val response = sendToRouter(Envelope(
            requestId = newId(),
            type = MessageType.ADD_NODE,
            nodeId = cmd.positionalArgs[0],
            host = cmd.positionalArgs[1],
            port = cmd.positionalArgs[2].toInt()
        ))
        return formatMigrationResponse(response)
    }

    private fun handleRemoveNode(cmd: ParsedCommand): String {
        requireArgs(cmd, 1)
        val response = sendToRouter(Envelope(
            requestId = newId(),
            type = MessageType.REMOVE_NODE,
            nodeId = cmd.positionalArgs[0]
        ))
        return formatMigrationResponse(response)
    }

    private fun handleListNodes(): String {
        val response = sendToRouter(Envelope(requestId = newId(), type = MessageType.CLUSTER_INFO))
        if (response?.status != StatusCode.OK) return formatResponse(response)

        val lines = mutableListOf<String>()
        lines.add("Strategy: ${response.currentStrategy}")
        if (response.vnodeCount != null) {
            lines.add("Vnodes: ${response.vnodeCount}")
        }
        val nodes = response.nodes
        if (nodes.isNullOrEmpty()) {
            lines.add("No nodes")
        } else {
            for (node in nodes) {
                lines.add("  ${node.nodeId} ${node.host}:${node.port}")
            }
        }
        return lines.joinToString(System.lineSeparator())
    }

    private fun handleSetStrategy(cmd: ParsedCommand): String {
        requireArgs(cmd, 1)
        val response = sendToRouter(Envelope(
            requestId = newId(),
            type = MessageType.SET_STRATEGY,
            strategy = cmd.positionalArgs[0],
            force = if (cmd.options.containsKey("force")) true else null
        ))
        return formatResponse(response)
    }

    private fun handleSetRanges(cmd: ParsedCommand): String {
        requireArgs(cmd, 1)
        val response = sendToRouter(Envelope(
            requestId = newId(),
            type = MessageType.SET_RANGES,
            boundaries = cmd.positionalArgs
        ))
        return formatResponse(response)
    }

    private fun handleSetVnodes(cmd: ParsedCommand): String {
        requireArgs(cmd, 1)
        val response = sendToRouter(Envelope(
            requestId = newId(),
            type = MessageType.SET_VNODES,
            count = cmd.positionalArgs[0].toInt()
        ))
        return formatMigrationResponse(response)
    }

    private fun handleMigrateData(): String {
        val response = sendToRouter(Envelope(requestId = newId(), type = MessageType.MIGRATE_DATA))
        return formatMigrationResponse(response)
    }

    private fun handlePut(cmd: ParsedCommand): String {
        requireArgs(cmd, 2)
        val response = sendToRouter(Envelope(
            requestId = newId(),
            type = MessageType.CLIENT_PUT,
            key = cmd.positionalArgs[0],
            value = cmd.positionalArgs[1]
        ))
        return formatResponse(response)
    }

    private fun handleGet(cmd: ParsedCommand): String {
        requireArgs(cmd, 1)
        val response = sendToRouter(Envelope(
            requestId = newId(),
            type = MessageType.CLIENT_GET,
            key = cmd.positionalArgs[0]
        ))
        if (response?.status == StatusCode.OK) {
            return "OK value=${response.value}"
        }
        return formatResponse(response)
    }

    private fun handleDelete(cmd: ParsedCommand): String {
        requireArgs(cmd, 1)
        val response = sendToRouter(Envelope(
            requestId = newId(),
            type = MessageType.CLIENT_DELETE,
            key = cmd.positionalArgs[0]
        ))
        return formatResponse(response)
    }

    private fun handleDump(cmd: ParsedCommand): String {
        val nodeId = cmd.options["target"]
            ?: return "ERROR: use --target <nodeId>"

        val response = sendToRouter(Envelope(
            requestId = newId(),
            type = MessageType.DUMP,
            nodeId = nodeId
        ))
        if (response?.status == StatusCode.OK && response.dumpData != null) {
            val lines = mutableListOf("--- $nodeId (${response.dumpData!!.size} keys) ---")
            for ((k, v) in response.dumpData!!) {
                lines.add("  $k = $v")
            }
            return lines.joinToString(System.lineSeparator())
        }
        return formatResponse(response)
    }

    private fun handleClusterDump(): String {
        val response = sendToRouter(Envelope(requestId = newId(), type = MessageType.CLUSTER_DUMP))
        if (response?.status != StatusCode.OK || response.nodeDumps == null) {
            return formatResponse(response)
        }

        val lines = mutableListOf<String>()
        for ((nodeId, data) in response.nodeDumps!!) {
            if (data.containsKey("__status")) {
                lines.add("--- $nodeId --- ${data["__status"]}")
            } else {
                lines.add("--- $nodeId (${data.size} keys) ---")
                for ((k, v) in data) {
                    lines.add("  $k = $v")
                }
            }
        }
        return lines.joinToString(System.lineSeparator())
    }

    private fun handleStats(): String {
        val response = sendToRouter(Envelope(requestId = newId(), type = MessageType.STATS))
        if (response?.status != StatusCode.OK) return formatResponse(response)

        val lines = mutableListOf<String>()
        val keyCount = response.nodeKeyCount ?: emptyMap()
        val total = keyCount.values.sum()
        lines.add("Total keys: $total")
        for ((nodeId, count) in keyCount) {
            lines.add("  $nodeId: $count keys")
        }
        lines.add("stddev/mean: ${"%.4f".format(response.stddevMean ?: 0.0)}")
        lines.add("max/avg: ${"%.4f".format(response.maxOverAvg ?: 0.0)}")
        return lines.joinToString(System.lineSeparator())
    }

    private fun handleRingInfo(): String {
        val response = sendToRouter(Envelope(requestId = newId(), type = MessageType.RING_INFO))
        if (response?.status != StatusCode.OK) return formatResponse(response)

        val lines = mutableListOf<String>()
        val positions = response.ringPositions ?: emptyMap()
        for ((nodeId, posList) in positions) {
            lines.add("$nodeId: ${posList.joinToString(", ")}")
        }
        return lines.joinToString(System.lineSeparator())
    }

    private fun handleLoadKeys(cmd: ParsedCommand): String {
        requireArgs(cmd, 1)
        val count = cmd.positionalArgs[0].toInt()
        val prefix = if (cmd.positionalArgs.size >= 2) cmd.positionalArgs[1] else "key"
        var success = 0
        var failed = 0

        for (i in 1..count) {
            val key = "$prefix:%05d".format(i)
            val response = sendToRouter(Envelope(
                requestId = newId(),
                type = MessageType.CLIENT_PUT,
                key = key,
                value = "value-$i"
            ))
            if (response?.status == StatusCode.OK) success++ else failed++
        }

        return "Loaded $success keys, failed $failed"
    }

    private fun sendToRouter(request: Envelope): Envelope? =
        tcpClient.sendRequest(routerEndpoint, request)

    private fun formatResponse(response: Envelope?): String {
        if (response == null) return "ERROR: no response from router"
        if (response.status == StatusCode.OK) return "OK"
        return "ERROR ${response.errorCode ?: ""} ${response.errorMessage ?: ""}"
    }

    private fun formatMigrationResponse(response: Envelope?): String {
        if (response == null) return "ERROR: no response from router"
        if (response.status != StatusCode.OK) return formatResponse(response)

        val parts = mutableListOf("OK")
        if (response.migrated != null) {
            parts.add("migrated=${response.migrated}/${response.total ?: 0}")
            if (response.total != null && response.total!! > 0) {
                val pct = response.migrated!! * 100.0 / response.total!!
                parts.add("(${"%.1f".format(pct)}%)")
            }
            if (response.migrationTimeMs != null) {
                parts.add("in ${response.migrationTimeMs}ms")
            }
        }
        return parts.joinToString(" ")
    }

    private fun newId(): String = UUID.randomUUID().toString()

    private fun requireArgs(cmd: ParsedCommand, count: Int) {
        require(cmd.positionalArgs.size >= count) {
            "Not enough arguments for '${cmd.commandName}'. Expected $count."
        }
    }
}

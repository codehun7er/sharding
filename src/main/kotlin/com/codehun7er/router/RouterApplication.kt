package com.codehun7er.router

import com.codehun7er.common.net.MessageDispatcher
import com.codehun7er.common.net.TcpRequestClient
import com.codehun7er.common.net.TcpServer
import com.codehun7er.common.protocol.MessageType
import com.codehun7er.router.handlers.*
import com.codehun7er.router.health.HealthCheckService
import com.codehun7er.router.migration.MigrationService
import com.codehun7er.router.state.ClusterState

class RouterApplication(port: Int) {
    val clusterState = ClusterState()
    private val tcpClient = TcpRequestClient(5000)
    val migrationService = MigrationService(clusterState, tcpClient)
    private val healthCheckService = HealthCheckService(clusterState)
    private val server: TcpServer

    init {
        val dispatcher = MessageDispatcher()

        dispatcher.registerHandler(MessageType.CLIENT_PUT, ClientPutHandler(clusterState, tcpClient))
        dispatcher.registerHandler(MessageType.CLIENT_GET, ClientGetHandler(clusterState, tcpClient))
        dispatcher.registerHandler(MessageType.CLIENT_DELETE, ClientDeleteHandler(clusterState, tcpClient))

        dispatcher.registerHandler(MessageType.ADD_NODE, AddNodeHandler(clusterState, migrationService))
        dispatcher.registerHandler(MessageType.REMOVE_NODE, RemoveNodeHandler(clusterState, migrationService))
        dispatcher.registerHandler(MessageType.SET_STRATEGY, SetStrategyHandler(clusterState, tcpClient))
        dispatcher.registerHandler(MessageType.SET_RANGES, SetRangesHandler(clusterState))
        dispatcher.registerHandler(MessageType.SET_VNODES, SetVnodesHandler(clusterState, migrationService))
        dispatcher.registerHandler(MessageType.MIGRATE_DATA, MigrateDataHandler(migrationService))

        dispatcher.registerHandler(MessageType.CLUSTER_INFO, ClusterInfoHandler(clusterState))
        dispatcher.registerHandler(MessageType.DUMP, DumpHandler(clusterState, tcpClient))
        dispatcher.registerHandler(MessageType.CLUSTER_DUMP, ClusterDumpHandler(clusterState, tcpClient))
        dispatcher.registerHandler(MessageType.STATS, StatsHandler(clusterState, tcpClient))
        dispatcher.registerHandler(MessageType.RING_INFO, RingInfoHandler(clusterState))

        server = TcpServer(port, dispatcher, "Router")
    }

    fun start() {
        server.start()
        healthCheckService.start()
    }

    fun stop() {
        healthCheckService.stop()
        server.stop()
    }
}

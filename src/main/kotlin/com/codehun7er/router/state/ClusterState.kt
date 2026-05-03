package com.codehun7er.router.state

import com.codehun7er.common.protocol.NodeEndpoint
import com.codehun7er.router.strategy.*

class ClusterState {
    private val nodeEndpoints = LinkedHashMap<String, NodeEndpoint>()
    private val liveNodeIds = mutableSetOf<String>()

    @Volatile
    var strategy: ShardingStrategy = HashModNStrategy()
        private set

    @Synchronized
    fun addNode(nodeId: String, host: String, port: Int) {
        nodeEndpoints[nodeId] = NodeEndpoint(nodeId, host, port)
        liveNodeIds.add(nodeId)
        strategy.setNodeIds(getOrderedNodeIds())
    }

    @Synchronized
    fun removeNode(nodeId: String) {
        nodeEndpoints.remove(nodeId)
        liveNodeIds.remove(nodeId)
        strategy.setNodeIds(getOrderedNodeIds())
    }

    @Synchronized
    fun setStrategy(name: String) {
        strategy = when (name) {
            "range" -> RangeBasedStrategy()
            "hash_mod_n" -> HashModNStrategy()
            "consistent_hashing" -> ConsistentHashingStrategy()
            else -> throw IllegalArgumentException("Unknown strategy: $name")
        }
        strategy.setNodeIds(getOrderedNodeIds())
    }

    @Synchronized
    fun getNodeEndpoint(nodeId: String): NodeEndpoint? = nodeEndpoints[nodeId]

    @Synchronized
    fun getAllNodeEndpoints(): Map<String, NodeEndpoint> = LinkedHashMap(nodeEndpoints)

    @Synchronized
    fun markNodeAlive(nodeId: String) {
        if (nodeId in nodeEndpoints) {
            liveNodeIds.add(nodeId)
        }
    }

    @Synchronized
    fun markNodeDead(nodeId: String) {
        liveNodeIds.remove(nodeId)
    }

    @Synchronized
    fun isNodeAlive(nodeId: String): Boolean = nodeId in liveNodeIds

    private fun getOrderedNodeIds(): List<String> =
        nodeEndpoints.keys.filter { it in liveNodeIds }.sorted()
}

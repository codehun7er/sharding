package com.codehun7er.router.strategy

import java.util.TreeMap

class ConsistentHashingStrategy : ShardingStrategy {
    override val strategyName = "consistent_hashing"

    private val ring = TreeMap<Long, String>()
    private val nodeToPositions = mutableMapOf<String, MutableList<Long>>()
    var vnodes: Int = 3
        private set

    @Synchronized
    override fun setNodeIds(nodeIds: List<String>) {
        ring.clear()
        nodeToPositions.clear()
        for (nodeId in nodeIds) {
            addNodeToRing(nodeId)
        }
    }

    @Synchronized
    fun setVnodes(count: Int) {
        require(count >= 1) { "vnodes must be >= 1" }
        vnodes = count
        val currentNodes = nodeToPositions.keys.toList()
        ring.clear()
        nodeToPositions.clear()
        for (nodeId in currentNodes) {
            addNodeToRing(nodeId)
        }
    }

    private fun addNodeToRing(nodeId: String) {
        val positions = mutableListOf<Long>()
        for (i in 0 until vnodes) {
            val position = sha256Long("$nodeId#$i")
            ring[position] = nodeId
            positions.add(position)
        }
        nodeToPositions[nodeId] = positions
    }

    private fun removeNodeFromRing(nodeId: String) {
        val positions = nodeToPositions.remove(nodeId) ?: return
        for (position in positions) {
            ring.remove(position)
        }
    }

    @Synchronized
    override fun getNodeForKey(key: String): String? {
        if (ring.isEmpty()) return null
        val hash = sha256Long(key)
        val entry = ring.ceilingEntry(hash) ?: ring.firstEntry()
        return entry.value
    }

    @Synchronized
    fun getRingPositions(): Map<String, List<Long>> =
        nodeToPositions.mapValues { it.value.toList() }

}

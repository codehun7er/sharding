package com.codehun7er.router.strategy

class RangeBasedStrategy : ShardingStrategy {
    override val strategyName = "range"

    private var nodeIds: List<String> = emptyList()
    private var boundaries: List<String> = emptyList()

    @Synchronized
    override fun setNodeIds(nodeIds: List<String>) {
        this.nodeIds = nodeIds.toList()
        if (boundaries.size != nodeIds.size - 1) {
            boundaries = emptyList()
        }
    }

    @Synchronized
    fun setRanges(boundaries: List<String>) {
        require(nodeIds.isNotEmpty()) { "No nodes configured" }
        require(boundaries.size == nodeIds.size - 1) {
            "Expected ${nodeIds.size - 1} boundaries for ${nodeIds.size} nodes, got ${boundaries.size}"
        }
        this.boundaries = boundaries.toList()
    }

    @Synchronized
    fun hasRanges(): Boolean = boundaries.isNotEmpty()

    @Synchronized
    override fun getNodeForKey(key: String): String? {
        if (nodeIds.isEmpty()) return null
        if (boundaries.isEmpty()) return null
        for (i in boundaries.indices) {
            if (key < boundaries[i]) return nodeIds[i]
        }
        return nodeIds.last()
    }
}

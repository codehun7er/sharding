package com.codehun7er.router.strategy

class HashModNStrategy : ShardingStrategy {
    override val strategyName = "hash_mod_n"

    private var nodeIds: List<String> = emptyList()

    @Synchronized
    override fun setNodeIds(nodeIds: List<String>) {
        this.nodeIds = nodeIds.sorted()
    }

    @Synchronized
    override fun getNodeForKey(key: String): String? {
        if (nodeIds.isEmpty()) return null
        val index = Math.floorMod(sha256Long(key), nodeIds.size.toLong()).toInt()
        return nodeIds[index]
    }

}

package com.codehun7er.router.strategy

interface ShardingStrategy {
    val strategyName: String
    fun getNodeForKey(key: String): String?
    fun setNodeIds(nodeIds: List<String>)
}

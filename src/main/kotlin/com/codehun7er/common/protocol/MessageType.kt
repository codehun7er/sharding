package com.codehun7er.common.protocol

enum class MessageType {
    CLIENT_PUT,
    CLIENT_GET,
    CLIENT_DELETE,

    SHARD_PUT,
    SHARD_GET,
    SHARD_DELETE,
    SHARD_GET_KEYS,
    SHARD_DUMP,

    ADD_NODE,
    REMOVE_NODE,
    SET_STRATEGY,
    SET_VNODES,
    SET_RANGES,
    MIGRATE_DATA,
    CLUSTER_INFO,
    CLUSTER_DUMP,
    STATS,
    RING_INFO,
    DUMP
}

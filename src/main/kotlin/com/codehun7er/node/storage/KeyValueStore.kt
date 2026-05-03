package com.codehun7er.node.storage

import java.util.concurrent.ConcurrentHashMap

class KeyValueStore {
    private val data = ConcurrentHashMap<String, String>()

    fun put(key: String, value: String) {
        data[key] = value
    }

    fun get(key: String): String? = data[key]

    fun delete(key: String): Boolean = data.remove(key) != null

    fun getKeys(): Set<String> = data.keys.toSet()

    fun snapshot(): Map<String, String> = LinkedHashMap(data)
}

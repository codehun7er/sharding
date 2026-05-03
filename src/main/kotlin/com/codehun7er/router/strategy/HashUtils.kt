package com.codehun7er.router.strategy

import java.nio.ByteBuffer
import java.security.MessageDigest

fun sha256Long(input: String): Long {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
    return ByteBuffer.wrap(digest, 0, 8).long
}

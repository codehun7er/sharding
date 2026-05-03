package com.codehun7er.common

fun parseArgs(args: Array<String>): Map<String, String> {
    val result = mutableMapOf<String, String>()
    var i = 0

    while (i < args.size) {
        if (args[i].startsWith("--") && i + 1 < args.size) {
            result[args[i].removePrefix("--")] = args[i + 1]
            i += 2
        } else {
            i++
        }
    }

    return result
}

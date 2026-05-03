package com.codehun7er.cli

data class ParsedCommand(
    val commandName: String,
    val positionalArgs: List<String>,
    val options: Map<String, String>
) {
    val isEmpty get() = commandName.isBlank()

    companion object {
        fun empty() = ParsedCommand("", emptyList(), emptyMap())
    }
}

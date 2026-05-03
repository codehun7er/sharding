package com.codehun7er.cli

class CommandParser {

    fun parseLine(input: String?): ParsedCommand {
        if (input.isNullOrBlank()) return ParsedCommand.empty()

        val tokens = tokenize(input)
        if (tokens.isEmpty()) return ParsedCommand.empty()

        val commandName = tokens[0]
        val positionalArgs = mutableListOf<String>()
        val options = mutableMapOf<String, String>()

        var i = 1
        while (i < tokens.size) {
            val token = tokens[i]
            if (token.startsWith("--")) {
                val optionName = token.removePrefix("--")
                val optionValue = if (i + 1 < tokens.size && !tokens[i + 1].startsWith("--")) {
                    i++
                    tokens[i]
                } else {
                    "true"
                }
                options[optionName] = optionValue
            } else {
                positionalArgs.add(token)
            }
            i++
        }

        return ParsedCommand(commandName, positionalArgs, options)
    }

    private fun tokenize(input: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var insideQuotes = false

        for (ch in input) {
            when {
                ch == '"' -> insideQuotes = !insideQuotes
                ch.isWhitespace() && !insideQuotes -> {
                    if (current.isNotEmpty()) {
                        tokens.add(current.toString())
                        current.clear()
                    }
                }
                else -> current.append(ch)
            }
        }

        if (current.isNotEmpty()) {
            tokens.add(current.toString())
        }

        return tokens
    }
}

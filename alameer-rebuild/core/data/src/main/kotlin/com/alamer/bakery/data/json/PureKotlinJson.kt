package com.alamer.bakery.data.json

sealed interface JsonValue {
    data object Null : JsonValue
    data class BooleanValue(val value: Boolean) : JsonValue
    data class NumberValue(val value: String) : JsonValue
    data class StringValue(val value: String) : JsonValue
    data class ArrayValue(val values: List<JsonValue>) : JsonValue
    data class ObjectValue(val values: Map<String, JsonValue>) : JsonValue
}

sealed interface JsonResult<out T> {
    data class Success<T>(val value: T) : JsonResult<T>
    data class Failure(val message: String) : JsonResult<Nothing>
}

object PureKotlinJson {
    fun parse(input: String): JsonResult<JsonValue> = try {
        val parser = Parser(input)
        val value = parser.parse()
        parser.skipWhitespace()
        if (parser.position != input.length) JsonResult.Failure("unexpected trailing content at ${parser.position}")
        else JsonResult.Success(value)
    } catch (e: JsonParseException) {
        JsonResult.Failure(e.message ?: "invalid JSON")
    }

    fun validate(input: String): JsonResult<Unit> =
        when (val parsed = parse(input)) {
            is JsonResult.Success -> JsonResult.Success(Unit)
            is JsonResult.Failure -> parsed
        }

    fun format(input: String, pretty: Boolean = false): JsonResult<String> =
        when (val parsed = parse(input)) {
            is JsonResult.Success -> JsonResult.Success(format(parsed.value, pretty))
            is JsonResult.Failure -> parsed
        }

    fun format(value: JsonValue, pretty: Boolean = false): String =
        if (pretty) PrettyFormatter.format(value) else CompactFormatter.format(value)

    private class JsonParseException(message: String) : IllegalArgumentException(message)

    private class Parser(private val input: String) {
        var position = 0

        fun parse(): JsonValue {
            skipWhitespace()
            if (position >= input.length) throw JsonParseException("unexpected end of JSON")
            return when (input[position]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> JsonValue.StringValue(parseString())
                't' -> { consume("true"); JsonValue.BooleanValue(true) }
                'f' -> { consume("false"); JsonValue.BooleanValue(false) }
                'n' -> { consume("null"); JsonValue.Null }
                '-', in '0'..'9' -> JsonValue.NumberValue(parseNumber())
                else -> throw JsonParseException("unexpected character '${input[position]}' at $position")
            }
        }

        fun skipWhitespace() {
            while (position < input.length && input[position] in charArrayOf(' ', '\t', '\r', '\n')) position++
        }

        private fun parseObject(): JsonValue {
            position++
            skipWhitespace()
            val values = linkedMapOf<String, JsonValue>()
            if (peek == '}') {
                position++
                return JsonValue.ObjectValue(values)
            }
            while (true) {
                skipWhitespace()
                if (position >= input.length || input[position] != '"') throw JsonParseException("object key must be a string at $position")
                val key = parseString()
                skipWhitespace()
                expect(':')
                skipWhitespace()
                values[key] = parse()
                skipWhitespace()
                if (peek == '}') {
                    position++
                    break
                }
                expect(',')
            }
            return JsonValue.ObjectValue(values)
        }

        private fun parseArray(): JsonValue {
            position++
            skipWhitespace()
            val values = mutableListOf<JsonValue>()
            if (peek == ']') {
                position++
                return JsonValue.ArrayValue(values)
            }
            while (true) {
                skipWhitespace()
                values += parse()
                skipWhitespace()
                if (peek == ']') {
                    position++
                    break
                }
                expect(',')
            }
            return JsonValue.ArrayValue(values)
        }

        private fun parseString(): String {
            expect('"')
            val out = StringBuilder()
            while (position < input.length) {
                val c = input[position++]
                if (c == '"') return out.toString()
                if (c == '\\') {
                    if (position >= input.length) throw JsonParseException("unfinished escape")
                    when (val escaped = input[position++]) {
                        '"', '\\', '/' -> out.append(escaped)
                        'b' -> out.append('\b')
                        'f' -> out.append('\u000C')
                        'n' -> out.append('\n')
                        'r' -> out.append('\r')
                        't' -> out.append('\t')
                        'u' -> {
                            if (position + 4 > input.length) throw JsonParseException("invalid unicode escape")
                            val hex = input.substring(position, position + 4)
                            val code = hex.toIntOrNull(16) ?: throw JsonParseException("invalid unicode escape")
                            out.append(code.toChar())
                            position += 4
                        }
                        else -> throw JsonParseException("invalid escape \\$escaped")
                    }
                } else {
                    if (c.code < 0x20) throw JsonParseException("control character in string")
                    out.append(c)
                }
            }
            throw JsonParseException("unterminated string")
        }

        private fun parseNumber(): String {
            val start = position
            if (peek == '-') position++
            if (position >= input.length) throw JsonParseException("invalid number")
            if (input[position] == '0') {
                position++
                if (position < input.length && input[position].isDigit()) throw JsonParseException("leading zero in number")
            } else {
                if (!input[position].isDigit()) throw JsonParseException("invalid number")
                while (position < input.length && input[position].isDigit()) position++
            }
            if (position < input.length && input[position] == '.') {
                position++
                val fractionStart = position
                while (position < input.length && input[position].isDigit()) position++
                if (position == fractionStart) throw JsonParseException("invalid fraction")
            }
            if (position < input.length && input[position] in charArrayOf('e', 'E')) {
                position++
                if (position < input.length && input[position] in charArrayOf('+', '-')) position++
                val exponentStart = position
                while (position < input.length && input[position].isDigit()) position++
                if (position == exponentStart) throw JsonParseException("invalid exponent")
            }
            return input.substring(start, position)
        }

        private fun consume(text: String) {
            if (!input.startsWith(text, position)) throw JsonParseException("expected $text at $position")
            position += text.length
        }

        private fun expect(char: Char) {
            if (position >= input.length || input[position] != char) throw JsonParseException("expected '$char' at $position")
            position++
        }

        private val peek: Char?
            get() = if (position < input.length) input[position] else null
    }

    private object CompactFormatter {
        fun format(value: JsonValue): String = when (value) {
            JsonValue.Null -> "null"
            is JsonValue.BooleanValue -> value.value.toString()
            is JsonValue.NumberValue -> value.value
            is JsonValue.StringValue -> "\"" + escape(value.value) + "\""
            is JsonValue.ArrayValue -> value.values.joinToString(",", "[", "]") { format(it) }
            is JsonValue.ObjectValue -> value.values.entries.joinToString(",", "{", "}") {
                "\"" + escape(it.key) + "\":" + format(it.value)
            }
        }
    }

    private object PrettyFormatter {
        fun format(value: JsonValue): String = build(value, 0)

        private fun build(value: JsonValue, indent: Int): String = when (value) {
            JsonValue.Null -> "null"
            is JsonValue.BooleanValue -> value.value.toString()
            is JsonValue.NumberValue -> value.value
            is JsonValue.StringValue -> "\"" + escape(value.value) + "\""
            is JsonValue.ArrayValue -> if (value.values.isEmpty()) "[]" else value.values.joinToString(
                ",\n",
                "[\n",
                "\n${" ".repeat(indent)}]"
            ) { " ".repeat(indent + 2) + build(it, indent + 2) }
            is JsonValue.ObjectValue -> if (value.values.isEmpty()) "{}" else value.values.entries.joinToString(
                ",\n",
                "{\n",
                "\n${" ".repeat(indent)}}"
            ) { " ".repeat(indent + 2) + "\"" + escape(it.key) + "\": " + build(it.value, indent + 2) }
        }
    }

    private fun escape(value: String): String = buildString {
        value.forEach { c ->
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c.code < 0x20) append("\\u%04x".format(c.code)) else append(c)
            }
        }
    }
}

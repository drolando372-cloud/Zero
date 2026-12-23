package com.example.core

import java.util.Locale
import kotlin.math.roundToLong

/**
 * Codificador/decodificador JSON ligero y sin dependencias externas.
 * Protege valores flotantes no finitos (NaN / INF) para mantener serialización segura.
 */
object JsonCodec {

    fun encodePretty(value: Any?, indent: Int = 0): String {
        val pad = "  ".repeat(indent)
        val childPad = "  ".repeat(indent + 1)
        return when (value) {
            null -> "null"
            is Boolean -> if (value) "true" else "false"
            is Int, is Long -> value.toString()
            is Double -> formatDouble(value)
            is Float -> formatDouble(value.toDouble())
            is Number -> formatDouble(value.toDouble())
            is String -> quote(value)
            is Map<*, *> -> {
                if (value.isEmpty()) "{}"
                else {
                    val entries = value.entries.joinToString(",\n") { (k, v) ->
                        "$childPad${quote(k.toString())}: ${encodePretty(v, indent + 1)}"
                    }
                    "{\n$entries\n$pad}"
                }
            }
            is List<*> -> {
                if (value.isEmpty()) "[]"
                else {
                    val items = value.joinToString(",\n") { item ->
                        "$childPad${encodePretty(item, indent + 1)}"
                    }
                    "[\n$items\n$pad]"
                }
            }
            else -> quote(value.toString())
        }
    }

    fun encodeCompact(value: Any?): String = when (value) {
        null -> "null"
        is Boolean -> if (value) "true" else "false"
        is Int, is Long -> value.toString()
        is Double -> formatDouble(value)
        is Float -> formatDouble(value.toDouble())
        is Number -> formatDouble(value.toDouble())
        is String -> quote(value)
        is Map<*, *> -> value.entries.joinToString(",", "{", "}") { (k, v) ->
            "${quote(k.toString())}:${encodeCompact(v)}"
        }
        is List<*> -> value.joinToString(",", "[", "]") { item -> encodeCompact(item) }
        else -> quote(value.toString())
    }

    fun parseObject(json: String): Map<String, Any?> {
        val parser = Parser(json)
        val result = parser.parseValue()
        @Suppress("UNCHECKED_CAST")
        return result as? Map<String, Any?> ?: throw IllegalArgumentException("JSON raíz no es un objeto")
    }

    private fun formatDouble(d: Double): String {
        if (!d.isFinite()) return "0.0"
        val rounded = (d * 10000.0).roundToLong() / 10000.0
        return if (rounded == rounded.toLong().toDouble()) {
            String.format(Locale.US, "%.1f", rounded)
        } else {
            rounded.toString()
        }
    }

    private fun quote(s: String): String {
        val sb = StringBuilder("\"")
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("JSON inesperado: fin de cadena")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> consumeLiteral("true", true)
                'f' -> consumeLiteral("false", false)
                'n' -> consumeLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Token JSON inválido en posición $pos: ${src[pos]}")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                if (pos >= src.length || src[pos] != ':') {
                    throw IllegalArgumentException("Se esperaba ':' en posición $pos")
                }
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when {
                    pos < src.length && src[pos] == ',' -> pos++
                    pos < src.length && src[pos] == '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Se esperaba ',' o '}' en posición $pos")
                }
            }
            throw IllegalArgumentException("Objeto JSON sin cerrar")
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWhitespace()
                when {
                    pos < src.length && src[pos] == ',' -> pos++
                    pos < src.length && src[pos] == ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Se esperaba ',' o ']' en posición $pos")
                }
            }
            throw IllegalArgumentException("Arreglo JSON sin cerrar")
        }

        private fun parseString(): String {
            if (src[pos] != '"') throw IllegalArgumentException("Se esperaba '\"' en posición $pos")
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Escape incompleto")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, (pos + 4).coerceAtMost(src.length))
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Cadena JSON sin cerrar")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) {
                val d = token.toDoubleOrNull() ?: 0.0
                if (d.isFinite()) d else 0.0
            } else {
                token.toLongOrNull()?.let { if (it in Int.MIN_VALUE..Int.MAX_VALUE) it.toInt() else it }
                    ?: (token.toDoubleOrNull() ?: 0.0)
            }
        }

        private fun <T> consumeLiteral(literal: String, result: T): T {
            if (!src.startsWith(literal, pos)) {
                throw IllegalArgumentException("Se esperaba '$literal' en posición $pos")
            }
            pos += literal.length
            return result
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}

package com.wallpaperstudio.app.museum

/**
 * Tiny, dependency-free JSON reader.
 *
 * The museum Open Access APIs return large but structurally simple JSON
 * documents. The app intentionally ships no third-party JSON library, so this
 * ~150-line reader keeps the APK lean and — more importantly — keeps every
 * provider mapper pure Kotlin, which means the parsers can be exercised by
 * plain JVM unit tests without an Android runtime.
 *
 * Mapping: object → [Map] (insertion ordered), array → [List], string, Boolean,
 * null, and every number → [Double].
 */
object MiniJson {

    fun parse(text: String): Any? {
        val reader = Reader(text)
        reader.skipWhitespace()
        val value = reader.readValue()
        return value
    }

    /** Parses and returns the root object, or null when the text is not JSON. */
    fun parseObject(text: String): Map<String, Any?>? = try {
        parse(text) as? Map<String, Any?>
    } catch (e: RuntimeException) {
        null
    }

    private class Reader(private val s: String) {
        private var i = 0

        fun skipWhitespace() {
            while (i < s.length && s[i].isWhitespace()) i++
        }

        fun readValue(): Any? {
            skipWhitespace()
            if (i >= s.length) throw IllegalArgumentException("Unexpected end of JSON input")
            return when (val c = s[i]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> readLiteral("true", true)
                'f' -> readLiteral("false", false)
                'n' -> readLiteral("null", null)
                else -> {
                    if (c == '-' || c.isDigit()) readNumber()
                    else throw IllegalArgumentException("Unexpected character '$c' at $i")
                }
            }
        }

        private fun readObject(): Map<String, Any?> {
            val out = LinkedHashMap<String, Any?>()
            i++ // {
            skipWhitespace()
            if (i < s.length && s[i] == '}') { i++; return out }
            while (i < s.length) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                require(i < s.length && s[i] == ':') { "Expected ':' at $i" }
                i++
                out[key] = readValue()
                skipWhitespace()
                if (i >= s.length) break
                when (s[i]) {
                    ',' -> { i++; continue }
                    '}' -> { i++; return out }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $i")
                }
            }
            throw IllegalArgumentException("Unterminated object")
        }

        private fun readArray(): List<Any?> {
            val out = ArrayList<Any?>()
            i++ // [
            skipWhitespace()
            if (i < s.length && s[i] == ']') { i++; return out }
            while (i < s.length) {
                out.add(readValue())
                skipWhitespace()
                if (i >= s.length) break
                when (s[i]) {
                    ',' -> { i++; continue }
                    ']' -> { i++; return out }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $i")
                }
            }
            throw IllegalArgumentException("Unterminated array")
        }

        private fun readString(): String {
            require(i < s.length && s[i] == '"') { "Expected string at $i" }
            i++
            val sb = StringBuilder()
            while (i < s.length) {
                val c = s[i]
                when {
                    c == '"' -> { i++; return sb.toString() }
                    c == '\\' -> {
                        i++
                        require(i < s.length) { "Unterminated escape" }
                        when (val e = s[i]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                require(i + 4 < s.length) { "Bad unicode escape" }
                                val hex = s.substring(i + 1, i + 5)
                                sb.append(hex.toInt(16).toChar())
                                i += 4
                            }
                            else -> throw IllegalArgumentException("Bad escape \\$e")
                        }
                        i++
                    }
                    else -> { sb.append(c); i++ }
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun readNumber(): Double {
            val start = i
            if (i < s.length && s[i] == '-') i++
            while (i < s.length && (s[i].isDigit() || s[i] == '.' || s[i] == 'e' || s[i] == 'E' || s[i] == '+' || s[i] == '-')) i++
            return s.substring(start, i).toDouble()
        }

        private fun readLiteral(literal: String, value: Any?): Any? {
            require(s.startsWith(literal, i)) { "Expected $literal at $i" }
            i += literal.length
            return value
        }
    }
}

// --- Typed accessors used by the provider mappers -------------------------

fun Any?.asObject(): Map<String, Any?>? = this as? Map<String, Any?>

fun Any?.asArray(): List<Any?> = this as? List<Any?> ?: emptyList()

@Suppress("UNCHECKED_CAST")
fun Map<String, Any?>.child(key: String): Map<String, Any?>? = this[key].asObject()

@Suppress("UNCHECKED_CAST")
fun Map<String, Any?>.children(key: String): List<Any?> = this[key].asArray()

fun Map<String, Any?>.raw(key: String): Any? = this[key]

/** Trimmed, non-blank string value, or null (museum payloads use "" for absent). */
fun Map<String, Any?>.text(key: String): String? {
    val v = this[key]
    val s = when (v) {
        is String -> v
        is Number -> v.toString()
        else -> return null
    }
    val t = s.trim()
    return if (t.isEmpty() || t.equals("null", ignoreCase = true)) null else t
}

/**
 * Identifier as a string. Museum ids are sometimes numbers, and a few
 * (Cleveland accessions) are decimal numbers such as `1960.81` — truncating
 * those to a Long would point at the wrong record, so decimals keep their
 * fraction and integral values lose the `.0`.
 */
fun Map<String, Any?>.idString(key: String): String? = when (val v = this[key]) {
    is Number -> {
        val d = v.toDouble()
        if (d == Math.floor(d) && !d.isInfinite()) d.toLong().toString() else v.toString()
    }
    is String -> v.trim().takeIf { it.isNotEmpty() }
    else -> null
}

fun Map<String, Any?>.long(key: String): Long? = when (val v = this[key]) {
    is Number -> v.toLong()
    is String -> v.toLongOrNull()
    else -> null
}

fun Map<String, Any?>.int(key: String): Int? = long(key)?.toInt()

fun Map<String, Any?>.bool(key: String): Boolean? = when (val v = this[key]) {
    is Boolean -> v
    is String -> when (v.trim().lowercase()) {
        "true" -> true
        "false" -> false
        else -> null
    }
    is Number -> v != 0
    else -> null
}

fun Map<String, Any?>.textList(key: String): List<String> =
    children(key).mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }

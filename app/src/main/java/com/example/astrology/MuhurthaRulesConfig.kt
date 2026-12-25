package com.example.astrology

import android.content.Context
import java.io.InputStream

/**
 * Typed loader for assets/muhurtha_rules_21.json (all 21 Shastric Muhurtha events,
 * 9 core_9_overlap entries, and universal Tier 1/Tier 2 overrides).
 * Uses a tiny pure-Kotlin JSON reader so parsing works identically on Android and JVM tests.
 */
data class MuhurthaRuleEvent(
    val id: Int,
    val key: String,
    val title: String,
    val core9Overlap: Boolean,
    val mappedProfileId: String?,
    val preNoonOnly: Boolean,
    val allowedVaras: List<String>,
    val allowedTithis: List<Int>,
    val allowedLagnas: List<String>,
    val allowsShoonyaExceptions: List<String>
) {
    /** Normalized 0-based Rashi indices (0=Mesha/Aries .. 11=Meena/Pisces). */
    val allowedLagnaIndices: Set<Int>
        get() = allowedLagnas.mapNotNull { ShastricFilterEngine.normalizeRashiIndex(it) }.toSet()
}

data class MuhurthaRulesConfig(
    val schemaVersion: String,
    val strictlyExcludedVaras: List<String>,
    val strictlyExcludedTithis: List<Int>,
    val shoonyaSolarRashis: List<String>,
    val shoonyaLunarMasas: List<String>,
    val events: List<MuhurthaRuleEvent>
) {
    val core9OverlapEvents: List<MuhurthaRuleEvent>
        get() = events.filter { it.core9Overlap }

    val futureExpansionEvents: List<MuhurthaRuleEvent>
        get() = events.filterNot { it.core9Overlap }

    fun eventByKey(key: String): MuhurthaRuleEvent? =
        events.firstOrNull { it.key.equals(key, ignoreCase = true) }

    fun eventForProfile(profileId: MuhurthaProfileId): MuhurthaRuleEvent? =
        events.firstOrNull { it.mappedProfileId == profileId.name }

    companion object {
        const val ASSET_FILE_NAME = "muhurtha_rules_21.json"

        fun loadFromAssets(context: Context): MuhurthaRulesConfig? =
            runCatching {
                context.assets.open(ASSET_FILE_NAME).use { parse(it) }
            }.getOrNull()

        fun parse(inputStream: InputStream): MuhurthaRulesConfig =
            parseJson(inputStream.bufferedReader(Charsets.UTF_8).readText())

        @Suppress("UNCHECKED_CAST")
        fun parseJson(rawJson: String): MuhurthaRulesConfig {
            val root = MiniJson(rawJson).parseValue() as Map<String, Any?>
            val overrides = root["universal_overrides"] as Map<String, Any?>
            val shoonya = overrides["shoonya_masas"] as Map<String, Any?>
            val eventsArr = root["events"] as List<Any?>

            val events = eventsArr.map { item ->
                val obj = item as Map<String, Any?>
                MuhurthaRuleEvent(
                    id = (obj["id"] as Number).toInt(),
                    key = obj["key"] as String,
                    title = obj["title"] as String,
                    core9Overlap = (obj["core_9_overlap"] as? Boolean) ?: false,
                    mappedProfileId = (obj["mapped_profile_id"] as? String)?.ifEmpty { null },
                    preNoonOnly = (obj["pre_noon_only"] as? Boolean) ?: false,
                    allowedVaras = (obj["vara"] as? List<Any?>)?.map { it.toString() } ?: emptyList(),
                    allowedTithis = (obj["tithi"] as? List<Any?>)?.map { (it as Number).toInt() } ?: emptyList(),
                    allowedLagnas = (obj["lagna"] as? List<Any?>)?.map { it.toString() } ?: emptyList(),
                    allowsShoonyaExceptions = (obj["allows_shoonya_exceptions"] as? List<Any?>)?.map { it.toString() } ?: emptyList()
                )
            }

            return MuhurthaRulesConfig(
                schemaVersion = (root["schema_version"] as? String) ?: "1.0.0",
                strictlyExcludedVaras = (overrides["strictly_excluded_varas"] as List<Any?>).map { it.toString() },
                strictlyExcludedTithis = (overrides["strictly_excluded_tithis"] as List<Any?>).map { (it as Number).toInt() },
                shoonyaSolarRashis = (shoonya["solar_rashis"] as List<Any?>).map { it.toString() },
                shoonyaLunarMasas = (shoonya["lunar_masas"] as List<Any?>).map { it.toString() },
                events = events
            )
        }
    }

    private class MiniJson(private val src: String) {
        private var pos = 0

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun parseValue(): Any? {
            skipWs()
            if (pos >= src.length) error("Unexpected end of JSON")
            return when (val ch = src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> expect("true", true)
                'f' -> expect("false", false)
                'n' -> expect("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected char '$ch' at $pos")
            }
        }

        private fun expect(lit: String, value: Any?): Any? {
            if (!src.startsWith(lit, pos)) error("Expected '$lit' at $pos")
            pos += lit.length
            return value
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (pos < src.length && src[pos] == '}') { pos++; return map }
            while (pos < src.length) {
                skipWs()
                val key = parseString()
                skipWs()
                if (src[pos++] != ':') error("Expected ':' at $pos")
                map[key] = parseValue()
                skipWs()
                when (src[pos++]) {
                    ',' -> continue
                    '}' -> return map
                    else -> error("Expected ',' or '}' at $pos")
                }
            }
            error("Unterminated object")
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWs()
            if (pos < src.length && src[pos] == ']') { pos++; return list }
            while (pos < src.length) {
                list += parseValue()
                skipWs()
                when (src[pos++]) {
                    ',' -> continue
                    ']' -> return list
                    else -> error("Expected ',' or ']' at $pos")
                }
            }
            error("Unterminated array")
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') return sb.toString()
                if (ch == '\\') {
                    val esc = src[pos++]
                    sb.append(
                        when (esc) {
                            '"' -> '"'
                            '\\' -> '\\'
                            '/' -> '/'
                            'n' -> '\n'
                            'r' -> '\r'
                            't' -> '\t'
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                pos += 4
                                hex.toInt(16).toChar()
                            }
                            else -> esc
                        }
                    )
                } else {
                    sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }
    }
}
